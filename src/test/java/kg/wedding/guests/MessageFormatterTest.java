package kg.wedding.guests;

import kg.wedding.guests.service.MessageFormatter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MessageFormatterTest {

    private final MessageFormatter formatter = new MessageFormatter();

    @Test
    void guestWillCome() {
        String actual = formatter.format("Аскар", "Желаю Вам всего хорошего", true);

        assertEquals("""
                🎉 НОВЫЙ ГОСТЬ
                👤 Имя: Аскар
                💬 Пожелание: Желаю Вам всего хорошего
                ✅ Ответ: Обязательно придёт
                ────────────────""", actual);
    }

    @Test
    void guestWillNotCome() {
        String actual = formatter.format("Аскар", "Хорошо провести Вам праздник", false);

        assertEquals("""
                ⚠️ ГОСТЬ НЕ СМОЖЕТ ПРИЙТИ
                👤 Имя: Аскар
                💬 Пожелание: Хорошо провести Вам праздник
                ❌ Ответ: К сожалению, не придёт
                ────────────────""", actual);
    }

    @Test
    void emptyWishesReplacedWithDash() {
        String withNull = formatter.format("Аскар", null, true);
        String withBlank = formatter.format("Аскар", "   ", true);

        String expected = """
                🎉 НОВЫЙ ГОСТЬ
                👤 Имя: Аскар
                💬 Пожелание: —————
                ✅ Ответ: Обязательно придёт
                ────────────────""";

        assertEquals(expected, withNull);
        assertEquals(expected, withBlank);
    }

    @Test
    void htmlCharactersAreEscaped() {
        String actual = formatter.format("Аскар", "<b>привет</b> & пока", true);

        assertEquals("""
                🎉 НОВЫЙ ГОСТЬ
                👤 Имя: Аскар
                💬 Пожелание: &lt;b&gt;привет&lt;/b&gt; &amp; пока
                ✅ Ответ: Обязательно придёт
                ────────────────""", actual);
    }
}
