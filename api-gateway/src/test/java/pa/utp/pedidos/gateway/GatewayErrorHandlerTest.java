package pa.utp.pedidos.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ResponseStatusException;

class GatewayErrorHandlerTest {
    final GatewayErrorHandler handler = new GatewayErrorHandler();

    private JsonNode body(MockServerWebExchange ex) throws Exception {
        return new ObjectMapper().readTree(ex.getResponse().getBodyAsString().block());
    }

    @Test
    void sinRutaDa404ConFormatoUnico() throws Exception {
        var ex = MockServerWebExchange.from(MockServerHttpRequest.get("/internal/users/1").build());

        handler.handle(ex, new ResponseStatusException(HttpStatus.NOT_FOUND)).block();

        JsonNode b = body(ex);
        assertThat(ex.getResponse().getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(b.fieldNames()).toIterable().containsExactlyInAnyOrder("timestamp", "status", "error", "message", "path");
        assertThat(b.get("status").asInt()).isEqualTo(404);
        assertThat(b.get("error").asText()).isEqualTo("Not Found");
        assertThat(b.get("path").asText()).isEqualTo("/internal/users/1");
    }

    @Test
    void errorInesperadoDa500() throws Exception {
        var ex = MockServerWebExchange.from(MockServerHttpRequest.get("/api/x").build());

        handler.handle(ex, new IllegalStateException("boom")).block();

        assertThat(ex.getResponse().getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(body(ex).get("message").asText()).isEqualTo("Error interno");
    }
}
