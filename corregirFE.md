# corregirFE.md — Frontend ValExpress (Angular 19 + CSS)

Proyecto creado con Angular CLI 19:

```bash
ng new frontend --style=css --routing --ssr=false
cd frontend
```

Luego se reemplazan/crean los archivos de abajo (cada uno en la misma ruta, dentro de `frontend/`).

## Cómo usarlo

```bash
cd frontend
npm install
ng serve          # http://localhost:4200  (necesita el backend en http://localhost:8080)
```

Con Docker (desde la raíz del proyecto): `docker compose up -d --build` y abrir http://localhost:4200.

- `ng serve` reenvía las llamadas al backend con `proxy.conf.json` (hay que enlazarlo en `angular.json`, ver más abajo).
- Si usas otro puerto, arranca el backend con `CORS_ORIGINS=http://localhost:PUERTO`.
- Las páginas van bajo `/tablas/...` para no chocar con las rutas del backend (`/ubigeos`, `/shippings`...).

Qué hace: una pestaña por tabla (Ubigeos, Envíos, Destinatarios, Cargos) con formulario, tabla, editar, eliminar, ver eliminados y restaurar. En Envíos también importa (CSV o Excel) y exporta (Excel y PDF). Los errores del backend (400, 404, 409) salen en una franja roja.

Orden para crear datos: Ubigeo, Envío, Destinatario, Cargo.

## Cambios en archivos que genera Angular

**`angular.json`**: dentro de `projects → frontend → architect → serve`, agrega `options` con el proxy:

```json
"serve": {
  "builder": "@angular-devkit/build-angular:dev-server",
  "options": {
    "proxyConfig": "proxy.conf.json"
  },
  ...
}
```

**`src/index.html`**: cambia el `<title>` a `ValExpress`.

## `frontend/proxy.conf.json`

```json
{
  "/ubigeos": { "target": "http://localhost:8080", "secure": false },
  "/shippings": { "target": "http://localhost:8080", "secure": false },
  "/addressees": { "target": "http://localhost:8080", "secure": false },
  "/charges": { "target": "http://localhost:8080", "secure": false },
  "/api": { "target": "http://localhost:8080", "secure": false }
}
```

## `frontend/src/styles.css`

```css
/* Estilos globales */
body {
  font-family: Arial, sans-serif;
  margin: 0;
  background: #f4f6f8;
  color: #222;
}

button {
  padding: 7px 12px;
  cursor: pointer;
  margin-right: 4px;
}
```

## `frontend/src/app/entidades.ts`

```typescript
// Cada tabla de la BD: su ruta en el backend y los campos del formulario.
// "rel" indica que el campo es otra tabla (se elige en una lista desplegable).
// "logica" indica que se elimina de forma lógica (se puede ver y restaurar).

export interface Campo {
  nombre: string;
  titulo: string;
  tipo?: string;
  rel?: string;
}

export interface Entidad {
  titulo: string;
  ruta: string;
  logica: boolean;
  etiqueta?: (item: any) => string;
  campos: Campo[];
}

export const entidades: Record<string, Entidad> = {
  ubigeos: {
    titulo: 'Ubigeos',
    ruta: '/ubigeos',
    logica: true,
    etiqueta: (u) => u.district + ' (' + u.direction + ')',
    campos: [
      { nombre: 'department', titulo: 'Departamento' },
      { nombre: 'province', titulo: 'Provincia' },
      { nombre: 'district', titulo: 'Distrito' },
      { nombre: 'direction', titulo: 'Dirección' }
    ]
  },
  shippings: {
    titulo: 'Envíos',
    ruta: '/shippings',
    logica: true,
    etiqueta: (s) => s.code,
    campos: [
      { nombre: 'code', titulo: 'Código' },
      { nombre: 'weigh', titulo: 'Peso', tipo: 'number' },
      { nombre: 'statu', titulo: 'Estado' },
      { nombre: 'ubigeo', titulo: 'Ubigeo', rel: 'ubigeos' },
      { nombre: 'addresseeId', titulo: 'Id destinatario', tipo: 'number' }
    ]
  },
  addressees: {
    titulo: 'Destinatarios',
    ruta: '/addressees',
    logica: true,
    campos: [
      { nombre: 'names', titulo: 'Nombres' },
      { nombre: 'lastnames', titulo: 'Apellidos' },
      { nombre: 'number_cellphone', titulo: 'Celular' },
      { nombre: 'type_document', titulo: 'Tipo doc.' },
      { nombre: 'number_document', titulo: 'N° documento' },
      { nombre: 'shipping', titulo: 'Envío', rel: 'shippings' },
      { nombre: 'ubigeo', titulo: 'Ubigeo', rel: 'ubigeos' }
    ]
  },
  charges: {
    titulo: 'Cargos',
    ruta: '/charges',
    logica: false,
    campos: [
      { nombre: 'names', titulo: 'Nombres' },
      { nombre: 'lastnames', titulo: 'Apellidos' },
      { nombre: 'shipping', titulo: 'Envío', rel: 'shippings' }
    ]
  }
};
```

