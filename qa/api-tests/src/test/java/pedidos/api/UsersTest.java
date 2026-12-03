package pedidos.api;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static pedidos.api.Api.*;

import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/** Gestión de usuarios (TC-24..TC-35). */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class UsersTest {
    Usr a;
    Usr b;

    @BeforeAll
    void setUp() {
        a = newUser();
        b = newUser();
    }

    @Test
    @DisplayName("TC-24 ADMIN lista usuarios (+)")
    void tc24() {
        var r = admin().get("/api/users");
        r.then().statusCode(200);
        assertTrue(ids(r).contains(String.valueOf(a.id())), "la lista debe incluir al usuario creado");
    }

    @Test
    @DisplayName("TC-25 USER lista usuarios → 403 (−)")
    void tc25() {
        assertError(as(a.token()).get("/api/users"), 403);
    }

    @Test
    @DisplayName("TC-26 USER consulta su propio perfil (+)")
    void tc26() {
        as(a.token()).get("/api/users/" + a.id()).then().statusCode(200)
                .body("email", equalTo(a.email()));
    }

    @Test
    @DisplayName("TC-27 USER consulta el perfil de otro → 403 (−)")
    void tc27() {
        assertError(as(a.token()).get("/api/users/" + b.id()), 403);
    }

    @Test
    @DisplayName("TC-28 ADMIN consulta cualquier perfil (+)")
    void tc28() {
        admin().get("/api/users/" + b.id()).then().statusCode(200);
    }

    @Test
    @DisplayName("TC-29 USER actualiza su perfil (+)")
    void tc29() {
        as(a.token()).body(Map.of("name", "Nombre Nuevo", "email", a.email(), "phone", "+50761111111"))
                .put("/api/users/" + a.id()).then().statusCode(200).body("name", equalTo("Nombre Nuevo"));
        as(a.token()).get("/api/users/" + a.id()).then().body("name", equalTo("Nombre Nuevo"));
    }

    @Test
    @DisplayName("TC-30 USER actualiza el perfil de otro → 403 (−)")
    void tc30() {
        assertError(as(a.token()).body(Map.of("name", "Hack", "email", b.email(), "phone", "1"))
                .put("/api/users/" + b.id()), 403);
    }

    @Test
    @DisplayName("TC-31 Usuario inexistente → 404 (−)")
    void tc31() {
        assertError(admin().get("/api/users/" + Config.MISSING_ID), 404);
    }

    @Test
    @DisplayName("TC-32 USER desactiva a otro → 403 (−)")
    void tc32() {
        assertError(as(a.token()).patch("/api/users/" + b.id() + "/deactivate"), 403);
    }

    @Test
    @DisplayName("TC-33 ADMIN desactiva usuario → 204 (+)")
    void tc33() {
        Usr c = newUser();
        admin().patch("/api/users/" + c.id() + "/deactivate").then().statusCode(204);
    }

    @Test
    @DisplayName("TC-34 Usuario desactivado no puede iniciar sesión (−)")
    void tc34() {
        Usr c = newUser();
        admin().patch("/api/users/" + c.id() + "/deactivate").then().statusCode(204);
        assertError(login(c.username(), c.password()), 401);
    }

    @Test
    @DisplayName("TC-35 Las respuestas no exponen contraseña ni hash (−)")
    void tc35() {
        String single = as(a.token()).get("/api/users/" + a.id()).asString().toLowerCase();
        String all = admin().get("/api/users").asString().toLowerCase();
        for (String body : new String[] {single, all}) {
            assertFalse(body.contains("password"), "no debe aparecer 'password'");
            assertFalse(body.contains("hash"), "no debe aparecer 'hash'");
        }
    }
}
