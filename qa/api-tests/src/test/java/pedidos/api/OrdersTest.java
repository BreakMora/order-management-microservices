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

/** Creación y consulta de pedidos (TC-49..TC-64). */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OrdersTest {
    Usr a;
    Usr b;
    Object p1; // 10.50
    Object p2; // 3.25

    @BeforeAll
    void setUp() {
        a = newUser();
        b = newUser();
        p1 = createProduct(10.5);
        p2 = createProduct(3.25);
    }

    @Test
    @DisplayName("TC-49 USER crea pedido válido: CREATED, unit_price y total (+)")
    void tc49() {
        var r = postOrder(a.token(), item(p1, 2), item(p2, 1));
        r.then().statusCode(201).body("status", equalTo("CREATED"), "id", notNullValue(), "items", hasSize(2));
        assertEquals(24.25, ((Number) r.path("total")).doubleValue(), 0.001);
        List<Map<String, Object>> items = r.jsonPath().getList("items");
        assertTrue(items.stream().anyMatch(i -> Math.abs(unitPrice(i) - 10.5) < 0.001));
        assertTrue(items.stream().anyMatch(i -> Math.abs(unitPrice(i) - 3.25) < 0.001));
    }

    @Test
    @DisplayName("TC-50 Pedido sin ítems → 400 (RN-04) (−)")
    void tc50() {
        assertError(as(a.token()).body(Map.of("items", List.of())).post("/api/orders"), 400);
    }

    @Test
    @DisplayName("TC-51 Pedido sin campo items → 400 (RN-04) (−)")
    void tc51() {
        assertError(as(a.token()).body(Map.of()).post("/api/orders"), 400);
    }

    @Test
    @DisplayName("TC-52 Cantidad 0 → 400 (−)")
    void tc52() {
        assertError(postOrder(a.token(), item(p1, 0)), 400);
    }

    @Test
    @DisplayName("TC-53 Cantidad negativa → 400 (−)")
    void tc53() {
        assertError(postOrder(a.token(), item(p1, -3)), 400);
    }

    @Test
    @DisplayName("TC-54 Producto inexistente → 404 (−)")
    void tc54() {
        assertError(postOrder(a.token(), item(Config.MISSING_ID, 1)), 404);
    }

    @Test
    @DisplayName("TC-55 Producto desactivado → 4xx, no se crea (−)")
    void tc55() {
        Object id = createProduct(5);
        admin().patch("/api/products/" + id + "/deactivate").then().statusCode(204);
        postOrder(a.token(), item(id, 1)).then().statusCode(allOf(greaterThanOrEqualTo(400), lessThan(500)));
    }

    @Test
    @DisplayName("TC-56 ADMIN crea pedido → 403 (−)")
    void tc56() {
        assertError(postOrder(Config.adminToken(), item(p1, 1)), 403);
    }

    @Test
    @DisplayName("TC-57 Crear pedido sin token → 401 (−)")
    void tc57() {
        assertError(req().body(Map.of("items", List.of(item(p1, 1)))).post("/api/orders"), 401);
    }

    @Test
    @DisplayName("TC-58 USER lista solo sus pedidos (+)")
    void tc58() {
        Object oa = createOrder(a.token(), item(p1, 1));
        Object ob = createOrder(b.token(), item(p2, 1));
        var r = as(a.token()).get("/api/orders");
        r.then().statusCode(200);
        assertTrue(ids(r).contains(String.valueOf(oa)));
        assertFalse(ids(r).contains(String.valueOf(ob)), "no debe ver pedidos ajenos");
    }

    @Test
    @DisplayName("TC-59 ADMIN lista todos los pedidos (+)")
    void tc59() {
        Object oa = createOrder(a.token(), item(p1, 1));
        Object ob = createOrder(b.token(), item(p2, 1));
        var r = admin().get("/api/orders");
        r.then().statusCode(200);
        assertTrue(ids(r).containsAll(List.of(String.valueOf(oa), String.valueOf(ob))));
    }

    @Test
    @DisplayName("TC-60 USER consulta su pedido con ítems, unit_price y total (+)")
    void tc60() {
        Object id = createOrder(a.token(), item(p1, 3));
        var r = as(a.token()).get("/api/orders/" + id);
        r.then().statusCode(200).body("id", equalTo(id), "items", hasSize(1), "total", notNullValue());
        assertEquals(31.5, ((Number) r.path("total")).doubleValue(), 0.001);
        assertEquals(10.5, unitPrice(r.jsonPath().getList("items", Map.class).get(0)), 0.001);
    }

    @Test
    @DisplayName("TC-61 USER consulta pedido de otro → 403 (−)")
    void tc61() {
        Object ob = createOrder(b.token(), item(p2, 1));
        assertError(as(a.token()).get("/api/orders/" + ob), 403);
    }

    @Test
    @DisplayName("TC-62 ADMIN consulta cualquier pedido (+)")
    void tc62() {
        Object oa = createOrder(a.token(), item(p1, 1));
        admin().get("/api/orders/" + oa).then().statusCode(200).body("id", equalTo(oa));
    }

    @Test
    @DisplayName("TC-63 Pedido inexistente → 404 (−)")
    void tc63() {
        assertError(admin().get("/api/orders/" + Config.MISSING_ID), 404);
    }

    @Test
    @DisplayName("TC-64 unit_price se conserva al cambiar el precio del producto (+)")
    void tc64() {
        Object p = createProduct(20);
        Object id = createOrder(a.token(), item(p, 1));
        admin().body(Map.of("name", "Reprecio-" + uniq(), "description", "d", "price", 30))
                .put("/api/products/" + p).then().statusCode(200);
        var r = as(a.token()).get("/api/orders/" + id);
        assertEquals(20.0, unitPrice(r.jsonPath().getList("items", Map.class).get(0)), 0.001);
        assertEquals(20.0, ((Number) r.path("total")).doubleValue(), 0.001);
    }
}
