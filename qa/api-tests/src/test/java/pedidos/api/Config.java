package pedidos.api;

/** Configuración desde propiedades -D o variables de entorno. Sin credenciales en el código. */
public final class Config {
    private Config() {}

    public static final String BASE_URL = get("BASE_URL", "http://localhost:8080");
    public static final String MAILPIT_URL = get("MAILPIT_URL", "http://localhost:8025");
    /** Id que no debe existir en ningún servicio. */
    public static final String MISSING_ID = get("MISSING_ID", "999999999");

    private static String adminToken;

    static String get(String name, String def) {
        String v = System.getProperty(name);
        if (v == null || v.isBlank()) v = System.getenv(name);
        return (v == null || v.isBlank()) ? def : v;
    }

    /** Token del admin; exige ADMIN_USERNAME y ADMIN_PASSWORD en el entorno. */
    public static synchronized String adminToken() {
        if (adminToken == null) {
            String u = get("ADMIN_USERNAME", null);
            String p = get("ADMIN_PASSWORD", null);
            if (u == null || p == null) {
                throw new IllegalStateException("Defina ADMIN_USERNAME y ADMIN_PASSWORD en el entorno");
            }
            adminToken = Api.login(u, p).then().statusCode(200).extract().path("accessToken");
        }
        return adminToken;
    }
}
