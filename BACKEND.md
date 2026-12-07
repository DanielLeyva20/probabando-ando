# Backend · Spring Boot

API REST de ValExpress. Java 25 · Spring Boot 4 · Spring Data JPA (Hibernate) · SQL Server · Lombok · Swagger (springdoc) · Apache POI e iText (importar/exportar).

## Cómo levantarlo

**Con Docker** (junto con la base y el frontend), desde la raíz del proyecto:

```bash
docker compose up -d --build
docker compose logs -f backend     # esperar "Started ValExpressApplication"
```

**Sin Docker** (necesita Java 25 y la base corriendo en `localhost:1450`):

```bash
docker compose up -d sqlserver db-init      # solo la base
```

```powershell
.\mvnw.cmd spring-boot:run
```

En Git Bash o Linux: `./mvnw spring-boot:run`. Otros comandos útiles:

```powershell
.\mvnw.cmd clean compile        # solo compilar
.\mvnw.cmd clean package -DskipTests    # generar el .jar en target/
```

Swagger: http://localhost:8080/swagger-ui.html

## Variables de entorno

Se leen en `src/main/resources/application.properties`; si no las defines usa los valores por defecto.

| Variable | Para qué | Por defecto |
|---|---|---|
| `DB_URL` | Cadena JDBC | `jdbc:sqlserver://localhost:1450;databaseName=ValExpress;encrypt=true;trustServerCertificate=true` |
| `DB_USER` / `DB_PASSWORD` | Usuario y contraseña de SQL Server | `sa` / `Admin12345` |
| `PORT` | Puerto del backend | `8080` |
| `CORS_ORIGINS` | Orígenes del navegador permitidos (separados por coma) | `http://localhost:4200,http://localhost:5500,http://127.0.0.1:5500` |
| `DDL_AUTO` | Que Hibernate cree tablas (`none` = no toca la BD) | `none` |

Ejemplo en PowerShell: `$env:PORT=8081; .\mvnw.cmd spring-boot:run`

## Estructura (`src/main/java/hct/leyva/cespedes/daniel/`)

```text
ValExpressApplication.java     clase principal (@SpringBootApplication + main)
rest/CorsConfig.java           orígenes permitidos (CORS)
rest/ErrorHandler.java         respuestas 400, 404 y 409 en JSON
model/                         Ubigeo, Shipping, Addressee, Charge (tablas de la base)
repository/                    acceso a datos (Spring Data JPA)
service/                       lógica: guardar, actualizar, eliminar (lógico), restaurar; importar y exportar
rest/                          endpoints REST (controladores) y configuración (CORS, errores)
```

## Endpoints

| Recurso | Métodos |
|---|---|
| `/ubigeos` · `/shippings` · `/addressees` | `GET` (activos) · `POST` · `PUT /{id}` · `DELETE /{id}` (lógico) · `GET /eliminados` · `PUT /restaurar/{id}` |
| `/charges` | `GET` · `POST` · `PUT /{id}` · `DELETE /{id}` (borra de verdad) |
| `/api/shipping-archivo/importar/csv` · `/importar/excel` | `POST` con el campo `archivo` |
| `/api/shipping-archivo/exportar/excel` · `/exportar/pdf` | `GET` |

Cuerpos de ejemplo (`POST`):

```json
// /ubigeos
{ "department": "Lima", "province": "Cañete", "district": "Imperial", "direction": "Av 1" }

// /shippings  (addresseeId es un entero: la base no verifica ese id)
{ "code": "ENV-001", "weigh": 5, "statu": "ENVIADO", "ubigeo": { "id": 1 }, "addresseeId": 1 }

// /addressees
{ "names": "Ana", "lastnames": "Diaz", "number_cellphone": "999888777", "type_document": "DNI",
  "number_document": "12345678", "shipping": { "id": 1 }, "ubigeo": { "id": 1 } }

// /charges
{ "names": "Luis", "lastnames": "Perez", "shipping": { "id": 1 } }
```

Orden para crear datos: **Ubigeo → Shipping → Addressee → Charge**.

**Importar:** CSV o Excel con las columnas `id, code, weigh, statu, ubigeo_id, addressee_id` (la primera fila es la cabecera; el `id` se ignora). Ejemplos de 10 registros en `docs/`. Las filas con error se listan en `errores` y las válidas se guardan.

## Respuestas de error

| Código | Cuándo | Ejemplo |
|---|---|---|
| `400` | Falta un dato obligatorio | `{"ubigeo":"no debe ser nulo"}` |
| `404` | El id no existe | `{"error":"Shipping no encontrado"}` |
| `409` | Duplicado, texto demasiado largo o referencia inexistente | `{"error":"Dato duplicado, demasiado largo o referencia inexistente"}` |

## Imagen Docker

```bash
docker build -t valexpress-be:1.0 .
docker run -d --name valexpress-backend -p 8080:8080 -e DB_URL="jdbc:sqlserver://host.docker.internal:1450;databaseName=ValExpress;encrypt=true;trustServerCertificate=true" valexpress-be:1.0
```

## Errores frecuentes

| Lo que ves | Solución |
|---|---|
| `Port 8080 was already in use` | Cierra lo que use el 8080 o `$env:PORT=8081` |
| `Connection refused` / `Cannot open database "ValExpress"` | La base no está arriba o no se creó: `docker compose up -d sqlserver db-init` |
| `Login failed for user 'sa'` | La contraseña no coincide con la de SQL Server |
| `release version 25 not supported` | Instala JDK 25 y revisa `java -version` |

Catálogo completo en [ERRORES.md](ERRORES.md) (secciones 1 a 4). Detalle de lo que se corrigió: [corregirBE.md](corregirBE.md).
