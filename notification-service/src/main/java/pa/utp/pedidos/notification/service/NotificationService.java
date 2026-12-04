package pa.utp.pedidos.notification.service;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import pa.utp.pedidos.common.ApiException;
import pa.utp.pedidos.common.CurrentUser;
import pa.utp.pedidos.notification.client.UserClient;
import pa.utp.pedidos.notification.dto.NotificationDtos.NotificationRequest;
import pa.utp.pedidos.notification.dto.NotificationDtos.NotificationResponse;
import pa.utp.pedidos.notification.dto.NotificationDtos.UserInfo;
import pa.utp.pedidos.notification.model.Notification;
import pa.utp.pedidos.notification.model.NotificationRepository;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository repo;
    private final UserClient users;
    private final JavaMailSender mail;
    private final String from;

    public NotificationService(NotificationRepository repo, UserClient users, JavaMailSender mail,
                               @Value("${notifications.from}") String from) {
        this.repo = repo;
        this.users = users;
        this.mail = mail;
        this.from = from;
    }

    /** Envía el correo y registra SENT o FAILED. Nunca lanza por un fallo de envío. */
    public NotificationResponse send(NotificationRequest req) {
        Notification n = new Notification();
        n.setUserId(req.userId());
        n.setOrderId(req.orderId());
        n.setEvent(req.event());
        n.setOrderStatus(req.status());
        n.setSubject(subject(req));
        try {
            UserInfo user = users.find(req.userId());
            n.setRecipient(user.email());
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(from);
            msg.setTo(user.email());
            msg.setSubject(n.getSubject());
            msg.setText(body(user, req));
            mail.send(msg);
            n.setStatus("SENT");
        } catch (Exception e) {
            log.warn("Notificación del pedido {} falló: {}", req.orderId(), e.getMessage());
            n.setStatus("FAILED");
            n.setError(truncate(e.getMessage()));
        }
        return NotificationResponse.of(repo.save(n));
    }

    public List<NotificationResponse> list(CurrentUser caller, Long orderId) {
        caller.requireAdmin();
        List<Notification> all = orderId == null ? repo.findAllByOrderByIdDesc()
                : repo.findByOrderIdOrderByIdDesc(orderId);
        return all.stream().map(NotificationResponse::of).toList();
    }

    public NotificationResponse get(CurrentUser caller, long id) {
        caller.requireAdmin();
        return repo.findById(id).map(NotificationResponse::of)
                .orElseThrow(() -> ApiException.notFound("Notificación no encontrada"));
    }

    private static String subject(NotificationRequest r) {
        return "Pedido #" + r.orderId() + ": " + ("ORDER_CREATED".equals(r.event()) ? "recibido" : r.status());
    }

    private static String body(UserInfo user, NotificationRequest r) {
        String intro = "ORDER_CREATED".equals(r.event())
                ? "Hemos recibido tu pedido #" + r.orderId() + "."
                : "Tu pedido #" + r.orderId() + " cambió de estado.";
        return "Hola " + user.name() + ",\n\n" + intro + "\nEstado actual: " + r.status() + "\n\nGracias por tu compra.";
    }

    private static String truncate(String s) {
        if (s == null) return "Error desconocido";
        return s.length() > 480 ? s.substring(0, 480) : s;
    }
}
