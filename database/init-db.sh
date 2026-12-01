#!/bin/bash
# ============================================================
# Lo ejecuta el servicio db-init cuando SQL Server ya responde.
# Corre los scripts de /init en orden (01_..., 02_...) para crear la base y las tablas.
#
# Es SEGURO REPETIRLO: si la base ya existe no hace nada, así reiniciar los contenedores
# nunca borra ni duplica datos.
#
# DB_NAME (del .env) debe ser el mismo nombre que crea el script 01.
# ============================================================
set -euo pipefail

# Cliente sqlcmd contra el servicio "sqlserver" (nombre del servicio en el compose)
sqlcmd() {
    /opt/mssql-tools18/bin/sqlcmd -S sqlserver -U sa -P "$MSSQL_SA_PASSWORD" -C -b -I -f 65001 "$@"
}

EXISTE=$(sqlcmd -h -1 -W -Q "SET NOCOUNT ON; SELECT COUNT(*) FROM sys.databases WHERE name = '$DB_NAME'" | tr -d '[:space:]')

if [ "$EXISTE" != "0" ]; then
    echo "La base $DB_NAME ya existe: no se toca nada."
    exit 0
fi

for script in /init/*.sql; do
    echo "==> $(basename "$script")"
    sqlcmd -i "$script"
done

echo "Base $DB_NAME lista."
