package kg.wedding.guests.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Настройки Telegram. Значения берутся из переменных окружения
 * TELEGRAM_BOT_TOKEN и TELEGRAM_CHAT_ID (см. application.yml).
 */
@ConfigurationProperties(prefix = "telegram")
public record TelegramProperties(
        String botToken,
        String chatId,
        String apiUrl
) {
    public TelegramProperties {
        if (apiUrl == null || apiUrl.isBlank()) {
            apiUrl = "https://api.telegram.org";
        }
    }

    public boolean configured() {
        return botToken != null && !botToken.isBlank()
                && chatId != null && !chatId.isBlank();
    }
}
