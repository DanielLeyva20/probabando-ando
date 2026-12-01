# ValExpress

Aplicación de 3 capas para gestionar envíos: **Frontend** Angular, **Backend** Spring Boot y **Base de datos** SQL Server. Todo corre con Docker.

```text
Navegador ──► Frontend (nginx + Angular) ──► Backend (Spring Boot) ──► Base de datos (SQL Server)
              :4200                           :8080                      :1450 (host) / :1433 (interno)
```

| Capa | Carpeta | Tecnología | Puerto en tu PC |
|---|---|---|---|
| Frontend | [frontend/](frontend/README.md) | Angular 19 + nginx | `4200` |
| Backend | `src/` | Spring Boot 4 · Java 25 · JPA | `8080` |
| Base de datos | [database/](database/README.md) | SQL Server 2022 | `1450` |

## Estructura

```text
probabando-ando/
├─ Dockerfile              imagen del backend
├─ docker-compose.yml      levanta BD + backend + frontend construyendo las imágenes (local)
├─ docker-compose.hub.yml  levanta las mismas 3 capas BAJANDO las imágenes de Docker Hub
├─ .env                    contraseña, nombre de la base y puertos del compose
├─ src/                    código del backend (ver BACKEND.md)
├─ frontend/               proyecto Angular (+ Dockerfile y nginx)
├─ database/               Dockerfile.db, init-db.sh e init/01_ValExpress.sql (el script de la BD)
├─ deploy-aws/             un compose por instancia para AWS (baja las imágenes de Docker Hub)
├─ docs/                   archivos de ejemplo para importar (CSV y Excel, 10 registros cada uno)
├─ IMAGENES.md             subir las imágenes a Docker Hub y levantarlas en otra PC (comandos y credenciales)
├─ MANUAL-AWS.md           despliegue en 3 instancias EC2 con las imágenes de Docker Hub (sin clonar nada)
├─ ERRORES.md              errores posibles y cómo resolverlos
├─ BACKEND.md              comandos, variables y endpoints del backend
└─ corregirBE.md           resumen de las correcciones del backend
```

## Requisitos en tu PC

| Para | Necesitas | Comprobar |
|---|---|---|
| Todo con Docker (recomendado) | **Docker Desktop** encendido | `docker --version` · `docker compose version` |
| Backend sin Docker | **Java 25** (el Maven viene incluido: `mvnw`) | `java -version` |
| Frontend sin Docker | **Node 22** y **Angular CLI 19** | `node -v` · `ng version` |

Angular CLI, si no lo tienes: `npm install -g @angular/cli@19`

---

## Opción A · Todo con Docker (un solo comando)

Desde la carpeta del proyecto (PowerShell o Git Bash):

```bash
docker compose up -d --build
```

La primera vez tarda varios minutos (descarga SQL Server, compila el backend con Maven y Angular). Las siguientes veces es rápido.

Orden de arranque automático: **SQL Server (healthy) → db-init (crea la base y las tablas) → backend → frontend**.

Comprobar que todo está bien:

```bash
docker compose ps
```

Debe verse `valexpress-sqlserver` en `healthy`, `valexpress-backend` y `valexpress-frontend` en `Up`, y `valexpress-db-init` en `Exited (0)` (es una tarea de una sola vez: es lo correcto).

| Qué | Dirección |
|---|---|
| Aplicación (frontend) | http://localhost:4200 |
| Swagger (probar el backend) | http://localhost:8080/swagger-ui.html |
| SQL Server (SSMS) | `127.0.0.1,1450` · usuario `sa` · contraseña `Admin12345` (marcar *Confiar en el certificado del servidor*) |

### Comandos útiles

```bash
docker compose logs -f backend        # ver el log del backend en vivo (Ctrl+C para salir)
docker compose logs db-init           # ver qué hizo el script de la base
docker compose logs frontend          # log de nginx
docker compose restart backend        # reiniciar un servicio
docker compose up -d --build backend  # reconstruir SOLO el backend tras cambiar código
docker compose up -d --build frontend # reconstruir SOLO el frontend
docker compose down                   # apagar (los datos se conservan)
docker compose down -v                # apagar y BORRAR los datos (vuelve a crear la base desde cero)
docker system prune -af               # limpiar imágenes viejas si falta disco
```

---

## Opción B · Desarrollo sin Docker (solo la base en Docker)

Útil para cambiar código y ver el resultado al instante. Abre **3 terminales**.

**Terminal 1 · Base de datos** (se queda corriendo en Docker):

```bash
docker compose up -d sqlserver db-init
```

**Terminal 2 · Backend** (en la carpeta del proyecto; usa por defecto la base en `localhost:1450`):

```powershell
.\mvnw.cmd spring-boot:run
```

En Git Bash o Linux: `./mvnw spring-boot:run`. Listo cuando aparece `Started ValExpressApplication`.

**Terminal 3 · Frontend:**

```bash
cd frontend
npm install
ng serve
```

Abre http://localhost:4200. `ng serve` reenvía las llamadas al backend (`localhost:8080`) con `frontend/proxy.conf.json`.

> Si usas otro puerto para `ng serve` (por ejemplo `--port 4300`), el backend rechaza las peticiones por CORS: arráncalo con `CORS_ORIGINS=http://localhost:4300`.

---

## Imágenes Docker (una por capa)

Cada capa tiene su Dockerfile. Para construirlas **por separado**:

