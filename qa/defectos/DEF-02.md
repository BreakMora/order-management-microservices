# DEF-02 — `?all=true` de un USER responde 403 en vez de ignorarse

- **Severidad:** Baja
- **Componente:** product-service (`GET /api/products?all=true`)
- **Requerimientos:** RF-03, RN-02 · Decisión A-05 de `docs/CONTRATO_API.md`
- **Prueba:** TC-48 (`ProductsTest.tc48`)
- **Estado:** Cerrado (2026-12-04). Corrección en el commit `7dcbb33`; integrada en `main` (`2c64d67`).
- **Verificación:** TC-48 (REST Assured): USER con ?all=true → 200 y sin productos inactivos.

## Pasos
1. Registrar un usuario USER e iniciar sesión.
2. `GET http://localhost:8080/api/products?all=true` con el token del USER.

## Esperado
200 con solo los productos activos (el parámetro se ignora para USER, decisión A-05).

## Obtenido
403 `{"status":403,"error":"Forbidden","message":"Se requiere rol ADMIN","path":"/api/products"}`.

## Notas
Es una discrepancia con la decisión, no un riesgo de seguridad (el USER no ve inactivos). El backend
debe cambiar a ignorar el parámetro, o la decisión A-05 pasa a "403" (supervisora decide).
