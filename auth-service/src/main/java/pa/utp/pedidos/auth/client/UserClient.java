package pa.utp.pedidos.auth.client;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import pa.utp.pedidos.auth.dto.AuthDtos.UserProfileRequest;
import pa.utp.pedidos.auth.dto.AuthDtos.UserProfileResponse;
import pa.utp.pedidos.common.ApiException;

/** Llamada interna Auth → User. */
@Component
public class UserClient {
    private final RestClient http;

    public UserClient(@Value("${clients.user-url}") String baseUrl) {
        // JdkClientHttpRequestFactory: HttpURLConnection no soporta PATCH
        JdkClientHttpRequestFactory f = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build());
        f.setReadTimeout(Duration.ofSeconds(5));
        this.http = RestClient.builder().baseUrl(baseUrl).requestFactory(f).build();
    }

    /** Crea el perfil y devuelve su id. Propaga 409 si el correo ya existe. */
    public long createProfile(UserProfileRequest req) {
        try {
            UserProfileResponse r = http.post().uri("/internal/users").body(req).retrieve()
                    .body(UserProfileResponse.class);
            return r.id();
        } catch (HttpStatusCodeException e) {
            if (e.getStatusCode().value() == 409) throw ApiException.conflict("El correo ya está registrado");
            if (e.getStatusCode().value() == 400) throw ApiException.badRequest("Datos de perfil inválidos");
            throw new ApiException(HttpStatus.BAD_GATEWAY, "User Service respondió un error");
        } catch (RestClientException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "User Service no disponible");
        }
    }
}
