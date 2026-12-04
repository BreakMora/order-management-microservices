# DEF-03 — Los 404 generados por el Gateway no usan el formato de error único

- **Severidad:** Baja
- **Componente:** api-gateway
- **Requerimientos:** RNF-07 · sección "Errores (formato único)" del contrato
- **Estado:** Cerrado (2026-12-04). Corrección en el commit `95b9254`; integrada en `main` (`2c64d67`).
- **Verificación:** TC-86 y TC-87: 404 y 401 del Gateway con timestamp, status, error, message y path.

## Pasos
1. `GET http://localhost:8080/internal/users/1` (o `/api/nada` con token válido).

## Esperado
Cuerpo `{timestamp, status, error, message, path}`, igual que el resto de las respuestas.

## Obtenido
`{"timestamp":"...","path":"/internal/users/1","status":404,"error":"Not Found","requestId":"d33bdae9-412"}`:
no trae `message` y agrega `requestId` (formato por defecto de Spring Boot). El código de estado
(404) sí es el decidido en A-01.

## Notas
Las pruebas TC-18..TC-22 validan solo el código 404, no el cuerpo. Efecto cosmético.