```bash
docker build -f database/Dockerfile.db -t valexpress-db:1.0 database
docker build -t valexpress-be:1.0 .
docker build -t valexpress-fe:1.0 frontend
```

Para ejecutarlas sueltas (sin compose):

```bash
docker run -d --name valexpress-sqlserver -p 1450:1433 -e ACCEPT_EULA=Y -e MSSQL_PID=Express -e MSSQL_SA_PASSWORD=Admin12345 valexpress-db:1.0
docker exec valexpress-sqlserver /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P Admin12345 -C -b -I -i /init/01_ValExpress.sql
docker run -d --name valexpress-backend -p 8080:8080 -e DB_URL="jdbc:sqlserver://host.docker.internal:1450;databaseName=ValExpress;encrypt=true;trustServerCertificate=true" valexpress-be:1.0
docker run -d --name valexpress-frontend -p 4200:80 -e BACKEND_URL=http://host.docker.internal:8080 valexpress-fe:1.0
```

Borrarlas: `docker rm -f valexpress-frontend valexpress-backend valexpress-sqlserver`

---

## Variables de entorno

| Servicio | Variable | Para qué sirve | Valor por defecto |
|---|---|---|---|
| Backend | `DB_URL` | Cadena JDBC de la base | `jdbc:sqlserver://localhost:1450;databaseName=ValExpress;encrypt=true;trustServerCertificate=true` |
| Backend | `DB_USER` / `DB_PASSWORD` | Usuario y contraseña de SQL Server | `sa` / `Admin12345` |
| Backend | `PORT` | Puerto del backend | `8080` |
| Backend | `CORS_ORIGINS` | Orígenes del navegador permitidos (separados por coma) | `http://localhost:4200,http://localhost:5500,http://127.0.0.1:5500` |
| Backend | `DDL_AUTO` | Que Hibernate cree tablas (`none` = no toca la BD) | `none` |
| Frontend | `BACKEND_URL` | A dónde reenvía nginx las llamadas | `http://backend:8080` |
| Base de datos | `MSSQL_SA_PASSWORD` | Contraseña de `sa` (mínimo 8 caracteres con mayúscula, minúscula y número) | `Admin12345` |
| Base de datos | `DB_NAME` | Nombre de la base que revisa `db-init` | `ValExpress` |

En Docker Compose se cambian en el archivo `.env` de la raíz. Si cambias algo hay que recrear: `docker compose up -d --force-recreate`.

---

## Cómo usar la aplicación

Hay una pestaña por tabla. **Orden para crear datos** (por las relaciones de la base): **Ubigeo → Envío → Destinatario → Cargo**.

1. **Ubigeos:** crea uno (departamento, provincia, distrito, dirección).
2. **Envíos:** código, peso, estado, elige el ubigeo y escribe un id de destinatario (puede ser `1`: la base no lo verifica).
3. **Destinatarios:** datos de la persona, elige el envío y el ubigeo.
4. **Cargos:** nombres, apellidos y el envío.

Ubigeos, Envíos y Destinatarios se eliminan de forma **lógica**: *Eliminar* los oculta y *Ver eliminados → Restaurar* los devuelve. Cargos se borra de verdad.

**Importar envíos:** en la pestaña *Envíos*, elige un `.csv` o `.xlsx` con las columnas `id, code, weigh, statu, ubigeo_id, addressee_id` (hay dos de ejemplo con 10 registros cada uno: [docs/envios-ejemplo.csv](docs/envios-ejemplo.csv) con `ENV-001` a `ENV-010` y [docs/envios-ejemplo.xlsx](docs/envios-ejemplo.xlsx) con `ENV-011` a `ENV-020`; necesitan que exista el ubigeo con id 1). Cada uno debe decir `Importados: 10`. **Exportar** descarga Excel o PDF.

## Endpoints del backend

| Recurso | Métodos |
|---|---|
| `/ubigeos` · `/shippings` · `/addressees` | `GET` (activos) · `POST` · `PUT /{id}` · `DELETE /{id}` (lógico) · `GET /eliminados` · `PUT /restaurar/{id}` |
| `/charges` | `GET` · `POST` · `PUT /{id}` · `DELETE /{id}` (borra de verdad) |
| `/api/shipping-archivo/importar/csv` · `/importar/excel` | `POST` con el campo `archivo` |
| `/api/shipping-archivo/exportar/excel` · `/exportar/pdf` | `GET` |

Respuestas de error: `400` (datos faltantes, con el campo y el mensaje), `404` (id inexistente), `409` (duplicado, texto demasiado largo o referencia inexistente).

## Más documentación

- [IMAGENES.md](IMAGENES.md): subir las 3 imágenes a Docker Hub y levantarlas en la PC del instituto con `pull` (o con una USB). Incluye comandos y credenciales.
- [MANUAL-AWS.md](MANUAL-AWS.md): desplegar en 3 instancias EC2 **bajando las imágenes de Docker Hub** (sin clonar nada), con la BD aislada y SSMS por túnel SSH.
- [BACKEND.md](BACKEND.md) y [deploy-aws/README.md](deploy-aws/README.md): comandos del backend y de los compose de AWS.
- [ERRORES.md](ERRORES.md): errores de Spring Boot, conexión, Docker, Angular, SQL Server y AWS, con su solución.
- [database/README.md](database/README.md) y [frontend/README.md](frontend/README.md): comandos de cada capa.
