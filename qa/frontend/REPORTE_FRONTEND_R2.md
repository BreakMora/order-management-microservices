# Reporte QA del frontend React — Ronda 2 (build de producción)

Fecha: 2026-12-06. Sistema probado: despliegue en la VM 103, `http://192.168.0.5:3000` (nginx con `/api`
hacia el Gateway), rama `feature/frontend-react` hasta `f1a1f21` (incluye FE-07, FE-08 y FE-10). Navegador
integrado. El ADMIN usó la cuenta de prueba `qa_admin` (autorizada por Edgar); sus credenciales no figuran aquí.
No se pudo comprobar qué commit exacto tiene la imagen desplegada; el comportamiento coincide con `f1a1f21`.

## 1. Verificación de defectos de la ronda 1

| ID | Resultado | Evidencia en :3000 |
|---|---|---|
| FE-07 | **Cerrado** | USER → Mis pedidos → Detalle del pedido #8 (con el producto #2 desactivado): muestra "QA Mouse", ya no "Producto #2" |
| FE-08 | **Cerrado** | El build de producción guarda el token solo en `sessionStorage` (`localStorage` vacío); el README lo aclara (dev: `localStorage`; producción: `sessionStorage`) |
| FE-10 | **Parcial** (ver FE-10b) | Pedidos (ADMIN) muestra el nombre del usuario ("QA Front Uno") en lugar del id; Notificaciones muestra "Pedido creado" / "Cambio de estado" en lugar de `ORDER_*` |

### FE-10b (nuevo, Baja, GUI/contrato) — la tabla de usuarios sigue sin mostrar el login
- **Pasos:** ADMIN → Usuarios. **Esperado:** columna con el nombre de usuario (login). **Obtenido:** no aparece.
- **Causa:** el front solo agrega la columna si la API trae `username`, y `GET /api/users` devuelve `id, name, email, phone, active, createdAt` (el username vive en Auth, no en User). Es un cambio de contrato, no un error del front.
- **Workaround:** identificar al usuario por nombre y correo. Cualquier cambio de contrato debe acordarse con la supervisora.

## 2. Smoke test del build de producción (cierra "Docker no construido" del R1)

| Paso | Resultado |
|---|---|
| nginx sirve el front (200), SPA, `/api/products` sin token → 401 por el Gateway | OK |
| Cabeceras: `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Server: nginx` sin versión | OK |
| Login USER por la interfaz | OK; token en `sessionStorage` (clave `token`); `localStorage` vacío |
| Menú de USER: Catálogo / Nuevo pedido / Mis pedidos / Mi perfil | OK |
| Pedido con varios ítems por la interfaz (Teclado ×1 + QA Monitor ×2 = $445.48) | OK, pedido #13 creado, total correcto |
| Sesión ADMIN (token en `sessionStorage`); menú: Productos / Pedidos / Usuarios / Notificaciones | OK |
| ADMIN cambia el estado del #13: Confirmar → Enviar (acciones válidas en cada paso) | OK |
| Notificaciones del pedido #13: creación, Confirmado y Enviado, todas `SENT` | OK |
| Mailpit: "Pedido #13: recibido", "CONFIRMED" y "SHIPPED" para el usuario | OK (un correo por evento) |
| Rutas relativas `/api` resueltas por nginx (no hay CORS ni host fijo) | OK |

## 3. Observaciones

- El asunto de los correos mezcla español ("recibido") con el estado en inglés ("CONFIRMED"): redacción del backend, ya señalada en la ronda 1.
- Al terminar se limpió el almacenamiento del navegador. Los datos de prueba (pedidos #12 y #13, usuario `qafe1`, productos QA) siguen en la VM.

## 4. Veredicto

**APROBADO.** El build de producción desplegado funciona de punta a punta (USER, ADMIN, pedido, estados, notificaciones
y correo) y guarda el token en `sessionStorage`. FE-07 y FE-08 están cerrados; FE-10 quedó cerrado en lo que depende del front
y deja una observación baja (FE-10b) que requiere cambiar el contrato. Sin defectos abiertos de severidad media o superior.
