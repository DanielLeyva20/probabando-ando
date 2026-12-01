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