## `frontend/src/app/api.service.ts`

```typescript
import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';

// Todas las llamadas al backend. Las rutas son relativas (/ubigeos, /shippings...):
//  - con "ng serve" las reenvía proxy.conf.json
//  - en Docker las reenvía nginx
@Injectable({ providedIn: 'root' })
export class ApiService {
  constructor(private http: HttpClient) {}

  listar(ruta: string) {
    return firstValueFrom(this.http.get<any[]>(ruta));
  }

  crear(ruta: string, cuerpo: any) {
    return firstValueFrom(this.http.post<any>(ruta, cuerpo));
  }

  actualizar(ruta: string, cuerpo: any) {
    return firstValueFrom(this.http.put<any>(ruta, cuerpo));
  }

  eliminar(ruta: string) {
    return firstValueFrom(this.http.delete<any>(ruta));
  }

  restaurar(ruta: string) {
    return firstValueFrom(this.http.put<any>(ruta, {}));
  }

  importar(tipo: string, archivo: File) {
    const datos = new FormData();
    datos.append('archivo', archivo);
    return firstValueFrom(this.http.post<any>('/api/shipping-archivo/importar/' + tipo, datos));
  }

  descargar(tipo: string) {
    return firstValueFrom(this.http.get('/api/shipping-archivo/exportar/' + tipo, { responseType: 'blob' }));
  }
}
```

## `frontend/src/app/app.config.ts`

```typescript
import { provideHttpClient } from '@angular/common/http';
import { ApplicationConfig, provideZoneChangeDetection } from '@angular/core';
import { provideRouter } from '@angular/router';

import { routes } from './app.routes';

export const appConfig: ApplicationConfig = {
  providers: [provideZoneChangeDetection({ eventCoalescing: true }), provideRouter(routes), provideHttpClient()]
};
```

## `frontend/src/app/app.routes.ts`

```typescript
import { Routes } from '@angular/router';
import { PaginaComponent } from './pagina/pagina.component';

// Las páginas van bajo /tablas/... para no chocar con las rutas del backend (/ubigeos, /shippings...)
export const routes: Routes = [
  { path: '', redirectTo: 'tablas/ubigeos', pathMatch: 'full' },
  { path: 'tablas/ubigeos', component: PaginaComponent, data: { entidad: 'ubigeos' } },
  { path: 'tablas/shippings', component: PaginaComponent, data: { entidad: 'shippings' } },
  { path: 'tablas/addressees', component: PaginaComponent, data: { entidad: 'addressees' } },
  { path: 'tablas/charges', component: PaginaComponent, data: { entidad: 'charges' } },
  { path: '**', redirectTo: 'tablas/ubigeos' }
];
```

## `frontend/src/app/app.component.ts`

```typescript
import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent {}
```

## `frontend/src/app/app.component.html`

```html
<header>
  <h1>ValExpress</h1>
  <nav>
    <a routerLink="/tablas/ubigeos" routerLinkActive="activa">Ubigeos</a>
    <a routerLink="/tablas/shippings" routerLinkActive="activa">Envíos</a>
    <a routerLink="/tablas/addressees" routerLinkActive="activa">Destinatarios</a>
    <a routerLink="/tablas/charges" routerLinkActive="activa">Cargos</a>
  </nav>
</header>

<main>
  <router-outlet />
</main>
```

## `frontend/src/app/app.component.css`

```css
header {
  background: #1f3a5f;
  color: white;
  padding: 12px 24px;
}

h1 {
  margin: 0 0 8px;
  font-size: 22px;
}

nav a {
  color: white;
  text-decoration: none;
  padding: 8px 14px;
  font-size: 15px;
  display: inline-block;
}

nav a.activa {
  background: white;
  color: #1f3a5f;
  border-radius: 4px;
}

main {
  padding: 16px 24px;
}
```

## `frontend/src/app/pagina/pagina.component.ts`

