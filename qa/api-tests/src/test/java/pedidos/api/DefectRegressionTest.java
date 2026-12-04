package pedidos.api;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static pedidos.api.Api.*;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Regresión de los defectos DEF-01..DEF-04 (TC-85..TC-88). */
class DefectRegressionTest {

    /** Id del usuario = claim `sub` del JWT. */
    private static String subOf(String jwt) {
        String payload = new String(Base64.getUrlDecoder().decode(jwt.split("[.]")[1]), StandardCharsets.UTF_8);
        Matcher m = Pattern.compile("\"sub\"[ ]*:[ ]*\"?([0-9]+)\"?").matcher(payload);
        assertTrue(m.find(), "el JWT debe traer sub numérico: " + payload);
        return m.group(1);
    }

    @Test
    @DisplayName("TC-85 ADMIN no puede desactivarse a sí mismo → 409 y sigue pudiendo iniciar sesión (DEF-01) (−)")
    void tc85() {
        String adminId = subOf(Config.adminToken());
        assertError(admin().patch("/api/users/" + adminId + "/deactivate"), 409);
        login(Config.get("ADMIN_USERNAME", ""), Config.get("ADMIN_PASSWORD", "")).then().statusCode(200);
        admin().get("/api/users/" + adminId).then().statusCode(200);
    }

    @Test
    @DisplayName("TC-86 Errores 404 del Gateway usan el formato único (DEF-03) (−)")
    void tc86() {
        assertError(admin().get("/internal/users/1"), 404);
        assertError(admin().get("/api/ruta-que-no-existe"), 404);
    }

    @Test
    @DisplayName("TC-87 Error 401 sin token usa el formato único (DEF-03) (−)")
    void tc87() {
        assertError(req().get("/api/orders"), 401);
    }

    @Test
    @DisplayName("TC-88 Usuario desactivado con token previo no puede crear pedidos → 403 (DEF-04) (−)")
    void tc88() {
        Usr u = newUser();
        Object p = createProduct(5);
        createOrder(u.token(), item(p, 1)); // antes de desactivar sí puede
        admin().patch("/api/users/" + u.id() + "/deactivate").then().statusCode(204);
        assertError(postOrder(u.token(), item(p, 1)), 403);
    }
}
