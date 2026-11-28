import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Detalle, Listado, Movimiento } from '../circulacion/circulacion.service';

export interface MiPrestamo extends Movimiento { cantidad: number; pendientes: number }
export interface MisPrestamos extends Listado { registros: MiPrestamo[] }

@Injectable({ providedIn: 'root' })
export class MisPrestamosService {
  private http = inject(HttpClient);

  listar(pagina: string) {
    return this.http.get<MisPrestamos>('/api/mis-prestamos', { params: { pagina } });
  }

  detalle(id: number) {
    return this.http.get<Detalle>('/api/mis-prestamos/' + id);
  }
}
