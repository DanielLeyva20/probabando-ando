# Imágenes Docker: subirlas desde tu PC y levantarlas en la PC del instituto

**No hace falta subir el proyecto al instituto.** Las imágenes ya traen todo adentro (el backend compilado, Angular compilado y el script de la base). Se hace así:

```text
TU PC (casa)                         Docker Hub                      PC DEL INSTITUTO
build → tag → push  ───────────►  valexpress-db:1.0         ───►  pull → up
(una sola vez)                      valexpress-be:1.0               (solo necesita 2 archivos:
                                    valexpress-fe:1.0                docker-compose.hub.yml y .env)
```

| Imagen | Qué lleva | Tamaño aprox. |
|---|---|---|
| `USUARIO/valexpress-db:1.0` | SQL Server 2022 + script que crea la base `ValExpress` | ~1,5 GB |
| `USUARIO/valexpress-be:1.0` | Backend Spring Boot (Java 25) | ~350 MB |
| `USUARIO/valexpress-fe:1.0` | Angular + nginx | ~60 MB |

> Para desplegar en **AWS** (3 instancias EC2 que bajan estas mismas imágenes) mira [MANUAL-AWS.md](MANUAL-AWS.md).

Hay **3 caminos** (elige uno):

| Camino | Cuándo | Necesita Internet en el instituto |
|---|---|---|
| **A · Docker Hub** (recomendado) | Lo normal | Sí (a Docker Hub) |
| **B · Clonar el repositorio y construir** | Si no quieres usar Docker Hub | Sí (GitHub, Maven y npm) |
| **C · Archivo `.tar` en una USB** | Si Docker Hub está bloqueado | No |

---

## Credenciales y datos de acceso

| Qué | Valor |
|---|---|
| **SQL Server** · usuario / contraseña | `sa` / `Admin12345` |
| SQL Server · servidor en SSMS | `127.0.0.1,1450` (con **coma**) · marcar *Confiar en el certificado del servidor* |
| SQL Server · base de datos | `ValExpress` |
| **Aplicación** (no tiene login) | http://localhost:4200 |
| **Swagger** | http://localhost:8080/swagger-ui.html |
| **Docker Hub** · usuario | **el tuyo** (el nombre con el que entras a hub.docker.com, en minúsculas) |
| Docker Hub · contraseña | usa un **token de acceso** en lugar de tu contraseña (se crea abajo) |
| GitHub (solo si el repositorio es privado) | tu usuario y un token con permiso *Contents: Read-only* |
| AWS SSH (para el manual de AWS) | usuario `ubuntu` y tu archivo `.pem` |

Las contraseñas de la base y de `sa` están en el `.env` (`MSSQL_SA_PASSWORD`). Son de práctica; si las cambias, cámbialas en el `.env` **antes** de levantar por primera vez.

> **Seguridad en la PC del instituto:** no escribas tu contraseña real de Docker Hub. Usa un token de solo lectura y, al terminar, ejecuta `docker logout`.

---

## Paso 1 · En tu PC: crear el token y subir las imágenes (una sola vez)

**1.1 · Crear una cuenta y un token en Docker Hub**

1. Entra a https://hub.docker.com y crea tu cuenta (o inicia sesión). Anota tu **usuario**.
2. Arriba a la derecha: tu foto → **Account settings → Personal access tokens → Generate new token**.
3. Crea dos tokens (así el del instituto no puede modificar nada):
   - `subir` · permisos **Read & Write** → para tu PC.
   - `instituto` · permisos **Read-only** → para la PC del instituto.
4. **Copia cada token en el momento**: Docker Hub lo muestra una sola vez.

**1.2 · Construir y subir** (PowerShell, con Docker Desktop encendido):

```powershell
$U = "TU_USUARIO_DOCKERHUB"   # <-- CAMBIAR: tu usuario de Docker Hub
cd C:\ruta\probabando-ando    # <-- CAMBIAR: la carpeta del proyecto
docker login -u $U
```

