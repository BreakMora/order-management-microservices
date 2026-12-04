package pa.utp.pedidos.gateway;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Valida el JWT una sola vez. Elimina cualquier X-User-Id / X-User-Role que traiga el cliente
 * y reenvía los propios (sub y claim role del token). Register y login son públicos.
 */
@Component
public class JwtAuthFilter implements GlobalFilter, Ordered {
    static final String HEADER_ID = "X-User-Id";
    static final String HEADER_ROLE = "X-User-Role";

    private final SecretKey key;

    public JwtAuthFilter(@Value("${jwt.secret}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public int getOrder() { return -1; }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // Nunca se enruta lo interno (si alguien agregara una ruta por error, igual se bloquea)
        if (path.startsWith("/internal")) {
            return error(exchange, HttpStatus.NOT_FOUND, "Recurso no encontrado");
        }

        if (isPublic(request.getMethod(), path)) {
            return chain.filter(exchange.mutate().request(request.mutate()
                    .headers(h -> { h.remove(HEADER_ID); h.remove(HEADER_ROLE); }).build()).build());
        }

        String auth = request.getHeaders().getFirst("Authorization");
        if (auth == null || !auth.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return error(exchange, HttpStatus.UNAUTHORIZED, "Falta el token de acceso");
        }
        Claims claims;
        try {
            claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(auth.substring(7).trim()).getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            return error(exchange, HttpStatus.UNAUTHORIZED, "Token inválido o vencido");
        }
        String role = claims.get("role", String.class);
        if (claims.getSubject() == null || role == null) {
            return error(exchange, HttpStatus.UNAUTHORIZED, "Token inválido");
        }
        ServerHttpRequest mutated = request.mutate().headers(h -> {
            h.remove(HEADER_ID);
            h.remove(HEADER_ROLE);
            h.set(HEADER_ID, claims.getSubject());
            h.set(HEADER_ROLE, role);
        }).build();
        return chain.filter(exchange.mutate().request(mutated).build());
    }

    static boolean isPublic(HttpMethod method, String path) {
        return HttpMethod.POST.equals(method)
                && ("/api/auth/login".equals(path) || "/api/auth/register".equals(path));
    }

    private static Mono<Void> error(ServerWebExchange exchange, HttpStatus status, String message) {
        var response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String json = "{\"timestamp\":\"" + Instant.now() + "\",\"status\":" + status.value()
                + ",\"error\":\"" + status.getReasonPhrase() + "\",\"message\":\"" + message
                + "\",\"path\":\"" + exchange.getRequest().getURI().getPath().replace("\"", "") + "\"}";
        DataBuffer buffer = response.bufferFactory().wrap(json.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }
}
