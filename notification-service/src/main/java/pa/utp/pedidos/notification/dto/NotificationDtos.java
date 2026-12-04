package pa.utp.pedidos.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import pa.utp.pedidos.notification.model.Notification;

public final class NotificationDtos {
    private NotificationDtos() {}

    /** Cuerpo de POST /internal/notifications; status es el estado del pedido. */
    public record NotificationRequest(@NotNull Long userId, @NotNull Long orderId, @NotBlank String event,
                                      @NotBlank String status) {}

    /** status = SENT o FAILED (resultado del envío); orderStatus = estado del pedido notificado. */
    public record NotificationResponse(Long id, Long userId, Long orderId, String event, String orderStatus,
                                       String recipient, String subject, String status, String error,
                                       LocalDateTime createdAt) {
        public static NotificationResponse of(Notification n) {
            return new NotificationResponse(n.getId(), n.getUserId(), n.getOrderId(), n.getEvent(),
                    n.getOrderStatus(), n.getRecipient(), n.getSubject(), n.getStatus(), n.getError(),
                    n.getCreatedAt());
        }
    }

    /** Respuesta de User Service (GET /internal/users/{id}). */
    public record UserInfo(Long id, String name, String email) {}
}