Pega el token `subir` cuando pida la contraseña (no se ve al escribir; es normal). Debe decir `Login Succeeded`. Luego:

```powershell
docker compose build
foreach ($n in "db","be","fe") {
  docker tag "valexpress-${n}:1.0" "$U/valexpress-${n}:1.0"
  docker push "$U/valexpress-${n}:1.0"
}
```

La imagen `db` sube ~1,5 GB: según tu Internet tarda varios minutos. Las otras dos son rápidas.

**1.3 · Comprobar:** en hub.docker.com → **Repositories** deben aparecer `valexpress-db`, `valexpress-be` y `valexpress-fe`. Ábrelos y, en **Settings**, deja la visibilidad en **Public** si quieres bajarlas en el instituto sin iniciar sesión.

---

## Camino A · En la PC del instituto: bajar y levantar

**Requisitos:** Docker Desktop (o Docker Engine) encendido y los puertos **4200**, **8080** y **1450** libres.

**A.1 · Crear una carpeta con los dos archivos.** En PowerShell, pega este bloque completo (cambia solo `TU_USUARIO_DOCKERHUB`):

```powershell
mkdir valexpress
cd valexpress

@"
MSSQL_SA_PASSWORD=Admin12345
DB_NAME=ValExpress
DB_PORT=1450
BE_PORT=8080
FE_PORT=4200
DOCKERHUB_USER=TU_USUARIO_DOCKERHUB
"@ | Set-Content -Encoding ascii .env
```

Ahora crea el compose (pega todo el bloque, desde `@'` hasta `'@ | Set-Content ...`):

```powershell
@'
# ============================================================
# LEVANTAR CON IMÁGENES YA PUBLICADAS EN DOCKER HUB (sin compilar nada).
# Es lo mismo que docker-compose.yml, pero en vez de construir las imágenes las BAJA.
# Sirve para la PC del instituto: solo hacen falta este archivo y el .env.
#
# Necesita la variable DOCKERHUB_USER (usuario de Docker Hub donde subiste las imágenes), en el .env o en la terminal.
#
#   docker compose -f docker-compose.hub.yml pull         (baja las 3 imágenes)
#   docker compose -f docker-compose.hub.yml up -d        (las levanta: BD -> script -> backend -> frontend)
#   docker compose -f docker-compose.hub.yml ps
#   docker compose -f docker-compose.hub.yml down         (apagar; los datos se conservan)
#   docker compose -f docker-compose.hub.yml down -v      (apagar y BORRAR los datos)
#
# Frontend: http://localhost:4200  ·  Swagger: http://localhost:8080/swagger-ui.html  ·  SSMS: 127.0.0.1,1450 (sa)
# ============================================================

name: valexpress

services:
  sqlserver:
    image: ${DOCKERHUB_USER:?Falta DOCKERHUB_USER en el .env}/valexpress-db:1.0
    container_name: valexpress-sqlserver
    restart: unless-stopped
    environment:
      ACCEPT_EULA: "Y"
      MSSQL_PID: "Express"
      MSSQL_SA_PASSWORD: ${MSSQL_SA_PASSWORD:?Falta MSSQL_SA_PASSWORD en el .env}
    ports:
      - "${DB_PORT:-1450}:1433"
    volumes:
      - sqlserver-data:/var/opt/mssql
    healthcheck:
      test: ["CMD-SHELL", "/opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P \"$$MSSQL_SA_PASSWORD\" -C -b -Q \"SELECT 1\" -o /dev/null"]
      interval: 10s
      timeout: 5s
      retries: 15
      start_period: 20s

  db-init:
    image: ${DOCKERHUB_USER:?Falta DOCKERHUB_USER en el .env}/valexpress-db:1.0
    container_name: valexpress-db-init
    depends_on:
      sqlserver:
        condition: service_healthy
    environment:
      MSSQL_SA_PASSWORD: ${MSSQL_SA_PASSWORD:?Falta MSSQL_SA_PASSWORD en el .env}
      DB_NAME: ${DB_NAME:-ValExpress}
    entrypoint: ["/bin/bash", "/init-db.sh"]
    restart: "no"

  backend:
    image: ${DOCKERHUB_USER:?Falta DOCKERHUB_USER en el .env}/valexpress-be:1.0
    container_name: valexpress-backend
    restart: unless-stopped
    depends_on:
      db-init:
        condition: service_completed_successfully
    ports:
      - "${BE_PORT:-8080}:8080"
    environment:
      DB_URL: jdbc:sqlserver://sqlserver:1433;databaseName=${DB_NAME:-ValExpress};encrypt=true;trustServerCertificate=true
      DB_USER: sa
      DB_PASSWORD: ${MSSQL_SA_PASSWORD}
      PORT: "8080"

  frontend:
    image: ${DOCKERHUB_USER:?Falta DOCKERHUB_USER en el .env}/valexpress-fe:1.0
    container_name: valexpress-frontend
    restart: unless-stopped
    depends_on:
      - backend
    ports:
      - "${FE_PORT:-4200}:80"
    environment:
      BACKEND_URL: http://backend:8080

volumes:
  sqlserver-data:
    name: valexpress-sqlserver-data
'@ | Set-Content -Encoding utf8 docker-compose.hub.yml
```

