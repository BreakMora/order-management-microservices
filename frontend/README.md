# Frontend

Aquí va **todo** el código del frontend. Nada del front fuera de esta carpeta y nada del
backend dentro de ella. El framework (React, Angular, Vue…) lo elige quien lo desarrolle.

## Cómo se conecta con el backend

El front se publica en el **mismo origen** que la API: el navegador solo habla con un
servidor y no hay problemas de CORS. El Gateway **no** tiene CORS habilitado a propósito.

```
Navegador ──► http://<servidor>:3000
                 ├── /          → archivos del front (nginx)
                 └── /api/**    → nginx lo reenvía a api-gateway:8080 (red interna)
```

- **En el código:** llama siempre a rutas relativas, por ejemplo
  `fetch('/api/orders', { headers: { Authorization: `Bearer ${token}` } })`.
  Nunca escribas `http://localhost:8080` ni otro host fijo.
- **En desarrollo:** configura el proxy del servidor de desarrollo para que `/api` vaya a
  `http://localhost:8080` (con el backend levantado con `docker compose up -d`). Ejemplo
  con Vite (`vite.config.*`):

  ```js
  server: { port: 5173, proxy: { '/api': 'http://localhost:8080' } }
  ```

  Angular: `proxy.conf.json` con `"/api": { "target": "http://localhost:8080" }`.
- **En Docker / la VM:** el `nginx.conf` de esta carpeta ya hace el reenvío de `/api/`.

## Reglas

- Usa solo los endpoints de `/api/**` documentados en
  [`docs/CONTRATO_API.md`](../docs/CONTRATO_API.md): endpoints, roles (`ADMIN`, `USER`),
  cuerpos de las peticiones y códigos de error. Nunca uses `/internal/**` ni los puertos
  internos de los servicios.
- **Token:** guárdalo en memoria o en `sessionStorage` (no en `localStorage`). En el front React, en desarrollo (`npm run dev`) se usa `localStorage` a propósito para que la sesión sobreviva a recargas; en producción (build) se usa `sessionStorage` (ver `src/api.js`) y envíalo en
  el encabezado `Authorization: Bearer <token>`. Si una respuesta es `401`, borra el token
  y vuelve al login. Un `403` significa que el rol no tiene permiso.
- Los errores siguen siempre el mismo formato:
  `{ timestamp, status, error, message, path }`. Muestra `message` al usuario.
- Sin claves ni URLs de producción en el código. Si hace falta configuración, usa
  variables de entorno del build con un `.env.example`.
- No subas `node_modules/` ni `dist/` (ya están en `.gitignore`).

## Docker (cuando el front exista)

1. Crea `frontend/Dockerfile` en dos etapas: una imagen de Node compila el proyecto y
   `nginx:alpine` sirve el resultado con el `nginx.conf` de esta carpeta. Ajusta la
   carpeta de salida del build (`dist/`, `dist/<app>/browser`, `build/`…):

   ```dockerfile
   FROM node:22-alpine AS build
   WORKDIR /app
   COPY package*.json ./
   RUN npm ci
   COPY . .
   RUN npm run build

   FROM nginx:alpine
   COPY nginx.conf /etc/nginx/conf.d/default.conf
   COPY --from=build /app/dist /usr/share/nginx/html
   ```

2. Agrega el servicio a `docker-compose.yml` (en el mismo PR):

   ```yaml
   frontend:
     build: ./frontend
     restart: unless-stopped
     mem_limit: 64m
     ports:
       - "3000:80"
     depends_on:
       api-gateway: { condition: service_healthy }
     networks: [pedidos]
   ```

   El puerto del host es **3000**: el 80 queda libre para la página de integrantes del
   semestral de Proxmox.
3. Prueba con `docker compose up -d --build` y abre <http://localhost:3000>.
