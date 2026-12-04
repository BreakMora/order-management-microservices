# Sistema de Gestión de Pedidos — Microservicios

[![CI](https://github.com/BreakMora/order-management-microservices/actions/workflows/ci.yml/badge.svg)](https://github.com/BreakMora/order-management-microservices/actions/workflows/ci.yml)

> ¿Primera vez en el repo? Lee [CONTRIBUTING.md](CONTRIBUTING.md): preparar la máquina, levantar el sistema y el flujo de ramas y Pull Requests.

Proyecto final de Lenguajes de Programación (UTP, II semestre 2026).
Integrantes: Francisco Candanedo y Edgar Mora.

Backend: API Gateway y cinco microservicios en Java 21 / Spring Boot 3.5 (Auth, User, Product,
Order, Notification), cada uno con su propia base de datos PostgreSQL (un solo contenedor, 5 bases).
Se despliega con Docker Compose en Linux. El frontend va en [`frontend/`](frontend/README.md) (etapa posterior).

- Decisiones técnicas y plan: [docs/DECISIONES.md](docs/DECISIONES.md)
- Contrato de la API (Backend ↔ QA): [docs/CONTRATO_API.md](docs/CONTRATO_API.md)
- Requerimientos (resumen de la Tarea #2): [docs/REQUISITOS.md](docs/REQUISITOS.md)
- Reglas para quien trabaje en el repo: [CLAUDE.md](CLAUDE.md)

## Arquitectura

```
cliente ──► api-gateway :8080 ──► auth :8081 · user :8082 · product :8083 · order :8084 · notification :8085
                (JWT)                                  │ REST interno (/internal/**, sin ruta en el Gateway)
                                       postgres (auth_db, user_db, product_db, order_db, notification_db)
                                       mailpit  (SMTP 1025 interno, web :8025)
```

Solo se exponen **8080** (Gateway) y **8025** (Mailpit web). El resto vive en la red interna del compose.

## Requisitos

- JDK 21 o superior en `JAVA_HOME`. Si tienes `~/.m2/toolchains.xml` con un JDK 25, el build lo usa automáticamente (perfil `toolchain-jdk25`). El bytecode es siempre `release 21`.
- Docker con Compose v2.
- No hace falta tener Maven: se usa el wrapper (`mvnw` / `mvnw.cmd`).

## Compilar

```powershell
.\mvnw.cmd -DskipTests package
```

Genera `*/target/<servicio>.jar`. Los `Dockerfile` solo copian ese jar (imagen `eclipse-temurin:21-jre-alpine`), así que en la VM de Linux no se compila nada: se copian los jar junto al repo, o se compila en la máquina de desarrollo y se sube todo.

Pruebas unitarias + cobertura (JaCoCo exige 80 % de líneas en la capa `service` de cada servicio, RNF-08):

```powershell
.\mvnw.cmd verify
```

Reportes en `*/target/site/jacoco/index.html`.

## Levantar

```powershell
Copy-Item .env.example .env     # y cambia las claves (el .env real no se sube al repo)
docker compose up -d
```

En Linux: `cp .env.example .env && docker compose up -d`. El primer arranque tarda ~1–2 min (5 JVM + Flyway); el Gateway queda al final, cuando todos están `healthy`. Estado: `docker compose ps`.

- API: <http://localhost:8080>
- Correos de prueba (Mailpit): <http://localhost:8025>
- Para borrar también los datos: `docker compose down -v`

Memoria: cada JVM con `-Xmx192m` y `mem_limit: 320m`; Postgres 256 MB, Mailpit 64 MB. Todo el sistema ≈ 1.5 GB en uso (tope ≈ 2.2 GB). La VM necesita ≥ 4 GB.

Variables (`.env.example`): claves de las 5 bases, `JWT_SECRET` (≥ 32 caracteres) y el admin inicial `ADMIN_USERNAME` / `ADMIN_PASSWORD` / `ADMIN_EMAIL`, que Auth crea al arrancar si no existe.

## Prueba rápida con curl

Flujo: registro → login → crear producto (admin) → crear pedido (usuario) → cambiar estado (admin) → ver el correo.

```bash
G=http://localhost:8080
J='Content-Type: application/json'

# 1. Registrar un usuario y entrar (devuelve accessToken)
curl -s -X POST $G/api/auth/register -H "$J" \
  -d '{"username":"ana","password":"secreto123","name":"Ana Perez","email":"ana@example.com","phone":"6000-0000"}'
USER_TOKEN=$(curl -s -X POST $G/api/auth/login -H "$J" -d '{"username":"ana","password":"secreto123"}' | sed 's/.*"accessToken":"\([^"]*\)".*/\1/')

# 2. Login del admin (usa ADMIN_USERNAME / ADMIN_PASSWORD de tu .env)
ADMIN_TOKEN=$(curl -s -X POST $G/api/auth/login -H "$J" -d '{"username":"admin","password":"TU_ADMIN_PASSWORD"}' | sed 's/.*"accessToken":"\([^"]*\)".*/\1/')

# 3. El admin crea un producto
curl -s -X POST $G/api/products -H "$J" -H "Authorization: Bearer $ADMIN_TOKEN" \
  -d '{"name":"Teclado","description":"USB","price":25.50}'

# 4. El usuario crea un pedido (productId 1)
curl -s -X POST $G/api/orders -H "$J" -H "Authorization: Bearer $USER_TOKEN" \
  -d '{"items":[{"productId":1,"quantity":2}]}'

# 5. El admin cambia el estado: CREATED -> CONFIRMED -> SHIPPED -> DELIVERED (o CANCELLED)
curl -s -X PATCH $G/api/orders/1/status -H "$J" -H "Authorization: Bearer $ADMIN_TOKEN" -d '{"status":"CONFIRMED"}'

# 6. Registro de notificaciones (SENT/FAILED) y correos
curl -s "$G/api/notifications?orderId=1" -H "Authorization: Bearer $ADMIN_TOKEN"
# Los correos: http://localhost:8025
```

En PowerShell usa `curl.exe` (no el alias `curl`) y comillas simples para el JSON, o `Invoke-RestMethod`.

Swagger UI de cada servicio (no se expone al exterior): dentro de la red del compose en `http://<servicio>:<puerto>/swagger-ui.html`; por ejemplo `docker compose exec user-service wget -qO- http://localhost:8082/v3/api-docs`.

## Estructura

| Módulo | Contenido |
|---|---|
| `common` | Formato de error único, `ApiException` y lectura de `X-User-Id` / `X-User-Role` |
| `auth-service` | Registro, login (JWT HMAC), admin inicial, desactivar credenciales |
| `user-service` | Perfiles de usuario |
| `product-service` | Catálogo |
| `order-service` | Pedidos, validación contra Product, `unit_price`, máquina de estados |
| `notification-service` | Correo por SMTP (Mailpit) y registro SENT/FAILED |
| `api-gateway` | Spring Cloud Gateway: valida JWT, reescribe `X-User-*`, no enruta `/internal/**` |

## Seguridad

- El repo es público: nunca subas `.env`, contraseñas, tokens ni datos personales.
- `.env.example` solo trae valores de ejemplo. **Cámbialos todos** antes de desplegar, sobre todo `JWT_SECRET` (mínimo 32 caracteres) y `ADMIN_PASSWORD`.
- Solo se exponen al host el Gateway (8080) y Mailpit (8025).
