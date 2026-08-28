package kg.wedding.guests.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Тело POST /api/guests.
 * name и attendance обязательны, wishes — нет.
 */
public record GuestRequest(

        @NotBlank(message = "Поле name обязательно")
        @Size(max = 255, message = "Поле name не должно превышать 255 символов")
        String name,

        @Size(max = 2000, message = "Поле wishes не должно превышать 2000 символов")
        String wishes,

        @NotNull(message = "Поле attendance обязательно")
        Boolean attendance
) {
}
