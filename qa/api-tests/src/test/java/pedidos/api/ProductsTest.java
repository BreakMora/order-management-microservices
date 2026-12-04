package pedidos.api;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static pedidos.api.Api.*;

import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/** Catálogo de productos (TC-36..TC-48). */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ProductsTest {
    Usr user;

    @BeforeAll
    void setUp() {
        user = newUser();
    }

    private Map<String, Object> body(Object price) {
        return new java.util.LinkedHashMap<>(Map.of("name", "P-" + uniq(), "description", "d", "price", price));
    }

    @Test
    @DisplayName("TC-36 ADMIN crea producto (+)")
    void tc36() {
        admin().body(body(10.5)).post("/api/products").then().statusCode(201)
                .body("id", notNullValue(), "price", comparesEqualTo(10.5f));
    }

    @Test
    @DisplayName("TC-37 USER crea producto → 403 (−)")
    void tc37() {
        assertError(as(user.token()).body(body(5)).post("/api/products"), 403);
    }

    @Test
    @DisplayName("TC-38 Precio 0 → 400 (−)")
    void tc38() {
        assertError(admin().body(body(0)).post("/api/products"), 400);
    }

    @Test
    @DisplayName("TC-39 Precio negativo → 400 (−)")
    void tc39() {
        assertError(admin().body(body(-1)).post("/api/products"), 400);
    }

    @Test
    @DisplayName("TC-40 Sin nombre → 400 (−)")
    void tc40() {
        Map<String, Object> b = body(5);
        b.remove("name");
        assertError(admin().body(b).post("/api/products"), 400);
    }

    @Test
    @DisplayName("TC-41 USER lista productos activos (+)")
    void tc41() {
        Object id = createProduct(4);
        var r = as(user.token()).get("/api/products");
        r.then().statusCode(200);
        assertTrue(ids(r).contains(String.valueOf(id)));
    }

    @Test
    @DisplayName("TC-42 Consultar producto por id (+)")
    void tc42() {
        Object id = createProduct(4);
        as(user.token()).get("/api/products/" + id).then().statusCode(200).body("id", equalTo(id));
    }

    @Test
    @DisplayName("TC-43 Producto inexistente → 404 (−)")
    void tc43() {
        assertError(as(user.token()).get("/api/products/" + Config.MISSING_ID), 404);
    }

    @Test
    @DisplayName("TC-44 ADMIN actualiza producto (+)")
    void tc44() {
        Object id = createProduct(4);
        admin().body(Map.of("name", "Nuevo-" + uniq(), "description", "editado", "price", 6.75))
                .put("/api/products/" + id).then().statusCode(200).body("description", equalTo("editado"));
        admin().get("/api/products/" + id).then().body("price", comparesEqualTo(6.75f));
    }

    @Test
    @DisplayName("TC-45 USER actualiza producto → 403 (−)")
    void tc45() {
        Object id = createProduct(4);
        assertError(as(user.token()).body(body(9)).put("/api/products/" + id), 403);
    }

    @Test
    @DisplayName("TC-46 ADMIN desactiva producto: desaparece del listado, ?all=true lo muestra (+)")
    void tc46() {
        Object id = createProduct(4);
        admin().patch("/api/products/" + id + "/deactivate").then().statusCode(204);
        assertFalse(ids(as(user.token()).get("/api/products")).contains(String.valueOf(id)));
        assertTrue(ids(admin().queryParam("all", true).get("/api/products")).contains(String.valueOf(id)));
    }

    @Test
    @DisplayName("TC-47 USER desactiva producto → 403 (−)")
    void tc47() {
        Object id = createProduct(4);
        assertError(as(user.token()).patch("/api/products/" + id + "/deactivate"), 403);
    }

    @Test
    @DisplayName("TC-48 USER con ?all=true no ve inactivos (−)")
    void tc48() {
        Object id = createProduct(4);
        admin().patch("/api/products/" + id + "/deactivate").then().statusCode(204);
        var r = as(user.token()).queryParam("all", true).get("/api/products");
        assertTrue(r.statusCode() == 200 || r.statusCode() == 403, "200 filtrado o 403, fue " + r.statusCode());
        if (r.statusCode() == 200) assertFalse(ids(r).contains(String.valueOf(id)));
    }
}
