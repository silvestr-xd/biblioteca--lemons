import { Component, ElementRef, OnDestroy, OnInit, ViewChild, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { ModalComponent } from '../../shared/ui/modal.component';
import { PaginadorComponent } from '../fondo/paginador.component';
import { CirculacionService, Detalle, Filtro, Guardado, Listado, Movimiento, Opciones, Vista } from './circulacion.service';

@Component({selector:'app-circulacion',imports:[FormsModule,ModalComponent,PaginadorComponent],
  templateUrl:'./circulacion.component.html',styleUrls:['../catalogo/catalogo.component.css','./circulacion.component.css']})
export class CirculacionComponent implements OnInit,OnDestroy {
  private api=inject(CirculacionService); private auth=inject(AuthService);
  readonly vista=inject(ActivatedRoute).snapshot.data['vista'] as Vista;
  readonly esPrestamo=this.vista==='prestamos'; readonly esDevol=this.vista==='devoluciones'; readonly esAnul=this.vista==='anulaciones';
  readonly titulo=this.esPrestamo?'Préstamos de ejemplares':this.esDevol?'Gestión de devoluciones':'Anulación de devoluciones';
  filtro:Filtro={desde:'',hasta:'',estudiante:'',estado:this.esDevol?'prestados':'1',prestamo:null,inventario:null};
  aplicado={...this.filtro};lista:Listado|null=null; detalle:Detalle|null=null; recibo:Detalle|null=null;
  opciones:Opciones|null=null;devueltos=new Set<number>();
  alta={fecha:'',fini:'',ffin:'',tipopres:null as number|null,ci:'',filas:[{inv:null as number|null}]};
  ocupado=signal(false);error=signal('');aviso=signal('');errorModal=signal('');
  modal=signal<'alta'|'recibo'|null>(null);
  confirmacion=signal<{titulo:string;texto:string;accion:()=>Promise<Guardado>}|null>(null);
  @ViewChild('imprimible') imprimible?:ElementRef<HTMLElement>;
  private marco?:HTMLIFrameElement;private vivo=true;
  ngOnInit(){this.auth.notice.set('');void this.listar();}
  ngOnDestroy(){this.vivo=false;this.marco?.remove();}
  private async hacer(fn:()=>Promise<void>){
    if(this.ocupado())return;
    this.ocupado.set(true);this.error.set('');this.errorModal.set('');
    try{await fn();}catch(e){if(this.vivo)(this.modal()?this.errorModal:this.error).set(this.auth.error(e));}
    finally{if(this.vivo)this.ocupado.set(false);}
  }
  id(m:Movimiento){return this.esAnul?m.codd!:m.codp;}
  tipo(n:number){return n===1?'Domicilio':'En sala';}
  private async cargar(p:number){
    const r=await this.api.listar(this.vista,this.aplicado,p);
    if(!this.vivo)return;this.lista=r;this.auth.fecha.set(r.fecha);
    this.detalle=null;this.devueltos.clear();
  }
  listar(p=1){return this.hacer(()=>this.cargar(p));}
  filtrar(){
    if(this.filtro.desde && this.filtro.hasta && this.filtro.hasta<this.filtro.desde){this.error.set('La fecha final no puede ser anterior a la inicial.');return;}
    for(const n of [this.filtro.prestamo,this.filtro.inventario])if(n!==null && (!Number.isSafeInteger(n)||n<=0)){this.error.set('Ingresa un número entero positivo.');return;}
    this.aplicado={...this.filtro,estudiante:this.filtro.estudiante.trim()};void this.listar();
  }
  ver(m:Movimiento,comprobante=false){return this.hacer(async()=>{
    const d=await this.api.detalle(this.vista,this.id(m));if(!this.vivo)return;
    if(comprobante){this.recibo=d;this.modal.set('recibo');}
    else{this.detalle=d;this.devueltos.clear();}
  });}
  nuevo(){return this.hacer(async()=>{
    const o=await this.api.opciones();if(!this.vivo)return;this.opciones=o;
    this.alta={fecha:o.fecha,fini:o.fecha,ffin:o.fecha,tipopres:null,ci:'',filas:[{inv:null}]};this.modal.set('alta');
  });}
  ocupadoEnOtraFila(inv:number,i:number){return this.alta.filas.some((f,j)=>j!==i&&f.inv===inv);}
  prepararAlta(){
    const a=this.alta;
    if(!a.fecha||!a.fini||!a.ffin){this.errorModal.set('Completa las tres fechas del préstamo.');return;}
    if(a.ffin<a.fini){this.errorModal.set('La fecha fin no puede ser anterior a la fecha de inicio.');return;}
    if(!a.tipopres || !a.ci){this.errorModal.set('Selecciona el tipo de préstamo y el estudiante.');return;}
    const ids=a.filas.map(f=>f.inv);
    if(!ids.length||ids.some(id=>!id)){this.errorModal.set('Selecciona un ejemplar en cada fila o quita las filas vacías.');return;}
    if(new Set(ids).size!==ids.length){this.errorModal.set('No repitas ejemplares en el préstamo.');return;}
    const d={fecha:a.fecha,fini:a.fini,ffin:a.ffin,tipopres:a.tipopres,ci:a.ci,inventarios:ids as number[]};
    this.confirmar('Registrar préstamo','¿Guardar el préstamo de '+ids.length+' ejemplar(es) para '+this.opciones?.estudiantes.find(e=>e.ci===a.ci)?.nombre+'?',()=>this.api.prestar(d));
  }
  marcar(inv:number,checked:boolean){if(checked)this.devueltos.add(inv);else this.devueltos.delete(inv);}
  prepararDevolucion(){
    if(!this.detalle || !this.devueltos.size)return;
    const id=this.detalle.registro.codp,ids=[...this.devueltos];
    this.confirmar('Registrar devolución','¿Registrar la devolución de los inventarios '+ids.join(', ')+' del préstamo '+id+'?',()=>this.api.devolver(id,ids));
  }
  baja(m:Movimiento){
    if(this.esPrestamo)this.confirmar('Anular préstamo','¿Dar de baja el préstamo '+m.codp+'? Se liberarán únicamente sus ejemplares pendientes.',()=>this.api.anular('prestamos',m.codp));
    else if(this.esAnul)this.confirmar('Anular devolución','¿Anular la devolución '+m.codd+'? Todos sus ejemplares volverán a estar prestados.',()=>this.api.anular('devoluciones',m.codd!));
  }
  private confirmar(titulo:string,texto:string,accion:()=>Promise<Guardado>){this.errorModal.set('');this.error.set('');this.confirmacion.set({titulo,texto,accion});}
  cerrar(){if(!this.ocupado()&&!this.confirmacion())this.modal.set(null);}
  aceptar(){
    const c=this.confirmacion();if(!c)return;
    return this.hacer(async()=>{
      const seleccion=this.detalle?.registro;
      try{
        const r=await c.accion();if(!this.vivo)return;
        this.modal.set(null);this.aviso.set(r.mensaje+' N.º '+(r.codd??r.codp)+'.');this.auth.fecha.set(r.fecha);
        await this.cargar(this.lista?.pagina??1);
        if(seleccion && this.lista?.registros.some(x=>this.id(x)===this.id(seleccion)))this.detalle=await this.api.detalle(this.vista,this.id(seleccion));
      }finally{this.confirmacion.set(null);}
    });
  }
  imprimir(){
    if(!this.imprimible)return;this.marco?.remove();
    const f=document.createElement('iframe');this.marco=f;f.title='Comprobante para imprimir';f.style.cssText='position:fixed;width:0;height:0;border:0';document.body.appendChild(f);
    const doc=f.contentDocument;if(!doc)return;doc.title='Comprobante de préstamo · Biblioteca Lemons';
    const style=doc.createElement('style');style.textContent='@page{margin:18mm}body{font:15px/1.5 Arial;color:#233a30}dl{display:grid;grid-template-columns:1fr 2fr}dd{margin:0}table{border-collapse:collapse;width:100%}td,th{padding:6px;border-bottom:1px solid #999;text-align:left}';doc.head.appendChild(style);
    doc.body.appendChild(this.imprimible.nativeElement.cloneNode(true));f.contentWindow?.focus();f.contentWindow?.print();
  }
}
