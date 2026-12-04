# Reporte de calidad — Fase 2

Fecha de ejecución: 2026-12-04 (primera pasada y regresión final). Sistema bajo prueba: stack de `docker compose` ya levantado desde
`pedidos-backend` (8 contenedores, todos `healthy`), integrado en `main` (commit `c9c9e90`).
Gateway `http://localhost:8080`, Mailpit `http://localhost:8025`. Plan: `qa/PLAN_DE_PRUEBAS.md`.

## 1. Resumen (regresión final, tras las correcciones DEF-01..04)

Backend en `main` commit `2c64d67`. Resultados de la primera ejecución entre paréntesis.

| Prueba | Ejecutadas | Pasan | Fallan |
|---|---|---|---|
| Newman (52 casos TC + pasos SETUP) | 66 requests / 119 aserciones | 66 / 119 | 0 (antes 61 / 110, 0) |
| REST Assured (`TC-01`..`TC-83`, `TC-85`..`TC-88`) | 87 | 87 | 0 (antes 82 de 83) |
| Manual TC-84 (notification-service detenido; el pedido no falla) | 1 | 1 | 0 |
| Unitarias del backend (`mvnw.cmd -B verify` en la raíz) | 61 | 61 | 0 (antes 56) |
| **Casos TC del plan (88)** | **88** | **88** | **0** |

El E2E con correo pasa: TC-82 y TC-83 verifican en la API de Mailpit un correo al crear el pedido
y uno por cada cambio de estado, dirigido al email del usuario. TC-77/78 confirman notificaciones
`SENT`. TC-23 confirma que 8081–8085 y 5432 no se exponen al host.

Notas de la primera ejecución (no eran defectos del backend): una aserción de TC-49 en Newman fallaba
por un `sort()` lexicográfico de la prueba, y REST Assured 7 requirió agregar `jackson-databind` al `pom` de QA.

## 2. Cobertura (JaCoCo, RNF-08)

| Módulo | Líneas de la capa de servicio | Cobertura servicio | Cobertura total del módulo |
|---|---|---|---|
| auth-service | 39 / 39 | 100 % | 56,6 % |
| user-service | 33 / 33 | 100 % | 69,9 % |
| product-service | 23 / 23 | 100 % | 79,2 % |
| order-service | 38 / 38 | 100 % | 63,8 % |
| notification-service | 42 / 42 | 100 % | 83,1 % |
| api-gateway | sin capa de servicio | n/a | 87,7 % |

`mvnw.cmd -B verify` termina en `BUILD SUCCESS` y el `jacoco:check` (80 % en servicio) se cumple
en todos los módulos con capa de servicio. **RNF-08: cumple.** Reportes en `<módulo>/target/site/jacoco/`.

## 3. Rendimiento de autenticación (RNF-02, < 200 ms)

Medición de la primera ejecución (no repetida tras las correcciones, que no tocan la ruta de login) con `curl` desde el host, 20 llamadas secuenciales por el Gateway:

| Operación | Promedio | Mínimo | Máximo |
|---|---|---|---|
| `POST /api/auth/login` (incluye BCrypt) | 66,8 ms | 64,6 ms | 75,8 ms |
| `GET /api/products` (ruta protegida: validación JWT en el Gateway) | 8,4 ms | 6,8 ms | 11,8 ms |

**RNF-02: cumple** con holgura (máximo 75,8 ms). Es una medición simple, sin carga concurrente.

## 4. Recursos (restricciones de despliegue)

`docker stats` en reposo: gateway 180 MiB, order 224, auth 220, user 218, product 202,
notification 198, postgres 96, mailpit 27 → **≈ 1,36 GiB en total**, bajo el objetivo de 2,5 GB.

## 5. Defectos

| ID | Severidad | Título | Corrección | Estado |
|---|---|---|---|---|
| [DEF-01](defectos/DEF-01.md) | Alta | El ADMIN puede desactivarse a sí mismo y deja el sistema sin administrador | `c6f8b26` | **Cerrado** 2026-12-04 (TC-85) |
| [DEF-04](defectos/DEF-04.md) | Media | Usuario desactivado con token previo puede crear pedidos | `8e9ec5c` | **Cerrado** 2026-12-04 (TC-88); limitación residual aceptada, ver sección 7 |
| [DEF-02](defectos/DEF-02.md) | Baja | `?all=true` de un USER responde 403 en vez de ignorarse | `7dcbb33` | **Cerrado** 2026-12-04 (TC-48) |
| [DEF-03](defectos/DEF-03.md) | Baja | Los 404/401 del Gateway no usan el formato de error único | `95b9254` | **Cerrado** 2026-12-04 (TC-86, TC-87) |

Abiertos: 0. Criterio de aceptación del plan (0 críticos o altos abiertos): **se cumple**.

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

## 7. Limitaciones conocidas

- **Token vigente hasta 1 h tras desactivar un usuario (DEF-04, aceptada).** El JWT no tiene estado:
  las lecturas y demás operaciones con un token emitido antes de la desactivación siguen siendo
  válidas hasta que expira (máximo 1 h). Solo crear pedidos se bloquea de inmediato (403), porque
  Order consulta el estado del usuario en User Service. Mitigación fuera de alcance: lista de
  revocación o tokens de vida corta con refresh.
- RNF-02 se midió sin carga concurrente.
- No se ejecutaron TC-M2, TC-M3, TC-M5, TC-M6 y TC-M7 (ver sección 6).

## 7. Cómo repetir

```powershell
$env:ADMIN_USERNAME='admin'; $env:ADMIN_PASSWORD='<la del .env>'
.\qa\postman\run-newman.ps1
cd qa\api-tests; .\mvnw.cmd test        # usar PowerShell: en el shell de Bash del agente Java falló por loopback
.\mvnw.cmd -B verify                    # en la raíz: unitarias + JaCoCo
```
