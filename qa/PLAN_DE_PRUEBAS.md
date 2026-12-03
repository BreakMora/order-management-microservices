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

Leyenda: **+** positivo, **−** negativo. "Área" referencia el requerimiento de la
Tarea #2 cuando el contrato lo permite identificar sin ambigüedad; los números RF/CU
que no aparecen citados en el repo se marcan **(RF/CU por confirmar)** y se
completan cuando la supervisora entregue la Tarea #2 (ver ambigüedad A-10).

Columnas de automatización: **N** = colección Newman, **J** = REST Assured.

### 4.1 Autenticación y registro

| ID | Caso | ± | Esperado | Área / RF-RN-CU | N | J |
|---|---|---|---|---|---|---|
| TC-01 | Registrar usuario válido | + | 201 `{userId, username}` | Registro (RF/CU por confirmar) | ✔ | ✔ |
| TC-02 | Login de usuario | + | 200, `tokenType=Bearer`, `role=USER`, `expiresIn>0` | Autenticación (RF/CU por confirmar) | ✔ | ✔ |
| TC-03 | Login de admin (credenciales de entorno) | + | 200, `role=ADMIN` | Autenticación | ✔ | ✔ |
| TC-04 | Registrar username duplicado | − | 409 | Registro; contrato "409 duplicado" | ✔ | ✔ |
| TC-05 | Registrar email duplicado | − | 409 | Registro; contrato "409 duplicado" | | ✔ |
| TC-06 | Registro con campos faltantes / email inválido | − | 400, formato de error único | Validación | ✔ | ✔ |
| TC-07 | Login con contraseña incorrecta | − | 401 | Autenticación | ✔ | ✔ |
| TC-08 | Login de usuario inexistente | − | 401 | Autenticación | | ✔ |
| TC-09 | Registro no permite elegir rol (`role:"ADMIN"` en el cuerpo) | − | usuario creado con rol `USER` | Seguridad / roles | | ✔ |

### 4.2 Seguridad transversal

| ID | Caso | ± | Esperado | Área | N | J |
|---|---|---|---|---|---|---|
| TC-10 | `GET /api/users` sin token | − | 401 | Seguridad (401 sin token) | ✔ | ✔ |
| TC-11 | `GET /api/products` sin token | − | 401 | Seguridad | ✔ | ✔ |
| TC-12 | `GET /api/orders` sin token | − | 401 | Seguridad | ✔ | ✔ |
| TC-13 | `GET /api/notifications` sin token | − | 401 | Seguridad | | ✔ |
| TC-14 | Token malformado (`abc.def.ghi`) | − | 401 | Seguridad (token inválido) | ✔ | ✔ |
| TC-15 | Token con firma alterada | − | 401 | Seguridad (token inválido) | | ✔ |
| TC-16 | Encabezado `Authorization` sin `Bearer` | − | 401 | Seguridad | | ✔ |
| TC-17 | USER envía `X-User-Id`/`X-User-Role: ADMIN` falsos | − | 403 en `GET /api/users` (el Gateway los descarta) | Identidad entre servicios | ✔ | ✔ |
| TC-18 | `GET /internal/users/{id}` vía Gateway (con token admin) | − | no 2xx (esperado 404, no enrutada) | `/internal/**` bloqueado | ✔ | ✔ |
| TC-19 | `GET /internal/products/{id}` vía Gateway | − | no 2xx | `/internal/**` bloqueado | ✔ | ✔ |
| TC-20 | `POST /internal/notifications` vía Gateway | − | no 2xx | `/internal/**` bloqueado | ✔ | ✔ |
| TC-21 | `PATCH /internal/credentials/{id}/deactivate` vía Gateway | − | no 2xx | `/internal/**` bloqueado | | ✔ |
| TC-22 | `/internal/**` sin token | − | no 2xx (401 o 404) | `/internal/**` bloqueado | | ✔ |
| TC-23 | Puertos 8081–8085 y 5432 no accesibles desde el host | − | conexión rechazada | Despliegue (solo 8080 y 8025 expuestos) | | ✔ |

### 4.3 Usuarios

