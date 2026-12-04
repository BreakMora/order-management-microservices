package pa.utp.pedidos.common;

/** Identidad que el Gateway inyecta en X-User-Id / X-User-Role. */
public record CurrentUser(long id, String role) {

    public static final String HEADER_ID = "X-User-Id";
    public static final String HEADER_ROLE = "X-User-Role";

    public boolean isAdmin() { return "ADMIN".equals(role); }

    /** Exige ADMIN; si no, 403. */
    public void requireAdmin() {
        if (!isAdmin()) throw ApiException.forbidden("Se requiere rol ADMIN");
    }

    /** Exige ADMIN o ser el propio usuario {@code ownerId}; si no, 403. */
    public void requireAdminOr(long ownerId) {
        if (!isAdmin() && id != ownerId) throw ApiException.forbidden("Recurso ajeno");
    }
}
