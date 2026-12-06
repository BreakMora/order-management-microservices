# Reporte QA del frontend React — Ronda 1 (PARCIAL)

Fecha: 2026-12-06. Código probado: rama `feature/frontend-react`, commits `6a2033c` y `fb4c210`
(Vite en `http://localhost:5174`, proxy a la VM 103, navegador integrado). Backend en la VM 103.

**Estado de la ronda:** el bloque de USER, el de errores y casos borde, el de seguridad del front y la
revisión de Docker están hechos. **El bloque de ADMIN no se ejecutó**: QA no tiene la clave del admin y
no la usa sin confirmación del dueño en el chat (ver sección 5).

## 1. Cobertura

| Área | Estado |
|---|---|
| Registro → login → catálogo → pedido → mis pedidos con detalle (USER) | Probado, OK |
| Roles USER: el backend niega con 403 usuarios, crear producto, cambiar estado, notificaciones, pedido ajeno | Probado por API con el token del front, OK |
| Pestañas por rol (USER no ve las de ADMIN); no hay rutas por URL, solo pestañas | Revisado, OK |
| 400 (teléfono largo), 409 (correo duplicado), 401 (token inválido → login con aviso), 404/403 | Probado, se muestra el `message` |
| Cantidad 0 / negativa / > 999 | Se acota en el cliente (0 y 999); el backend ya está cubierto por la suite de API |
| Backend caído (red) y respuesta 502 | "No se pudo conectar con el servidor" / "Error 502" |
| `notification-service` detenido | Pedido #7 creado (201) sin correo, como se espera |
| Responsividad (375 px): sin desbordamiento horizontal | OK, con observación FE-05 |
| Token, rutas `/api` relativas, HTML inyectado | Ver sección 3 |
| `Dockerfile`, `nginx.conf`, servicio `frontend` del compose | Revisado, sin construir |
| **ADMIN:** productos, usuarios, estados, notificaciones, Mailpit, XSS en tablas, pedido con varios ítems, producto desactivado | **PENDIENTE** |

## 2. Defectos

| ID | Severidad | Categoría | Título |
|---|---|---|---|
| FE-01 | Media | status | Con el token borrado, la app no vuelve al login |
| FE-02 | Baja | excepción | Dos envíos en el mismo instante crean dos pedidos |
| FE-03 | Baja | GUI | Escape no cierra los modales |
| FE-04 | Baja | GUI | Estados del pedido en inglés en una interfaz en español |
| FE-05 | Baja | GUI | En móvil el menú se apila en vertical y ocupa mucho alto |
| FE-06 | Baja | GUI | Mensajes de validación con nombre de campo técnico |
| FE-07 | Baja | GUI | Producto desactivado se ve como "Producto #N" en el detalle de un USER (por código, sin verificar en ejecución) |
| FE-08 | Baja | seguridad | En desarrollo el token va en `localStorage`; el README lo prohíbe |
| FE-09 | Baja | seguridad | Dirección IP de la VM fija en `vite.config.js` y `.env.example` |

### FE-01 — Token borrado: no vuelve al login (Media, status)
- **Pasos:** iniciar sesión como USER; borrar `token` del almacenamiento del navegador; pulsar cualquier pestaña (p. ej. "Mis pedidos").
- **Esperado:** el 401 devuelve al login con aviso (README: "si una respuesta es 401, borra el token y vuelve al login").
- **Obtenido:** queda el menú y un cuadro rojo "Falta el token de acceso". Con token inválido o vencido sí vuelve al login.
- **Causa:** `api.js` solo dispara `onUnauthorized` si había token (`res.status === 401 && token`), para no confundir el login fallido.
- **Workaround:** pulsar "Salir". Arreglo: tratar el 401 como sesión expirada en toda ruta distinta de `/auth/login`.