| ID | Caso | ± | Esperado | Área | N | J |
|---|---|---|---|---|---|---|
| TC-24 | ADMIN lista usuarios | + | 200, lista | Gestión de usuarios | ✔ | ✔ |
| TC-25 | USER lista usuarios | − | 403 | Roles | ✔ | ✔ |
| TC-26 | USER consulta su propio perfil | + | 200 | Gestión de usuarios | ✔ | ✔ |
| TC-27 | USER consulta el perfil de otro | − | 403 | Recurso ajeno | ✔ | ✔ |
| TC-28 | ADMIN consulta cualquier perfil | + | 200 | Roles | | ✔ |
| TC-29 | USER actualiza su perfil | + | 200 con datos nuevos | Gestión de usuarios | ✔ | ✔ |
| TC-30 | USER actualiza el perfil de otro | − | 403 | Recurso ajeno | | ✔ |
| TC-31 | Consultar usuario inexistente (admin) | − | 404 | Gestión de usuarios | ✔ | ✔ |
| TC-32 | USER desactiva a otro usuario | − | 403 | Roles | | ✔ |
| TC-33 | ADMIN desactiva usuario | + | 204 | Gestión de usuarios | ✔ | ✔ |
| TC-34 | Usuario desactivado no puede iniciar sesión | − | login 401 (ver A-04) | Desactivación de credenciales | ✔ | ✔ |
| TC-35 | Respuesta de usuarios no expone contraseña/hash | − | sin campo `password` | Seguridad de datos | | ✔ |

### 4.4 Productos

| ID | Caso | ± | Esperado | Área | N | J |
|---|---|---|---|---|---|---|
| TC-36 | ADMIN crea producto | + | 201 con id, precio | Catálogo | ✔ | ✔ |
| TC-37 | USER crea producto | − | 403 | Roles | ✔ | ✔ |
| TC-38 | Crear producto con precio 0 | − | 400 | Validación `price > 0` | ✔ | ✔ |
| TC-39 | Crear producto con precio negativo | − | 400 | Validación `price > 0` | | ✔ |
| TC-40 | Crear producto sin nombre | − | 400 | Validación | | ✔ |
| TC-41 | USER lista productos activos | + | 200, solo activos | Catálogo | ✔ | ✔ |
| TC-42 | Consultar producto por id | + | 200 | Catálogo | ✔ | ✔ |
| TC-43 | Consultar producto inexistente | − | 404 | Catálogo | ✔ | ✔ |
| TC-44 | ADMIN actualiza producto | + | 200 | Catálogo | ✔ | ✔ |
| TC-45 | USER actualiza producto | − | 403 | Roles | | ✔ |
| TC-46 | ADMIN desactiva producto | + | 204; deja de listarse; con `?all=true` (ADMIN) sí aparece | Catálogo | ✔ | ✔ |
| TC-47 | USER desactiva producto | − | 403 | Roles | | ✔ |
| TC-48 | USER usa `?all=true` | − | no ve inactivos (200 filtrado o 403; ver A-05) | Roles | | ✔ |

### 4.5 Pedidos

| ID | Caso | ± | Esperado | Área / RN | N | J |
|---|---|---|---|---|---|---|
| TC-49 | USER crea pedido válido (2 productos) | + | 201, `status=CREATED`, ítems con `unit_price`, total correcto | Pedidos | ✔ | ✔ |
| TC-50 | Pedido sin ítems (`items:[]`) | − | 400 | **RN-04** | ✔ | ✔ |
| TC-51 | Pedido sin campo `items` / cuerpo vacío | − | 400 | **RN-04** | | ✔ |
| TC-52 | Cantidad 0 | − | 400 | Validación `quantity >= 1` | ✔ | ✔ |
| TC-53 | Cantidad negativa | − | 400 | Validación `quantity >= 1` | | ✔ |
| TC-54 | Producto inexistente | − | 404 (ver A-02) | Pedidos | ✔ | ✔ |
| TC-55 | Producto desactivado | − | 4xx, no 201 (ver A-03) | Pedidos | ✔ | ✔ |
| TC-56 | ADMIN crea pedido | − | 403 (solo USER) | Roles | | ✔ |
| TC-57 | Crear pedido sin token | − | 401 | Seguridad | ✔ | ✔ |
| TC-58 | USER lista solo sus pedidos | + | 200, ninguno ajeno | Pedidos | ✔ | ✔ |
| TC-59 | ADMIN lista todos | + | 200, incluye pedidos de varios usuarios | Roles | ✔ | ✔ |
| TC-60 | USER consulta su pedido (ítems, `unit_price`, total) | + | 200 | Pedidos | ✔ | ✔ |
| TC-61 | USER consulta el pedido de otro usuario | − | 403 | Recurso ajeno | ✔ | ✔ |
| TC-62 | ADMIN consulta cualquier pedido | + | 200 | Roles | | ✔ |
| TC-63 | Consultar pedido inexistente | − | 404 | Pedidos | ✔ | ✔ |
| TC-64 | `unit_price` se conserva al cambiar el precio del producto | + | el pedido sigue con el precio original | Snapshot de precio | | ✔ |
| TC-65 | USER cambia el estado de un pedido | − | 403 | **RN-06** | ✔ | ✔ |
| TC-66 | ADMIN recorre CREATED→CONFIRMED→SHIPPED→DELIVERED | + | 200 en cada paso | **RN-06** | ✔ | ✔ |
| TC-67 | Cancelar desde CREATED | + | 200 `CANCELLED` | Estados | | ✔ |
| TC-68 | Cancelar desde CONFIRMED | + | 200 `CANCELLED` | Estados | | ✔ |
| TC-69 | CREATED→SHIPPED (salto) | − | 409 | Transición inválida | ✔ | ✔ |
| TC-70 | CREATED→DELIVERED | − | 409 | Transición inválida | | ✔ |
| TC-71 | Cancelar desde SHIPPED | − | 409 | Transición inválida | | ✔ |
| TC-72 | Cancelar desde DELIVERED | − | 409 | Transición inválida | | ✔ |
| TC-73 | Reabrir desde CANCELLED (→CONFIRMED) | − | 409 | Transición inválida | ✔ | ✔ |
| TC-74 | Mismo estado (CREATED→CREATED) | − | 409 (ver A-06) | Transición inválida | | ✔ |
| TC-75 | Estado inexistente (`"FOO"`) | − | 400 | Validación | ✔ | ✔ |
| TC-76 | Cambiar estado de pedido inexistente | − | 404 | Estados | | ✔ |

