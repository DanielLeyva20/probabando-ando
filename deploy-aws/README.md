# deploy-aws · un compose por instancia

Cada instancia EC2 levanta **solo su capa** con un compose que **baja la imagen de Docker Hub**. No se clona nada ni se compila nada en AWS.

| Archivo | Instancia | Imagen que baja | Puerto | Variables (`.env`) |
|---|---|---|---|---|
| `docker-compose-db.yml` | Base de datos (`t3.medium`) | `USUARIO/valexpress-db:1.0` | `1433` (aislado por Security Group) | `DOCKERHUB_USER`, `MSSQL_SA_PASSWORD`, `DB_NAME` |
| `docker-compose-be.yml` | Backend (`t3.small`) | `USUARIO/valexpress-be:1.0` | `8080` | `DOCKERHUB_USER`, `MSSQL_SA_PASSWORD`, `DB_NAME`, `DB_IP_PRIVADA`, `BE_PORT` |
| `docker-compose-fe.yml` | Frontend (`t3.micro`) | `USUARIO/valexpress-fe:1.0` | `80` | `DOCKERHUB_USER`, `BE_IP_PRIVADA`, `BE_PORT`, `FE_PORT` |
| `.env.example` | — | — | — | plantilla con todas las variables |

```text
Navegador ──► frontend :80 ──(IP privada)──► backend :8080 ──(IP privada)──► base de datos :1433
```

## Cómo se usa

El manual [../MANUAL-AWS.md](../MANUAL-AWS.md) crea estos archivos en cada instancia con un comando (no hace falta copiarlos a mano). En cada instancia, dentro de la carpeta con su compose y su `.env`:

```bash
docker compose pull          # baja la imagen
docker compose up -d         # la levanta
docker compose ps            # estado
docker compose logs --tail 30    # log
docker compose up -d --force-recreate    # recrear si cambiaste el .env
docker compose pull && docker compose up -d    # actualizar a una imagen nueva
```

Orden: **1.º base de datos → 2.º backend → 3.º frontend**.

## Las imágenes

Se construyen y suben **desde tu PC** (guía completa en [../IMAGENES.md](../IMAGENES.md)):

```powershell
$U = "TU_USUARIO_DOCKERHUB"   # <-- CAMBIAR
docker login -u $U
docker compose build
foreach ($n in "db","be","fe") { docker tag "valexpress-${n}:1.0" "$U/valexpress-${n}:1.0"; docker push "$U/valexpress-${n}:1.0" }
```

Deja los 3 repositorios en **Public** en Docker Hub para que las instancias bajen las imágenes sin iniciar sesión.

## Probado localmente

Estos tres compose se probaron en una sola PC levantando cada uno por separado (BD, backend y frontend), con `host.docker.internal` en lugar de las IP privadas: la cadena frontend → backend → base de datos funciona.