```typescript
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { ApiService } from '../api.service';
import { Campo, Entidad, entidades } from '../entidades';

// Una sola pantalla que sirve para las 4 tablas: la tabla se elige en app.routes.ts (data.entidad)
@Component({
  selector: 'app-pagina',
  imports: [FormsModule],
  templateUrl: './pagina.component.html',
  styleUrl: './pagina.component.css'
})
export class PaginaComponent implements OnInit {
  clave = '';                              // ubigeos, shippings, addressees o charges
  entidad!: Entidad;                       // configuración de esa tabla (entidades.ts)
  verEliminados = false;                   // ¿se muestran los eliminados?
  editandoId: number | null = null;        // id del registro que se edita (null = nuevo)
  filas: any[] = [];                       // registros de la tabla
  listas: Record<string, any[]> = {};      // registros para las listas desplegables
  formulario: Record<string, any> = {};    // valores del formulario
  archivo: File | null = null;             // archivo elegido para importar
  mensaje = '';
  esError = false;

  constructor(private ruta: ActivatedRoute, private api: ApiService) {}

  ngOnInit() {
    this.clave = this.ruta.snapshot.data['entidad'];
    this.entidad = entidades[this.clave];
    this.intentar(() => this.abrir());
  }

  // ---------- Cargar datos ----------

  async abrir() {
    this.verEliminados = false;
    this.editandoId = null;
    this.formulario = {};
    await this.cargarListas();
    await this.cargarFilas();
  }

  async cargarListas() {
    for (const campo of this.entidad.campos) {
      if (campo.rel) {
        this.listas[campo.rel] = await this.api.listar(entidades[campo.rel].ruta);
      }
    }
  }

  async cargarFilas() {
    this.filas = await this.api.listar(this.entidad.ruta + (this.verEliminados ? '/eliminados' : ''));
  }

  // ---------- Mostrar ----------

  etiqueta(rel: string, item: any): string {
    return entidades[rel].etiqueta!(item);
  }

  valor(fila: any, campo: Campo): string {
    const dato = fila[campo.nombre];
    if (dato === null || dato === undefined) return '';
    if (campo.rel) return this.etiqueta(campo.rel, dato);
    return typeof dato === 'string' ? dato.trim() : dato;
  }

  // ---------- Acciones ----------

  async guardar() {
    await this.intentar(async () => {
      const cuerpo: Record<string, any> = {};
      for (const campo of this.entidad.campos) {
        const dato = this.formulario[campo.nombre];
        cuerpo[campo.nombre] = campo.rel ? { id: dato } : dato;
      }

      if (this.editandoId) {
        await this.api.actualizar(this.entidad.ruta + '/' + this.editandoId, cuerpo);
      } else {
        await this.api.crear(this.entidad.ruta, cuerpo);
      }
      await this.abrir();
      this.avisar('Guardado');
    });
  }

  // Pasa los datos de la fila al formulario para editarlos
  editar(fila: any) {
    this.editandoId = fila.id;
    const datos: Record<string, any> = {};
    for (const campo of this.entidad.campos) {
      const dato = fila[campo.nombre];
      if (campo.rel) datos[campo.nombre] = dato ? dato.id : null;
      else datos[campo.nombre] = typeof dato === 'string' ? dato.trim() : dato;
    }
    this.formulario = datos;
    window.scrollTo(0, 0);
  }

  cancelar() {
    this.intentar(() => this.abrir());
  }

  async eliminar(id: number) {
    if (!confirm('¿Eliminar este registro?')) return;
    await this.intentar(async () => {
      await this.api.eliminar(this.entidad.ruta + '/' + id);
      await this.cargarFilas();
      this.avisar('Eliminado');
    });
  }

  async restaurar(id: number) {
    await this.intentar(async () => {
      await this.api.restaurar(this.entidad.ruta + '/restaurar/' + id);
      await this.cargarFilas();
      this.avisar('Restaurado');
    });
  }

  async alternarEliminados() {
    await this.intentar(async () => {
      this.verEliminados = !this.verEliminados;
      this.editandoId = null;
      await this.cargarFilas();
    });
  }

  // ---------- Importar y exportar envíos ----------

  elegirArchivo(evento: Event) {
    this.archivo = (evento.target as HTMLInputElement).files?.[0] ?? null;
  }

  async importar() {
    if (!this.archivo) {
      this.avisar('Elige un archivo .csv o .xlsx', true);
      return;
    }
    await this.intentar(async () => {
      const tipo = this.archivo!.name.toLowerCase().endsWith('.csv') ? 'csv' : 'excel';
      const resultado = await this.api.importar(tipo, this.archivo!);
      await this.cargarFilas();

      const hayErrores = resultado.errores.length > 0;
      this.avisar(
        'Importados: ' + resultado.importados + (hayErrores ? '. Errores: ' + resultado.errores.join(' | ') : ''),
        hayErrores
      );
    });
  }

  async exportar(tipo: string) {
    await this.intentar(async () => {
      const url = URL.createObjectURL(await this.api.descargar(tipo));
      if (tipo === 'pdf') {
        window.open(url, '_blank');
      } else {
        const enlace = document.createElement('a');
        enlace.href = url;
        enlace.download = 'envios.xlsx';
        enlace.click();
      }
    });
  }

  // ---------- Mensajes y errores ----------

  avisar(texto: string, esError = false) {
    this.mensaje = texto;
    this.esError = esError;
  }

  // Ejecuta una acción y muestra el error en pantalla si falla
  async intentar(accion: () => Promise<void>) {
    try {
      await accion();
    } catch (e) {
      this.avisar(this.textoDelError(e), true);
    }
  }

  // El backend responde {"error": "..."} o {"campo": "mensaje", ...}
  textoDelError(e: unknown): string {
    if (e instanceof HttpErrorResponse) {
      if (e.status === 0) return 'No se pudo conectar con el backend';
      const cuerpo = e.error;
      if (cuerpo && typeof cuerpo === 'object') {
        if (cuerpo.error) return cuerpo.error;
        const lineas = Object.entries(cuerpo).map(([campo, msg]) => campo + ': ' + msg);
        if (lineas.length) return lineas.join(' | ');
      }
      return 'Error en el servidor (' + e.status + ')';
    }
    return e instanceof Error ? e.message : 'Error inesperado';
  }
}
```

