# wedding-guests-api

Маленький сервис на Spring Boot для онлайн-пригласительного: принимает ответы гостей,
пишет их в PostgreSQL и дублирует в Telegram-бот.

- `POST /api/guests` — приём ответа гостя + сообщение в Telegram
- `GET  /api/guests` — список гостей, которые придут

Стек: Java 21, Spring Boot 3.3, JdbcTemplate (без JPA), Flyway, PostgreSQL 16, Docker Compose.

---

## 1. Быстрый запуск на сервере

Нужны только `docker` и `docker compose`.

```bash
# на сервере
git clone <ваш-репозиторий> wedding-guests-api   # или scp -r папку целиком
cd wedding-guests-api

cp .env.example .env
nano .env          # вписать DB_PASSWORD, TELEGRAM_BOT_TOKEN, TELEGRAM_CHAT_ID

docker compose up -d --build
docker compose logs -f api        # ждём строку "Started WeddingGuestsApiApplication"
```

Проверка:

```bash
curl http://localhost:8080/actuator/health
# {"status":"UP"}
```

Flyway сам создаст таблицу `guests` при первом старте — вручную SQL накатывать не нужно.

Обновление после правок кода:

```bash
git pull && docker compose up -d --build
```

### Где взять TELEGRAM_CHAT_ID

