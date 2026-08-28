package kg.wedding.guests.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;

/**
 * Строка из таблицы guests для GET /api/guests.
 * Имена полей в JSON совпадают с колонками БД, чтобы фронту было проще.
 */
public record GuestResponse(
        Long id,
        OffsetDateTime cdt,
        OffsetDateTime rdt,
        String name,
        String wishes,
        Boolean attendance,
        @JsonProperty("table_name") String tableName,
        @JsonProperty("table_number") Integer tableNumber
) {
}