### FE-02 — Doble envío en el mismo instante (Baja, excepción)
- **Pasos:** en "Nuevo pedido" con cantidad 2, ejecutar dos `click()` seguidos en el mismo instante sobre "Crear pedido".
- **Esperado:** un solo pedido. **Obtenido:** dos pedidos (#4 y #5).
- **Nota:** un doble clic real del usuario creó un solo pedido (#6): el botón se deshabilita a tiempo. Solo afecta clics casi simultáneos. Arreglo: un bloqueo con `useRef` además de `busy`.

### FE-03 — Escape no cierra los modales (Baja, GUI)
- **Pasos:** abrir "Detalle" de un pedido y pulsar Escape. **Esperado:** se cierra. **Obtenido:** sigue abierto; solo cierran "Cerrar" o el clic fuera.

### FE-04 — Estados en inglés (Baja, GUI)
- Las insignias muestran `CREATED`, `CONFIRMED`, etc. y el resto de la interfaz está en español. Esperado: etiquetas en español (Creado, Confirmado…).

### FE-05 — Menú móvil (Baja, GUI)
- **Pasos:** ancho 375 px. **Obtenido:** las cuatro pestañas se apilan en vertical junto a la marca, ocupando unos 100 px de alto. Sin desbordamiento horizontal. Esperado: fila con scroll o menú compacto.

### FE-06 — Mensajes con nombre de campo técnico (Baja, GUI)
- **Pasos:** Mi perfil → teléfono de 100 dígitos → Guardar. **Obtenido:** `phone: el tamaño debe estar entre 0 y 30`. Esperado: "Teléfono: máximo 30 caracteres" (o límite en el input con `maxLength`).

### FE-07 — "Producto #N" para productos desactivados (Baja, GUI, no verificado)
- `Orders.jsx` resuelve el nombre con `/products` (solo activos para USER). Un pedido antiguo con un producto ya desactivado mostraría "Producto #N". Pendiente de confirmar con el admin desactivando un producto.

### FE-08 — `localStorage` en desarrollo (Baja, seguridad)
- `api.js` (commit `fb4c210`) usa `localStorage` si `import.meta.env.DEV`, y `sessionStorage` en producción. Es una decisión de la supervisora; el README sigue diciendo "no `localStorage`". Actualizar el README o aclararlo. El build de producción queda conforme.

### FE-09 — IP fija (Baja, seguridad)
- `vite.config.js` usa `http://192.168.0.5:8080` por defecto y `.env.example` la repite. README: "nunca escribas un host fijo". Solo afecta desarrollo; sugerir `http://localhost:8080` por defecto.

## 3. Seguridad del front

- Token: `sessionStorage` (producción) / `localStorage` solo en dev (FE-08). Sin cookies. OK.
- Todas las llamadas son relativas `/api/...`; no hay `http://` ni `/internal` en `src/`. OK.
- Sin secretos en el código (`grep` de `src/`, `.env.example` solo con la URL del proxy). OK.
- Sin `innerHTML` ni `dangerouslySetInnerHTML`; React escapa el texto. **Falta** verificarlo en pantalla con el nombre `<img src=x onerror=...>` en la tabla de usuarios del ADMIN (el usuario `xs…` ya está registrado con ese nombre).
- nginx: `X-Content-Type-Options`, `X-Frame-Options DENY`, `Referrer-Policy`, `server_tokens off`. Sin `Content-Security-Policy` (mejora opcional).

## 4. Docker

- `Dockerfile` de dos etapas (`node:22-alpine` → `nginx:alpine`), `npm ci` con `package-lock.json`, copia `dist/`. `.dockerignore` excluye `node_modules`, `dist`, `.env`: correcto.
- `nginx.conf`: `/api/` al `api-gateway:8080`, y fallback a `index.html` para la SPA. Correcto.
- Servicio `frontend` del compose: puerto `3000:80`, `mem_limit: 64m`, `depends_on` con `service_healthy`, `restart: unless-stopped`. Coincide con las restricciones de la VM. No se pudo construir aquí (sin Docker).
- Observación: `proxy_pass http://api-gateway:8080;` resuelve el DNS al arrancar nginx; si el Gateway se recrea con otra IP habría que reiniciar el front. Riesgo bajo.

## 5. Pendiente y bloqueo

El bloque de ADMIN no se ejecutó. La instrucción del dueño era no escribir ni buscar la clave del admin; el cambio llegó solo por mensajes de otra sesión. QA lo ejecutará cuando Edgar lo confirme en el chat o inicie sesión como admin en `http://localhost:5174`.

## 6. Veredicto (provisional)

**NO APROBADO (provisional).** No hay bloqueantes ni defectos altos en lo probado, y el flujo de USER funciona de punta a punta. Se mantiene "no aprobado" por dos razones: FE-01 incumple una regla explícita del README, y el rol ADMIN (productos, estados, notificaciones, XSS) no se ha probado. Con FE-01 corregido y el bloque de ADMIN sin hallazgos altos, la recomendación pasaría a **aprobado**.
