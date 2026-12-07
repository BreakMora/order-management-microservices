# Reporte QA Frontend — Ronda 3 (rediseño v2)

- **Objetivo:** frontend v2 (`feature/frontend-v2`, commits c4b222e..b509b11), build de producción en `http://192.168.0.5:3000`.
- **Método:** Playwright (Chrome instalado) contra el despliegue real + API del gateway para contrastar cifras. Vistas de escritorio (1440×900) y móvil (375×812).
- **Credenciales:** la cuenta `qa_admin` se usó con autorización expresa de Edgar; no se copia ninguna clave en este reporte. Usuario USER de prueba: `qafe1`.

## Veredicto: **APROBADO**

No hay defectos bloqueantes, altos ni medios. Hay 3 defectos **bajos** (cosméticos/accesibilidad) que no impiden la presentación.

## Defectos

| ID | Sev. | Categoría | Resumen |
|---|---|---|---|
| FE-201 | baja | GUI | Desbordamiento horizontal de ~3 px en el catálogo a 375 px |
| FE-202 | baja | GUI (accesibilidad) | Botones de navegación en móvil solo con icono, sin nombre accesible |
| FE-203 | baja | GUI | En la línea de tiempo, el estado Entregado se pinta como "actual" (paso 4 numerado) y no como completado |

### FE-201 — Desbordamiento horizontal en catálogo móvil
- **Pasos:** iniciar sesión como USER, viewport 375 px, abrir Catálogo.
- **Esperado:** sin scroll horizontal.
- **Obtenido:** `scrollWidth - clientWidth = 3 px`; el buscador sobrepasa el borde derecho. Otras vistas: 0 px.
- **Alternativa:** ninguna necesaria; efecto apenas visible.

### FE-202 — Navegación móvil sin etiquetas
- **Pasos:** viewport 375 px, inspeccionar `header nav button`.
- **Esperado:** `aria-label` o `title` en cada botón de icono.
- **Obtenido:** los botones de navegación no tienen texto, `aria-label` ni `title` (solo el carrito y "Salir" están etiquetados).
- **Alternativa:** en escritorio los textos sí aparecen.

### FE-203 — Timeline: Entregado como paso "actual"
- **Pasos:** abrir el detalle de un pedido en estado Entregado (p. ej. #18).
- **Esperado:** los 4 pasos completados (check).
- **Obtenido:** el último paso aparece resaltado como actual con el número 4.
- **Alternativa:** el texto del estado (Entregado, verde) es correcto en la fila.

## Cobertura y resultados

| Prioridad | Prueba | Resultado |
|---|---|---|
| 1 Regresión R1/R2 | USER no ve pestañas de admin; backend responde 403 a endpoints de admin | OK |
| | Token borrado/inválido → login con "Tu sesión expiró" | OK |
| | Token solo en `sessionStorage` (`localStorage` vacío) | OK |
| | Validaciones de perfil (correo duplicado: "El correo ya está registrado"; teléfono con `maxlength`) | OK |
| | Solo se ofrecen transiciones válidas; cancelar pide confirmación | OK |
| | Lista desactualizada → 409 con mensaje legible | OK |
| | Notificaciones "Pedido creado" y "Cambio de estado" | OK |
| | Correos en Mailpit para pedidos #18–#20 (recibido, CONFIRMED, SHIPPED, DELIVERED, CANCELLED) | OK |
| 2 Carrito | Agregar, cambiar cantidad, quitar, vaciar, carrito vacío (ilustración), cantidad negativa quita el ítem | OK |
| | Confirmar pedido; doble clic en "Confirmar" crea **un solo** pedido | OK |
| 3 Sin emojis | Barrido de nodos de texto, `title`, `aria-label`, `placeholder`, `alt` en todas las vistas USER y ADMIN, escritorio y móvil | OK (0 emojis) |
| | Iconos e imágenes SVG de productos se renderizan | OK |
| 4 Dashboard admin | Productos activos, pedidos totales, usuarios activos, ventas sin cancelados, notificaciones enviadas/fallidas y pedidos por estado coinciden exactamente con la API | OK |
| 5 Timeline | Creado→Confirmado→Enviado y Cancelado ("Pedido cancelado") | OK (salvo FE-203) |
| 6 Móvil 375 px | Todas las vistas USER/ADMIN sin desborde, salvo FE-201; tablas se convierten en tarjetas legibles | OK con FE-201/202 |

## Observaciones (no son defectos del frontend)

- Los asuntos de los correos mezclan idiomas ("Pedido #20: recibido" vs. "Pedido #20: CONFIRMED"): el backend usa el enum en inglés. Heredado, ya conocido.
- FE-10b (R1) sigue vigente: la tabla de Usuarios no muestra el username porque `GET /api/users` no lo devuelve.
- No se verificó en profundidad el alta/edición/desactivación de productos y la vista Usuarios en v2 (solo barrido de emojis y carga correcta); tampoco tabletas.

## Datos de prueba que quedan en la VM
Pedidos #17–#20, usuario `qafe1` (teléfono con 30 nueves) y la cuenta `qa_admin` (a borrar tras la presentación).
