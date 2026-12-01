# Despliegue en AWS — 3 instancias EC2, VPC por defecto, imágenes de Docker Hub (sin clonar nada)

Se crean **solo 3 instancias EC2** (Ubuntu 24.04) en la **VPC por defecto** que AWS ya trae: sin VPC propia, sin subredes, sin NAT. **No se clona ningún repositorio ni se compila nada en AWS**: las 3 imágenes (`db`, `be`, `fe`) se construyen y suben a Docker Hub **desde tu PC**, y cada instancia solo las **baja** (`docker compose pull`) y las levanta.

```text
Internet ──► VPC por defecto de AWS (ya existe, no se crea nada)
              ├─ <prefijo>-frontend  t3.micro   Nginx + Angular  :80    IP pública
              ├─ <prefijo>-backend   t3.small   Spring Boot      :8080  IP pública (Swagger)  ← además es el PUENTE del túnel a la BD
              └─ <prefijo>-db        t3.medium  SQL Server       :1433  AISLADA por Security Group: desde Internet no entra nada
```

Se habla por **IP privada** (`172.31.x.x`): frontend → backend → base de datos. El navegador solo habla con el frontend; su nginx reenvía las llamadas al backend.

| Antes (con repositorio) | Ahora (con imágenes) |
|---|---|
| `git clone` en cada instancia | **No se clona nada**: solo se crean 2 archivos (`.env` y `docker-compose.yml`) con un comando |
| `docker compose up --build` compilaba Java y Angular en la instancia | `docker compose pull` baja la imagen ya hecha: **arranca en segundos** |
| Hacía falta swap y discos de 16 GiB | **Sin swap**: no se compila nada |
| Había que subir el código a GitHub | Hay que subir las **imágenes a Docker Hub** (Paso 0) |

Lo que **no cambia**: Ubuntu 24.04, los tipos `t3.medium` / `t3.small` / `t3.micro`, los Security Groups, la llave `.pem` y la **conexión por túnel SSH** para administrar la base con SSMS.

> **Costo:** al no haber NAT, solo cuestan las instancias mientras estén encendidas. Al terminar, bórralo todo (sección final).

## Qué pide la rúbrica y dónde se cumple

| Criterio | Dónde se demuestra |
|---|---|
| Frontend, Backend y BD en **3 instancias EC2 independientes** con contenedores Docker, **puertos expuestos**, **variables de entorno** y **comunicación entre capas** | Pasos 6, 7 y 8 (cada capa con su `docker-compose.yml` y su `.env`) · Paso 9, pruebas 1 y 9 |
| **Aislar la BD** (sin acceso directo desde Internet, con Security Groups) y administrarla con **SSMS por túnel SSH** desde el frontend o el backend | Paso 2 (`sg-<prefijo>-db`) · Paso 9, pruebas 7 y 8 · sección *Ver la base privada en SSMS* |

## Cómo leer este manual: qué copias y qué reemplazas

- Todo recuadro se **copia tal cual**, **salvo** las líneas que terminan en **`# <-- CAMBIAR`**.
- Al reemplazar, **quita también `<` y `>`**: se escribe `ubuntu@54.12.34.56`, no `ubuntu@<54.12.34.56>`.
- El símbolo **`$`** (`$BE`, `$KEY`, `$U`) **no se cambia ni se quita**.
- Las llaves de `${DB}` en `21433:${DB}:1433` **son obligatorias** (sin ellas PowerShell lee `$DB:` como una unidad y rompe el comando).

| En el manual aparece | Pon | De dónde sale |
|---|---|---|
| `<prefijo>` | un nombre corto, por ejemplo `daniel` | tú |
| `C:\ruta\...pem` | la carpeta donde guardaste la llave | tu PC |
| `TU_USUARIO_DOCKERHUB` | tu usuario de Docker Hub (en minúsculas) | hub.docker.com |
| `<IP_PUBLICA_BACKEND>` / `<IP_PUBLICA_FRONTEND>` | las IP públicas | consola: **EC2 → Instancias → Detalles → "Dirección IPv4 pública"** |
| `<IP_PRIVADA_BD>` / `<IP_PRIVADA_BACKEND>` | las IP privadas (`172.31.x.x`) | consola: **Detalles → "Dirección IPv4 privada"** |

---

## Paso 0 · Publicar las 3 imágenes en Docker Hub (desde tu PC, una sola vez)

La guía completa, con cómo crear el token y las alternativas, está en [IMAGENES.md](IMAGENES.md). Resumen:

