package kg.wedding.guests.service;

import kg.wedding.guests.dto.GuestRequest;
import kg.wedding.guests.dto.GuestResponse;
import kg.wedding.guests.repo.GuestRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GuestService {

    private static final Logger log = LoggerFactory.getLogger(GuestService.class);

    private final GuestRepository repository;
    private final TelegramService telegram;
    private final MessageFormatter formatter;

    /**
     * false (по умолчанию): гость уже сохранён в БД, поэтому даже при сбое Telegram
     * фронту возвращается успех — иначе гость нажмёт «отправить» повторно и появится дубль.
     * true: сбой Telegram считается ошибкой запроса.
     */
    private final boolean failOnTelegramError;

    public GuestService(GuestRepository repository,
                        TelegramService telegram,
                        MessageFormatter formatter,
                        @Value("${app.fail-on-telegram-error:false}") boolean failOnTelegramError) {
        this.repository = repository;
        this.telegram = telegram;
        this.formatter = formatter;
        this.failOnTelegramError = failOnTelegramError;
    }

    /**
     * Сохраняет гостя в БД и отправляет уведомление в Telegram.
     */
    public void register(GuestRequest request) {
        String name = request.name().trim();
        String wishes = (request.wishes() == null || request.wishes().isBlank())
                ? null
                : request.wishes().trim();
        boolean attendance = request.attendance();

        long id = repository.insert(name, wishes, attendance);
        log.info("Гость сохранён: id={}, attendance={}", id, attendance);

        try {
            telegram.sendMessage(formatter.format(name, wishes, attendance));
        } catch (Exception e) {
            log.error("Гость id={} сохранён, но сообщение в Telegram не отправлено: {}",
                    id, e.getMessage(), e);
            if (failOnTelegramError) {
                throw e;
            }
        }
    }

    public List<GuestResponse> attendingGuests() {
        return repository.findAttending();
    }
}
