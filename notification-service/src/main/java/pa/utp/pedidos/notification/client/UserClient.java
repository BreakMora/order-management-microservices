package pa.utp.pedidos.notification.client;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import pa.utp.pedidos.notification.dto.NotificationDtos.UserInfo;

/** Llamada interna Notification → User (email y nombre del destinatario). Lanza si falla. */
@Component
public class UserClient {
    private final RestClient http;

    public UserClient(@Value("${clients.user-url}") String baseUrl) {
        JdkClientHttpRequestFactory f = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build());
        f.setReadTimeout(Duration.ofSeconds(5));
        this.http = RestClient.builder().baseUrl(baseUrl).requestFactory(f).build();
    }

    public UserInfo find(long userId) {
        return http.get().uri("/internal/users/{id}", userId).retrieve().body(UserInfo.class);
    }
}
