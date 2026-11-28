import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { ApiMessage } from '../../core/models/auth.model';

export type GrupoCatalogo = 'areas' | 'editoriales' | 'tipos' | 'autores' | 'roles' | 'menus';
export interface RegistroCatalogo {
  id: number; nombre: string; ap: string | null; am: string | null;
  genero: string | null; estado: number; sw: number | null;
}
export interface CatalogoPage extends ApiMessage {
  registros: RegistroCatalogo[]; total: number; pagina: number; totalPaginas: number; tamanoPagina: number;
}
export interface CatalogoResult extends ApiMessage { registro: RegistroCatalogo }
export interface CatalogoInput { nombre: string; sw?: number; ap?: string | null; am?: string | null; genero?: string | null }

@Injectable({ providedIn: 'root' })
export class CatalogoService {
  private http = inject(HttpClient);
  private base(g:GrupoCatalogo){return (g==='roles'||g==='menus'?'/api/seguridad/':'/api/catalogo/')+g;}
  list(grupo: GrupoCatalogo, filtro: string, estado: string, pagina: number) {
    const params = new HttpParams().set('filtro', filtro).set('estado', estado).set('pagina', pagina);
    return firstValueFrom(this.http.get<CatalogoPage>(this.base(grupo), { params }));
  }
  get(grupo: GrupoCatalogo, id: number) {
    return firstValueFrom(this.http.get<CatalogoResult>(this.base(grupo) + '/' + id));
  }
  save(grupo: GrupoCatalogo, id: number | null, data: CatalogoInput) {
    const url = this.base(grupo);
    return firstValueFrom(id === null
      ? this.http.post<CatalogoResult>(url, data)
      : this.http.put<CatalogoResult>(url + '/' + id, data));
  }
  state(grupo: GrupoCatalogo, id: number, estado: number) {
    return firstValueFrom(this.http.patch<CatalogoResult>(this.base(grupo) + '/' + id + '/estado', { estado }));
  }
}
