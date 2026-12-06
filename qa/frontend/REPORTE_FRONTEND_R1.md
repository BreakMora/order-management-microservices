# Reporte QA del frontend React — Ronda 1

Fecha: 2026-12-06. Código: rama `feature/frontend-react`. Los bloques USER, errores, seguridad y Docker se
probaron sobre `6a2033c`/`fb4c210`; el bloque ADMIN y la verificación de correcciones, sobre `8a3338a`
(incluye las correcciones FE-01..FE-06). Entorno: Vite en `http://localhost:5174` con proxy a la VM 103,
navegador integrado, backend en la VM 103 y Mailpit en `http://192.168.0.5:8025`.

El bloque de ADMIN se hizo con la cuenta de prueba `qa_admin`, autorizada por Edgar en el chat.
Las credenciales no figuran en este reporte.

## 1. Cobertura y resultado

| Área | Resultado |
|---|---|
| USER: registro → login → catálogo → pedido → mis pedidos con detalle | OK |
| USER: pedido con varios ítems por la interfaz (Teclado ×2 + Monitor ×3 = $690.97) | OK, total y detalle correctos |
| Pestañas por rol; no hay rutas por URL (solo pestañas), así que no hay acceso directo a vistas de otro rol | OK |
| Backend niega a USER (403): usuarios, crear producto, cambiar estado, notificaciones, pedido ajeno | OK, y el front no ofrece esos botones |
| ADMIN: crear (3), editar y desactivar producto; "Ver inactivos"; confirmación al desactivar | OK |
| ADMIN: acciones del pedido solo con transiciones válidas (CREATED→Confirmar/Cancelar; CONFIRMED→Enviar/Cancelar; SHIPPED→Entregar; sin acciones al final) | OK |
| ADMIN: cancelar pide confirmación y "Cancelar" del modal no cambia el estado | OK |
| ADMIN: transición inválida con la lista desactualizada → 409 | OK: "Transición inválida: CONFIRMED a CONFIRMED" |
| ADMIN: usuarios; el admin no ve "Desactivar" en su propia fila; desactivar con confirmación | OK |
| ADMIN: notificaciones, filtro por pedido (con resultados, sin resultados), eventos `SENT` | OK |
| Correo en Mailpit: uno por creación y uno por cada cambio de estado del pedido | OK (11 correos para el usuario de prueba, ninguno del pedido #7) |
| Códigos y mensajes: 400, 401 (token inválido y token borrado → login con aviso), 403, 404, 409 muestran el `message` | OK |
| Cantidad 0 / negativa / > 999 | Se acota en el cliente |
| Producto desactivado | El catálogo ya no lo muestra; el pedido antiguo lo muestra como "Producto #N (ya no disponible)" (FE-07) |
| Backend caído (red) / 502 | "No se pudo conectar con el servidor" / "Error 502" |
| `notification-service` detenido | Pedido #7 creado (201), sin correo ni notificación, como se espera |
| Doble envío | Doble clic real: 1 pedido. Dos clics simultáneos: 1 pedido tras la corrección (antes 2) |
| Responsividad 375 px, estados de carga y mensajes de confirmación | OK, sin desbordamiento horizontal |
| Seguridad del front (sección 3) y Docker (sección 4) | OK, con observaciones |

## 2. Defectos

| ID | Severidad | Categoría | Título | Estado |
|---|---|---|---|---|
| FE-01 | Media | status | Con el token borrado no volvía al login | **Corregido** (`80f0857`), verificado |
| FE-02 | Baja | excepción | Dos envíos simultáneos creaban dos pedidos | **Corregido** (`9ffed84`), verificado |
| FE-03 | Baja | GUI | Escape no cerraba los modales | **Corregido** (`9ffed84`), verificado |
| FE-04 | Baja | GUI | Estados del pedido en inglés | **Corregido** (`9ffed84`), verificado |
| FE-05 | Baja | GUI | Menú móvil apilado en vertical | **Corregido** (`8a3338a`), verificado (cabecera de 49 px con scroll) |
| FE-06 | Baja | GUI | Mensajes de validación con nombre de campo técnico | **Corregido** (`80f0857`), verificado ("Teléfono: máximo 30 caracteres") |
| FE-07 | Baja | GUI | El nombre de un producto desactivado se pierde en pedidos antiguos | Abierto |
| FE-08 | Baja | seguridad | En desarrollo el token va en `localStorage`; el README lo prohíbe | Abierto (decisión aceptada; falta aclarar el README) |
| FE-09 | Baja | seguridad | IP de la VM fija en `vite.config.js` | **Corregido** (el valor por defecto es `localhost:8080`); queda como comentario en `.env.example` |
| FE-10 | Baja | GUI | Tablas del admin poco legibles: sin columna de usuario (login), "Usuario" muestra solo el id y el evento es el valor técnico | Abierto |

### Pasos, esperado y obtenido de los defectos

**FE-01 (corregido).** Pasos: iniciar sesión como USER, borrar `token` del almacenamiento y pulsar "Mis pedidos". Esperado: volver al login con aviso. Obtenido antes: menú y cuadro "Falta el token de acceso". Ahora: login con "Tu sesión expiró". Workaround anterior: pulsar "Salir".

**FE-02 (corregido).** Pasos: con cantidad 1, hacer dos `click()` seguidos sobre "Crear pedido". Esperado: un pedido. Obtenido antes: dos (#4 y #5). Ahora: uno. Un doble clic real siempre creó uno.

**FE-03 (corregido).** Abrir "Detalle" y pulsar Escape: ahora cierra. **FE-04:** ahora las insignias dicen Creado, Confirmado, Enviado, Entregado, Cancelado. **FE-05:** menú en una fila con scroll horizontal. **FE-06:** mensajes en español legible.

**FE-07 (abierto).** Pasos: el admin desactiva un producto ya usado en pedidos (probado con el producto #2); como USER abrir el "Detalle" del pedido #8. Esperado: el nombre del producto. Obtenido: "Producto #2 (ya no disponible)". Causa: el nombre se busca en `/products`, que para USER solo trae activos. Workaround: ninguno en el front; una solución es consultar `GET /api/products/{id}` o que el pedido incluya el nombre.

**FE-08 (abierto).** `api.js` usa `localStorage` si `import.meta.env.DEV` y `sessionStorage` en producción. Es una decisión consciente; el `frontend/README.md` aún dice "no `localStorage`". El build de producción (`dist/`) cumple.

**FE-09 (corregido).** `vite.config.js` ya no tiene la IP. Solo queda una línea de comentario en `.env.example`.

**FE-10 (abierto).** Pasos: ADMIN → Usuarios, Pedidos, Notificaciones. Obtenido: Usuarios no muestra el nombre de usuario (login) y Pedidos muestra solo el id del usuario; Notificaciones muestra `ORDER_CREATED` / `ORDER_STATUS_CHANGED` en bruto. Esperado: datos legibles. Impacto cosmético.

### Observaciones (no son defectos del front)

- El correo mezcla asuntos "Pedido #8: recibido" con "Pedido #8: CONFIRMED" (estado en inglés). Es redacción del backend (Notification).
- La interfaz permite que un admin desactive a otro admin, incluido el admin principal; solo se bloquea desactivarse a sí mismo (DEF-01). Es la regla acordada.
- Los productos permiten nombres duplicados (sin validación de unicidad).
- El nombre de producto y de usuario con HTML (`<b>`, `<img onerror>`) se muestra como texto en Productos, Usuarios y en los diálogos de confirmación.

## 3. Seguridad del front

- Token: `sessionStorage` en producción; `localStorage` solo en desarrollo (FE-08). Sin cookies. Se limpia en el 401 y al salir.
- Todas las llamadas son relativas `/api/...`; no hay `http://` ni `/internal` en `src/`.
- Sin secretos en el código ni en `.env.example`.
- Sin inyección de HTML: el nombre `<img src=x onerror=...>` y el producto `<b>Negrita</b>` se muestran como texto en Productos, Usuarios y el diálogo de confirmación, y no se ejecutó ningún script (`window.__xss` sigue sin definir).
- nginx: `X-Content-Type-Options`, `X-Frame-Options DENY`, `Referrer-Policy`, `server_tokens off`. Sin `Content-Security-Policy` (mejora opcional).
- La clave del admin de prueba solo se usó para obtener un token por la API; no se escribió en el código ni en este reporte.

## 4. Docker (revisado, no construido: sin Docker en esta máquina)

- `Dockerfile` en dos etapas (`node:22-alpine` → `nginx:alpine`), `npm ci` con `package-lock.json`, copia `dist/`. `.dockerignore` excluye `node_modules`, `dist` y `.env`.
- `nginx.conf`: `/api/` al `api-gateway:8080` y fallback a `index.html` para la SPA.
- Servicio `frontend` del compose: puerto `3000:80`, `mem_limit: 64m`, `depends_on` con `service_healthy`, `restart: unless-stopped`.
- Riesgo bajo: nginx resuelve `api-gateway` al arrancar; si el Gateway se recrea con otra IP, hay que reiniciar el front.

## 5. Limitaciones de la prueba

- Las pruebas se hicieron con el servidor de desarrollo de Vite, no con el build de nginx de producción (`localStorage` en desarrollo).
- La "caída del backend" se simuló en el navegador (fallo de red y respuesta 502); no se detuvo el Gateway.
- No se probó concurrencia ni carga.

## 6. Veredicto

**APROBADO**, con observaciones. No hay defectos bloqueantes ni altos. El único defecto medio (FE-01) y los bajos FE-02..FE-06 y FE-09 están corregidos y verificados. Quedan abiertos solo FE-07, FE-08 y FE-10, de severidad baja y sin impacto en el flujo. Recomendación: aclarar FE-08 en el README antes de la entrega, y corregir FE-07 y FE-10 si hay tiempo.
