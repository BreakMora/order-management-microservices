package pedidos.api;

import static pedidos.api.Api.*;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/** Estados del pedido (TC-65..TC-76). Cada caso trabaja con su propio pedido. */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OrderStatusTest {
    Usr a;
    Object p;

    @BeforeAll
    void setUp() {
        a = newUser();
        p = createProduct(8);
    }

    private Object order(String... path) {
        return orderIn(a.token(), p, path);
    }

    @Test
    @DisplayName("TC-65 USER cambia el estado → 403 (RN-06) (−)")
    void tc65() {
        Object id = order();
        assertError(patchStatus(a.token(), id, "CONFIRMED"), 403);
    }

    @Test
    @DisplayName("TC-66 ADMIN recorre CREATED→CONFIRMED→SHIPPED→DELIVERED (+)")
    void tc66() {
        Object id = order("CONFIRMED", "SHIPPED", "DELIVERED");
        as(a.token()).get("/api/orders/" + id).then().body("status", org.hamcrest.Matchers.equalTo("DELIVERED"));
    }

    @Test
    @DisplayName("TC-67 Cancelar desde CREATED (+)")
    void tc67() {
        order("CANCELLED");
    }

    @Test
    @DisplayName("TC-68 Cancelar desde CONFIRMED (+)")
    void tc68() {
        order("CONFIRMED", "CANCELLED");
    }

    @Test
    @DisplayName("TC-69 CREATED→SHIPPED → 409 (−)")
    void tc69() {
        assertError(patchStatus(Config.adminToken(), order(), "SHIPPED"), 409);
    }

    @Test
    @DisplayName("TC-70 CREATED→DELIVERED → 409 (−)")
    void tc70() {
        assertError(patchStatus(Config.adminToken(), order(), "DELIVERED"), 409);
    }

    @Test
    @DisplayName("TC-71 Cancelar desde SHIPPED → 409 (−)")
    void tc71() {
        assertError(patchStatus(Config.adminToken(), order("CONFIRMED", "SHIPPED"), "CANCELLED"), 409);
    }

    @Test
    @DisplayName("TC-72 Cancelar desde DELIVERED → 409 (−)")
    void tc72() {
        assertError(patchStatus(Config.adminToken(), order("CONFIRMED", "SHIPPED", "DELIVERED"), "CANCELLED"), 409);
    }

    @Test
    @DisplayName("TC-73 CANCELLED→CONFIRMED → 409 (−)")
    void tc73() {
        assertError(patchStatus(Config.adminToken(), order("CANCELLED"), "CONFIRMED"), 409);
    }

    @Test
    @DisplayName("TC-74 Mismo estado CREATED→CREATED → 409 (−)")
    void tc74() {
        assertError(patchStatus(Config.adminToken(), order(), "CREATED"), 409);
    }

    @Test
    @DisplayName("TC-75 Estado inexistente → 400 (−)")
    void tc75() {
        assertError(patchStatus(Config.adminToken(), order(), "FOO"), 400);
    }

    @Test
    @DisplayName("TC-76 Cambiar estado de pedido inexistente → 404 (−)")
    void tc76() {
        assertError(patchStatus(Config.adminToken(), Config.MISSING_ID, "CONFIRMED"), 404);
    }
}
