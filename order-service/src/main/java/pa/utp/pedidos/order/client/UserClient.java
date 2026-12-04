package pa.utp.pedidos.order.client;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import pa.utp.pedidos.common.ApiException;
import pa.utp.pedidos.order.dto.OrderDtos.UserInfo;

/** Llamada interna Order → User: comprueba que el usuario sigue activo (DEF-04). */
@Component
public class UserClient {
    private final RestClient http;

    public UserClient(@Value("${clients.user-url}") String baseUrl) {
        JdkClientHttpRequestFactory f = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build());
        f.setReadTimeout(Duration.ofSeconds(5));
        this.http = RestClient.builder().baseUrl(baseUrl).requestFactory(f).build();
    }

    /** Vacío si el usuario no existe; 503 si User Service no responde. */
    public Optional<UserInfo> find(long userId) {
        try {
            return Optional.ofNullable(http.get().uri("/internal/users/{id}", userId).retrieve()
                    .body(UserInfo.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "User Service no disponible");
        }
    }
}
