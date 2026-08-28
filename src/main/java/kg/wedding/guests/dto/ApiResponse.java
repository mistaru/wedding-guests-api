package kg.wedding.guests.dto;

/**
 * Единый ответ на POST /api/guests.
 */
public record ApiResponse(boolean success, String message) {

    public static ApiResponse ok() {
        return new ApiResponse(true, "Успешно отправлено");
    }

    public static ApiResponse error() {
        return new ApiResponse(false, "Ошибка при отправке");
    }

    public static ApiResponse error(String message) {
        return new ApiResponse(false, message);
    }
}
