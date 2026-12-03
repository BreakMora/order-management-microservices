package pedidos.api;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static pedidos.api.Api.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/** Notificaciones (RN-07) y correo en Mailpit (TC-77..TC-83). Las notificaciones son asíncronas: se reintenta. */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class NotificationsTest {
    private static final int WAIT = 15;
    Usr a;
    Object p;

    @BeforeAll
    void setUp() {
        a = newUser();
        p = createProduct(5);
    }

    @Test
    @DisplayName("TC-77 Al crear el pedido existe una notificación SENT (+)")
    void tc77() {
        Object id = createOrder(a.token(), item(p, 1));
        var r = await(() -> notificationsOf(id), x -> x.statusCode() == 200 && !list(x).isEmpty(), WAIT);
        r.then().statusCode(200);
        List<Map<String, Object>> l = list(r);
        assertFalse(l.isEmpty(), "debe haber una notificación para el pedido " + id);
        assertEquals("SENT", l.get(0).get("status"));
        assertEquals(String.valueOf(id), String.valueOf(l.get(0).get("orderId")));
    }

    @Test
    @DisplayName("TC-78 Cada cambio de estado agrega una notificación (+)")
    void tc78() {
        Object id = createOrder(a.token(), item(p, 1));
        assertTrue(await(() -> notificationCount(id), n -> n >= 1, WAIT) >= 1, "falta la notificación de creación");
        setStatus(id, "CONFIRMED");
        assertTrue(await(() -> notificationCount(id), n -> n >= 2, WAIT) >= 2, "falta la de CONFIRMED");
        setStatus(id, "SHIPPED");
        assertTrue(await(() -> notificationCount(id), n -> n >= 3, WAIT) >= 3, "falta la de SHIPPED");
    }

    @Test
    @DisplayName("TC-79 USER consulta notificaciones → 403 (−)")
    void tc79() {
        assertError(as(a.token()).get("/api/notifications"), 403);
    }

    @Test
    @DisplayName("TC-80 ADMIN consulta notificación por id (+)")
    void tc80() {
        Object id = createOrder(a.token(), item(p, 1));
        var r = await(() -> notificationsOf(id), x -> x.statusCode() == 200 && !list(x).isEmpty(), WAIT);
        Object nid = list(r).get(0).get("id");
        admin().get("/api/notifications/" + nid).then().statusCode(200).body("id", equalTo(nid));
    }

    @Test
    @DisplayName("TC-81 Notificación inexistente → 404 (−)")
    void tc81() {
        assertError(admin().get("/api/notifications/" + Config.MISSING_ID), 404);
    }

    @Test
    @DisplayName("TC-82 Mailpit recibe correo al crear el pedido (+)")
    void tc82() {
        Usr u = newUser();
        createOrder(u.token(), item(p, 1));
        int n = await(() -> mailsTo(u.email()), c -> c >= 1, WAIT);
        assertEquals(1, n, "debe haber exactamente 1 correo para " + u.email());
    }

    @Test
    @DisplayName("TC-83 Mailpit recibe un correo por cada cambio de estado (+)")
    void tc83() {
        Usr u = newUser();
        Object id = createOrder(u.token(), item(p, 1));
        assertEquals(1, await(() -> mailsTo(u.email()), c -> c >= 1, WAIT));
        setStatus(id, "CONFIRMED");
        assertEquals(2, await(() -> mailsTo(u.email()), c -> c >= 2, WAIT));
        setStatus(id, "CANCELLED");
        assertEquals(3, await(() -> mailsTo(u.email()), c -> c >= 3, WAIT));
    }
}
