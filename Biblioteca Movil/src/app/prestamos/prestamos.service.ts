import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';

interface Prestamo {
  codp: number;
  fecha: string;
  fini: string;
  ffin: string;
  tipopres: number;
  estado: number;
  cantidad: number;
  pendientes: number;
}

export interface PaginaPrestamos {
  registros: Prestamo[];
  total: number;
  pagina: number;
  totalPaginas: number;
}

interface Ejemplar {
  codinv: number;
  titulo: string;
  situacion: string;
}

export interface DetallePrestamo {
  ejemplares: Ejemplar[];
}

@Injectable({ providedIn: 'root' })
export class PrestamosService {
  private readonly http = inject(HttpClient);

  listar(pagina: number) {
    return this.http.get<PaginaPrestamos>('/api/mis-prestamos', { params: { pagina } });
  }

  detalle(id: number) {
    return this.http.get<DetallePrestamo>('/api/mis-prestamos/' + id);
  }
}
