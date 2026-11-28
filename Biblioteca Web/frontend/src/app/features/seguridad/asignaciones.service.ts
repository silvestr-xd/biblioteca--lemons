import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { ApiMessage } from '../../core/models/auth.model';

export type Relacion = 'menu-procesos'|'rol-menus'|'usuario-roles';
export type EstadoAsignado = 'todos'|'si'|'no';
export interface Elemento {id:number;nombre:string;login?:string;asignado?:boolean}
export interface Lista extends ApiMessage {registros:Elemento[];total:number;pagina:number;totalPaginas:number}

@Injectable({providedIn:'root'})
export class AsignacionesService {
  private http=inject(HttpClient);
  private base(modo:Relacion){return '/api/seguridad/asignaciones/'+modo;}
  origenes(modo:Relacion,filtro:string,pagina:number){
    return firstValueFrom(this.http.get<Lista>(this.base(modo)+'/origenes',{params:{filtro,pagina}}));
  }
  destinos(modo:Relacion,id:number,filtro:string,estado:EstadoAsignado,pagina:number){
    return firstValueFrom(this.http.get<Lista>(this.base(modo)+'/'+id+'/destinos',{params:{filtro,estado,pagina}}));
  }
  marcar(modo:Relacion,id:number,destino:number,asignado:boolean){
    return firstValueFrom(this.http.put<ApiMessage>(this.base(modo)+'/'+id+'/destinos/'+destino,{asignado}));
  }
}
