# DEF-01 — El ADMIN puede desactivarse a sí mismo y deja el sistema sin administrador

- **Severidad:** Alta
- **Componente:** user-service / auth-service (`PATCH /api/users/{id}/deactivate`)
- **Requerimientos:** RF-02, RF-08, RN-02
- **Estado:** Cerrado (2026-12-04). Corrección en el commit `c6f8b26`; integrada en `main` (`2c64d67`).
- **Verificación:** TC-85 (Newman y REST Assured): PATCH al propio admin → 409 y el login sigue en 200.

## Pasos
1. Iniciar sesión con el admin inicial (`ADMIN_USERNAME`/`ADMIN_PASSWORD`) y obtener el token.
2. `PATCH http://localhost:8080/api/users/1/deactivate` con el token del admin (el id 1 es el propio admin).
3. Intentar `POST /api/auth/login` con las credenciales del admin.

## Esperado
Rechazar la operación (p. ej. 409 o 403: un admin no puede desactivarse a sí mismo), o al menos
dejar una vía de recuperación. Sin admin no se pueden crear productos, cambiar estados de
pedidos ni ver notificaciones.

## Obtenido
- El paso 2 responde **204**.
- El paso 3 responde **401**: el admin queda bloqueado. El arranque de Auth solo crea el admin
  "si no existe", así que reiniciar los contenedores no lo repara; solo se arregla con SQL
  directo en `auth_db.credentials` y `user_db.users` (`active=true`).

## Notas
Ocurrió por accidente durante la exploración de QA el 2026-12-04. QA lo restauró con
`update credentials set active=true where id=1` (auth_db) y `update users set active=true where id=1`
(user_db). Hay que cubrirlo con una prueba (TC propuesto: "ADMIN no puede desactivarse a sí mismo").