> Si prefieres, copia los archivos `docker-compose.hub.yml` y `.env` del proyecto con una USB o clona el repositorio (`git clone URL`) y entra a su carpeta: son los mismos.

**A.2 · Iniciar sesión (solo si las imágenes son privadas).** Usa el token `instituto` como contraseña:

```powershell
docker login -u TU_USUARIO_DOCKERHUB
```

**A.3 · Bajar y levantar:**

```powershell
docker compose -f docker-compose.hub.yml pull
docker compose -f docker-compose.hub.yml up -d
```

El `pull` baja ~2 GB la primera vez. Después de `up -d`, la base y las tablas se crean solas.

**A.4 · Comprobar** (espera ~40 segundos):

```powershell
docker compose -f docker-compose.hub.yml ps
```

Debe verse `valexpress-sqlserver` en `healthy`, `valexpress-backend` y `valexpress-frontend` en `Up`, y `valexpress-db-init` en `Exited (0)` (es una tarea de una sola vez: es lo correcto).

```powershell
docker compose -f docker-compose.hub.yml logs db-init
```

Debe terminar con **`Base ValExpress lista.`** Abre **http://localhost:4200**.

**A.5 · Comandos del día a día:**

```powershell
docker compose -f docker-compose.hub.yml logs -f backend     # ver el log del backend (Ctrl+C para salir)
docker compose -f docker-compose.hub.yml restart backend     # reiniciar un servicio
docker compose -f docker-compose.hub.yml down                # apagar (los datos se conservan)
docker compose -f docker-compose.hub.yml down -v             # apagar y BORRAR los datos
docker logout                                                # al terminar, cierra tu sesión de Docker Hub
```

**A.6 · Probar con los archivos de ejemplo.** En la pestaña **Ubigeos** crea un ubigeo (será el id 1). Luego en **Envíos → Importar**, elige `docs/envios-ejemplo.csv` (10 registros) y después `docs/envios-ejemplo.xlsx` (otros 10). Cada uno debe decir `Importados: 10`. Si no tienes los archivos, descárgalos del repositorio o créalos: el formato está en el README.

---

## Camino B · Clonar el repositorio y construir ahí

```powershell
git clone https://github.com/TU_USUARIO/valexpress.git   # <-- CAMBIAR
cd valexpress
docker compose up -d --build
docker compose ps
```

La primera vez tarda varios minutos (compila Java y Angular, y baja SQL Server). Pide Internet para GitHub, Maven Central, npm y Docker Hub.

---

## Camino C · Sin Internet: llevar las imágenes en una USB

No necesita cuenta de Docker Hub: `$U` puede ser cualquier palabra (por ejemplo `valexpress`); solo tiene que ser **la misma** en el `.env` del instituto (`DOCKERHUB_USER`).

**En tu PC** (PowerShell, con Docker Desktop encendido):

