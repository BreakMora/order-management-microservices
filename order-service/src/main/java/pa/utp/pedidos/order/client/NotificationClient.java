package pa.utp.pedidos.order.client;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Aviso asíncrono Order → Notification: si falla, se registra el error pero el pedido no falla. */
@Component
public class NotificationClient {
    private static final Logger log = LoggerFactory.getLogger(NotificationClient.class);
    private final RestClient http;

    public NotificationClient(@Value("${clients.notification-url}") String baseUrl) {
        JdkClientHttpRequestFactory f = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build());
        f.setReadTimeout(Duration.ofSeconds(10));
        this.http = RestClient.builder().baseUrl(baseUrl).requestFactory(f).build();
    }

    @Async
    public void notifyOrder(long userId, long orderId, String event, String status) {
        try {
            http.post().uri("/internal/notifications")
                    .body(Map.of("userId", userId, "orderId", orderId, "event", event, "status", status))
                    .retrieve().toBodilessEntity();
        } catch (Exception e) {
            log.error("No se pudo notificar el pedido {} ({}): {}", orderId, event, e.getMessage());
        }
    }
}
