# Prueba de carga con JMeter (RNF-02)

Plan: `pedidos-carga.jmx` (Apache JMeter 5.6.3).

- **setUp:** registra 20 usuarios de carga (`carga01` a `carga20`) por `POST /api/auth/register`. La contraseña se genera
  al vuelo dentro del plan y solo vive en memoria; no hay credenciales en el archivo.
- **Carga:** 20 hilos, ramp-up de 10 s y 5 iteraciones de: login (guarda el token), `GET /api/products`,
  `POST /api/orders` (1 o 2 ítems con ids tomados del catálogo) y `GET /api/orders`. Cada petición valida el código 200/201.
- **Destino:** `HOST` y `PORT` (por defecto `192.168.0.5` y `8080`).

## Ejecución (modo no gráfico)

```
jmeter -n -t qa/jmeter/pedidos-carga.jmx -JHOST=192.168.0.5 -JPORT=8080 -l resultados.jtl -e -o reporte-html
```

`reporte-html/` debe estar vacío o no existir. Para repetir la prueba hay que reiniciar la base de datos: los usuarios de
carga ya existirían con otra contraseña. Los resultados no se versionan.

Nota: JMeter 5.6.3 trae Groovy 4, que no funciona con JDK 26; por eso el plan usa BeanShell en lugar de JSR223.
