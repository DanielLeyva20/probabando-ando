# Frontend · Angular

Proyecto creado con:

```bash
ng new frontend --style=css --routing --ssr=false
```

Angular 19, componentes *standalone*, CSS simple (sin librerías de estilos).

## Comandos (dentro de esta carpeta, `frontend/`)

| Para | Comando |
|---|---|
| Instalar dependencias (la primera vez) | `npm install` |
| Levantar en desarrollo → http://localhost:4200 | `ng serve` (o `npx ng serve` si no tienes Angular CLI) |
| Compilar para producción (sale en `dist/frontend/browser`) | `ng build --configuration production` |
| Instalar Angular CLI | `npm install -g @angular/cli@19` |

`ng serve` necesita el **backend corriendo en `http://localhost:8080`**: `proxy.conf.json` reenvía a él las llamadas `/ubigeos`, `/shippings`, `/addressees`, `/charges` y `/api`. Así el navegador solo habla con el 4200 y no hay problemas de CORS.

Si usas otro puerto (`ng serve --port 4300`), arranca el backend con `CORS_ORIGINS=http://localhost:4300`.

## Con Docker

La imagen compila Angular y lo sirve con nginx. Desde la raíz del proyecto:

```bash
docker compose up -d --build frontend
```

O suelta (desde esta carpeta):

```bash
docker build -t valexpress-fe:1.0 .
docker run -d --name valexpress-frontend -p 4200:80 -e BACKEND_URL=http://host.docker.internal:8080 valexpress-fe:1.0
```

`BACKEND_URL` es a dónde reenvía nginx las llamadas (en Compose: `http://backend:8080`; en AWS: la IP privada del backend). La plantilla está en `nginx.conf.template`.

## Estructura

```text
frontend/
├─ Dockerfile · nginx.conf.template · .dockerignore   imagen Docker
├─ proxy.conf.json                  proxy de "ng serve" hacia el backend
└─ src/app/
   ├─ entidades.ts                  las 4 tablas: ruta, campos y si se elimina de forma lógica
   ├─ api.service.ts                todas las llamadas HTTP al backend
   ├─ pagina/                       UNA pantalla que sirve para las 4 tablas
   │  ├─ pagina.component.ts        la lógica: cargar, guardar, editar, eliminar, restaurar, importar, exportar
   │  ├─ pagina.component.html      formulario + tabla
   │  └─ pagina.component.css
   ├─ app.routes.ts                 rutas: /tablas/ubigeos, /tablas/shippings, /tablas/addressees, /tablas/charges
   ├─ app.component.*               barra superior con las 4 pestañas
   └─ app.config.ts                 activa el router y HttpClient
```

Las páginas van bajo `/tablas/...` a propósito: las rutas del backend (`/ubigeos`, `/shippings`...) no deben coincidir con las de Angular, o al recargar la página nginx mandaría la petición al backend.

## Cómo funciona

1. `app.routes.ts` abre `PaginaComponent` y le dice qué tabla mostrar (`data: { entidad: 'ubigeos' }`).
2. `PaginaComponent` lee esa tabla en `entidades.ts` y dibuja el formulario y la tabla con sus campos.
3. Los campos con `rel` (por ejemplo `ubigeo` en un envío) son listas desplegables: se llenan con los registros de la otra tabla.
4. Al guardar, el cuerpo se envía con `ApiService` (`POST` si es nuevo, `PUT` si se edita).
5. Los errores del backend (`400`, `404`, `409`) se muestran en una franja roja.

**Agregar un campo:** añádelo al `campos` de esa tabla en `entidades.ts` (y al backend). No hay que tocar el HTML.

## Errores frecuentes

| Lo que ves | Solución |
|---|---|
| `'ng' is not recognized` | `npm install -g @angular/cli@19`, o `npx ng serve` |
| `Cannot find module '@angular/core'` | `npm install` |
| `Port 4200 is already in use` | Cierra el otro `ng serve` o `docker compose stop frontend` |
| "No se pudo conectar con el backend" | Levanta el backend (`http://localhost:8080/swagger-ui.html` debe abrir) |
| `ng build` falla en Docker con `npm ERR!` | `npm install` en esta carpeta y reconstruye |

Más en [../ERRORES.md](../ERRORES.md) (secciones 7 y 8).