## `frontend/src/app/pagina/pagina.component.html`

```html
<h2>{{ entidad.titulo }}{{ verEliminados ? ' (eliminados)' : '' }}</h2>

@if (mensaje) {
  <div class="mensaje" [class.error]="esError">{{ mensaje }}</div>
}

<!-- Formulario: un campo por cada campo de la tabla -->
<form #f="ngForm" (ngSubmit)="guardar()">
  @for (campo of entidad.campos; track campo.nombre) {
    <label>
      {{ campo.titulo }}
      @if (campo.rel) {
        <select [name]="campo.nombre" [(ngModel)]="formulario[campo.nombre]" required>
          <option [ngValue]="undefined">-- elegir --</option>
          @for (item of listas[campo.rel]; track item.id) {
            <option [ngValue]="item.id">{{ etiqueta(campo.rel, item) }}</option>
          }
        </select>
      } @else {
        <input [name]="campo.nombre" [type]="campo.tipo || 'text'" [(ngModel)]="formulario[campo.nombre]" required>
      }
    </label>
  }
  <button type="submit" [disabled]="f.invalid">{{ editandoId ? 'Actualizar' : 'Guardar' }}</button>
  @if (editandoId) {
    <button type="button" (click)="cancelar()">Cancelar</button>
  }
</form>

@if (entidad.logica) {
  <button type="button" class="separado" (click)="alternarEliminados()">
    {{ verEliminados ? 'Ver activos' : 'Ver eliminados' }}
  </button>
}

<!-- Tabla -->
<div class="tabla-caja">
  <table>
    <thead>
      <tr>
        @for (campo of entidad.campos; track campo.nombre) {
          <th>{{ campo.titulo }}</th>
        }
        <th>Acciones</th>
      </tr>
    </thead>
    <tbody>
      @for (fila of filas; track fila.id) {
        <tr>
          @for (campo of entidad.campos; track campo.nombre) {
            <td>{{ valor(fila, campo) }}</td>
          }
          <td>
            @if (verEliminados) {
              <button type="button" (click)="restaurar(fila.id)">Restaurar</button>
            } @else {
              <button type="button" (click)="editar(fila)">Editar</button>
              <button type="button" (click)="eliminar(fila.id)">Eliminar</button>
            }
          </td>
        </tr>
      }
    </tbody>
  </table>
</div>

<!-- Solo en Envíos -->
@if (clave === 'shippings') {
  <section class="extras">
    <h3>Importar y exportar envíos</h3>
    <p>Columnas del archivo: id, code, weigh, statu, ubigeo_id, addressee_id</p>
    <input type="file" accept=".csv,.xlsx" (change)="elegirArchivo($event)">
    <button type="button" (click)="importar()">Importar</button>
    <button type="button" (click)="exportar('excel')">Exportar Excel</button>
    <button type="button" (click)="exportar('pdf')">Exportar PDF</button>
  </section>
}
```

