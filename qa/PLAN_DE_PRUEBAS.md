# Plan de pruebas — Sistema de Gestión de Pedidos

Fuente de verdad: `docs/CONTRATO_API.md` y `docs/DECISIONES.md` (Tarea #2).
Rama de QA: `qa/tests`. Versión del plan: 1.0 (Fase 1, sin backend ejecutable).

## 1. Alcance

**Dentro:** todos los endpoints públicos del Gateway (`:8080`), la seguridad (JWT,
roles, propiedad del recurso, encabezados `X-User-*`), las reglas de negocio de
pedidos, la notificación por correo (Mailpit `:8025`), el bloqueo de `/internal/**`
y la exposición de puertos del compose.

**Fuera:** frontend, rendimiento/carga, pruebas de penetración profundas, y lo que
`DECISIONES.md` marca como fuera de alcance (Eureka, refresh tokens, pagos, inventario).

**Entorno:** `docker compose up` en Linux; Gateway `http://localhost:8080`, Mailpit
`http://localhost:8025`. Admin inicial por variables de entorno `ADMIN_USERNAME` /
`ADMIN_PASSWORD` (nunca en archivos).

## 2. Estrategia

| Nivel | Herramienta | Responsable | Criterio |
|---|---|---|---|
| Unitarias (servicios) | JUnit 5 + Mockito + JaCoCo | Backend | ≥ 80 % de líneas en la capa de servicio (RNF-08). QA verifica el reporte `jacoco` en Fase 2 |
| API automatizada | REST Assured + JUnit 5 (`qa/api-tests`) | QA | Casos `TC-*` de la sección 4, contra el Gateway |
| API / regresión rápida | Postman + Newman (`qa/postman`) | QA | Flujo feliz + negativos principales, encadenando tokens |
| E2E con correo | REST Assured + API de Mailpit (`/api/v1/messages`) | QA | Un correo por creación y por cambio de estado (RN-07) |
| Manuales / infraestructura | Checklist (sección 4.7) | QA | Resiliencia, reinicio, volumen, Swagger |

Principios: pruebas independientes (cada clase crea sus propios usuarios y
productos con sufijo único), sin passwords en archivos, URL base configurable
(`BASE_URL`, `MAILPIT_URL`). Las notificaciones son asíncronas: se consulta con
reintentos (hasta 10 s) en lugar de esperas fijas.

**Criterios de aceptación:** 0 defectos críticos/altos abiertos, todos los `TC-*`
automatizados en verde o con defecto registrado en `qa/defectos/`.

## 3. Datos de prueba

- Admin: variables de entorno. Usuarios `USER`: se registran por la API
  (`qa_<sufijo>`), contraseña generada en tiempo de ejecución.
- Productos: se crean por la API con el admin, precios fijos (p. ej. 10.50 y 3.25)
  para verificar totales.

## 4. Casos de prueba y trazabilidad

Leyenda: **+** positivo, **−** negativo. La columna de requerimientos (en negrita) usa
los IDs de `docs/REQUISITOS.md` (RF, RNF, CU, RN de la Tarea #2).

Columnas de automatización: **N** = colección Newman, **J** = REST Assured.

### 4.1 Autenticación y registro

| ID | Caso | ± | Esperado | Área / RF-RN-CU | N | J |
|---|---|---|---|---|---|---|
| TC-01 | Registrar usuario válido | + | 201 `{userId, username}` | **RF-01 · CU-01 · RN-01** — Registro | ✔ | ✔ |
| TC-02 | Login de usuario | + | 200, `tokenType=Bearer`, `role=USER`, `expiresIn>0` | **RF-01 · CU-01 · RN-01** — Autenticación | ✔ | ✔ |
| TC-03 | Login de admin (credenciales de entorno) | + | 200, `role=ADMIN` | **RF-01 · CU-01 · RN-01** — Autenticación | ✔ | ✔ |
| TC-04 | Registrar username duplicado | − | 409 | **RF-02 · CU-02 · RN-09** — Registro; contrato "409 duplicado" | ✔ | ✔ |
| TC-05 | Registrar email duplicado | − | 409 | **RF-02 · CU-02 · RN-09** — Registro; contrato "409 duplicado" | | ✔ |
| TC-06 | Registro con campos faltantes / email inválido | − | 400, formato de error único | **RF-02 · CU-02 · RN-09** — Validación | ✔ | ✔ |
| TC-07 | Login con contraseña incorrecta | − | 401 | **RF-01 · CU-01 · RN-01** — Autenticación | ✔ | ✔ |
| TC-08 | Login de usuario inexistente | − | 401 | **RF-01 · CU-01 · RN-01** — Autenticación | | ✔ |
| TC-09 | Registro no permite elegir rol (`role:"ADMIN"` en el cuerpo) | − | usuario creado con rol `USER` | **RF-01 · CU-01 · RN-01** — Seguridad / roles | | ✔ |

### 4.2 Seguridad transversal

| ID | Caso | ± | Esperado | Área | N | J |
|---|---|---|---|---|---|---|
| TC-10 | `GET /api/users` sin token | − | 401 | **RF-08 · RNF-01 · CU-01 · RN-01** — Seguridad (401 sin token) | ✔ | ✔ |
| TC-11 | `GET /api/products` sin token | − | 401 | **RF-08 · RNF-01 · CU-01 · RN-01** — Seguridad | ✔ | ✔ |
| TC-12 | `GET /api/orders` sin token | − | 401 | **RF-08 · RNF-01 · CU-01 · RN-01** — Seguridad | ✔ | ✔ |
| TC-13 | `GET /api/notifications` sin token | − | 401 | **RF-08 · RNF-01 · CU-01 · RN-01** — Seguridad | | ✔ |
| TC-14 | Token malformado (`abc.def.ghi`) | − | 401 | **RF-08 · RNF-01 · CU-01 · RN-01** — Seguridad (token inválido) | ✔ | ✔ |
| TC-15 | Token con firma alterada | − | 401 | **RF-08 · RNF-01 · CU-01 · RN-01** — Seguridad (token inválido) | | ✔ |
| TC-16 | Encabezado `Authorization` sin `Bearer` | − | 401 | **RF-08 · RNF-01 · CU-01 · RN-01** — Seguridad | | ✔ |
| TC-17 | USER envía `X-User-Id`/`X-User-Role: ADMIN` falsos | − | 403 en `GET /api/users` (el Gateway los descarta) | **RF-08 · RNF-01 · RN-02** — Identidad entre servicios | ✔ | ✔ |
| TC-18 | `GET /internal/users/{id}` vía Gateway (con token admin) | − | 404 (no enrutada) | **RF-09 · RNF-01 · RN-02** — `/internal/**` bloqueado | ✔ | ✔ |
| TC-19 | `GET /internal/products/{id}` vía Gateway | − | 404 | **RF-09 · RNF-01 · RN-02** — `/internal/**` bloqueado | ✔ | ✔ |
| TC-20 | `POST /internal/notifications` vía Gateway | − | 404 | **RF-09 · RNF-01 · RN-02** — `/internal/**` bloqueado | ✔ | ✔ |
| TC-21 | `PATCH /internal/credentials/{id}/deactivate` vía Gateway | − | 404 | **RF-09 · RNF-01 · RN-02** — `/internal/**` bloqueado | | ✔ |
| TC-22 | `/internal/**` sin token | − | 401 o 404 (nunca 2xx) | **RF-09 · RNF-01 · RN-02** — `/internal/**` bloqueado | | ✔ |
| TC-23 | Puertos 8081–8085 y 5432 no accesibles desde el host | − | conexión rechazada | **RF-09 · RNF-03 · RNF-10** — Despliegue (solo 8080 y 8025 expuestos) | | ✔ |

### 4.3 Usuarios

| ID | Caso | ± | Esperado | Área | N | J |
|---|---|---|---|---|---|---|
| TC-24 | ADMIN lista usuarios | + | 200, lista | **RF-02 · RF-08 · CU-02 · RN-02** — Gestión de usuarios | ✔ | ✔ |
| TC-25 | USER lista usuarios | − | 403 | **RF-02 · RF-08 · CU-02 · RN-02** — Roles | ✔ | ✔ |
| TC-26 | USER consulta su propio perfil | + | 200 | **RF-02 · RF-08 · CU-02 · RN-02** — Gestión de usuarios | ✔ | ✔ |
| TC-27 | USER consulta el perfil de otro | − | 403 | **RF-02 · RF-08 · CU-02 · RN-02** — Recurso ajeno | ✔ | ✔ |
| TC-28 | ADMIN consulta cualquier perfil | + | 200 | **RF-02 · RF-08 · CU-02 · RN-02** — Roles | | ✔ |
| TC-29 | USER actualiza su perfil | + | 200 con datos nuevos | **RF-02 · RF-08 · CU-02 · RN-02** — Gestión de usuarios | ✔ | ✔ |
| TC-30 | USER actualiza el perfil de otro | − | 403 | **RF-02 · RF-08 · CU-02 · RN-02** — Recurso ajeno | | ✔ |
| TC-31 | Consultar usuario inexistente (admin) | − | 404 | **RF-02 · RF-08 · CU-02 · RN-02** — Gestión de usuarios | ✔ | ✔ |
| TC-32 | USER desactiva a otro usuario | − | 403 | **RF-02 · RF-08 · CU-02 · RN-02** — Roles | | ✔ |
| TC-33 | ADMIN desactiva usuario | + | 204 | **RF-02 · RF-08 · CU-02 · RN-02** — Gestión de usuarios | ✔ | ✔ |
| TC-34 | Usuario desactivado no puede iniciar sesión | − | login 401 | **RF-02 · RF-08 · CU-02 · RN-02** — Desactivación de credenciales | ✔ | ✔ |
| TC-35 | Respuesta de usuarios no expone contraseña/hash | − | sin campo `password` | **RF-02 · RNF-01 · CU-02** — Seguridad de datos | | ✔ |

### 4.4 Productos

| ID | Caso | ± | Esperado | Área | N | J |
|---|---|---|---|---|---|---|
| TC-36 | ADMIN crea producto | + | 201 con id, precio | **RF-03 · RF-08 · CU-03 · RN-02** — Catálogo | ✔ | ✔ |
| TC-37 | USER crea producto | − | 403 | **RF-03 · RF-08 · CU-03 · RN-02** — Roles | ✔ | ✔ |
| TC-38 | Crear producto con precio 0 | − | 400 | **RF-03 · RF-08 · CU-03 · RN-02** — Validación `price > 0` | ✔ | ✔ |
| TC-39 | Crear producto con precio negativo | − | 400 | **RF-03 · RF-08 · CU-03 · RN-02** — Validación `price > 0` | | ✔ |
| TC-40 | Crear producto sin nombre | − | 400 | **RF-03 · RF-08 · CU-03 · RN-02** — Validación | | ✔ |
| TC-41 | USER lista productos activos | + | 200, solo activos | **RF-03 · RF-08 · CU-03 · RN-02** — Catálogo | ✔ | ✔ |
| TC-42 | Consultar producto por id | + | 200 | **RF-03 · RF-08 · CU-03 · RN-02** — Catálogo | ✔ | ✔ |
| TC-43 | Consultar producto inexistente | − | 404 | **RF-03 · RF-08 · CU-03 · RN-02** — Catálogo | ✔ | ✔ |
| TC-44 | ADMIN actualiza producto | + | 200 | **RF-03 · RF-08 · CU-03 · RN-02** — Catálogo | ✔ | ✔ |
| TC-45 | USER actualiza producto | − | 403 | **RF-03 · RF-08 · CU-03 · RN-02** — Roles | | ✔ |
| TC-46 | ADMIN desactiva producto | + | 204; deja de listarse; con `?all=true` (ADMIN) sí aparece | **RF-03 · RF-08 · CU-03 · RN-02** — Catálogo | ✔ | ✔ |
| TC-47 | USER desactiva producto | − | 403 | **RF-03 · RF-08 · CU-03 · RN-02** — Roles | | ✔ |
| TC-48 | USER usa `?all=true` | − | 200, ignora `all`: solo activos | **RF-03 · RF-08 · CU-03 · RN-02** — Roles | | ✔ |

### 4.5 Pedidos

| ID | Caso | ± | Esperado | Área / RN | N | J |
|---|---|---|---|---|---|---|
| TC-49 | USER crea pedido válido (2 productos) | + | 201, `status=CREATED`, ítems con `unit_price`, total correcto | **RF-04 · CU-04 · RN-03 · RN-05** — Pedidos | ✔ | ✔ |
| TC-50 | Pedido sin ítems (`items:[]`) | − | 400 | **RF-04 · CU-04 · RN-04** — **RN-04** | ✔ | ✔ |
| TC-51 | Pedido sin campo `items` / cuerpo vacío | − | 400 | **RF-04 · CU-04 · RN-04** — **RN-04** | | ✔ |
| TC-52 | Cantidad 0 | − | 400 | **RF-04 · CU-04 · RN-04** — Validación `quantity >= 1` | ✔ | ✔ |
| TC-53 | Cantidad negativa | − | 400 | **RF-04 · CU-04 · RN-04** — Validación `quantity >= 1` | | ✔ |
| TC-54 | Producto inexistente | − | 400 (dato inválido) | **RF-04 · CU-04 · RN-04 · RN-05** — Pedidos | ✔ | ✔ |
| TC-55 | Producto desactivado | − | 400, no se crea | **RF-04 · CU-04 · RN-04 · RN-05** — Pedidos | ✔ | ✔ |
| TC-56 | ADMIN crea pedido | − | 403 (solo USER) | **RF-04 · RF-08 · CU-04 · RN-02** — Roles | | ✔ |
| TC-57 | Crear pedido sin token | − | 401 | **RF-04 · RF-08 · RN-01** — Seguridad | ✔ | ✔ |
| TC-58 | USER lista solo sus pedidos | + | 200, ninguno ajeno | **RF-05 · RF-08 · CU-05 · RN-02 · RN-03** — Pedidos | ✔ | ✔ |
| TC-59 | ADMIN lista todos | + | 200, incluye pedidos de varios usuarios | **RF-05 · RF-08 · CU-05 · RN-02 · RN-03** — Roles | ✔ | ✔ |
| TC-60 | USER consulta su pedido (ítems, `unit_price`, total) | + | 200 | **RF-05 · RF-08 · CU-05 · RN-02 · RN-03** — Pedidos | ✔ | ✔ |
| TC-61 | USER consulta el pedido de otro usuario | − | 403 | **RF-05 · RF-08 · CU-05 · RN-02 · RN-03** — Recurso ajeno | ✔ | ✔ |
| TC-62 | ADMIN consulta cualquier pedido | + | 200 | **RF-05 · RF-08 · CU-05 · RN-02 · RN-03** — Roles | | ✔ |
| TC-63 | Consultar pedido inexistente | − | 404 | **RF-05 · RF-08 · CU-05 · RN-02 · RN-03** — Pedidos | ✔ | ✔ |
| TC-64 | `unit_price` se conserva al cambiar el precio del producto | + | el pedido sigue con el precio original | **RF-05 · RF-08 · CU-05 · RN-02 · RN-03** — Snapshot de precio | | ✔ |
| TC-65 | USER cambia el estado de un pedido | − | 403 | **RF-06 · RF-08 · CU-06 · RN-06** — **RN-06** | ✔ | ✔ |
| TC-66 | ADMIN recorre CREATED→CONFIRMED→SHIPPED→DELIVERED | + | 200 en cada paso | **RF-06 · RF-08 · CU-06 · RN-06** — **RN-06** | ✔ | ✔ |
| TC-67 | Cancelar desde CREATED | + | 200 `CANCELLED` | **RF-06 · RF-08 · CU-06 · RN-06** — Estados | | ✔ |
| TC-68 | Cancelar desde CONFIRMED | + | 200 `CANCELLED` | **RF-06 · RF-08 · CU-06 · RN-06** — Estados | | ✔ |
| TC-69 | CREATED→SHIPPED (salto) | − | 409 | **RF-06 · RF-08 · CU-06 · RN-06** — Transición inválida | ✔ | ✔ |
| TC-70 | CREATED→DELIVERED | − | 409 | **RF-06 · RF-08 · CU-06 · RN-06** — Transición inválida | | ✔ |
| TC-71 | Cancelar desde SHIPPED | − | 409 | **RF-06 · RF-08 · CU-06 · RN-06** — Transición inválida | | ✔ |
| TC-72 | Cancelar desde DELIVERED | − | 409 | **RF-06 · RF-08 · CU-06 · RN-06** — Transición inválida | | ✔ |
| TC-73 | Reabrir desde CANCELLED (→CONFIRMED) | − | 409 | **RF-06 · RF-08 · CU-06 · RN-06** — Transición inválida | ✔ | ✔ |
| TC-74 | Mismo estado (CREATED→CREATED) | − | 409 | **RF-06 · RF-08 · CU-06 · RN-06** — Transición inválida | | ✔ |
| TC-75 | Estado inexistente (`"FOO"`) | − | 400 | **RF-06 · RF-08 · CU-06 · RN-06** — Validación | ✔ | ✔ |
| TC-76 | Cambiar estado de pedido inexistente | − | 404 | **RF-06 · RF-08 · CU-06 · RN-06** — Estados | | ✔ |

### 4.6 Notificaciones y correo (E2E)

| ID | Caso | ± | Esperado | Área / RN | N | J |
|---|---|---|---|---|---|---|
| TC-77 | Al crear pedido existe notificación (`?orderId=`) con `status=SENT` | + | 200, ≥ 1 | **RF-07 · RF-10 · CU-07 · RN-07 · RN-08 · RNF-09** — **RN-07** | ✔ | ✔ |
| TC-78 | Cada cambio de estado agrega una notificación | + | n+1 por cambio | **RF-07 · RF-10 · CU-07 · RN-07 · RN-08 · RNF-09** — **RN-07** | | ✔ |
| TC-79 | USER consulta notificaciones | − | 403 | **RF-10 · CU-08 · RN-02** — Roles | ✔ | ✔ |
| TC-80 | ADMIN consulta notificación por id | + | 200 | **RF-10 · CU-08 · RN-02** — Notificaciones | | ✔ |
| TC-81 | Notificación inexistente | − | 404 | **RF-10 · CU-08 · RN-02** — Notificaciones | | ✔ |
| TC-82 | Mailpit recibe correo al crear pedido, dirigido al email del usuario | + | mensaje con destinatario correcto | **RF-07 · RF-10 · CU-07 · RN-07 · RN-08 · RNF-09** — **RN-07** | | ✔ |
| TC-83 | Mailpit recibe correo en cada cambio de estado | + | un correo por cambio | **RF-07 · RF-10 · CU-07 · RN-07 · RN-08 · RNF-09** — **RN-07** | | ✔ |
| TC-84 | Notificación con error de SMTP no rompe el pedido | − | pedido 201, notificación `FAILED` | **RF-07 · RF-10 · CU-07 · RN-07** — Notificación asíncrona | manual | |

### 4.7 Unitarias y manuales (no automatizadas por QA)

| ID | Caso | Esperado | Área |
|---|---|---|---|
| TC-U1 | Cobertura JaCoCo en la capa de servicio | ≥ 80 % por módulo | RNF-08 |
| TC-U2 | Reglas de pedido (RN-04, transiciones) cubiertas con pruebas unitarias | casos en `*ServiceTest` | RN-04/RN-06 |
| TC-M1 | Detener `notification-service` y crear pedido | pedido 201; sin correo | Notificación asíncrona |
| TC-M2 | `docker compose down` + `up` conserva usuarios/pedidos | datos intactos (volumen) | Despliegue |
| TC-M3 | Reiniciar contenedor de un servicio | vuelve a levantar (`restart`) | Despliegue |
| TC-M4 | Consumo de memoria total del compose (`docker stats`) | < 2.5 GB | Despliegue |
| TC-M5 | Sin claves foráneas entre bases (inspección en Postgres) | ninguna FK cruzada | **RN-10** |
| TC-M6 | Swagger UI accesible por servicio | responde | Documentación API |
| TC-M7 | `.env` real no versionado; sin credenciales en el código (búsqueda) | ninguna | Seguridad |

### 4.8 Regresión de defectos (DEF-01..DEF-04)

| ID | Caso | ± | Esperado | Área / RF-RN-CU | N | J |
|---|---|---|---|---|---|---|
| TC-85 | ADMIN se desactiva a sí mismo (DEF-01) | − | 409 y el admin sigue iniciando sesión (200) | **RF-02 · RF-08 · RN-02** — Gestión de usuarios | ✔ | ✔ |
| TC-86 | 404 generado por el Gateway (`/internal/**`, ruta inexistente) (DEF-03) | − | 404 con formato único (`timestamp,status,error,message,path`) | **RF-09 · RNF-07** — Errores | ✔ | ✔ |
| TC-87 | 401 sin token (DEF-03) | − | 401 con formato único | **RF-08 · RNF-07 · RN-01** — Errores | ✔ | ✔ |
| TC-88 | Usuario desactivado con token previo crea pedido (DEF-04) | − | 403 con formato único | **RF-02 · RF-04 · RF-08 · RN-01** — Desactivación | ✔ | ✔ |

TC-48 queda como "200, solo activos" (DEF-02 corregido).

## 5. Resumen de conteo

| Concepto | Cantidad |
|---|---|
| Casos de API/E2E numerados (`TC-01`..`TC-88`) | 88 (27 positivos, 61 negativos) |
| Automatizados en REST Assured (`qa/api-tests`) | 87 (TC-84 es manual) |
| Casos TC en Newman (`qa/postman`) | 52 (66 requests con pasos SETUP) |
| Unitarios de verificación (TC-U1, TC-U2) | 2 |
| Manuales / infraestructura (TC-M1..M7) | 7 |

## 6. Ambigüedades del contrato: resueltas

Las decisiones de la supervisora están en `docs/CONTRATO_API.md` ("Decisiones de la
supervisora") y las pruebas se ajustaron en la Fase 2: `/internal/**` → 404; producto
inexistente o desactivado al crear pedido → 400; login malo o usuario desactivado → 401;
`?all=true` de un USER se ignora (200, solo activos); mismo estado → 409; JSON camelCase
(`unitPrice`); listas como arreglos planos; ids numéricos; duplicados → 409. Se eliminó la
tolerancia a dos estilos de campos y de listas.