1. En https://hub.docker.com crea tu cuenta y anota tu **usuario**.
2. Con Docker Desktop encendido, en PowerShell, dentro de la carpeta del proyecto:

```powershell
$U = "TU_USUARIO_DOCKERHUB"   # <-- CAMBIAR: tu usuario de Docker Hub
cd C:\ruta\probabando-ando   # <-- CAMBIAR: la carpeta del proyecto
docker login -u $U
```

Cuando pida la contraseña pega un **token de acceso** (Docker Hub → Account settings → Personal access tokens → *Read & Write*). Debe decir `Login Succeeded`. Luego:

```powershell
docker compose build
foreach ($n in "db","be","fe") {
  docker tag "valexpress-${n}:1.0" "$U/valexpress-${n}:1.0"
  docker push "$U/valexpress-${n}:1.0"
}
```

La imagen `db` sube ~1,5 GB: tarda varios minutos.

3. En hub.docker.com → **Repositories** deben verse `valexpress-db`, `valexpress-be` y `valexpress-fe`. Ábrelos y déjalos en **Public** (Settings → Visibility): así las instancias las bajan **sin iniciar sesión**. Si los dejas privados, mira *Imágenes privadas* en los problemas frecuentes.

---

## Paso 1 · Crear la llave SSH

**EC2 → Pares de claves → Crear par de claves**: nombre `<prefijo>-valexpress-key`, tipo RSA, formato `.pem`. Se descarga a tu PC; protégela una vez (PowerShell):

```powershell
# <-- CAMBIAR en la línea de abajo: la ruta del .pem y el prefijo
icacls C:\ruta\<prefijo>-valexpress-key.pem /inheritance:r /grant:r "$($env:USERNAME):R"
```

Guarda ese `.pem`: AWS lo deja descargar **una sola vez**. Si trabajarás desde otra PC (la del instituto), llévalo en una USB.
Puedes **reutilizar el mismo par** si luego recreas las instancias. Si SSH avisa de que la huella cambió, ejecuta `ssh-keygen -R <IP>`.

---

## Paso 2 · Crear los 3 Security Groups

**EC2 → Grupos de seguridad → Crear grupo de seguridad** (3 veces). En **VPC** deja la que viene marcada: es la **predeterminada** (*default*). **Crea primero el del backend**, porque el de la BD lo usa.

| Grupo | Reglas de entrada (Tipo · Puerto · Origen) |
|---|---|
| `sg-<prefijo>-backend` | SSH · 22 · **Mi IP** — TCP personalizado · **8080** · `0.0.0.0/0` |
| `sg-<prefijo>-frontend` | SSH · 22 · **Mi IP** — HTTP · **80** · `0.0.0.0/0` |
| `sg-<prefijo>-db` | TCP personalizado · **1433** · Personalizada → **`sg-<prefijo>-backend`** — SSH · 22 · Personalizada → **`sg-<prefijo>-backend`** |

En `sg-<prefijo>-db` el origen se elige **escribiendo el grupo del backend** (`Personalizada` → escribe `sg-` y elige `sg-<prefijo>-backend`; no una IP). **Ninguna regla de la BD lleva `0.0.0.0/0`**: así la base queda aislada. Salida (*Outbound*): déjala como viene (la necesitan las instancias para bajar las imágenes).

- **Error "No puede especificar un ID de grupo al que se hace referencia para una regla de CIDR IPv4 existente":** esa regla se guardó con una IP. Pulsa **Eliminar** en esa fila, luego **Agregar regla** y créala con el grupo como origen.
- **Si creas el grupo al lanzar la instancia**, la consola añade sola una regla SSH con `0.0.0.0/0`: **elimínala** antes de lanzar. En la BD nunca debe quedar `0.0.0.0/0`.

---

## Paso 3 · Lanzar las 3 instancias Ubuntu

**EC2 → Lanzar instancias** (3 veces):

| Campo | `<prefijo>-db` | `<prefijo>-backend` | `<prefijo>-frontend` |
|---|---|---|---|
| Nombre | `<prefijo>-db` | `<prefijo>-backend` | `<prefijo>-frontend` |
| AMI | **Ubuntu Server 24.04 LTS** (64 bits, x86) | igual | igual |
| Tipo de instancia | `t3.medium` | `t3.small` | `t3.micro` |
| Par de claves | `<prefijo>-valexpress-key` | igual | igual |
| **Configuración de red** → VPC | la **predeterminada** | igual | igual |
| Subred | **Sin preferencia** | igual | igual |
| Asignar IP pública automáticamente | **Habilitar** | **Habilitar** | **Habilitar** |
| Grupo de seguridad | existente → `sg-<prefijo>-db` | existente → `sg-<prefijo>-backend` | existente → `sg-<prefijo>-frontend` |
| Almacenamiento | 20 GiB gp3 | 12 GiB gp3 | 12 GiB gp3 |

