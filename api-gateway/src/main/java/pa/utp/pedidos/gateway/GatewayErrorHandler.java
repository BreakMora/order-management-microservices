package pa.utp.pedidos.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebExceptionHandler;
import reactor.core.publisher.Mono;

/** Reemplaza el cuerpo de error por defecto de Spring (con requestId, sin message) por el formato único. */
@Component
@Order(-2) // antes que DefaultErrorWebExceptionHandler (-1)
public class GatewayErrorHandler implements WebExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GatewayErrorHandler.class);

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        HttpStatusCode code = ex instanceof ResponseStatusException r ? r.getStatusCode()
                : HttpStatus.INTERNAL_SERVER_ERROR;
        HttpStatus status = HttpStatus.resolve(code.value());
        if (status == null) status = HttpStatus.INTERNAL_SERVER_ERROR;
        if (status.is5xxServerError()) log.error("Error en el Gateway: {}", ex.toString());
        String message = switch (status) {
            case NOT_FOUND -> "Recurso no encontrado";
            case INTERNAL_SERVER_ERROR -> "Error interno";
            case BAD_GATEWAY, SERVICE_UNAVAILABLE, GATEWAY_TIMEOUT -> "Servicio no disponible";
            default -> status.getReasonPhrase();
        };
        return GatewayErrors.write(exchange, status, message);
    }
}
