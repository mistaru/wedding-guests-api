package kg.wedding.guests.service;

import kg.wedding.guests.config.TelegramProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * Отправка сообщения в Telegram через Bot API.
 */
@Service
public class TelegramService {

    private static final Logger log = LoggerFactory.getLogger(TelegramService.class);

    private final TelegramProperties properties;
    private final RestClient restClient;

    public TelegramService(TelegramProperties properties, RestClient.Builder builder) {
        this.properties = properties;

        // Без таймаутов зависший Telegram держал бы поток запроса бесконечно.
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(5_000);
        requestFactory.setReadTimeout(8_000);

        this.restClient = builder
                .baseUrl(properties.apiUrl())
                .requestFactory(requestFactory)
                .build();
    }

    /**
     * @throws IllegalStateException если бот не настроен
     * @throws org.springframework.web.client.RestClientException если Telegram вернул ошибку
     */
    public void sendMessage(String text) {
        if (!properties.configured()) {
            throw new IllegalStateException(
                    "Telegram не настроен: задайте TELEGRAM_BOT_TOKEN и TELEGRAM_CHAT_ID");
        }

        Map<String, Object> body = Map.of(
                "chat_id", properties.chatId(),
                "text", text,
                "parse_mode", "HTML",
                "disable_web_page_preview", true
        );

        restClient.post()
                .uri("/bot{token}/sendMessage", properties.botToken())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity();

        log.info("Сообщение отправлено в Telegram, chat_id={}", properties.chatId());
    }
}