- **La base de datos también lleva IP pública** (*Habilitar*): sin ella no podría salir a Internet para instalar Docker y bajar su imagen, y aquí no hay NAT. Sigue **aislada**, porque su Security Group no tiene ninguna regla de entrada desde Internet.
- En las tres, **Subred = Sin preferencia**: AWS las pone en la misma VPC y se ven por IP privada.
- **Arquitectura de las imágenes:** si construiste las imágenes en un Mac con chip M (ARM), las instancias `t3` (Intel) no podrán ejecutarlas: reconstruye con `docker buildx build --platform linux/amd64` (ver *Problemas frecuentes*).

Cuando estén en **Ejecutándose**, anota en tu bloc (en **Detalles de la instancia**):

| Instancia | IP pública | IP privada |
|---|---|---|
| `<prefijo>-db` | `<IP_PUBLICA_BD>` (solo para comprobar que está cerrada) | `<IP_PRIVADA_BD>` |
| `<prefijo>-backend` | `<IP_PUBLICA_BACKEND>` | `<IP_PRIVADA_BACKEND>` |
| `<prefijo>-frontend` | `<IP_PUBLICA_FRONTEND>` | — |

Las IP privadas empiezan por `172.31.` y **no cambian** al detener e iniciar la instancia. Las públicas **sí cambian** (ver *Problemas frecuentes*).

---

## Paso 4 · Entrar a cada instancia por SSH (PowerShell de tu PC)

**4.1 · Guardar tus datos en variables** (vuelve a pegar este bloque en cada ventana nueva de PowerShell):

```powershell
# <-- CAMBIAR las 4 líneas: ruta del .pem, IP pública del backend, IP pública del frontend, IP PRIVADA de la BD
$KEY = "C:\ruta\<prefijo>-valexpress-key.pem"
$BE = "<IP_PUBLICA_BACKEND>"
$FE = "<IP_PUBLICA_FRONTEND>"
$DB = "<IP_PRIVADA_BD>"
```

**4.2 · Entrar al backend:**

```powershell
ssh -i $KEY ubuntu@$BE
```

**4.3 · Entrar al frontend:**

```powershell
ssh -i $KEY ubuntu@$FE
```

**4.4 · Entrar a la base de datos.** No se entra directo: se **salta por el backend** (su Security Group solo acepta el SSH desde ahí):

```powershell
ssh -i $KEY -o "ProxyCommand=ssh -i $KEY -W %h:%p ubuntu@$BE" ubuntu@$DB
```

El usuario de Ubuntu es `ubuntu`. La primera vez responde `yes`. Sabes en qué instancia estás por el prompt: `ip-172-31-...` con la IP privada de esa instancia.

---

## Paso 5 · Instalar Docker (el mismo bloque en las 3 instancias)

Un comando por recuadro; pégalos **en orden** y espera a que termine cada uno. Aquí **no hace falta Git ni swap**: no se clona ni se compila nada.

```bash
sudo apt update
```

```bash
sudo apt upgrade -y
```

> Si aparece una pantalla de texto con **"Which services should be restarted?"**, pulsa **Enter**.

```bash
sudo apt install -y docker.io docker-compose-v2
```

```bash
sudo systemctl enable --now docker
```

```bash
sudo usermod -aG docker ubuntu
```

```bash
exit
```

Vuelve a entrar por SSH (para que se aplique el grupo `docker`) y comprueba:

```bash
docker --version
docker compose version
```

Debe verse Docker y **Docker Compose v2** (`2.x`).

---

## Paso 6 · Base de datos (dentro de `<prefijo>-db`)

**6.1 · Crear la carpeta y el archivo de variables** (la contraseña es la de práctica; si la cambias, usa **la misma** en el backend):

```bash
U=TU_USUARIO_DOCKERHUB   # <-- CAMBIAR: tu usuario de Docker Hub
mkdir -p ~/valexpress && cd ~/valexpress
cat > .env <<EOF
DOCKERHUB_USER=$U
MSSQL_SA_PASSWORD=Admin12345
DB_NAME=ValExpress
EOF
```

