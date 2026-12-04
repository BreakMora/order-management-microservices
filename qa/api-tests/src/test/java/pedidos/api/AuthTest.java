package pedidos.api;

import static org.hamcrest.Matchers.*;
import static pedidos.api.Api.*;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Registro y login (TC-01..TC-09). */
class AuthTest {

    @Test
    @DisplayName("TC-01 Registrar usuario válido (+)")
    void tc01() {
        String s = uniq();
        register(userBody("qa" + s, "Pw-" + s + "-1!", "qa" + s + "@example.test"))
                .then().statusCode(201).body("userId", notNullValue(), "username", equalTo("qa" + s));
    }

    @Test
    @DisplayName("TC-02 Login de usuario (+)")
    void tc02() {
        Usr u = newUser();
        login(u.username(), u.password()).then().statusCode(200)
                .body("accessToken", not(emptyOrNullString()), "tokenType", equalTo("Bearer"),
                        "role", equalTo("USER"), "expiresIn", greaterThan(0));
    }

    @Test
    @DisplayName("TC-03 Login de admin con credenciales de entorno (+)")
    void tc03() {
        Config.adminToken();
        login(Config.get("ADMIN_USERNAME", ""), Config.get("ADMIN_PASSWORD", "")).then()
                .statusCode(200).body("role", equalTo("ADMIN"), "tokenType", equalTo("Bearer"));
    }

    @Test
    @DisplayName("TC-04 Username duplicado → 409 (−)")
    void tc04() {
        Usr u = newUser();
        assertError(register(userBody(u.username(), "Otra-1!", "otro" + uniq() + "@example.test")), 409);
    }

    @Test
    @DisplayName("TC-05 Email duplicado → 409 (−)")
    void tc05() {
        Usr u = newUser();
        assertError(register(userBody("qa" + uniq(), "Otra-1!", u.email())), 409);
    }

    @Test
    @DisplayName("TC-06 Campos faltantes / email inválido → 400 (−)")
    void tc06() {
        assertError(register(Map.of("username", "x" + uniq())), 400);
        Map<String, Object> b = userBody("qa" + uniq(), "Pw-1!aaaa", "no-es-un-email");
        assertError(register(b), 400);
    }

    @Test
    @DisplayName("TC-07 Contraseña incorrecta → 401 (−)")
    void tc07() {
        Usr u = newUser();
        assertError(login(u.username(), "incorrecta-" + uniq()), 401);
    }

    @Test
    @DisplayName("TC-08 Usuario inexistente → 401 (−)")
    void tc08() {
        assertError(login("noexiste" + uniq(), "x"), 401);
    }

    @Test
    @DisplayName("TC-09 El registro no permite elegir rol (−)")
    void tc09() {
        String s = uniq();
        Map<String, Object> b = new LinkedHashMap<>(userBody("qa" + s, "Pw-" + s + "-1!", "qa" + s + "@example.test"));
        b.put("role", "ADMIN");
        register(b).then().statusCode(anyOf(is(201), is(400)));
        login("qa" + s, "Pw-" + s + "-1!").then().statusCode(anyOf(is(200), is(401)))
                .body("role", anyOf(nullValue(), equalTo("USER")));
    }
}
