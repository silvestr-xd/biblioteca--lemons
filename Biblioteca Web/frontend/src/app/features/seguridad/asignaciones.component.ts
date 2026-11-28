import { Component, inject, OnInit, OnDestroy, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { AuthService } from '../../core/services/auth.service';
import { PaginadorComponent } from '../fondo/paginador.component';
import { AsignacionesService, Elemento, EstadoAsignado, Lista, Relacion } from './asignaciones.service';

const vistas={
  'menu-procesos':{titulo:'Asignar procesos a un menú',origen:'Menús',destino:'Procesos',elegir:'un menú',seleccion:'Menú'},
  'rol-menus':{titulo:'Asignar menús a un rol',origen:'Roles',destino:'Menús',elegir:'un rol',seleccion:'Rol'},
  'usuario-roles':{titulo:'Asignar roles a un usuario',origen:'Usuarios',destino:'Roles',elegir:'un usuario',seleccion:'Usuario'}
};
@Component({selector:'app-asignaciones',imports:[FormsModule,PaginadorComponent],
  templateUrl:'./asignaciones.component.html',styleUrl:'./asignaciones.component.css'})
export class AsignacionesComponent implements OnInit,OnDestroy {
  private ruta=inject(ActivatedRoute);private router=inject(Router);private auth=inject(AuthService);private api=inject(AsignacionesService);
  readonly modo=this.ruta.snapshot.data['relacion'] as Relacion;readonly config=vistas[this.modo];
  origenes:Lista|null=null;destinos:Lista|null=null;seleccion:Elemento|null=null;
  textoOrigen='';textoDestino='';private filtroOrigen='';private filtroDestino='';
  estado:EstadoAsignado='todos';ocupado=signal(false);aviso=signal('');error=signal('');private vivo=true;
  ngOnInit(){this.auth.notice.set('');void this.origen();}
  ngOnDestroy(){this.vivo=false;}
  private async revisarAcceso(){
    const permitido=await this.auth.actualizarPermisos(this.ruta.snapshot.data['proceso']);
    if(!permitido && this.vivo)await this.router.navigateByUrl('/');
    return permitido && this.vivo;
  }
  private async ejecutar(fn:()=>Promise<void>){
    if(this.ocupado())return;
    this.ocupado.set(true);this.error.set('');
    try{await fn();}catch(e){
      if(this.vivo){
        this.error.set(this.auth.error(e));
        if(e instanceof HttpErrorResponse && e.status===403)try{await this.revisarAcceso();}catch{/* Conservar el error de la operación. */}
      }
    }finally{if(this.vivo)this.ocupado.set(false);}
  }
  buscarOrigen(){this.filtroOrigen=this.textoOrigen.trim();return this.origen(1);}
  buscarDestino(){this.filtroDestino=this.textoDestino.trim();return this.destino(1);}
  origen(pagina=1){return this.ejecutar(async()=>{
    const r=await this.api.origenes(this.modo,this.filtroOrigen,pagina);if(!this.vivo)return;
    this.origenes=r;this.auth.fecha.set(r.fecha);
    if(!r.registros.some(e=>e.id===this.seleccion?.id)){this.seleccion=null;this.destinos=null;}
  });}
  private async cargarDerecha(pagina:number){
    if(!this.seleccion)return;
    const r=await this.api.destinos(this.modo,this.seleccion.id,this.filtroDestino,this.estado,pagina);
    if(this.vivo){this.destinos=r;this.auth.fecha.set(r.fecha);}
  }
  destino(pagina=1){return this.ejecutar(()=>this.cargarDerecha(pagina));}
  elegir(e:Elemento){return this.ejecutar(async()=>{this.aviso.set('');this.seleccion=e;this.destinos=null;await this.cargarDerecha(1);});}
  marcar(e:Elemento,input:HTMLInputElement){
    const asignado=input.checked;input.checked=!!e.asignado;
    if(!this.seleccion)return;
    const id=this.seleccion.id,pagina=this.destinos?.pagina??1;
    return this.ejecutar(async()=>{
      this.aviso.set('');
      try{
        const r=await this.api.marcar(this.modo,id,e.id,asignado);if(!this.vivo)return;
        this.aviso.set(e.nombre+': '+r.mensaje);this.auth.fecha.set(r.fecha);
      }catch(err){
        if(this.vivo)try{await this.cargarDerecha(pagina);}catch{/* Mostrar el error original. */}
        throw err;
      }
      if(await this.revisarAcceso())await this.cargarDerecha(pagina);
    });
  }
}
