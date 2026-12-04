# DEF-04 — Un usuario desactivado conserva un token válido hasta que expira

- **Severidad:** Media
- **Componente:** auth-service / api-gateway (validación del JWT)
- **Requerimientos:** RF-02 ("desactivar"), RF-08, RN-01
- **Estado:** Cerrado (2026-12-04). Corrección en el commit `8e9ec5c`; integrada en `main` (`2c64d67`).
- **Verificación:** TC-88: usuario desactivado con token previo → POST /api/orders da 403 en formato único.

## Pasos
1. Registrar un usuario y iniciar sesión (guardar el token).
2. El admin ejecuta `PATCH /api/users/{id}/deactivate` (204).
3. Con el token guardado: `GET /api/products` y `POST /api/orders`.
4. Para comparar, `POST /api/auth/login` con ese usuario.

## Esperado
Que la desactivación surta efecto de inmediato (401 en las llamadas con el token anterior), o que
el contrato declare explícitamente que el token sigue vigente hasta su expiración (1 h).

## Obtenido
- El login nuevo responde 401 (correcto, TC-34).
- Con el token anterior, `GET /api/products` → 200 y `POST /api/orders` → **201**: un usuario
  desactivado puede crear pedidos hasta 1 h después.

## Notas
Una opción barata: que el Gateway o Order consulten el estado activo del usuario, o reducir el
tiempo de vida del token. Si se acepta la limitación, documentarla en el contrato.

## Resolución
Decisión de la supervisora (`docs/CONTRATO_API.md`): crear pedido con usuario desactivado → 403 (Order consulta el estado en User). **Limitación aceptada:** las demás operaciones con un token emitido antes de la desactivación siguen válidas hasta 1 h (JWT sin estado). Ver "Limitaciones conocidas" en `REPORTE_CALIDAD.md`.
