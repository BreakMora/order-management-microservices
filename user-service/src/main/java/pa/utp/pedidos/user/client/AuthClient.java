package pa.utp.pedidos.user.client;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import pa.utp.pedidos.common.ApiException;

/** Llamada interna User → Auth. */
@Component
public class AuthClient {
    private final RestClient http;

    public AuthClient(@Value("${clients.auth-url}") String baseUrl) {
        // JdkClientHttpRequestFactory: HttpURLConnection no soporta PATCH
        JdkClientHttpRequestFactory f = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build());
        f.setReadTimeout(Duration.ofSeconds(5));
        this.http = RestClient.builder().baseUrl(baseUrl).requestFactory(f).build();
    }

    public void deactivateCredentials(long userId) {
        try {
            http.patch().uri("/internal/credentials/{id}/deactivate", userId).retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "No se pudieron desactivar las credenciales");
        }
    }
}
