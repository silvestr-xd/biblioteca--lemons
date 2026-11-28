import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { ApiMessage } from '../../core/models/auth.model';
export interface Persona {codper:number;nombre:string;ap:string|null;am:string|null;genero:string;tipoper:string;estado:number;cedula:string|null;telefonos:string[];foto:boolean;login:string|null;estadoUsuario:number|null}
export interface PersonasPage extends ApiMessage {personas:Persona[];pagina:number;totalPaginas:number;total:number;tamanoPagina:number}
export interface PersonaResult extends ApiMessage {persona:Persona}
export interface PersonaInput {nombre:string;ap:string|null;am:string|null;genero:string;tipoper:string;cedula:string|null;telefonos:string[]}
export interface AccesoInput {login:string;password:string;repetirPassword:string}
@Injectable({providedIn:'root'})
export class PersonasService {
  private http=inject(HttpClient);
  list(filtro:string,estado:string,tipo:string,pagina:number){return firstValueFrom(this.http.get<PersonasPage>('/api/personas',{params:new HttpParams().set('filtro',filtro).set('estado',estado).set('tipo',tipo).set('pagina',pagina)}));}
  get(id:number){return firstValueFrom(this.http.get<PersonaResult>(`/api/personas/${id}`));}
  save(id:number|null,data:PersonaInput,foto:File|null){
    const body=new FormData();body.append('datos',new Blob([JSON.stringify(data)],{type:'application/json'}));if(foto)body.append('foto',foto);
    return firstValueFrom(id===null?this.http.post<PersonaResult>('/api/personas',body):this.http.put<PersonaResult>(`/api/personas/${id}`,body));
  }
  state(id:number,estado:number){return firstValueFrom(this.http.patch<PersonaResult>(`/api/personas/${id}/estado`,{estado}));}
  access(id:number,data:AccesoInput,exists:boolean){return firstValueFrom(exists?this.http.put<PersonaResult>(`/api/personas/${id}/acceso`,data):this.http.post<PersonaResult>(`/api/personas/${id}/acceso`,data));}
}
