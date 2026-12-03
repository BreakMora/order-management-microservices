# Colección Postman / Newman

- `pedidos.postman_collection.json`: 48 casos `TC-xx` del plan (más pasos `SETUP`),
  encadenados: login admin → registro y login de usuarios A, B y C → productos →
  seguridad → usuarios → pedidos → estados → notificaciones. Los IDs, tokens y el
  sufijo único se guardan como variables de colección, así que se puede repetir sin limpiar la BD.
- `local.postman_environment.json`: `baseUrl`, `mailpitUrl`, `missingId`; `adminUsername` y
  `adminPassword` van **vacíos**. No se escriben passwords en el repo.
- `generar-coleccion.js`: genera los dos JSON (`node generar-coleccion.js`). Editar aquí, no el JSON.

## Ejecutar

Con el compose levantado y las variables `ADMIN_USERNAME` / `ADMIN_PASSWORD` del `.env`:

```powershell
$env:ADMIN_USERNAME='admin'; $env:ADMIN_PASSWORD='<la del .env>'; .\run-newman.ps1
```

```sh
ADMIN_USERNAME=admin ADMIN_PASSWORD='<la del .env>' ./run-newman.sh
```

Usa `npx newman@6` (requiere Node). El reporte JUnit queda en `reports/` (ignorado por git).
En Postman: importar ambos JSON y completar `adminUsername`/`adminPassword` en el environment.

Notas: el orden de las requests importa (no ejecutar con `--shuffle`); el caso TC-77 reintenta
hasta 6 veces porque la notificación es asíncrona; los IDs inexistentes usan `missingId`.
