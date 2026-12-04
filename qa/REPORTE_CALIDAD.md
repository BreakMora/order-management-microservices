# Reporte de calidad — Fase 2

Fecha de ejecución: 2026-12-04. Sistema bajo prueba: stack de `docker compose` ya levantado desde
`pedidos-backend` (8 contenedores, todos `healthy`), integrado en `main` (commit `c9c9e90`).
Gateway `http://localhost:8080`, Mailpit `http://localhost:8025`. Plan: `qa/PLAN_DE_PRUEBAS.md`.

## 1. Resumen

| Prueba | Ejecutadas | Pasan | Fallan |
|---|---|---|---|
| Newman (colección, 48 casos TC + 13 pasos SETUP) | 61 requests / 110 aserciones | 61 / 110 | 0 |
| REST Assured (`TC-01`..`TC-83`) | 83 | 82 | 1 (TC-48 → DEF-02) |
| Manual TC-84 (notification-service detenido; el pedido no falla) | 1 | 1 | 0 |
| Unitarias del backend (`mvnw.cmd verify` en la raíz) | 56 | 56 | 0 |
| **Casos TC del plan (84)** | **84** | **83** | **1** |

El E2E con correo pasó: TC-82 y TC-83 verifican en la API de Mailpit exactamente un correo al
crear el pedido y uno por cada cambio de estado, dirigido al email del usuario. TC-77/78 confirman
notificaciones `SENT` en Notification. TC-23 confirma que 8081–8085 y 5432 no se exponen al host.

Nota de la ejecución: el primer intento de Newman tuvo una aserción fallida de TC-49 por un error
de la propia prueba (orden de un arreglo con `sort()` lexicográfico); se corrigió y no es un
defecto del backend. Las pruebas REST Assured necesitaron agregar `jackson-databind` al `pom` de QA
(REST Assured 7 ya no lo trae). Tampoco es defecto del backend.

## 2. Cobertura (JaCoCo, RNF-08)

| Módulo | Líneas de la capa de servicio | Cobertura servicio | Cobertura total del módulo |
|---|---|---|---|
| auth-service | 39 / 39 | 100 % | 56,6 % |
| user-service | 32 / 32 | 100 % | 69,4 % |
| product-service | 23 / 23 | 100 % | 79,2 % |
| order-service | 35 / 35 | 100 % | 69,3 % |
| notification-service | 42 / 42 | 100 % | 83,1 % |
| api-gateway | sin capa de servicio | n/a | 87,8 % |

`mvnw.cmd -B verify` terminó en `BUILD SUCCESS` y el `jacoco:check` (80 % en servicio) se cumplió
en todos los módulos con capa de servicio. **RNF-08: cumple.** Los reportes HTML están en
`<módulo>/target/site/jacoco/`.

## 3. Rendimiento de autenticación (RNF-02, < 200 ms)

Medición con `curl` desde el host, 20 llamadas secuenciales por el Gateway:

| Operación | Promedio | Mínimo | Máximo |
|---|---|---|---|
| `POST /api/auth/login` (incluye BCrypt) | 66,8 ms | 64,6 ms | 75,8 ms |
| `GET /api/products` (ruta protegida: validación JWT en el Gateway) | 8,4 ms | 6,8 ms | 11,8 ms |

**RNF-02: cumple** con holgura (máximo 75,8 ms). Es una medición simple, sin carga concurrente.

## 4. Recursos (restricciones de despliegue)

`docker stats` en reposo: gateway 180 MiB, order 224, auth 220, user 218, product 202,
notification 198, postgres 96, mailpit 27 → **≈ 1,36 GiB en total**, bajo el objetivo de 2,5 GB.

## 5. Defectos

| ID | Severidad | Título | Estado |
|---|---|---|---|
| [DEF-01](defectos/DEF-01.md) | Alta | El ADMIN puede desactivarse a sí mismo y deja el sistema sin administrador | Abierto |
| [DEF-04](defectos/DEF-04.md) | Media | Un usuario desactivado conserva un token válido hasta que expira (puede crear pedidos) | Abierto, a decidir |
| [DEF-02](defectos/DEF-02.md) | Baja | `?all=true` de un USER responde 403 en vez de ignorarse (decisión A-05) | Abierto |
| [DEF-03](defectos/DEF-03.md) | Baja | Los 404 del Gateway no usan el formato de error único | Abierto |

Por severidad: Crítica 0 · Alta 1 · Media 1 · Baja 2. Criterio de aceptación del plan (0 críticos o
altos abiertos): **no se cumple por DEF-01** hasta que se corrija.

## 6. Observaciones y riesgos

- **Incidente de QA:** al explorar, QA desactivó por accidente al admin (DEF-01) en el stack
  compartido; se restauró con SQL (`active=true` en `auth_db.credentials` y `user_db.users`, id 1).
  No quedó otro estado alterado; los datos de prueba (usuarios `qa*`, productos y pedidos) siguen en la BD.
- **Sin cubrir en esta ejecución:** TC-M2 (reinicio con volumen), TC-M3, TC-M5 (FK entre bases),
  TC-M6 (Swagger), TC-M7; solo se verificó que `/actuator/env` y `/swagger-ui.html` responden 404
  por el Gateway. Nota: Swagger por servicio no se ejecutó por estar los servicios en red interna.
- Tolerancia a fallos de Notification (TC-84): el pedido responde 201 con el servicio caído.
  No se verificó el registro `FAILED` en notificaciones porque no hay forma de forzar un fallo SMTP
  sin tocar el stack.
- Propuesta: añadir a la suite un TC para DEF-01 (admin no se desactiva) y otro para DEF-04 una vez
  decidido el comportamiento esperado.

## 7. Cómo repetir

```powershell
$env:ADMIN_USERNAME='admin'; $env:ADMIN_PASSWORD='<la del .env>'
.\qa\postman\run-newman.ps1
cd qa\api-tests; .\mvnw.cmd test        # usar PowerShell: en el shell de Bash del agente Java falló por loopback
.\mvnw.cmd -B verify                    # en la raíz: unitarias + JaCoCo
```