```powershell
$U = "valexpress"   # <-- CAMBIAR si quieres otro nombre (o tu usuario de Docker Hub)
cd C:\ruta\probabando-ando   # <-- CAMBIAR
docker compose build
foreach ($n in "db","be","fe") { docker tag "valexpress-${n}:1.0" "$U/valexpress-${n}:1.0" }
docker save -o valexpress-imagenes.tar "$U/valexpress-db:1.0" "$U/valexpress-be:1.0" "$U/valexpress-fe:1.0"
```

Genera un archivo de ~2 GB. Cópialo a la USB.

**En el instituto** (con la USB conectada; `D:` es un ejemplo de la letra de la unidad):

```powershell
docker load -i D:\valexpress-imagenes.tar   # <-- CAMBIAR: la ruta del .tar
docker images
```

Deben aparecer las 3 imágenes. Luego crea el `.env` y el `docker-compose.hub.yml` con el bloque **A.1** de arriba (poniendo en `DOCKERHUB_USER` el mismo `$U`) y levanta, sin descargar nada:

```powershell
docker compose -f docker-compose.hub.yml up -d
docker compose -f docker-compose.hub.yml ps
```

---

## Errores frecuentes

| Lo que ves | Causa | Solución |
|---|---|---|
| `denied: requested access to the resource is denied` al hacer `push` | No iniciaste sesión, o la imagen no lleva **tu** usuario delante | `docker login -u $U` y revisa que el nombre sea `$U/valexpress-be:1.0` |
| `unauthorized: incorrect username or password` | Token mal copiado o expirado | Crea otro token; pega el token completo |
| `pull access denied ... repository does not exist or may require 'docker login'` | El usuario del `.env` está mal escrito, o las imágenes son privadas | Revisa `DOCKERHUB_USER` en el `.env`; haz `docker login` o pon los repositorios en **Public** |
| `manifest for USUARIO/valexpress-be:1.0 not found` | Esa versión no se subió | Repite el `push` (paso 1.2) y comprueba la etiqueta `1.0` en Docker Hub |
| `required variable DOCKERHUB_USER is missing a value` | El `.env` no tiene `DOCKERHUB_USER` | Agrégalo (`DOCKERHUB_USER=tu_usuario`) |
| `toomanyrequests: You have reached your pull rate limit` | Límite de descargas anónimas de Docker Hub | Haz `docker login` con tu cuenta y repite |
| `no matching manifest for linux/arm64/v8` | Construiste en un Mac con chip M y el instituto usa Intel | Construye con `docker buildx build --platform linux/amd64 ...` |
| `port is already allocated` | Otro programa usa 4200, 8080 o 1450 | Cambia el puerto en el `.env` (`FE_PORT`, `BE_PORT`, `DB_PORT`) y ejecuta `up -d` otra vez |
| `container valexpress-sqlserver is unhealthy` | Poca memoria para SQL Server o contraseña débil | Docker Desktop → Settings → Resources → Memory ≥ 4 GB; la contraseña necesita mayúscula, minúscula y número |
| La base no se crea / `Cannot open database "ValExpress"` | `db-init` falló | `docker compose -f docker-compose.hub.yml logs db-init` |
| La página carga pero sin datos o con `502` | El backend no arrancó | `docker compose -f docker-compose.hub.yml logs --tail 50 backend` |
| Subí imágenes nuevas y el instituto sigue con las viejas | Docker usa la imagen que ya tiene | `docker compose -f docker-compose.hub.yml pull` y luego `up -d` |

Más errores en [ERRORES.md](ERRORES.md).

---

## Resumen (cuando ya lo conoces)

**En tu PC (una vez):** `docker login -u $U` → `docker compose build` → `docker tag` + `docker push` de `db`, `be` y `fe`.

**En el instituto:** crear `.env` y `docker-compose.hub.yml` → `docker compose -f docker-compose.hub.yml pull` → `up -d` → abrir http://localhost:4200.

**Para actualizar:** reconstruir y `push` en tu PC; en el instituto `pull` y `up -d`.
