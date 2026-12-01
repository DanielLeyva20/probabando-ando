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
