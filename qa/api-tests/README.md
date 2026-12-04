# Pruebas de API (REST Assured + JUnit 5)

Proyecto Maven independiente (no es módulo del repo del backend). Cubre `TC-01`..`TC-88` (sin TC-84, manual)
de `qa/PLAN_DE_PRUEBAS.md` (cada `@DisplayName` lleva su ID). Compila con el JDK 25 por
Maven Toolchains (`maven-toolchains-plugin`, `release 21`), igual que el backend.
Versiones verificadas en Maven Central: REST Assured 7.0.0 (+ json-path y jackson-databind 2.23.0, que ya no vienen incluidos), JUnit 5.14.5, Surefire 3.6.1,
compiler plugin 3.16.0, toolchains plugin 3.3.0, Maven 3.9.16 (wrapper).

## Configuración (variables de entorno o `-D`)

| Variable | Defecto | Uso |
|---|---|---|
| `BASE_URL` | `http://localhost:8080` | Gateway |
| `MAILPIT_URL` | `http://localhost:8025` | API de Mailpit (TC-82/83) |
| `ADMIN_USERNAME`, `ADMIN_PASSWORD` | — (obligatorias) | Admin inicial del `.env` |
| `MISSING_ID` | `999999999` | Id que no existe |

## Ejecutar

```powershell
$env:ADMIN_USERNAME='admin'; $env:ADMIN_PASSWORD='<la del .env>'
.\mvnw.cmd test                         # todo
.\mvnw.cmd test -Dtest=OrdersTest       # una clase
.\mvnw.cmd test-compile                 # solo compilar (no requiere servidor)
```

Informe: `target/surefire-reports/`. Sin servidor todas las pruebas fallan por conexión rechazada.
Cada clase crea sus propios usuarios y productos (nombres únicos), por lo que se puede repetir sin limpiar la BD.
