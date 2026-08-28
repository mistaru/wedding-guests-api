package kg.wedding.guests.web;

import kg.wedding.guests.dto.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Не заполнены обязательные поля name / attendance. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse> onValidationError(MethodArgumentNotValidException e) {
        String details = e.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getDefaultMessage())
                .distinct()
                .collect(Collectors.joining("; "));
        log.warn("Некорректный запрос: {}", details);
        return ResponseEntity.badRequest()
                .body(ApiResponse.error("Ошибка при отправке: " + details));
    }

    /** Битый JSON или неверный тип поля (например attendance: "да"). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse> onUnreadableBody(HttpMessageNotReadableException e) {
        log.warn("Не удалось разобрать тело запроса: {}", e.getMessage());
        return ResponseEntity.badRequest()
                .body(ApiResponse.error("Ошибка при отправке: некорректный JSON"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse> onUnexpectedError(Exception e) {
        // Штатные ответы Spring (404, 405, 415 и т.п.) отдаём с их родным статусом.
        if (e instanceof ErrorResponse errorResponse) {
            log.warn("Запрос отклонён: {} — {}", errorResponse.getStatusCode(), e.getMessage());
            return ResponseEntity.status(errorResponse.getStatusCode())
                    // сохраняем служебные заголовки Spring (например Allow при 405)
                    .headers(errorResponse.getHeaders())
                    .body(ApiResponse.error("Некорректный запрос"));
        }
        log.error("Непредвиденная ошибка", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error());
    }
}
