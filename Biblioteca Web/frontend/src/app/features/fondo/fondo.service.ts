import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { ApiMessage } from '../../core/models/auth.model';

export type Modulo = 'textos' | 'ejemplares';
export interface Opcion { id:number; nombre:string; estado:number; sw?:number }
export interface Opciones extends ApiMessage { areas:Opcion[]; editoriales:Opcion[]; tipos:Opcion[]; autores?:Opcion[] }
export interface TextoInput {
  titulo:string; resumen:string|null; isbn:string|null; edicion:number|null; fechapub:string|null;
  coda:number|null; code:number|null; codtipo:number|null; autores:number[];
}
export interface Texto extends Omit<TextoInput,'autores'> {
  codt:number; estado:number; tipo:string; area:string; editorial:string; docum:string|null;
}
export interface Ficha extends Texto { autores:Opcion[] }
export interface Copia { codinv:number; codt:number; disponible:number; estado:number }
export interface Pagina<T> extends ApiMessage { registros:T[]; total:number; pagina:number; totalPaginas:number }
export interface Resultado<T> extends ApiMessage { registro:T }
export interface Filtros { filtro:string; estado:string; area:number|null; editorial:number|null; tipo:number|null }

@Injectable({providedIn:'root'})
export class FondoService {
  private http=inject(HttpClient);
  opciones(modulo:Modulo){return firstValueFrom(this.http.get<Opciones>('/api/'+modulo+'/opciones'));}
  listar(modulo:Modulo,f:Filtros,pagina:number){
    const params:Record<string,string|number>={pagina,filtro:f.filtro,estado:f.estado};
    for(const k of ['area','editorial','tipo'] as const) if(f[k]!==null)params[k]=f[k]!;
    return firstValueFrom(this.http.get<Pagina<Texto>>('/api/'+modulo+'/listado',{params}));
  }
  ficha(id:number){return firstValueFrom(this.http.get<Resultado<Ficha>>('/api/textos/'+id));}
  descargar(id:number){return firstValueFrom(this.http.get('/api/textos/'+id+'/documento',{responseType:'blob'}));}
  guardar(id:number|null,d:TextoInput,file:File|null){
    const body=new FormData(); body.append('datos',new Blob([JSON.stringify(d)],{type:'application/json'}));
    if(file)body.append('documento',file);
    return firstValueFrom(id===null?this.http.post<Resultado<Ficha>>('/api/textos',body):this.http.put<Resultado<Ficha>>('/api/textos/'+id,body));
  }
  estadoTexto(id:number,estado:number){return firstValueFrom(this.http.patch<Resultado<Ficha>>('/api/textos/'+id+'/estado',{estado}));}
  copias(id:number,estado:number,pagina:number){return firstValueFrom(this.http.get<Pagina<Copia>>('/api/ejemplares/'+id,{params:{estado,pagina}}));}
  inventario(id:number,anterior:number|null,codinv:number){
    const url='/api/ejemplares/'+id;
    return firstValueFrom(anterior===null?this.http.post<Resultado<Copia>>(url,{codinv}):this.http.put<Resultado<Copia>>(url+'/'+anterior,{codinv}));
  }
  estadoCopia(id:number,inv:number,estado:number){return firstValueFrom(this.http.patch<Resultado<Copia>>('/api/ejemplares/'+id+'/'+inv+'/estado',{estado}));}
}