**6.2 · Crear el compose de la base** (copia el bloque completo, de `cat` a `EOF`):

```bash
cat > docker-compose.yml <<'EOF'
# ============================================================
# AWS · INSTANCIA DE LA BASE DE DATOS  (imagen de Docker Hub, sin clonar ni compilar nada)
#
# La base queda AISLADA por su Security Group: solo acepta el 1433 y el 22 desde el grupo del backend.
# La imagen ya trae el script que crea la base: db-init lo ejecuta una sola vez y termina.
#
# Uso (dentro de la carpeta con este archivo y su .env):
#   docker compose pull
#   docker compose up -d
#   docker compose logs db-init        <- debe terminar con "Base ValExpress lista."
#
# Variables del .env: DOCKERHUB_USER, MSSQL_SA_PASSWORD, DB_NAME
# ============================================================

name: valexpress-db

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
      - "1433:1433"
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

volumes:
  sqlserver-data:
    name: valexpress-sqlserver-data
EOF
```

**6.3 · Bajar la imagen y arrancar** (la primera vez baja SQL Server, ~1,5 GB: tarda unos minutos):

```bash
docker compose pull
docker compose up -d
```

**6.4 · Comprobar que se creó la base** (el `db-init` espera a que SQL Server esté listo; si no ves el final, repite a los 30 segundos):

```bash
docker compose logs db-init
```

Debe terminar con **`Base ValExpress lista.`**

```bash
docker ps -a
```

`valexpress-sqlserver` en `Up ... (healthy)` y `valexpress-db-init` en `Exited (0)` (es una tarea de una sola vez: es lo correcto).

---

## Paso 7 · Backend (dentro de `<prefijo>-backend`)

**7.1 · Crear la carpeta y el archivo de variables.** Cambia las **dos primeras líneas**: tu usuario de Docker Hub y la **IP privada de la BD** (`172.31.x.x`, sin `<` `>`):

```bash
U=TU_USUARIO_DOCKERHUB   # <-- CAMBIAR: tu usuario de Docker Hub
DB_PRIV=<IP_PRIVADA_BD>   # <-- CAMBIAR: la IP PRIVADA de la instancia de la base de datos
mkdir -p ~/valexpress && cd ~/valexpress
cat > .env <<EOF
DOCKERHUB_USER=$U
MSSQL_SA_PASSWORD=Admin12345
DB_NAME=ValExpress
DB_IP_PRIVADA=$DB_PRIV
BE_PORT=8080
EOF
```

Comprueba que quedó bien (sin nada vacío ni la palabra `CAMBIAR`):

```bash
cat .env
```

**7.2 · Crear el compose del backend:**

```bash
cat > docker-compose.yml <<'EOF'
# ============================================================
# AWS · INSTANCIA DEL BACKEND  (imagen de Docker Hub, sin clonar ni compilar nada)
#
# Habla con la base por su IP PRIVADA (172.31.x.x), puerto 1433.
# Esta instancia es también el PUENTE del túnel SSH hacia la base (SSMS).
#
# Uso (dentro de la carpeta con este archivo y su .env):
#   docker compose pull
#   docker compose up -d
#   docker logs --tail 20 valexpress-backend     <- debe decir "Started ValExpressApplication"
#
# Variables del .env: DOCKERHUB_USER, MSSQL_SA_PASSWORD, DB_NAME, DB_IP_PRIVADA, BE_PORT
# ============================================================

name: valexpress-backend

services:
  backend:
    image: ${DOCKERHUB_USER:?Falta DOCKERHUB_USER en el .env}/valexpress-be:1.0
    container_name: valexpress-backend
    restart: unless-stopped
    ports:
      - "${BE_PORT:-8080}:8080"
    environment:
      DB_URL: jdbc:sqlserver://${DB_IP_PRIVADA:?Falta DB_IP_PRIVADA en el .env}:1433;databaseName=${DB_NAME:-ValExpress};encrypt=true;trustServerCertificate=true
      DB_USER: sa
      DB_PASSWORD: ${MSSQL_SA_PASSWORD:?Falta MSSQL_SA_PASSWORD en el .env}
      PORT: "8080"
EOF
```

**7.3 · Bajar la imagen y arrancar** (unos segundos):

```bash
docker compose pull
docker compose up -d
```

**7.4 · Comprobar** (el backend tarda ~30 s en arrancar):