1. Создайте бота у [@BotFather](https://t.me/BotFather), получите токен.
2. Напишите боту любое сообщение (или добавьте его в группу и напишите туда).
3. Откройте `https://api.telegram.org/bot<ТОКЕН>/getUpdates` и возьмите
   `result[0].message.chat.id`. У групп id отрицательный, например `-1001234567890`.

---

## 2. Локальный запуск (для разработки)

```bash
cp .env.example .env             # сначала .env — compose читает его целиком,
nano .env                        # даже когда поднимаем только db

docker compose up -d db          # Postgres на 127.0.0.1:5432

export TELEGRAM_BOT_TOKEN=...
export TELEGRAM_CHAT_ID=...
export DB_PASSWORD=...           # тот же, что в .env
mvn spring-boot:run
```

В IntelliJ IDEA переменные удобно прописать в Run Configuration → Environment variables.

---

## 3. API

### POST /api/guests

Запрос:

```json
{
  "name": "Аскар",
  "wishes": "Желаю Вам всего хорошего",
  "attendance": true
}
```

- `name` — обязательное, до 255 символов
- `attendance` — обязательное, `true` / `false`
- `wishes` — необязательное, можно не передавать / `null` / пустую строку

Ответы (всегда одинаковая форма — фронту достаточно смотреть на `success`):

| Ситуация | HTTP | Тело |
|---|---|---|
| Успех | 200 | `{"success": true, "message": "Успешно отправлено"}` |
| Нет `name` или `attendance` | 400 | `{"success": false, "message": "Ошибка при отправке: Поле name обязательно"}` |
| Битый JSON | 400 | `{"success": false, "message": "Ошибка при отправке: некорректный JSON"}` |
| Внутренняя ошибка (БД недоступна и т.п.) | 500 | `{"success": false, "message": "Ошибка при отправке"}` |

Пример на фронте:

```js
const res = await fetch(`${API_URL}/api/guests`, {
  method: "POST",
  headers: { "Content-Type": "application/json" },
  body: JSON.stringify({ name, wishes, attendance }),
});
const data = await res.json();
if (data.success) showSuccess(data.message);
else showError(data.message);
```

curl:

```bash
curl -i -X POST http://localhost:8080/api/guests \
  -H 'Content-Type: application/json' \
  -d '{"name":"Аскар","wishes":"Желаю Вам всего хорошего","attendance":true}'
```

### GET /api/guests

Ровно этот запрос:

```sql
select * from guests where attendance = true and rdt is null order by id;
```

Ответ:

```json
[
  {
    "id": 1,
    "cdt": "2026-08-28T08:31:02.512345Z",
    "rdt": null,
    "name": "Аскар",
    "wishes": "Желаю Вам всего хорошего",
    "attendance": true,
    "table_name": null,
    "table_number": null
  }
]
```

`cdt` и `rdt` отдаются в UTC (`Z`) — Postgres хранит `timestamptz` как момент времени,
драйвер нормализует его в UTC. На фронте выводите через
`new Date(cdt).toLocaleString("ru-RU")` — получится местное время.

---

## 4. Сообщения в Telegram

Придёт:

```
🎉 НОВЫЙ ГОСТЬ
👤 Имя: Аскар
💬 Пожелание: Желаю Вам всего хорошего
✅ Ответ: Обязательно придёт
────────────────
```

Не придёт:

```
⚠️ ГОСТЬ НЕ СМОЖЕТ ПРИЙТИ
👤 Имя: Аскар
💬 Пожелание: Хорошо провести Вам праздник
❌ Ответ: К сожалению, не придёт
────────────────
```

Пожелание не заполнено — вместо текста прочерк:

```
🎉 НОВЫЙ ГОСТЬ
👤 Имя: Аскар
💬 Пожелание: —————
✅ Ответ: Обязательно придёт
────────────────
```

**Важно про порядок действий.** Сначала гость пишется в БД, потом уходит сообщение в Telegram.
Если Telegram недоступен (упал интернет, отозван токен), гость **не теряется**: запись в БД уже есть,
в лог пишется ERROR, а фронт получает «Успешно отправлено» — иначе гость нажмёт «отправить» ещё раз
и в списке появится дубль. Хотите строгое поведение (ошибка на фронт при сбое Telegram) —
поставьте в `.env`:

```
FAIL_ON_TELEGRAM_ERROR=true
```

Но учтите: запись в БД к этому моменту уже сделана, поэтому в строгом режиме гость увидит
ошибку, нажмёт «отправить» ещё раз — и в таблице появится дубль. Для свадебного
пригласительного я бы оставил `false`: список гостей важнее уведомления, а пропавшее
сообщение видно в логах (`docker compose logs api | grep ERROR`).

---

## 5. Таблица GUESTS и ручное редактирование

```sql
create table guests
(
    id           bigserial primary key,
    cdt          timestamptz  not null default now(),
    rdt          timestamptz           default null,
    name         varchar(255) not null,
    wishes       text                  default null,
    attendance   boolean      not null,
    table_name   varchar(255)          default null,
    table_number integer               default null
);
```

Зайти в psql внутри контейнера:

```bash
docker compose exec db psql -U wedding -d wedding
```

Хочется подключиться из DataGrip / IntelliJ с ноутбука — порт БД открыт только на localhost
сервера, поэтому через SSH-туннель:

```bash
ssh -L 5433:127.0.0.1:5432 user@ваш-сервер
# затем в IDE: localhost:5433, база wedding, пользователь wedding
```

Полезные запросы:

```sql
-- все гости
select * from guests order by id;

-- рассадка
update guests set table_name = 'Стол молодёжи', table_number = 3 where id = 7;

-- «удалить» гостя (мягкое удаление — пропадёт из GET /api/guests)
update guests set rdt = now() where id = 7;

-- вернуть
update guests set rdt = null where id = 7;

-- поправить пожелание
update guests set wishes = 'новый текст' where id = 7;
```

Бэкап (перед свадьбой сделайте хотя бы раз):

```bash
docker compose exec -T db pg_dump -U wedding wedding > guests_$(date +%F).sql
```

---

## 6. CORS

Разрешённые домены задаются в `.env` (`CORS_ALLOWED_ORIGINS`), по умолчанию:

- `http://localhost:3000`
- `https://askar-azem-weeding.vercel.app`
- `https://askar-azem-wedding.vercel.app`
- `https://askar-azem-wedding-day.vercel.app`

Браузер присылает заголовок `Origin` **без завершающего слэша**, поэтому в конфиге домены
пишутся без `/` (код на всякий случай сам обрезает слэш, если он попал в список).

Добавить домен — допишите его через запятую в `.env` и перезапустите: `docker compose up -d`.

Отдельная деталь про Vercel: preview-деплои получают адреса вида
`https://askar-azem-wedding-git-<branch>-<user>.vercel.app`, их в списке нет. Если нужно
тестировать с preview-ссылок, добавьте конкретный адрес в `CORS_ALLOWED_ORIGINS`.

---

## 7. HTTPS

Фронт на Vercel работает по `https://`, поэтому браузер не даст ему обращаться к API по `http://`
(mixed content). Значит API нужен домен и сертификат. Минимальный вариант — nginx перед сервисом:

```nginx
server {
    listen 443 ssl;
    server_name api.вашдомен.kg;

    ssl_certificate     /etc/letsencrypt/live/api.вашдомен.kg/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/api.вашдомен.kg/privkey.pem;

    location / {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
```

Сертификат: `sudo certbot --nginx -d api.вашдомен.kg`.

CORS-заголовки в nginx добавлять **не нужно** — их отдаёт само приложение, иначе будут дубли
и браузер отклонит ответ.

---

## 8. Структура проекта

```
src/main/java/kg/wedding/guests/
├── WeddingGuestsApiApplication.java
├── config/
│   ├── CorsConfig.java            — разрешённые домены
│   └── TelegramProperties.java    — токен и chat_id из env
├── dto/
│   ├── GuestRequest.java          — тело POST + валидация
│   ├── GuestResponse.java         — строка для GET
│   └── ApiResponse.java           — {success, message}
├── repo/GuestRepository.java      — два SQL-запроса на JdbcTemplate
├── service/
│   ├── GuestService.java          — сохранить + отправить
│   ├── TelegramService.java       — вызов Telegram Bot API
│   └── MessageFormatter.java      — тексты сообщений
└── web/
    ├── GuestController.java       — POST и GET, try/catch
    └── GlobalExceptionHandler.java — валидация и прочие ошибки

src/main/resources/
├── application.yml
└── db/migration/V1__create_guests.sql
```

Тесты формата сообщений: `mvn test` (проверяют оба шаблона и прочерк вместо пустого пожелания).
