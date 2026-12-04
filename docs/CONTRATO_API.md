# Contrato de la API (v1)

Contrato común entre Backend y QA, derivado de la Tarea #2. Cualquier cambio se
acuerda con la supervisora **antes** de implementarlo, y se actualiza aquí en el
mismo commit.

## Servicios y puertos

| Servicio | Puerto interno | Base de datos | Ruta en el Gateway |
|---|---|---|---|
| api-gateway | 8080 (único expuesto) | — | — |
| auth-service | 8081 | `auth_db` | `/api/auth/**` |
| user-service | 8082 | `user_db` | `/api/users/**` |
| product-service | 8083 | `product_db` | `/api/products/**` |
| order-service | 8084 | `order_db` | `/api/orders/**` |
| notification-service | 8085 | `notification_db` | `/api/notifications/**` |
| mailpit | 1025 SMTP / 8025 web (expuesto) | — | — |

## Identidad entre servicios

- El JWT lo emite Auth: `sub` = id del usuario (de User Service) y el claim `role`
  (`ADMIN`/`USER`), con expiración de 1 h.
- El Gateway valida el JWT, **elimina** cualquier `X-User-Id`/`X-User-Role` que traiga
  el cliente y reenvía los propios. Los servicios confían en esos encabezados y
  autorizan con ellos.
- Las rutas `/internal/**` son solo para comunicación entre servicios. El Gateway
  **no** las enruta.
- Admin inicial: se crea al arrancar Auth con `ADMIN_USERNAME`/`ADMIN_PASSWORD` del
  entorno, si no existe. No va en migraciones ni en el código.

## Endpoints públicos (vía Gateway)

| Método y ruta | Rol | Cuerpo / notas | Éxito |
|---|---|---|---|
| `POST /api/auth/register` | público | `{username, password, name, email, phone}`. Crea el perfil en User y las credenciales con rol `USER` | 201 `{userId, username}` |
| `POST /api/auth/login` | público | `{username, password}` | 200 `{accessToken, tokenType:"Bearer", expiresIn, role}` |
| `GET /api/users` | ADMIN | lista | 200 |
| `GET /api/users/{id}` | ADMIN o el propio usuario | | 200 |
| `PUT /api/users/{id}` | ADMIN o el propio usuario | `{name, email, phone}` | 200 |
| `PATCH /api/users/{id}/deactivate` | ADMIN | también desactiva las credenciales | 204 |
| `GET /api/products` | autenticado | solo activos (ADMIN puede usar `?all=true`) | 200 |
| `GET /api/products/{id}` | autenticado | | 200 |
| `POST /api/products` | ADMIN | `{name, description, price}` con `price > 0` | 201 |
| `PUT /api/products/{id}` | ADMIN | `{name, description, price}` | 200 |
| `PATCH /api/products/{id}/deactivate` | ADMIN | | 204 |
| `POST /api/orders` | USER | `{items:[{productId, quantity}]}`: al menos 1 ítem, `quantity >= 1`, producto activo | 201 pedido con `status=CREATED` |
| `GET /api/orders` | USER (solo los suyos) / ADMIN (todos) | | 200 |
| `GET /api/orders/{id}` | dueño o ADMIN | incluye ítems, `unit_price` y total | 200 |
| `PATCH /api/orders/{id}/status` | ADMIN | `{status}` | 200 |
| `GET /api/notifications` | ADMIN | filtro opcional `?orderId=` | 200 |
| `GET /api/notifications/{id}` | ADMIN | | 200 |

## Endpoints internos

- `POST /internal/users` (Auth → User): crea el perfil.
- `PATCH /internal/credentials/{userId}/deactivate` (User → Auth).
- `GET /internal/users/{id}` (Notification → User): email y nombre del destinatario.
- `GET /internal/products/{id}` (Order → Product): validar el producto y tomar el precio.
- `POST /internal/notifications` (Order → Notification), `{userId, orderId, event, status}`.
  Asíncrono: si falla, se registra el error pero el pedido no falla.

## Estados del pedido

`CREATED → CONFIRMED → SHIPPED → DELIVERED`, y `CANCELLED` desde `CREATED` o
`CONFIRMED`. Una transición inválida responde 409. Se notifica la creación y cada
cambio de estado. En `notifications`, `status` toma los valores `SENT` o `FAILED`.

## Errores (formato único)

```json
{ "timestamp": "...", "status": 400, "error": "Bad Request", "message": "...", "path": "/api/..." }
```

400 validación · 401 sin token o token inválido · 403 rol insuficiente o recurso ajeno ·
404 no existe · 409 duplicado (username/email) o transición inválida.

## Desviación aceptada respecto a la Tarea #2

- `credentials` agrega `user_id`, una referencia lógica al perfil en User Service
  necesaria para el `sub` del JWT. Sigue sin haber claves foráneas entre bases.

## Decisiones de la supervisora sobre ambigüedades (A-01..A-13 del plan de QA)

| ID | Decisión |
|---|---|
| A-01 | `/internal/**` por el Gateway → **404** (no hay ruta) |
| A-02 / A-03 | Producto inexistente o desactivado al crear un pedido → **400** (es un dato inválido en el cuerpo); no se crea el pedido |
| A-04 / A-07 | Login con credenciales malas o usuario desactivado → **401** |
| A-05 | `?all=true` de un USER se ignora: ve solo los activos (200) |
| A-06 | Transición al mismo estado → **409** |
| A-08 | JSON en camelCase: `id`, `userId`, `status`, `items[].productId`, `items[].quantity`, `items[].unitPrice`, `total`, `createdAt` |
| A-09 | Las listas son arreglos planos (sin paginación) |
| A-10 | Requerimientos de la Tarea #2 en `docs/REQUISITOS.md` |
| A-12 | Username o email duplicado → **409** |
| A-13 | Los ids son numéricos (`Long`, autoincremental) |

## Decisiones sobre defectos de QA (2026-12-04)

| Defecto | Decisión |
|---|---|
| DEF-01 | Un ADMIN no puede desactivarse a sí mismo → **409** |
| DEF-02 | Se mantiene A-05: `?all=true` de un USER se ignora (200, solo activos) |
| DEF-03 | Los errores generados por el Gateway (401/403/404) también usan el formato único |
| DEF-04 | Crear un pedido con un usuario desactivado → **403** (Order consulta el estado en User). **Limitación aceptada:** las demás operaciones con un token emitido antes de la desactivación siguen válidas hasta que expira (máximo 1 h), por ser un JWT sin estado. Mitigación fuera de alcance: lista de revocación o tokens de vida corta con refresh |
