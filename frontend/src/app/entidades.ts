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