```bash
docker logs --tail 20 valexpress-backend
```

Hasta que aparezca **`Started ValExpressApplication`**. Prueba que ya lee la base:

```bash
curl -s localhost:8080/ubigeos
```

Debe devolver `[]` (la base está vacía y la consulta funciona).

---

## Paso 8 · Frontend (dentro de `<prefijo>-frontend`)

**8.1 · Crear la carpeta y el archivo de variables.** Cambia las **dos primeras líneas**: tu usuario de Docker Hub y la **IP privada del backend**:

```bash
U=TU_USUARIO_DOCKERHUB   # <-- CAMBIAR: tu usuario de Docker Hub
BE_PRIV=<IP_PRIVADA_BACKEND>   # <-- CAMBIAR: la IP PRIVADA de la instancia del backend
mkdir -p ~/valexpress && cd ~/valexpress
cat > .env <<EOF
DOCKERHUB_USER=$U
BE_IP_PRIVADA=$BE_PRIV
BE_PORT=8080
FE_PORT=80
EOF
```

**8.2 · Crear el compose del frontend:**

```bash
cat > docker-compose.yml <<'EOF'
# ============================================================
# AWS · INSTANCIA DEL FRONTEND  (imagen de Docker Hub, sin clonar ni compilar nada)
#
# El navegador solo habla con esta instancia (puerto 80). Su nginx reenvía las llamadas
# (/ubigeos, /shippings, /addressees, /charges, /api) al backend por su IP PRIVADA.
#
# Uso (dentro de la carpeta con este archivo y su .env):
#   docker compose pull
#   docker compose up -d
#   Abrir: http://IP_PUBLICA_DEL_FRONTEND
#
# Variables del .env: DOCKERHUB_USER, BE_IP_PRIVADA, BE_PORT, FE_PORT
# ============================================================

name: valexpress-frontend

services:
  frontend:
    image: ${DOCKERHUB_USER:?Falta DOCKERHUB_USER en el .env}/valexpress-fe:1.0
    container_name: valexpress-frontend
    restart: unless-stopped
    ports:
      - "${FE_PORT:-80}:80"
    environment:
      BACKEND_URL: http://${BE_IP_PRIVADA:?Falta BE_IP_PRIVADA en el .env}:${BE_PORT:-8080}
EOF
```

**8.3 · Bajar la imagen y arrancar:**

```bash
docker compose pull
docker compose up -d
```

**8.4 · Comprobar:**

```bash
docker ps
```

`valexpress-frontend` en `Up`. Nginx reenvía las llamadas al backend **por su IP privada**; el navegador solo habla con esta instancia.

---

## Paso 9 · Pruebas (desde tu PC)

| # | Prueba | Debe pasar |
|---|---|---|
| 1 | Abrir `http://<IP_PUBLICA_FRONTEND>` | Carga la aplicación con la pestaña **Ubigeos** (prueba frontend → backend → BD por IP privada) |
| 2 | Crear un ubigeo, un envío (con ese ubigeo), un destinatario y un cargo; editar, eliminar y restaurar | Cada acción muestra su mensaje y la tabla se actualiza |
| 3 | En *Envíos*, *Importar* `docs/envios-ejemplo.csv` y luego `docs/envios-ejemplo.xlsx` (están en el proyecto de tu PC; necesitan el ubigeo con id 1) | "Importados: 10" en cada uno (20 envíos en total) |
| 4 | *Exportar Excel* y *Exportar PDF* | Se descargan los dos archivos |
| 5 | Swagger: `http://<IP_PUBLICA_BACKEND>:8080/swagger-ui.html` | Carga y permite probar los endpoints |
| 6 | Crear un envío con un código repetido | Franja roja con el mensaje de duplicado (el backend responde 409) |
| 7 | **BD cerrada:** en PowerShell, `Test-NetConnection <IP_PUBLICA_BD> -Port 1433` | `TcpTestSucceeded : False` (tarda ~20 s en agotarse el tiempo) |
| 8 | **Regla de la BD:** `sg-<prefijo>-db` → Reglas de entrada | Solo `1433` y `22` con origen `sg-<prefijo>-backend`, ninguna `0.0.0.0/0` |
| 9 | `docker ps` en las 3 instancias | `valexpress-sqlserver`, `valexpress-backend` y `valexpress-frontend` en `Up` |
| 10 | SSMS por el túnel (sección siguiente) | Se ven las tablas `Ubigeo`, `Shipping`, `Addressee` y `Charge` con los datos creados |

