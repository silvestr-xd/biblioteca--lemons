import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { ApiMessage } from '../../core/models/auth.model';

export type Vista = 'prestamos'|'devoluciones'|'anulaciones';
export interface Movimiento { codp:number; codd?:number; fecha:string; fini:string; ffin:string; tipopres:number; estudiante:string; ci:string; login:string; estado:number; prestamoestado?:number }
export interface Item { codinv:number; titulo:string; situacion:string }
export interface Detalle extends ApiMessage { registro:Movimiento; ejemplares:Item[] }
export interface Listado extends ApiMessage { registros:Movimiento[]; total:number; pagina:number; totalPaginas:number }
export interface Opciones extends ApiMessage { estudiantes:{ci:string;nombre:string}[]; ejemplares:{codinv:number;titulo:string}[] }
export interface NuevoPrestamo { fecha:string; fini:string; ffin:string; tipopres:number|null; ci:string; inventarios:number[] }
export interface Filtro { desde:string; hasta:string; estudiante:string; estado:string; prestamo:number|null; inventario:number|null }
export interface Guardado extends ApiMessage { codp?:number; codd?:number }

@Injectable({providedIn:'root'})
export class CirculacionService {
  private http=inject(HttpClient); private base='/api/circulacion/';
  listar(v:Vista,f:Filtro,pagina:number){
    const params:Record<string,string|number>={pagina,estado:f.estado};
    for(const k of ['desde','hasta','estudiante','prestamo','inventario'] as const){
      const dato=f[k];if(dato!==null && dato!=='')params[k]=dato;
    }
    return firstValueFrom(this.http.get<Listado>(this.base+v,{params}));
  }
  detalle(v:Vista,id:number){return firstValueFrom(this.http.get<Detalle>(this.base+v+'/'+id));}
  opciones(){return firstValueFrom(this.http.get<Opciones>(this.base+'prestamos/opciones'));}
  prestar(d:NuevoPrestamo){return firstValueFrom(this.http.post<Guardado>(this.base+'prestamos',d));}
  devolver(codp:number,inventarios:number[]){return firstValueFrom(this.http.post<Guardado>(this.base+'devoluciones',{codp,inventarios}));}
  anular(v:'prestamos'|'devoluciones',id:number){return firstValueFrom(this.http.patch<Guardado>(this.base+v+'/'+id+'/anular',{}));}
}
