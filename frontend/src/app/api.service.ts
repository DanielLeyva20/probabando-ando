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