## `frontend/src/app/pagina/pagina.component.css`

```css
form {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: flex-end;
  background: white;
  padding: 12px;
  border-radius: 6px;
  margin-bottom: 12px;
}

label {
  display: flex;
  flex-direction: column;
  font-size: 13px;
  gap: 4px;
}

input,
select {
  padding: 6px;
  min-width: 150px;
}

.separado {
  margin-bottom: 12px;
}

.mensaje {
  padding: 10px;
  border-radius: 4px;
  margin-bottom: 12px;
  background: #d9f2e1;
  color: #14532d;
}

.mensaje.error {
  background: #fde2e2;
  color: #8a1c1c;
}

.tabla-caja {
  overflow-x: auto;
}

table {
  width: 100%;
  border-collapse: collapse;
  background: white;
}

th,
td {
  border: 1px solid #ddd;
  padding: 8px;
  text-align: left;
  font-size: 14px;
}

th {
  background: #e8edf3;
}

.extras {
  margin-top: 20px;
  background: white;
  padding: 12px;
  border-radius: 6px;
}
```

## `frontend/Dockerfile`

```dockerfile
# ============================================================
# DOCKERFILE del frontend (2 etapas: compilar Angular y servirlo con nginx).
# La imagen final solo lleva nginx + los archivos ya compilados, no Node.
#
# nginx hace dos cosas (ver nginx.conf.template):
#   1) sirve la aplicación Angular
#   2) reenvía las llamadas al backend (/ubigeos, /shippings, /addressees, /charges, /api).
#      La dirección sale de la variable de entorno BACKEND_URL, así la misma imagen sirve
#      en local (http://backend:8080) y en AWS (http://IP_PRIVADA_DEL_BACKEND:8080).
#
# Construir y probar solo el frontend (desde esta carpeta):
#   docker build -t valexpress-fe:1.0 .
#   docker run -d -p 4200:80 -e BACKEND_URL=http://host.docker.internal:8080 valexpress-fe:1.0
#
# CAMBIAR AL CASO: nada, salvo "dist/frontend" si renombras el proyecto de Angular (angular.json -> outputPath).
# ============================================================

# ---- Etapa 1: compilar con Node ----
FROM node:22-alpine AS build
WORKDIR /app

# Primero solo los package*.json: así Docker guarda en caché las dependencias
COPY package*.json ./
RUN npm ci

COPY . .
RUN npx ng build --configuration production

# ---- Etapa 2: servir con nginx ----
FROM nginx:alpine

# Los archivos de /etc/nginx/templates/*.template se procesan al arrancar: ${BACKEND_URL} se reemplaza por la variable de entorno
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist/frontend/browser /usr/share/nginx/html

ENV BACKEND_URL=http://backend:8080
EXPOSE 80
```

## `frontend/nginx.conf.template`

```nginx
# Configuración de nginx para el frontend. ${BACKEND_URL} la reemplaza Docker al arrancar el contenedor
# (variable de entorno BACKEND_URL). Los demás $ (como $uri) los usa nginx tal cual.
server {
    listen 80;
    root /usr/share/nginx/html;
    index index.html;

    # Permite subir archivos de hasta 10 MB (importar CSV / Excel)
    client_max_body_size 10m;

    # El navegador llama a estas rutas en este mismo servidor y nginx las reenvía al backend
    # (por eso no hay problemas de CORS ni hace falta que el navegador conozca la IP del backend).
    location ~ ^/(ubigeos|shippings|addressees|charges|api)(/|$) {
        proxy_pass ${BACKEND_URL};
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_read_timeout 60s;

        # IMPORTANTE: no reenviar la cabecera Origin. El navegador la añade en los POST/PUT/DELETE y, si llega al
        # backend, Spring la trata como una llamada "de otro sitio" (CORS) y responde 403 salvo que el origen esté
        # permitido. Aquí el navegador y nginx son el mismo origen, así que CORS no hace falta.
        proxy_set_header Origin "";
    }

    # Aplicación Angular: cualquier otra ruta devuelve index.html y Angular decide qué pantalla mostrar
    location / {
        try_files $uri $uri/ /index.html;
    }
}
```

## `frontend/.dockerignore`

```text
# Lo que NO se copia a la imagen del frontend (node_modules se instala dentro con npm ci).
node_modules/
dist/
.angular/
.vscode/
.git/
*.md
Dockerfile
.dockerignore
```
