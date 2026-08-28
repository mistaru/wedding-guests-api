package kg.wedding.guests.web;

import jakarta.validation.Valid;
import kg.wedding.guests.dto.ApiResponse;
import kg.wedding.guests.dto.GuestRequest;
import kg.wedding.guests.dto.GuestResponse;
import kg.wedding.guests.service.GuestService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/guests")
public class GuestController {

    private static final Logger log = LoggerFactory.getLogger(GuestController.class);

    private final GuestService service;

    public GuestController(GuestService service) {
        this.service = service;
    }

    /**
     * Приём ответа гостя с пригласительного.
     */
    @PostMapping
    public ResponseEntity<ApiResponse> create(@Valid @RequestBody GuestRequest request) {
        try {
            service.register(request);
            return ResponseEntity.ok(ApiResponse.ok());
        } catch (Exception e) {
            log.error("Ошибка при обработке нового гостя", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error());
        }
    }

    /**
     * Список гостей, которые придут:
     * select * from guests where attendance = true and rdt is null order by id
     */
    @GetMapping
    public ResponseEntity<List<GuestResponse>> list() {
        return ResponseEntity.ok(service.attendingGuests());
    }
}