---

## Ver la base privada en SQL Server Management Studio (SSMS)

La BD no acepta nada desde Internet: SSMS se conecta por un **túnel SSH a través del backend**.

**1. PowerShell de tu PC (déjala abierta mientras uses SSMS):**

```powershell
ssh -i $KEY -N -L 21433:${DB}:1433 ubuntu@$BE
```

(Usa las variables del paso 4.1; si abriste otra ventana de PowerShell, pega ese bloque otra vez. **Las llaves de `${DB}` son obligatorias.**)

`$DB` es la **IP privada** de la base dentro de AWS. El comando abre el puerto `21433` **en tu PC** y lo lleva por SSH, a través del backend, hasta la base. En AWS no hay que abrir nada más: solo se usan el 22 y el 1433 que ya permite `sg-<prefijo>-db` al grupo del backend.

Si el puerto `21433` estuviera ocupado, usa otro (por ejemplo `21434`) **en el comando y en SSMS**. Para ver quién usa un puerto:

```powershell
Get-Process -Id (Get-NetTCPConnection -LocalPort 21433 -State Listen).OwningProcess
```

Con el túnel abierto debe decir `ssh`.

**2. SSMS → Conectar → Motor de base de datos:**

| Campo | Valor |
|---|---|
| Nombre del servidor | `127.0.0.1,21433` (es **tu propia PC**; la coma separa el puerto) |
| Autenticación | Autenticación de SQL Server |
| Inicio de sesión / Contraseña | `sa` / `Admin12345` |
| Opciones → Propiedades de conexión | marcar **Confiar en el certificado del servidor** |

Dentro verás la base `ValExpress` con sus 4 tablas.

---

## Si lo haces desde la PC del instituto

La consola de AWS, la web y Swagger funcionan desde cualquier navegador. Para el SSH y el túnel, esa PC necesita el **archivo `.pem`**, **SSH** (`ssh -V` en PowerShell; Windows 10 y 11 ya lo traen) y **SSMS** (si no lo tiene, mira la base desde el servidor con el comando de abajo).

**Importante:** las reglas SSH de `sg-<prefijo>-backend` y `sg-<prefijo>-frontend` usan **Mi IP**, la de la PC donde las creaste. Desde otra PC el SSH queda bloqueado. Antes de conectarte: **EC2 → Grupos de seguridad → `sg-<prefijo>-backend` → Editar reglas de entrada → regla SSH → Origen: Mi IP → Guardar**, y lo mismo en `sg-<prefijo>-frontend`. **No toques** `sg-<prefijo>-db`.

Si la red del instituto bloquea el puerto 22, entra al backend y al frontend con **EC2 → Instancias → Conectar → EC2 Instance Connect** (desde el navegador). La BD no tiene esa opción; usa esto **dentro de la instancia de la BD** (se entra con el comando 4.4, desde un SSH que sí funcione):

```bash
docker exec -it valexpress-sqlserver /opt/mssql-tools18/bin/sqlcmd -S localhost \
  -U sa -P Admin12345 -C -d ValExpress \
  -Q "SELECT TOP 5 * FROM Shipping"
```

---

## Actualizar una imagen (cuando cambias el código)

1. **En tu PC**, reconstruye y vuelve a subir **solo la imagen que cambió** (`be` si tocaste el backend, `fe` si tocaste Angular, `db` si tocaste el script):

```powershell
$U = "TU_USUARIO_DOCKERHUB"   # <-- CAMBIAR
cd C:\ruta\probabando-ando   # <-- CAMBIAR
docker compose build be      # be, fe o db
docker tag valexpress-be:1.0 "$U/valexpress-be:1.0"
docker push "$U/valexpress-be:1.0"
```

2. **En la instancia que corresponde** (dentro de `~/valexpress`):

```bash
cd ~/valexpress
docker compose pull
docker compose up -d
```

- **Cambiaste el script SQL** (imagen `db`): el `db-init` **no vuelve a ejecutarse** si la base ya existe (así reiniciar nunca borra datos). Para cargarlo de nuevo hay que **borrar los datos**:

```bash
docker compose down -v
docker compose pull
docker compose up -d
```

- **Cambiaste la contraseña `sa`:** SQL Server solo la toma la **primera vez** que crea sus datos. Para cambiarla después hay que hacer el `down -v` de arriba, y poner la **misma** contraseña en el `.env` de la BD y en el del backend.
- **Cambiaste una variable del `.env`:** `docker compose up -d --force-recreate`.

