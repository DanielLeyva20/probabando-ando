# Base de datos · SQL Server

SQL Server 2022 en Docker. La imagen (`Dockerfile.db`) ya lleva dentro el script que crea la base, así que se arma sola.

```text
database/
├─ Dockerfile.db              SQL Server + el script y init-db.sh metidos adentro
├─ init-db.sh                 corre los .sql de /init en orden; si la base ya existe, no hace nada
└─ init/01_ValExpress.sql     crea la base ValExpress y sus 4 tablas
```

## Tablas (`init/01_ValExpress.sql`)

| Tabla | Columnas | Relaciones |
|---|---|---|
| `Ubigeo` | id, department, district, province, direction, **deleted_at** | — |
| `Shipping` | id, code (único), weigh, ubigeo_id, statu, created_at, Addressee_id, **deleted_at** | `ubigeo_id` → Ubigeo. `Addressee_id` **no tiene FK** (se cruzaría con `Addressee.Shipping_id`) |
| `Addressee` | id, names, lastnames, number_cellphone, type_document, number_document (único), Shipping_id, Ubigeo_id, **deleted_at** | → Shipping, → Ubigeo |
| `Charge` | id, names, lastnames, Shipping_id | → Shipping |

`deleted_at` guarda la fecha de la **eliminación lógica** (vacío = activo). `Charge` se borra de verdad.

Orden para crear datos: **Ubigeo → Shipping → Addressee → Charge**.

## Comandos

Desde la raíz del proyecto:

```bash
docker compose up -d sqlserver db-init      # levanta SQL Server y crea la base (una sola vez)
docker compose ps                           # sqlserver debe estar "healthy"; db-init en "Exited (0)"
docker compose logs db-init                 # debe terminar con "Base ValExpress lista."
docker compose logs sqlserver               # log del motor
docker compose stop sqlserver               # apagar (los datos se conservan)
docker compose down -v                      # apagar y BORRAR los datos (la base se recrea desde cero)
```

Consultar desde la terminal, sin instalar nada:

```bash
docker exec valexpress-sqlserver /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P Admin12345 -C -d ValExpress -Q "SELECT * FROM Ubigeo"
docker exec -it valexpress-sqlserver /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P Admin12345 -C -d ValExpress
```

La segunda abre una consola interactiva (escribe la consulta, luego `GO` y Enter; `exit` para salir).

Imagen suelta (sin compose), desde esta carpeta:

```bash
docker build -f Dockerfile.db -t valexpress-db:1.0 .
docker run -d --name valexpress-sqlserver -p 1450:1433 -e ACCEPT_EULA=Y -e MSSQL_PID=Express -e MSSQL_SA_PASSWORD=Admin12345 valexpress-db:1.0
docker exec valexpress-sqlserver /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P Admin12345 -C -b -I -i /init/01_ValExpress.sql
```

## Conectar con SSMS

**En tu PC (Docker local):**

| Campo | Valor |
|---|---|
| Nombre del servidor | `127.0.0.1,1450` (con **coma**) |
| Autenticación | Autenticación de SQL Server |
| Inicio de sesión / Contraseña | `sa` / `Admin12345` |
| Opciones → Propiedades de conexión | marcar **Confiar en el certificado del servidor** |

**En AWS:** la base no acepta nada desde Internet; se entra por un túnel SSH a través del backend (ver [../MANUAL-AWS.md](../MANUAL-AWS.md), sección *Ver la base privada en SQL Server Management Studio*). El servidor en SSMS pasa a ser `127.0.0.1,21433`.

## Cambiar el script

El `db-init` **no vuelve a ejecutarse** si la base ya existe (así reiniciar nunca borra datos). Tras editar `init/01_ValExpress.sql`:

```bash
docker compose down -v
docker compose up -d --build
```

La contraseña de `sa` también se toma solo la primera vez: para cambiarla, haz el mismo `down -v` con la nueva en `.env`. Debe tener mínimo 8 caracteres con mayúscula, minúscula y número.

## Errores frecuentes

| Lo que ves | Solución |
|---|---|
| `container valexpress-sqlserver is unhealthy` | `docker compose logs sqlserver`: contraseña débil o poca memoria (Docker Desktop → Resources, mínimo ~2 GB) |
| `Cannot open database "ValExpress"` (en el backend) | El script no corrió: `docker compose logs db-init` |
| `Login failed for user 'sa'` | La contraseña del backend no es la de la base (`.env`) |
| `La base ValExpress ya existe: no se toca nada.` | No es un error |
| `$'\r': command not found` en `db-init` | `init-db.sh` con CRLF: clona de nuevo con el `.gitattributes` del proyecto |

Más en [../ERRORES.md](../ERRORES.md) (secciones 2, 5, 6 y 10).
