# Cómo trabajar en este repo

Guía corta para el equipo. Si algo no está claro, pregúntale a Edgar antes de
improvisar.

## 1. Preparar tu máquina (una sola vez)

1. Instala **Git**, **Docker Desktop** (o Docker Engine con Compose v2 en Linux) y un
   **JDK 21 o superior** (por ejemplo Temurin 21 o 25). No hace falta instalar Maven.
2. Clona el repo:

   ```bash
   git clone https://github.com/BreakMora/order-management-microservices.git
   cd order-management-microservices
   ```

3. Crea tu archivo de configuración local a partir del ejemplo y **cambia los valores**
   (el `.env` nunca se sube):

   ```bash
   cp .env.example .env          # Windows PowerShell: Copy-Item .env.example .env
   ```

   `JWT_SECRET` debe tener al menos 32 caracteres.

## 2. Compilar y levantar el sistema

```bash
./mvnw -DskipTests package      # Windows: .\mvnw.cmd -DskipTests package
docker compose up -d --build
docker compose ps               # todos deben quedar "healthy" (1–2 min)
```

- API (Gateway): <http://localhost:8080>
- Correos de prueba (Mailpit): <http://localhost:8025>
- Detener: `docker compose down` · borrar también los datos: `docker compose down -v`

El README tiene una prueba rápida con curl (login, crear producto y pedido).

## 3. Flujo de trabajo con ramas

`main` está protegida: nadie (ni Edgar) sube cambios directo a `main`.

1. Actualiza `main` y crea tu rama:

   ```bash
   git switch main
   git pull
   git switch -c feature/<lo-que-haces>     # ej. feature/frontend-login
   ```

   Prefijos: `feature/` (algo nuevo), `fix/` (corrección), `docs/` (documentación),
   `qa/` (pruebas).
2. Haz commits pequeños con mensajes en español que digan qué cambió.
3. Antes de subir, corre las pruebas:

   ```bash
   ./mvnw verify                 # Windows: .\mvnw.cmd verify
   ```

4. Sube tu rama y abre un Pull Request hacia `main`:

   ```bash
   git push -u origin feature/<lo-que-haces>
   ```

   GitHub te muestra el enlace para crear el PR. Llena la plantilla.
5. El CI (GitHub Actions) compila y corre las pruebas. Con el CI en verde y la
   aprobación de Edgar, se hace el merge.
6. Si `main` avanzó mientras trabajabas: `git switch main && git pull`, vuelve a tu
   rama y `git merge main`.

## 4. Dónde va cada cosa

| Carpeta | Contenido |
|---|---|
| `auth-service/`, `user-service/`, `product-service/`, `order-service/`, `notification-service/` | Microservicios (Spring Boot) |
| `api-gateway/` | Punto de entrada único (puerto 8080) |
| `common/` | Formato de error y utilidades compartidas |
| `docs/` | Requerimientos, decisiones y contrato de la API |
| `qa/` | Plan de pruebas, colección Newman y pruebas REST Assured |
| `frontend/` | **Todo el frontend** (cualquier framework). Lee primero [`frontend/README.md`](frontend/README.md) |

### Frontend

- Todo el código del front va dentro de `frontend/`, con su propio `package.json`. No se
  crean carpetas de front en otro lugar ni otro repositorio.
- El front llama siempre a rutas relativas `/api/...`, nunca a `http://localhost:8080`.
  En desarrollo, el proxy del servidor de desarrollo reenvía `/api` al Gateway; en Docker,
  lo hace el `frontend/nginx.conf`. El Gateway no tiene CORS a propósito.
- En Docker el front se publica en el puerto **3000** del host.
- Endpoints, roles y códigos de error: `docs/CONTRATO_API.md`.
- Ramas del front con el prefijo `feature/frontend-…` (ej. `feature/frontend-login`).

## 5. Reglas de seguridad (el repo es público)

- **Nunca** subas `.env`, contraseñas, tokens, llaves, cédulas ni datos personales.
  Si por error subes un secreto, avisa de inmediato: hay que cambiarlo, porque
  borrarlo del repo no basta.
- No cambies el contrato de la API sin actualizar `docs/CONTRATO_API.md` en el mismo PR.
- No subas archivos generados (`target/`, `node_modules/`, reportes): ya están en
  `.gitignore`.