---

## Problemas frecuentes

Hay un catálogo más completo (Spring Boot, conexión, Docker, Angular, SQL, SSMS) en [ERRORES.md](ERRORES.md). Estos son los propios de AWS.

### Al conectarte por SSH

| Lo que ves | Causa | Solución |
|---|---|---|
| `Connection timed out` al hacer `ssh` a la IP privada de la BD | La IP privada no se alcanza desde tu PC | Usa el comando 4.4 (salta por el backend) |
| `Permission denied (publickey)` con `-J` | `-J` no usa tu `.pem` para el primer salto | Usa el 4.4 con `ProxyCommand` |
| `Permission denied (publickey)` al entrar directo | La instancia se lanzó con otro par de claves | Revisa **Detalles → Nombre del par de claves**; si es otro, relanza la instancia |
| `Connection timed out` al entrar al backend o al frontend | Tu IP cambió (otra PC o red) | Actualiza la regla SSH **Mi IP** de ese grupo |
| `REMOTE HOST IDENTIFICATION HAS CHANGED!` | Recreaste la instancia: tiene otra huella | `ssh-keygen -R <IP>` con la IP del aviso y entra otra vez con `yes` |
| La IP **pública** cambió | Detuviste e iniciaste la instancia | Léela de nuevo en la consola y actualiza `$BE` / `$FE`. Para que no cambie, asóciale una **IP elástica** (EC2 → Direcciones IP elásticas → Asignar → Asociar). Las IP **privadas** no cambian |
| `Bad permissions ... It is required that your private key files are NOT accessible by others` | El `.pem` tiene permisos amplios | Repite el `icacls` del paso 1 |

### Al instalar Docker y bajar las imágenes

| Lo que ves | Causa | Solución |
|---|---|---|
| `docker: command not found` o `docker compose: command not found` | Falta instalar los paquetes | Repite `sudo apt install -y docker.io docker-compose-v2` |
| `permission denied ... /var/run/docker.sock` | El grupo `docker` no se aplicó | Sal con `exit` y vuelve a entrar por SSH |
| `pull access denied for USUARIO/valexpress-be` / `repository does not exist or may require 'docker login'` | El usuario del `.env` está mal escrito, o la imagen es privada | Revisa `DOCKERHUB_USER` con `cat .env`; deja el repositorio en **Public** o mira *Imágenes privadas* abajo |
| `manifest for USUARIO/valexpress-be:1.0 not found` | Esa imagen no se subió (Paso 0) | Repite el `push` en tu PC y comprueba que existe la etiqueta `1.0` en Docker Hub |
| `toomanyrequests: You have reached your pull rate limit` | Límite de descargas anónimas de Docker Hub | `docker login -u TU_USUARIO_DOCKERHUB` en esa instancia y repite el `pull` |
| `exec format error` o `no matching manifest for linux/amd64` | La imagen se construyó en un Mac con chip M (ARM) | En tu PC: `docker buildx build --platform linux/amd64 -t "$U/valexpress-be:1.0" --push .` (igual para `fe` y `db`) |
| `no space left on device` | El disco se llenó con imágenes viejas | `docker system prune -af` y repite el `pull` |
| `required variable ... is missing a value` | Falta una variable en `.env` | Revisa que estés **dentro de `~/valexpress`** y que el `.env` exista (`cat .env`) |
| Cambiaste el `.env` y no se nota | Docker lee las variables al **crear** el contenedor | `docker compose up -d --force-recreate` |
| `db-init` falla con `$'\r': command not found` o `bad interpreter` | La imagen `db` se construyó con `database/init-db.sh` en saltos de línea de Windows (CRLF) | En tu PC convierte el archivo a LF (el `.gitattributes` lo exige), reconstruye y vuelve a subir `db`, y en la instancia haz `docker compose down -v`, `pull`, `up -d` |

**Imágenes privadas:** crea un token **Read-only** en Docker Hub y, en cada instancia antes del `pull`:

```bash
docker login -u TU_USUARIO_DOCKERHUB
```

(pega el token como contraseña). Al terminar el examen: `docker logout`.

### En la ejecución

