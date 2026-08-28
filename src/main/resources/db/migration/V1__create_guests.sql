-- Таблица гостей онлайн-пригласительного
create table if not exists guests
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

comment on table guests is 'Ответы гостей с онлайн-пригласительного';
comment on column guests.cdt is 'Дата создания записи';
comment on column guests.rdt is 'Дата логического удаления (null = активная запись)';
comment on column guests.attendance is 'true = придёт, false = не сможет прийти';
comment on column guests.table_name is 'Название стола (заполняется вручную)';
comment on column guests.table_number is 'Номер стола (заполняется вручную)';

-- Индекс под основной запрос GET /api/guests
create index if not exists idx_guests_attendance_rdt on guests (attendance, rdt);
