package pedidos.api;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.util.*;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Utilidades compartidas por las pruebas. */
public final class Api {
    private Api() {}

    /** Usuario de prueba ya registrado y con sesión iniciada. */
    public record Usr(Object id, String username, String password, String email, String token) {}

    public static RequestSpecification req() {
        return RestAssured.given().baseUri(Config.BASE_URL).contentType(ContentType.JSON).accept(ContentType.JSON);
    }

    public static RequestSpecification as(String token) {
        return req().header("Authorization", "Bearer " + token);
    }

    public static RequestSpecification admin() {
        return as(Config.adminToken());
    }

    public static String uniq() {
        return Long.toString(System.nanoTime(), 36) + Integer.toString(new Random().nextInt(1296), 36);
    }

    public static Map<String, Object> userBody(String username, String password, String email) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("username", username);
        m.put("password", password);
        m.put("name", "QA " + username);
        m.put("email", email);
        m.put("phone", "+50760000000");
        return m;
    }

    public static Response register(Map<String, Object> body) {
        return req().body(body).post("/api/auth/register");
    }

    public static Response login(String username, String password) {
        return req().body(Map.of("username", username, "password", password)).post("/api/auth/login");
    }

    /** Registra (201) e inicia sesión (200) con un usuario nuevo y único. */
    public static Usr newUser() {
        String s = uniq();
        String username = "qa" + s;
        String password = "Pw-" + s + "-1!";
        String email = username + "@example.test";
        Object id = register(userBody(username, password, email)).then().statusCode(201).extract().path("userId");
        String token = login(username, password).then().statusCode(200).extract().path("accessToken");
        return new Usr(id, username, password, email, token);
    }

    public static Object createProduct(double price) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("name", "Prod-" + uniq());
        b.put("description", "producto de prueba QA");
        b.put("price", price);
        return admin().body(b).post("/api/products").then().statusCode(201).extract().path("id");
    }

    public static Map<String, Object> item(Object productId, int quantity) {
        return Map.of("productId", productId, "quantity", quantity);
    }

    @SafeVarargs
    public static Response postOrder(String token, Map<String, Object>... items) {
        return as(token).body(Map.of("items", List.of(items))).post("/api/orders");
    }

    /** Crea un pedido válido (201) y devuelve su id. */
    @SafeVarargs
    public static Object createOrder(String token, Map<String, Object>... items) {
        return postOrder(token, items).then().statusCode(201).extract().path("id");
    }

    public static Response patchStatus(String token, Object orderId, String status) {
        return as(token).body(Map.of("status", status)).patch("/api/orders/" + orderId + "/status");
    }

    public static void setStatus(Object orderId, String status) {
        patchStatus(Config.adminToken(), orderId, status).then().statusCode(200).body("status", equalTo(status));
    }

    /** Crea un pedido nuevo y lo lleva por la ruta de estados dada. */
    public static Object orderIn(String token, Object productId, String... path) {
        Object id = createOrder(token, item(productId, 1));
        for (String s : path) setStatus(id, s);
        return id;
    }

    /** Lista de objetos: acepta arreglo plano o página con `content` (ambigüedad A-09). */
    public static List<Map<String, Object>> list(Response r) {
        String body = r.getBody().asString().trim();
        return body.startsWith("[") ? r.jsonPath().getList("$") : r.jsonPath().getList("content");
    }

    public static Set<String> ids(Response r) {
        Set<String> s = new HashSet<>();
        for (Map<String, Object> m : list(r)) s.add(String.valueOf(m.get("id")));
        return s;
    }

    public static double unitPrice(Map<String, Object> item) {
        Object v = item.containsKey("unit_price") ? item.get("unit_price") : item.get("unitPrice");
        assertNotNull(v, "el ítem debe traer unit_price/unitPrice: " + item);
        return ((Number) v).doubleValue();
    }

    /** Formato de error único del contrato. */
    public static void assertError(Response r, int status) {
        r.then().statusCode(status)
                .body("status", equalTo(status), "message", notNullValue(), "path", notNullValue(), "timestamp", notNullValue());
    }

    /** Reintenta hasta cumplir la condición (las notificaciones son asíncronas). */
    public static <T> T await(Supplier<T> supplier, Predicate<T> ok, int seconds) {
        T last;
        long end = System.currentTimeMillis() + seconds * 1000L;
        do {
            last = supplier.get();
            if (ok.test(last)) return last;
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        } while (System.currentTimeMillis() < end);
        return last;
    }

    public static Response notificationsOf(Object orderId) {
        return admin().queryParam("orderId", orderId).get("/api/notifications");
    }

    public static int notificationCount(Object orderId) {
        Response r = notificationsOf(orderId);
        return r.statusCode() == 200 ? list(r).size() : -1;
    }

    /** Número de correos en Mailpit dirigidos a la dirección dada. */
    public static int mailsTo(String email) {
        Response r = RestAssured.given().baseUri(Config.MAILPIT_URL)
                .queryParam("query", "to:" + email).get("/api/v1/search");
        return r.statusCode() == 200 ? r.jsonPath().getList("messages").size() : -1;
    }
}