| Lo que ves | Causa | Solución |
|---|---|---|
| El backend no arranca: `Login failed for user 'sa'` | La contraseña del backend no coincide con la de la BD | Pon la **misma** en el `.env` de las dos instancias; si ya creaste la BD con otra, mira *Actualizar una imagen* (cambiar contraseña) |
| El backend: `The TCP/IP connection to the host ... failed` | `DB_IP_PRIVADA` incorrecta, la BD no está lista o falta la regla del grupo | Revisa la IP privada de la BD (consola), que `valexpress-sqlserver` esté `healthy`, y que `sg-<prefijo>-db` acepte el 1433 desde `sg-<prefijo>-backend` |
| El backend: `Cannot open database "ValExpress"` | El `db-init` no corrió o falló | En la BD: `docker compose logs db-init`; si falló, corrige y repite `up -d` |
| La web carga pero **sin datos** o con `502 Bad Gateway` | nginx no alcanza el backend | Revisa `BE_IP_PRIVADA` en el `.env` del frontend y que el backend esté `Up` (`docker logs --tail 20 valexpress-backend`) |
| Swagger no carga | El 8080 no está abierto o el backend no corre | `sg-<prefijo>-backend` debe tener TCP 8080 con origen `0.0.0.0/0`; revisa `docker ps` |
| Crear o eliminar da una franja roja | La base o las validaciones rechazaron el dato | Es lo esperado con datos repetidos o vacíos; `docker logs valexpress-backend` muestra el motivo |
| `port is already allocated` | Otro programa usa el puerto | Cambia `BE_PORT` o `FE_PORT` en el `.env` y recrea el contenedor |

### En SSMS y el túnel

| Lo que ves | Causa | Solución |
|---|---|---|
| `error: 1225` / "El equipo remoto rechazó la conexión" | El túnel no está activo | `Get-NetTCPConnection -LocalPort 21433 -State Listen`; si no sale nada, lanza el túnel en su ventana y no la cierres |
| `Login failed for user 'sa'` (18456) | Estás entrando a otro SQL Server: el puerto del túnel lo usa otro programa, o la contraseña es otra | El proceso que escucha el 21433 debe llamarse `ssh`; si no, usa otro puerto. Revisa la contraseña |
| El comando del túnel falla o conecta a `21433:` | Escribiste `$DB:1433` sin llaves | Debe ser `${DB}` (con llaves) |
| "Se estableció una conexión con el servidor, pero ... la cadena de certificados no es de confianza" | Falta marcar el certificado | En SSMS: Opciones → **Confiar en el certificado del servidor** |

---

## Eliminar todo al terminar

Consola, en este orden (no hay NAT ni VPC que borrar):

1. **EC2 → Instancias**: selecciona las 3 → *Estado de la instancia → Terminar*. Espera a que digan *Terminada*.
2. **EC2 → Direcciones IP elásticas**: si creaste alguna, **Liberar** (siguen cobrando si quedan sueltas).
3. **EC2 → Grupos de seguridad**: borra primero `sg-<prefijo>-db`, luego `backend` y `frontend`.
4. **EC2 → Pares de claves**: borra `<prefijo>-valexpress-key` (opcional: puedes reutilizarla).
5. **Docker Hub** (opcional): borra los 3 repositorios o el token que usaste.

---

## Resumen de una página (cuando ya conoces el manual)

**En tu PC (una vez):** subir las 3 imágenes a Docker Hub (Paso 0) · crear la llave (1) · crear los 3 grupos de seguridad (2) · lanzar las 3 instancias (3) · anotar las IP (3).

**En cada instancia, por SSH (paso 4):** instalar Docker (5), `exit` y volver a entrar. Luego, **en este orden**:

| 1.º Base de datos | 2.º Backend | 3.º Frontend |
|---|---|---|
| crear `.env` (`DOCKERHUB_USER`, `MSSQL_SA_PASSWORD`, `DB_NAME`) | crear `.env` (+ `DB_IP_PRIVADA`, `BE_PORT`) | crear `.env` (`BE_IP_PRIVADA`, `BE_PORT`, `FE_PORT`) |
| crear `docker-compose.yml` (`cat` del Paso 6.2) | crear `docker-compose.yml` (Paso 7.2) | crear `docker-compose.yml` (Paso 8.2) |
| `docker compose pull` y `docker compose up -d` | `docker compose pull` y `docker compose up -d` | `docker compose pull` y `docker compose up -d` |
| `logs db-init` → "Base ValExpress lista." | `logs valexpress-backend` → "Started ..." | abrir `http://IP_PUBLICA_FRONTEND` |

**SSMS:** `ssh -i $KEY -N -L 21433:${DB}:1433 ubuntu@$BE` y conectar a `127.0.0.1,21433`.
