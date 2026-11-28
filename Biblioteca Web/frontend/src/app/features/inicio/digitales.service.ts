import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { ApiMessage } from '../../core/models/auth.model';

export interface FiltrosDigitales {
  titulo: string;
  autor: string;
  area: string;
  editorial: string;
  tipo: string;
}
interface Opcion { id: number; nombre: string }
export interface OpcionesDigitales extends ApiMessage {
  areas: Opcion[];
  editoriales: Opcion[];
  tipos: Opcion[];
}
interface EjemplarDigital {
  codt: number;
  titulo: string;
  autores: string | null;
  editorial: string;
  fecha: string | null;
  area: string;
  tipo: string;
}
export interface ResultadosDigitales extends ApiMessage {
  registros: EjemplarDigital[];
  total: number;
  pagina: number;
  tamanoPagina: number;
  totalPaginas: number;
}
export interface DetalleDigital extends ApiMessage {
  titulo: string;
  nombreArchivo: string;
  vista: string;
}

@Injectable({ providedIn: 'root' })
export class DigitalesService {
  private http = inject(HttpClient);
  readonly ruta = '/api/digitales';

  opciones() { return this.http.get<OpcionesDigitales>(this.ruta + '/opciones'); }

  buscar(filtros: FiltrosDigitales, pagina: string) {
    const params = Object.fromEntries(Object.entries(filtros).filter(([, valor]) => valor !== ''));
    return this.http.get<ResultadosDigitales>(this.ruta, { params: { ...params, pagina } });
  }

  detalle(id: string) { return this.http.get<DetalleDigital>(this.ruta + '/' + id); }
}
