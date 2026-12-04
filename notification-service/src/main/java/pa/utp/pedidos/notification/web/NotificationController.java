package pa.utp.pedidos.notification.web;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pa.utp.pedidos.common.CurrentUser;
import pa.utp.pedidos.notification.dto.NotificationDtos.NotificationRequest;
import pa.utp.pedidos.notification.dto.NotificationDtos.NotificationResponse;
import pa.utp.pedidos.notification.service.NotificationService;

@RestController
public class NotificationController {
    private final NotificationService service;

    public NotificationController(NotificationService service) { this.service = service; }

    @GetMapping("/api/notifications")
    public List<NotificationResponse> list(CurrentUser caller, @RequestParam(required = false) Long orderId) {
        return service.list(caller, orderId);
    }

    @GetMapping("/api/notifications/{id}")
    public NotificationResponse get(CurrentUser caller, @PathVariable long id) { return service.get(caller, id); }

    // interno (Order → Notification); el Gateway no lo enruta
    @PostMapping("/internal/notifications")
    @ResponseStatus(HttpStatus.CREATED)
    public NotificationResponse send(@Valid @RequestBody NotificationRequest req) { return service.send(req); }
}
