package kg.wedding.guests.service;

import org.springframework.stereotype.Component;

/**
 * Собирает текст сообщения для Telegram.
 */
@Component
public class MessageFormatter {

    /** Прочерк, если пожелание не заполнено. */
    private static final String EMPTY_WISHES = "—————";

    private static final String SEPARATOR = "────────────────";

    public String format(String name, String wishes, boolean attendance) {
        String safeName = escape(name == null ? "" : name.trim());
        String safeWishes = (wishes == null || wishes.isBlank())
                ? EMPTY_WISHES
                : escape(wishes.trim());

        String header = attendance ? "🎉 НОВЫЙ ГОСТЬ" : "⚠️ ГОСТЬ НЕ СМОЖЕТ ПРИЙТИ";
        String answer = attendance ? "✅ Ответ: Обязательно придёт" : "❌ Ответ: К сожалению, не придёт";

        return header + "\n"
                + "👤 Имя: " + safeName + "\n"
                + "💬 Пожелание: " + safeWishes + "\n"
                + answer + "\n"
                + SEPARATOR;
    }

    /**
     * Экранирование под parse_mode=HTML, чтобы символы вроде &lt; из пожелания
     * не ломали отправку сообщения.
     */
    private String escape(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
