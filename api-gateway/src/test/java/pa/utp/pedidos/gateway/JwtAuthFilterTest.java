package pa.utp.pedidos.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

class JwtAuthFilterTest {
    static final String SECRET = "una-clave-de-prueba-de-al-menos-32-caracteres!!";
    final JwtAuthFilter filter = new JwtAuthFilter(SECRET);

    private String token(String secret, long ttlMillis) {
        return Jwts.builder().subject("42").claim("role", "ADMIN")
                .expiration(new Date(System.currentTimeMillis() + ttlMillis))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).compact();
    }

    /** Ejecuta el filtro; devuelve el exchange que llegó a la cadena (null si se cortó). */
    private ServerWebExchange run(MockServerWebExchange ex) {
        AtomicReference<ServerWebExchange> passed = new AtomicReference<>();
        filter.filter(ex, e -> { passed.set(e); return Mono.empty(); }).block();
        return passed.get();
    }

    @Test
    void sinTokenDa401() {
        var ex = MockServerWebExchange.from(MockServerHttpRequest.get("/api/products").build());

        assertThat(run(ex)).isNull();
        assertThat(ex.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void tokenInvalidoOVencidoDa401() {
        for (String bad : new String[]{"basura", token("otra-clave-distinta-de-al-menos-32-caracteres!!", 60_000), token(SECRET, -60_000)}) {
            var ex = MockServerWebExchange.from(MockServerHttpRequest.get("/api/products")
                    .header("Authorization", "Bearer " + bad).build());

            assertThat(run(ex)).isNull();
            assertThat(ex.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        }
    }

    @Test
    void tokenValidReenviaIdentidadYReemplazaEncabezadosDelCliente() {
        var ex = MockServerWebExchange.from(MockServerHttpRequest.get("/api/products")
                .header("Authorization", "Bearer " + token(SECRET, 60_000))
                .header("X-User-Id", "999").header("X-User-Role", "ADMIN-FALSO").build());

        ServerWebExchange out = run(ex);

        assertThat(out.getRequest().getHeaders().get("X-User-Id")).containsExactly("42");
        assertThat(out.getRequest().getHeaders().get("X-User-Role")).containsExactly("ADMIN");
    }

    @Test
    void rutasPublicasPasanSinTokenPeroSinEncabezadosFalsos() {
        var ex = MockServerWebExchange.from(MockServerHttpRequest.post("/api/auth/login")
                .header("X-User-Id", "1").header("X-User-Role", "ADMIN").build());

        ServerWebExchange out = run(ex);

        assertThat(out).isNotNull();
        assertThat(out.getRequest().getHeaders().containsKey("X-User-Id")).isFalse();
        assertThat(out.getRequest().getHeaders().containsKey("X-User-Role")).isFalse();
    }

    @Test
    void soloRegisterYLoginPorPostSonPublicos() {
        assertThat(JwtAuthFilter.isPublic(HttpMethod.POST, "/api/auth/register")).isTrue();
        assertThat(JwtAuthFilter.isPublic(HttpMethod.GET, "/api/auth/login")).isFalse();
        assertThat(JwtAuthFilter.isPublic(HttpMethod.POST, "/api/orders")).isFalse();
    }

    @Test
    void internalNuncaSeEnruta() {
        var ex = MockServerWebExchange.from(MockServerHttpRequest.get("/internal/users/1")
                .header("Authorization", "Bearer " + token(SECRET, 60_000)).build());

        assertThat(run(ex)).isNull();
        assertThat(ex.getResponse().getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
