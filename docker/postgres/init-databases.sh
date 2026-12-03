#!/bin/sh
# Crea las 5 bases y un usuario por base (solo dueño de la suya). Corre una sola vez,
# cuando el volumen de Postgres esta vacio. Las claves vienen del entorno (.env).
set -e

crear() { # base usuario clave
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres <<SQL
CREATE USER $2 WITH PASSWORD '$3';
CREATE DATABASE $1 OWNER $2;
REVOKE ALL ON DATABASE $1 FROM PUBLIC;
SQL
}

crear auth_db         auth_svc         "$AUTH_DB_PASSWORD"
crear user_db         user_svc         "$USER_DB_PASSWORD"
crear product_db      product_svc      "$PRODUCT_DB_PASSWORD"
crear order_db        order_svc        "$ORDER_DB_PASSWORD"
crear notification_db notification_svc "$NOTIFICATION_DB_PASSWORD"
