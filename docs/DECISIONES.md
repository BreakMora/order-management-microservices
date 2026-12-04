# Decisiones técnicas

Fuente de requerimientos: Tarea #2 (RF-01..RF-10, RNF-01..RNF-10, CU-01..CU-08,
RN-01..RN-10 y el modelo de datos de la sección 7). No se agrega nada fuera de ese
alcance sin aprobación del dueño del proyecto (Edgar).

## Entrega y plazos

- Entrega del proyecto: 4 días desde el 2026-12-03.
- Este sistema se desplegará después dentro del semestral de Administración de
  Sistemas Operativos: **Proxmox VE (anidado en VirtualBox/VMware) → VM Ubuntu
  Server 24.04 → Docker**. La sustentación de ese semestral es el 9 de diciembre.

## Stack

| Tema | Decisión |
|---|---|
| Lenguaje | Java, bytecode `release 21`. Se compila con el JDK 25 LTS de la máquina mediante Maven Toolchains |
| Framework | Spring Boot 3.x y Spring Cloud Gateway. **Verificar las versiones compatibles en Maven Central** antes de fijarlas |
| Build | Repo Maven multi-módulo con Maven Wrapper (`mvnw`), un módulo por servicio y un módulo `common` mínimo si hace falta |
| Seguridad | JWT con HMAC emitido por Auth; el Gateway lo valida una sola vez. Contraseñas con BCrypt. Roles `ADMIN` y `USER` |
| Base de datos | **Un solo contenedor PostgreSQL con 5 bases separadas** (`auth_db`, `user_db`, `product_db`, `order_db`, `notification_db`), cada una con su propio usuario. Tablas creadas con Flyway. Sin claves foráneas entre bases (RN-10) |
| Comunicación | REST síncrono. Order consulta a Product para validar el producto y copiar el precio en `unit_price`. Order avisa a Notification con una llamada asíncrona: si el correo falla, el pedido no falla |
| SMTP | Mailpit en el compose: los correos se ven por la web, sin internet ni credenciales |
| Documentación API | springdoc / Swagger UI por servicio |
| Pruebas | JUnit 5 + Mockito (unitarias), JaCoCo (80% sobre la capa de servicio, RNF-08), REST Assured y una colección Postman/Newman (API, contra el compose) |

## Estados del pedido

`CREATED → CONFIRMED → SHIPPED → DELIVERED`, y `CANCELLED` desde `CREATED` o
`CONFIRMED`. Solo `ADMIN` cambia el estado (RN-06). Se notifica al crear el pedido y en
cada cambio de estado (RN-07).

## Restricciones por el despliegue en Proxmox (VM con poca RAM)

1. **Memoria**: cada JVM con tope (`-XX:MaxRAMPercentage` o `-Xmx256m`) y `mem_limit`
   en el compose. Objetivo: todo el sistema en menos de 2.5 GB. La VM Ubuntu Server
   necesita al menos 4 GB.
2. **Imágenes**: base `eclipse-temurin` JRE (no JDK). El `Dockerfile` solo copia el
   jar ya compilado. Compilar Maven dentro de la VM anidada es lento y requiere
   internet.
3. **Puertos expuestos**: solo el Gateway (`8080`) y Mailpit web (`8025`). Postgres y
   los servicios quedan en la red interna del compose.
4. **Persistencia**: volumen con nombre para Postgres. Sobrevive a borrar y recrear
   contenedores, igual que pide la Fase 2 del semestral.
5. **Reinicio**: `restart: unless-stopped` en todos los servicios y `healthcheck` en
   Postgres, más `depends_on: condition: service_healthy`. Tras reiniciar la VM o tras
   una migración o failover de HA, todo vuelve a levantar solo.
6. **Sin internet**: nada en tiempo de ejecución depende de servicios externos.
7. **Configuración**: por variables de entorno, con un `.env.example` versionado. El
   `.env` real no se sube.
8. **Puerto 80**: queda libre para la página web de integrantes que pide la Fase 2 del
   semestral (contenedor nginx aparte). No se mezcla con este compose.

## Frontend (etapa posterior)

| Tema | Decisión |
|---|---|
| Ubicación | Carpeta `frontend/` en la raíz de este mismo repo (monorepo). Framework libre |
| Conexión con la API | Mismo origen: el front llama a rutas relativas `/api/...`. En desarrollo, proxy del servidor de desarrollo hacia `localhost:8080`; en Docker, nginx reenvía `/api/` a `api-gateway:8080` (`frontend/nginx.conf`). **Sin CORS en el Gateway** |
| Despliegue | Contenedor `nginx:alpine` con el build estático, `mem_limit: 64m`, puerto **3000** del host (el 80 sigue libre para el semestral) |
| Token | En memoria o `sessionStorage`, enviado como `Authorization: Bearer`. Un 401 regresa al login |

Detalle y ejemplos en [`frontend/README.md`](../frontend/README.md).

## Fuera de alcance

Eureka/service discovery (se usa el DNS de Docker), config server, Kubernetes,
mensajería (Kafka/RabbitMQ), refresh tokens, pagos, facturación e inventario.
