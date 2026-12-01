# Errores posibles y cómo resolverlos

Cada tabla tiene tres columnas: **lo que ves** (el mensaje), **la causa** y **la solución**. Busca el texto del error con `Ctrl+F`.

**Primer paso para cualquier error:** mira el log del servicio que falla.

```bash
docker compose ps                  # ¿qué contenedor está caído o reiniciándose?
docker compose logs --tail 50 backend
docker compose logs --tail 50 sqlserver
docker compose logs db-init
docker compose logs --tail 50 frontend
```

Índice: [1. Spring Boot al arrancar](#1-spring-boot-al-arrancar) · [2. Conexión a la base](#2-conexión-a-la-base-de-datos) · [3. Spring Boot en ejecución (HTTP)](#3-spring-boot-en-ejecución-respuestas-http) · [4. Maven y Java](#4-maven-y-java) · [5. Docker y Docker Compose](#5-docker-y-docker-compose) · [6. SQL Server y el script](#6-sql-server-y-el-script) · [7. Angular y el navegador](#7-angular-y-el-navegador) · [8. nginx](#8-nginx-frontend-en-docker) · [9. Importar y exportar](#9-importar-y-exportar) · [10. SSMS y el túnel](#10-ssms-y-el-túnel-ssh) · [11. AWS](#11-aws)

---

## 1. Spring Boot al arrancar

| Lo que ves | Causa | Solución |
|---|---|---|
| `APPLICATION FAILED TO START ... Web server failed to start. Port 8080 was already in use.` | Otro programa (u otro backend) usa el 8080 | Ver quién: `netstat -ano \| findstr :8080` y cerrarlo con `taskkill /PID <número> /F`. O usa otro puerto: `$env:PORT=8081; .\mvnw.cmd spring-boot:run` |
| `Unable to find a @SpringBootConfiguration` / `Cannot find main class` | Falta la clase con `@SpringBootApplication` y `main` | Debe existir `ValExpressApplication.java` en `pe.edu.vallegrande.ValExpress` (ver [corregirBE.md](corregirBE.md)) |
| `NoSuchBeanDefinitionException: No qualifying bean of type '...Service'` / `Consider defining a bean of type` | Falta `@Service` (o `@Repository`) en la clase, o está fuera del paquete de la clase principal | Pon `@Service` y deja la clase dentro de `pe.edu.vallegrande.ValExpress...` |
| `No property 'xxx' found for type 'Entidad'` | Un método del repositorio (`findByXxx`, `existsByXxx`) nombra un campo que la entidad no tiene | Usa el nombre exacto del campo de la entidad (`findByCodeContaining`, no `findByCodigo...`) o borra el método |
| `Method expects at least 1 arguments but only found 0` | Un método `findByXxxContaining()` sin parámetro | Agrega el parámetro: `findByCodeContaining(String code)` |
| `Failed to determine a suitable driver class` / `Failed to configure a DataSource: 'url' attribute is not specified` | No se leyó `application.properties` o `DB_URL` está vacía | Revisa que `src/main/resources/application.properties` exista y que no hayas definido `DB_URL=` vacío |
| `Error creating bean with name 'entityManagerFactory'` + `Caused by:` | Hay una causa más abajo (BD, columna, entidad) | Baja al último `Caused by:` y busca ese texto en este documento |
| `Schema-validation: missing column [xxx] in table [yyy]` o `Invalid column name 'xxx'` | La entidad usa una columna que la tabla no tiene | Compara la entidad con `database/init/01_ValExpress.sql`; ajusta uno de los dos |
| `Invalid object name 'xxx'` | La tabla no existe en esa base | La base está vacía o es otra: ejecuta el script (sección 6) |
| `Found multiple @SpringBootConfiguration annotated classes` | Hay `@SpringBootApplication` en otra clase (por ejemplo en un repositorio) | Déjalo solo en `ValExpressApplication` |
| `PropertyValueException: not-null property references a null or transient value` | Se intentó guardar una entidad con un campo obligatorio vacío | Envía todos los campos obligatorios (`ubigeo`, `shipping`...) |

## 2. Conexión a la base de datos

El backend lee `DB_URL`, `DB_USER` y `DB_PASSWORD`. Para ver el error real: `docker compose logs backend` (o la terminal de `mvnw`).

| Lo que ves | Causa | Solución |
|---|---|---|
| `The TCP/IP connection to the host localhost, port 1450 has failed ... Connection refused` | La base no está encendida, o el puerto es otro | `docker compose ps`; si `sqlserver` no está `Up`, `docker compose up -d sqlserver db-init`. Comprueba el puerto del `.env` (`DB_PORT`) |
| `The TCP/IP connection to the host sqlserver, port 1433 has failed` (dentro de Docker) | El backend arrancó antes que la base | `docker compose up -d` (el `depends_on` ya espera). Si persiste: `docker compose restart backend` |
| `UnknownHostException: sqlserver` | Ejecutas el backend **fuera** de Docker con una URL que dice `sqlserver` | Fuera de Docker usa `localhost:1450`; `sqlserver` solo existe dentro del compose |
| `Login failed for user 'sa'` | La contraseña de `DB_PASSWORD` no coincide con la de SQL Server | Pon la misma en el `.env` / variables. Si la base ya se creó con otra, mira la sección 6 (cambiar contraseña) |
| `Cannot open database "ValExpress" requested by the login. The login failed.` | SQL Server está arriba pero **la base no existe**: el script no corrió | `docker compose logs db-init`; si falló, corrígelo y `docker compose up -d`. Para forzarlo: `docker compose down -v` y `docker compose up -d --build` |
| `PKIX path building failed` / `unable to find valid certification path` / `SSL ... certificate` | JDBC exige certificado de confianza | La URL debe llevar `encrypt=true;trustServerCertificate=true` (ya viene así) |
| `Login timeout expired` / `Connection timed out` | La IP o el puerto no se alcanzan (firewall, Security Group, IP privada equivocada) | Comprueba la IP, el puerto y la regla del Security Group (sección 11) |
| `Communications link failure` tras unos minutos | La base se reinició | `docker compose restart backend` |
| `Unable to determine Dialect without JDBC metadata` | No se pudo conectar a la base al arrancar | Mismo origen que los anteriores: arregla la conexión primero |

Probar la conexión **sin el backend**:

```bash
docker exec valexpress-sqlserver /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P Admin12345 -C -Q "SELECT name FROM sys.databases"
```

Debe aparecer `ValExpress` en la lista.

## 3. Spring Boot en ejecución (respuestas HTTP)

| Lo que ves | Causa | Solución |
|---|---|---|
| `400` con `{"campo":"no debe estar vacío"}` | Falta un dato obligatorio (validación) | Completa ese campo |
| `400` `JSON parse error` / `HttpMessageNotReadableException` | El JSON está mal formado o un tipo no coincide (texto en un campo numérico) | Revisa las comas y los tipos del cuerpo |
| `404` `{"error":"Shipping no encontrado"}` | El id no existe (o ya fue borrado) | Usa un id existente |
| `409` `{"error":"Dato duplicado, demasiado largo o referencia inexistente"}` | `code` o `number_document` repetidos, texto más largo que la columna, o `ubigeo`/`shipping` con un id que no existe | Cambia el valor repetido o usa un id válido |
| `403` `Invalid CORS request` | El navegador llama directo al backend desde un origen no permitido | Agrega el origen: `CORS_ORIGINS=http://localhost:4300` (separa varios con coma). Con el frontend en Docker no pasa: nginx quita el `Origin` |
| `404` en `/api/...` | Ruta mal escrita | Las de archivos son `/api/shipping-archivo/...`; las demás **no** llevan `/api` (`/ubigeos`, `/shippings`...) |
| `405 Method Not Allowed` | Método equivocado (por ejemplo `GET` a `/restaurar/{id}`) | Restaurar es `PUT /restaurar/{id}` |
| `500` y en el log `Could not write JSON: ... Infinite recursion` | Dos entidades se referencian entre sí al convertirse a JSON | `Shipping` guarda `addresseeId` (entero) justamente para evitarlo; no vuelvas a poner `Addressee` dentro de `Shipping` |
| `500` y en el log `LazyInitializationException` | Se leyó una relación perezosa fuera de la transacción | Usa relaciones `@ManyToOne` (por defecto cargan al leer) |
| `500` y en el log `ObjectNotFoundException: No row with the given identifier exists` | Una relación apunta a un id que no existe | Revisa ese id en la tabla (`Shipping.Addressee_id` no tiene FK en la base) |
| `500` y `UnsupportedOperationException: Unimplemented method` | Quedó un método generado automáticamente por el IDE (`getCode`, `getPrice`...) | Bórralo de la entidad ([corregirBE.md](corregirBE.md)) |
| Swagger no carga | El backend no está arriba o el puerto es otro | `docker compose logs backend`; abre `http://localhost:8080/swagger-ui.html` |
| Los datos eliminados siguen apareciendo | Falta la columna `deleted_at` en esa tabla de la base | Usa el script `01_ValExpress.sql` actualizado (tiene `deleted_at` en Ubigeo, Shipping y Addressee) |

## 4. Maven y Java

| Lo que ves | Causa | Solución |
|---|---|---|
| `release version 25 not supported` / `invalid target release: 25` / `Unsupported class file major version 69` | Tu Java es anterior al 25 | `java -version` debe decir 25. Instala JDK 25 y apunta `JAVA_HOME` a él: `setx JAVA_HOME "C:\Program Files\Java\jdk-25"` y abre una terminal nueva |
| `The JAVA_HOME environment variable is not defined correctly` | `JAVA_HOME` vacío o mal puesto | Igual que arriba |
| `'mvnw.cmd' is not recognized` | No estás en la carpeta del proyecto | `cd` a la carpeta que tiene `pom.xml` |
| `./mvnw: Permission denied` (Linux / Git Bash) | Falta permiso de ejecución | `chmod +x mvnw` |
| `./mvnw: /bin/sh^M: bad interpreter` | `mvnw` quedó con saltos de línea de Windows | El `.gitattributes` lo evita; si pasó: `sed -i 's/\r$//' mvnw` |
| `Could not transfer artifact ... Connect timed out` / `Unknown host repo.maven.apache.org` | Sin Internet o un proxy bloquea Maven Central | Comprueba la red; en el instituto pide acceso a `repo.maven.apache.org` o usa una red libre |
| `package xxx does not exist` / `cannot find symbol` en `getXxx()` | Import equivocado, o Lombok no procesó la clase | Revisa el import (`...ValExpress.services`, no `.service`); compila desde Maven (`.\mvnw.cmd clean compile`): el IDE puede mostrar rojo falso |
| El IDE marca errores pero `mvnw compile` pasa | Caché del IDE (Language Support for Java) | VS Code: `Java: Clean Java Language Server Workspace` y reinicia |
| `OutOfMemoryError` al compilar en Docker | Docker Desktop con poca memoria | Docker Desktop → Settings → Resources → Memory: 4 GB o más |

## 5. Docker y Docker Compose

| Lo que ves | Causa | Solución |
|---|---|---|
| `error during connect ... dockerDesktopLinuxEngine: The system cannot find the file specified` / `Cannot connect to the Docker daemon` | Docker Desktop no está encendido | Abre Docker Desktop y espera a que diga *Engine running* |
| `port is already allocated` / `Bind for 0.0.0.0:1450 failed` | Otro programa o contenedor usa ese puerto | `docker ps` (¿hay otro contenedor?), o cambia el puerto en `.env` (`DB_PORT`, `BE_PORT`, `FE_PORT`) |
| `container valexpress-sqlserver is unhealthy` / `dependency failed to start` | SQL Server no llegó a arrancar | `docker compose logs sqlserver`. Causas típicas: contraseña débil (mínimo 8 caracteres con mayúscula, minúscula y número) o poca memoria (SQL Server pide ~2 GB: Docker Desktop → Resources) |
| `service "db-init" didn't complete successfully: exit 1` | El script SQL falló | `docker compose logs db-init` muestra la línea con error |
| `db-init` con `$'\r': command not found` / `bad interpreter` | `init-db.sh` quedó con saltos de línea de Windows (CRLF) | Confirma `.gitattributes` (`*.sh text eol=lf`), borra el clon y clona otra vez. En Windows: `git config --global core.autocrlf false` antes de clonar |
| `La base ValExpress ya existe: no se toca nada.` (en `db-init`) | **No es un error:** la base ya estaba creada | Para recrearla de cero: `docker compose down -v` y `docker compose up -d --build` |
| `required variable MSSQL_SA_PASSWORD is missing a value` | Falta el `.env` o está vacío | Debe existir `.env` junto a `docker-compose.yml`, con `MSSQL_SA_PASSWORD=...` |
| `pull access denied` / `failed to resolve source metadata` / `toomanyrequests` | Sin Internet, o límite de descargas de Docker Hub | Comprueba la red; `docker login`; espera unos minutos y repite |
| `no matching manifest for linux/arm64` (Mac con chip M) | SQL Server solo existe para amd64 | Docker Desktop → Settings → *Use Rosetta* y agrega `platform: linux/amd64` al servicio `sqlserver` |
| `no space left on device` | Disco de Docker lleno | `docker system prune -af` y repite |
| El build del frontend dice `npm ERR!` / `npm ci can only install packages when your package.json and package-lock.json are in sync` | Dependencias desincronizadas o sin red | `cd frontend`, `npm install` (actualiza el lock), y vuelve a construir |
| Cambié el `.env` y no se nota | Docker lee las variables al **crear** el contenedor | `docker compose up -d --force-recreate` |
| Cambié el código y sigue igual | Imagen vieja | `docker compose up -d --build` (o `--build backend`) |
| Contenedor `Restarting` en bucle | Falla al arrancar y Docker lo reintenta | `docker compose logs --tail 50 <servicio>`: la causa está arriba |
| Quiero empezar de cero | — | `docker compose down -v` y `docker compose up -d --build` |
| `denied: requested access to the resource is denied` / `pull access denied` / `manifest ... not found` (subir o bajar imágenes de Docker Hub) | Sin sesión, usuario mal escrito o etiqueta que no se subió | Mira la tabla de errores de [IMAGENES.md](IMAGENES.md) |

## 6. SQL Server y el script

| Lo que ves | Causa | Solución |
|---|---|---|
| `Password validation failed. The password does not meet SQL Server password policy requirements` | Contraseña de `sa` débil | Mínimo 8 caracteres con mayúscula, minúscula y número (`Admin12345` cumple) |
| Cambié `MSSQL_SA_PASSWORD` y el backend sigue con `Login failed` | SQL Server toma la contraseña **solo la primera vez** que crea sus datos | `docker compose down -v` (borra los datos) y vuelve a levantar con la contraseña nueva en `.env` |
| `Database 'ValExpress' already exists. Choose a different database name.` | El script se ejecutó a mano con la base ya creada | Es inofensivo (no borra nada); para empezar limpio: `docker compose down -v` |
| `Msg 547 ... The INSERT statement conflicted with the FOREIGN KEY constraint "FK_Shipping_ubigeo"` | Guardas un envío con un `ubigeo` que no existe | Crea primero el ubigeo (orden: Ubigeo → Envío → Destinatario → Cargo) |
| `Msg 2627 / 2601 ... Violation of UNIQUE KEY constraint` | `code` de envío o `number_document` repetidos | Usa valores distintos (el backend lo devuelve como `409`) |
| `Msg 8152 String or binary data would be truncated` | Texto más largo que la columna (`number_cellphone` son 9, `type_document` 3, `number_document` 12) | Acorta el dato |
| `Invalid column name 'deleted_at'` | La base se creó con un script antiguo, sin esa columna | `docker compose down -v` y levanta de nuevo con el script actual |
| `number_document` devuelve espacios al final (`"12345678    "`) | La columna es `char(12)`: SQL Server rellena con espacios | Es normal; la pantalla los recorta |
| Ver los datos desde la terminal | — | `docker exec valexpress-sqlserver /opt/mssql-tools18/bin/sqlcmd -S localhost -U sa -P Admin12345 -C -d ValExpress -Q "SELECT * FROM Shipping"` |

## 7. Angular y el navegador

| Lo que ves | Causa | Solución |
|---|---|---|
| `'ng' is not recognized` / `ng: command not found` | Angular CLI no instalado | `npm install -g @angular/cli@19`, o usa `npx ng serve` dentro de `frontend/` |
| `Cannot find module '@angular/core'` / `node_modules` faltante | No se instalaron las dependencias | `cd frontend` y `npm install` |
| `Port 4200 is already in use` | Otro `ng serve` o el contenedor del frontend usan el 4200 | `docker compose stop frontend` o cierra el otro; o `ng serve --port 4300` (y `CORS_ORIGINS=http://localhost:4300` en el backend) |
| `The Angular CLI requires a minimum Node.js version` / `Unsupported engine` | Node demasiado antiguo | Instala Node 22 (`node -v`) |
| La página carga pero la tabla sale vacía y la franja roja dice **"No se pudo conectar con el backend"** | El backend no responde | Comprueba `http://localhost:8080/swagger-ui.html`; con `ng serve` el backend debe estar en el 8080 |
| Pantalla en blanco | Error de JavaScript | Abre la consola del navegador (`F12` → *Console*) y lee el primer error |
| Franja roja con el nombre del campo y `no debe estar vacío` | El backend rechazó el dato (validación) | Completa ese campo |
| Franja roja `Dato duplicado, demasiado largo o referencia inexistente` | Respuesta `409` del backend | Cambia el código o documento repetido, o elige un ubigeo existente |
| En la consola: `Failed to load resource: 409` | Es el `409` anterior | No es un fallo del programa |
| Al recargar `/tablas/shippings` aparece `404` | El servidor no devuelve `index.html` para las rutas de Angular | Con el contenedor ya está resuelto (`try_files`); con otro servidor estático configura el *fallback* a `index.html` |
| `NG0303` / `NG8002 Can't bind to 'ngModel'` al compilar | Falta importar `FormsModule` en el componente | Debe estar en el `imports` de `PaginaComponent` |
| `Property 'xxx' does not exist on type` (TypeScript) | Campo no declarado | Declara el campo en el componente |
| El selector (lista desplegable) sale vacío | La tabla relacionada no tiene datos | Crea antes un Ubigeo / un Envío |

## 8. nginx (frontend en Docker)

| Lo que ves | Causa | Solución |
|---|---|---|
| `502 Bad Gateway` | nginx no alcanza el backend | `docker compose ps` (¿backend `Up`?); en AWS revisa `BE_IP_PRIVADA` en `deploy-aws/.env` |
| `host not found in upstream "backend"` en el log de nginx | El nombre `backend` no existe en esa red | En Compose se resuelve solo; fuera de Compose usa `-e BACKEND_URL=http://host.docker.internal:8080` |
| `504 Gateway Time-out` | El backend tarda o está bloqueado | `docker compose logs backend` |
| `413 Request Entity Too Large` al importar | Archivo mayor a 10 MB | Usa un archivo menor o sube `client_max_body_size` en `frontend/nginx.conf.template` |
| `403` en `POST`/`PUT`/`DELETE` pero `GET` funciona | Llega la cabecera `Origin` al backend | `nginx.conf.template` debe tener `proxy_set_header Origin "";` (ya viene) |
| Cambié `nginx.conf.template` y no se nota | Imagen vieja | `docker compose up -d --build frontend` |

## 9. Importar y exportar

| Lo que ves | Causa | Solución |
|---|---|---|
| `Importados: 0. Errores: No se pudo guardar ENV-001: ... FOREIGN KEY ... FK_Shipping_ubigeo` | El `ubigeo_id` del archivo no existe | Crea primero ese ubigeo o corrige el id |
| `Errores: ... For input string: "x"` | Una columna numérica (`weigh`, `ubigeo_id`, `addressee_id`) trae texto | Corrige esa fila |
| `Errores: ... Duplicate / UNIQUE KEY ...` | El `code` ya existe | Usa códigos nuevos |
| `Línea N: número insuficiente de columnas` | Faltan columnas en el CSV | Deben ser 6: `id,code,weigh,statu,ubigeo_id,addressee_id` |
| Caracteres raros (`Ã±`) | El CSV no está en UTF-8 | Guárdalo como *CSV UTF-8* |
| Importa solo algunas filas | Es lo esperado: guarda las válidas y lista las inválidas | Lee el mensaje de errores |
| El PDF no se abre | El navegador bloqueó la ventana emergente | Permite ventanas emergentes para el sitio |
| El Excel descargado dice "formato no válido" | Se guardó una respuesta de error | Abre `http://localhost:8080/api/shipping-archivo/exportar/excel` y revisa que no sea un JSON de error |

## 10. SSMS y el túnel SSH

| Lo que ves | Causa | Solución |
|---|---|---|
| Local: `A network-related or instance-specific error ... (provider: TCP Provider, error: 40)` | Servidor mal escrito o base apagada | Servidor `127.0.0.1,1450` (con **coma**, no dos puntos); `docker compose ps` |
| `Login failed for user 'sa'` (error 18456) | Contraseña incorrecta, o el puerto del túnel lo ocupa otro SQL Server | Revisa la contraseña; con el túnel, el proceso que escucha el 21433 debe llamarse `ssh` |
| `La cadena de certificados fue emitida por una entidad que no es de confianza` | Falta marcar el certificado | SSMS → Opciones → **Confiar en el certificado del servidor** |
| `error: 1225` / "El equipo remoto rechazó la conexión" (túnel) | El túnel no está activo | Lanza de nuevo `ssh -i $KEY -N -L 21433:${DB}:1433 ubuntu@$BE` y no cierres esa ventana |
| `bind [127.0.0.1]:21433: Address already in use` | Ese puerto está ocupado | Usa otro (`21434`) en el comando y en SSMS |
| `channel 2: open failed: connect failed: Connection timed out` | El backend no llega a la base | Revisa que `sg-<prefijo>-db` acepte el 1433 desde `sg-<prefijo>-backend` y que `$DB` sea la **IP privada** correcta |
| `Permission denied (publickey)` | `.pem` equivocado o usuario distinto a `ubuntu` | Usa la llave con la que se lanzó la instancia y `ubuntu@` |
| El comando del túnel no hace nada y vuelve al prompt | Escribiste `$DB:1433` sin llaves | Debe ser `${DB}` |

## 11. AWS

Los errores de SSH, Security Groups, descarga de imágenes y ejecución están en la sección **Problemas frecuentes** de [MANUAL-AWS.md](MANUAL-AWS.md). Los más comunes:

| Lo que ves | Solución rápida |
|---|---|
| `Connection timed out` al entrar por SSH | Tu IP cambió: edita la regla SSH **Mi IP** del grupo |
| `pull access denied` / `manifest ... not found` al hacer `docker compose pull` | Usuario mal escrito en el `.env`, imagen privada o imagen sin subir (Paso 0 del manual) |
| El backend: `TCP/IP connection ... failed` | `DB_IP_PRIVADA` mal puesta o falta la regla 1433 desde el SG del backend |
| La web carga sin datos / `502` | `BE_IP_PRIVADA` mal puesta en el frontend |
| `Test-NetConnection <IP_PUBLICA_BD> -Port 1433` da `True` | La BD **no** está aislada: quita cualquier regla `0.0.0.0/0` de `sg-<prefijo>-db` |
