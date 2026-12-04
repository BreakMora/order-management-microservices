package pa.utp.pedidos.common;

import java.time.Instant;

/** Formato único de error del contrato. */
public record ErrorResponse(Instant timestamp, int status, String error, String message, String path) {
}
