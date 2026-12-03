package pedidos.api;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static pedidos.api.Api.*;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/** Seguridad transversal y /internal/** (TC-10..TC-23). */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SecurityTest {
    Usr user;

    @BeforeAll
    void setUp() {
        user = newUser();
    }

    @Test
    @DisplayName("TC-10 GET /api/users sin token → 401 (−)")
    void tc10() {
        assertError(req().get("/api/users"), 401);
    }

    @Test
    @DisplayName("TC-11 GET /api/products sin token → 401 (−)")
    void tc11() {
        assertError(req().get("/api/products"), 401);
    }

    @Test
    @DisplayName("TC-12 GET /api/orders sin token → 401 (−)")
    void tc12() {
        assertError(req().get("/api/orders"), 401);
    }

    @Test
    @DisplayName("TC-13 GET /api/notifications sin token → 401 (−)")
    void tc13() {
        assertError(req().get("/api/notifications"), 401);
    }

    @Test
    @DisplayName("TC-14 Token malformado → 401 (−)")
    void tc14() {
        assertError(as("abc.def.ghi").get("/api/users"), 401);
    }

    @Test
    @DisplayName("TC-15 Token con firma alterada → 401 (−)")
    void tc15() {
        String t = user.token();
        int i = t.length() - 10;
        char c = t.charAt(i) == 'A' ? 'B' : 'A';
        String forged = t.substring(0, i) + c + t.substring(i + 1);
        assertNotEquals(t, forged);
        assertError(as(forged).get("/api/products"), 401);
    }

    @Test
    @DisplayName("TC-16 Authorization sin esquema Bearer → 401 (−)")
    void tc16() {
        req().header("Authorization", user.token()).get("/api/products").then().statusCode(401);
    }

    @Test
    @DisplayName("TC-17 X-User-Id / X-User-Role falsos son descartados → 403 (−)")
    void tc17() {
        as(user.token()).header("X-User-Id", "1").header("X-User-Role", "ADMIN")
                .get("/api/users").then().statusCode(403);
    }

    @Test
    @DisplayName("TC-18 /internal/users/{id} vía Gateway no es 2xx (−)")
    void tc18() {
        admin().get("/internal/users/" + user.id()).then().statusCode(greaterThanOrEqualTo(400));
    }

    @Test
    @DisplayName("TC-19 /internal/products/{id} vía Gateway no es 2xx (−)")
    void tc19() {
        admin().get("/internal/products/" + Config.MISSING_ID).then().statusCode(greaterThanOrEqualTo(400));
    }

    @Test
    @DisplayName("TC-20 POST /internal/notifications vía Gateway no es 2xx (−)")
    void tc20() {
        admin().body(Map.of("userId", 1, "orderId", 1, "event", "X", "status", "SENT"))
                .post("/internal/notifications").then().statusCode(greaterThanOrEqualTo(400));
    }

    @Test
    @DisplayName("TC-21 PATCH /internal/credentials/{id}/deactivate vía Gateway no es 2xx (−)")
    void tc21() {
        admin().patch("/internal/credentials/" + user.id() + "/deactivate").then().statusCode(greaterThanOrEqualTo(400));
        login(user.username(), user.password()).then().statusCode(200); // la cuenta no fue desactivada
    }

    @Test
    @DisplayName("TC-22 /internal/** sin token no es 2xx (−)")
    void tc22() {
        req().get("/internal/users/" + user.id()).then().statusCode(anyOf(is(401), is(403), is(404)));
    }

    @Test
    @DisplayName("TC-23 Puertos 8081-8085 y 5432 no accesibles desde el host (−)")
    void tc23() {
        String host = URI.create(Config.BASE_URL).getHost();
        for (int port : new int[] {8081, 8082, 8083, 8084, 8085, 5432}) {
            try (Socket s = new Socket()) {
                s.connect(new InetSocketAddress(host, port), 1500);
                fail("El puerto " + port + " está expuesto en " + host);
            } catch (java.io.IOException expected) {
                // conexión rechazada o filtrada: correcto
            }
        }
    }
}
