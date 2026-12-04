package pa.utp.pedidos.notification.model;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByOrderIdOrderByIdDesc(Long orderId);

    List<Notification> findAllByOrderByIdDesc();
}