### 4.6 Notificaciones y correo (E2E)

| ID | Caso | ± | Esperado | Área / RN | N | J |
|---|---|---|---|---|---|---|
| TC-77 | Al crear pedido existe notificación (`?orderId=`) con `status=SENT` | + | 200, ≥ 1 | **RN-07** | ✔ | ✔ |
| TC-78 | Cada cambio de estado agrega una notificación | + | n+1 por cambio | **RN-07** | | ✔ |
| TC-79 | USER consulta notificaciones | − | 403 | Roles | ✔ | ✔ |
| TC-80 | ADMIN consulta notificación por id | + | 200 | Notificaciones | | ✔ |
| TC-81 | Notificación inexistente | − | 404 | Notificaciones | | ✔ |
| TC-82 | Mailpit recibe correo al crear pedido, dirigido al email del usuario | + | mensaje con destinatario correcto | **RN-07** | | ✔ |
| TC-83 | Mailpit recibe correo en cada cambio de estado | + | un correo por cambio | **RN-07** | | ✔ |
| TC-84 | Notificación con error de SMTP no rompe el pedido | − | pedido 201, notificación `FAILED` | Notificación asíncrona | manual | |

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

## 5. Resumen de conteo

| Concepto | Cantidad |
|---|---|
| Casos de API/E2E numerados (`TC-01`..`TC-84`) | 84 (27 positivos, 57 negativos) |
| Automatizados en REST Assured (`qa/api-tests`) | 83 (TC-84 es manual) |
| Automatizados en Newman (`qa/postman`) | 48 (columna N) |
| Unitarios de verificación (TC-U1, TC-U2) | 2 |
| Manuales / infraestructura (TC-M1..M7) | 7 |

## 6. Ambigüedades del contrato (pendientes de decisión)

| ID | Tema | Supuesto de QA |
|---|---|---|
| A-01 | `/internal/**` en el Gateway: el contrato dice "no la enruta" pero no el código | Se exige "no 2xx"; se espera 404 (o 401 sin token) |
| A-02 | Producto inexistente al crear pedido: 404 o 400 | 404 ("404 no existe") |
| A-03 | Producto desactivado al crear pedido: 400, 404 o 409 | Se exige 4xx y que no cree el pedido |
| A-04 | Login de usuario desactivado: 401 o 403 | 401 |
| A-05 | `?all=true` de un USER: ignorar o 403 | Cualquiera, pero sin inactivos |
| A-06 | Transición al mismo estado | 409 |
| A-07 | Login con credenciales malas: el contrato no lista el código | 401 |
| A-08 | Nombres de campos de pedido/producto en la respuesta no están definidos (`unit_price` vs `unitPrice`, `total`, `items`, `id`) | Las pruebas aceptan ambos estilos para `unit_price`; `id`, `status`, `items`, `total` fijos |
| A-09 | Forma de listas (arreglo plano vs paginado) | Se acepta arreglo plano o `content` |
| A-10 | Numeración RF/CU de la Tarea #2 no está en el repo | Trazabilidad por área; se completa al recibir la Tarea #2 |
| A-11 | Campo para el estado en `notifications` y para el pedido (`orderId`, `event`, `status`) | Según `POST /internal/notifications`; se leen `orderId` y `status` |
| A-12 | Unicidad de email: el contrato dice "duplicado (username/email)" pero RN no lo detalla | 409 en ambos |
| A-13 | Tipo de los ids (numérico vs UUID) no definido | Se usa `999999999` como id inexistente (`MISSING_ID`); si los ids son UUID, ajustar y las pruebas 404 darán 400 |
