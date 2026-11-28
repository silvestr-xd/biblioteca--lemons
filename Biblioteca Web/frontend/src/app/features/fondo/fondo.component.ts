import { Component, ElementRef, OnDestroy, OnInit, ViewChild, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { ApiMessage } from '../../core/models/auth.model';
import { ModalComponent } from '../../shared/ui/modal.component';
import { PaginadorComponent } from './paginador.component';
import { Copia, Ficha, Filtros, FondoService, Modulo, Opciones, Pagina, Texto, TextoInput } from './fondo.service';

const vacio=():TextoInput=>({titulo:'',resumen:null,isbn:null,edicion:null,fechapub:null,coda:null,code:null,codtipo:null,autores:[]});
@Component({selector:'app-fondo',imports:[FormsModule,ModalComponent,PaginadorComponent],
  templateUrl:'./fondo.component.html',styleUrls:['../catalogo/catalogo.component.css','./fondo.component.css']})
export class FondoComponent implements OnInit,OnDestroy {
  private api=inject(FondoService); private auth=inject(AuthService);
  readonly modulo:Modulo=inject(ActivatedRoute).snapshot.data['proceso']===11?'ejemplares':'textos';
  readonly esTexto=this.modulo==='textos';
  opciones:Opciones|null=null;
  filtros:Filtros={filtro:'',estado:'1',area:null,editorial:null,tipo:null}; busqueda='';
  lista:Pagina<Texto>|null=null; seleccionado:Texto|null=null; copias:Pagina<Copia>|null=null; estadoCopias=1;
  detalle:Ficha|null=null; datos= vacio(); archivo:File|null=null; agregarId:number|null=null;
  invAnterior:number|null=null; inventario:number|null=null;
  modal=signal<'texto'|'ficha'|'copia'|null>(null); ocupado=signal(false);
  confirmacion=signal<{titulo:string;pregunta:string;accion:()=>Promise<ApiMessage>}|null>(null);
  aviso=signal(''); error=signal(''); errorModal=signal('');
  @ViewChild('fichaImprimir') fichaImprimir?:ElementRef<HTMLElement>;
  private marco?:HTMLIFrameElement; private vivo=true;
  ngOnInit(){this.auth.notice.set('');void this.iniciar();}
  ngOnDestroy(){this.vivo=false;this.marco?.remove();}
  private async ejecutar(fn:()=>Promise<void>){
    if(this.ocupado())return;
    this.ocupado.set(true);this.error.set('');this.errorModal.set('');
    try{await fn();}catch(e){if(this.vivo)(this.modal()?this.errorModal:this.error).set(this.auth.error(e));}
    finally{if(this.vivo)this.ocupado.set(false);}
  }
  iniciar(){return this.ejecutar(async()=>{this.opciones=await this.api.opciones(this.modulo);await this.cargar(1);});}
  private async cargar(p:number){
    const result=await this.api.listar(this.modulo,this.filtros,p);
    this.lista=result;this.auth.fecha.set(result.fecha);
  }
  listar(p=1){return this.ejecutar(async()=>{this.seleccionado=null;this.copias=null;await this.cargar(p);});}
  buscar(){this.filtros.filtro=this.busqueda.trim();void this.listar();}
  private async cargarCopias(p:number){
    if(!this.seleccionado)return;
    this.copias=await this.api.copias(this.seleccionado.codt,this.estadoCopias,p);this.auth.fecha.set(this.copias.fecha);
  }
  seleccionar(t:Texto){return this.ejecutar(async()=>{this.seleccionado=t;this.copias=null;this.estadoCopias=1;await this.cargarCopias(1);});}
  listarCopias(p=1){return this.ejecutar(()=>this.cargarCopias(p));}
  abrirTexto(t?:Texto,ver=false){return this.ejecutar(async()=>{
    this.detalle=t?(await this.api.ficha(t.codt)).registro:null;
    const d=this.detalle;
    this.datos=d?{titulo:d.titulo,resumen:d.resumen,isbn:d.isbn,edicion:d.edicion,fechapub:d.fechapub,coda:d.coda,code:d.code,codtipo:d.codtipo,autores:d.autores.map(a=>a.id)}:vacio();
    this.archivo=null;this.agregarId=null;this.modal.set(ver?'ficha':'texto');
  });}
  cerrar(){if(!this.ocupado() && !this.confirmacion()){this.modal.set(null);this.errorModal.set('');}}
  get digital(){return this.opciones?.tipos.find(t=>t.id===this.datos.codtipo)?.sw===1;}
  get archivoPrevio(){return this.detalle?.codtipo===this.datos.codtipo?this.detalle?.docum:null;}
  get autoresDisponibles(){return this.opciones?.autores?.filter(a=>a.estado===1 && !this.datos.autores.includes(a.id))??[];}
  nombreAutor(id:number){return this.opciones?.autores?.find(a=>a.id===id)?.nombre??'';}
  agregarAutor(){if(this.agregarId!==null && !this.datos.autores.includes(this.agregarId)){this.datos.autores.push(this.agregarId);this.agregarId=null;}}
  quitarAutor(id:number){this.datos.autores=this.datos.autores.filter(a=>a!==id);}
  elegirArchivo(e:Event){this.archivo=(e.target as HTMLInputElement).files?.[0]??null;}
  prepararTexto(form:HTMLFormElement){
    if ((form.elements.namedItem('fecha') as HTMLInputElement).validity.badInput) {
      this.errorModal.set('Completa la fecha de publicación o deja el campo vacío.');return;
    }
    if ((form.elements.namedItem('edicion') as HTMLInputElement).validity.badInput) {
      this.errorModal.set('Completa la edición con un entero positivo o deja el campo vacío.');return;
    }
    const d=this.datos; const titulo=d.titulo.trim();
    if(!titulo || titulo.length>150){this.errorModal.set('Ingresa un título de hasta 150 caracteres.');return;}
    if(!d.coda||!d.code||!d.codtipo){this.errorModal.set('Selecciona el área, la editorial y el tipo.');return;}
    if(d.edicion!==null && (!Number.isInteger(d.edicion)||d.edicion<1||d.edicion>2147483647)){this.errorModal.set('La edición debe ser un entero positivo válido.');return;}
    if(this.digital && !this.archivo && !this.archivoPrevio){this.errorModal.set('Selecciona el documento digital.');return;}
    if(this.archivo && (!this.archivo.size || this.archivo.size>20*1024*1024)){this.errorModal.set('Selecciona un documento no vacío de hasta 20 MB.');return;}
    const id=this.detalle?.codt??null; const datos={...d,titulo,fechapub:d.fechapub||null,autores:[...d.autores]};const file=this.digital?this.archivo:null;
    this.confirmar(id?'Modificar texto':'Registrar texto','¿Deseas guardar «'+titulo+'»?',()=>this.api.guardar(id,datos,file));
  }
  estadoTexto(t:Texto,estado:number){this.confirmar(estado?'Habilitar texto':'Dar de baja el texto','¿Deseas '+(estado?'habilitar':'dar de baja')+' «'+t.titulo+'»?',()=>this.api.estadoTexto(t.codt,estado));}
  abrirCopia(c?:Copia){if(!this.seleccionado)return;this.errorModal.set('');this.invAnterior=c?.codinv??null;this.inventario=c?.codinv??null;this.modal.set('copia');}
  prepararCopia(){
    const id=this.seleccionado?.codt,inv=this.inventario,anterior=this.invAnterior;
    if(!id || inv===null || !Number.isInteger(inv)||inv<1||inv>2147483647){this.errorModal.set('Ingresa un número de inventario entero positivo válido.');return;}
    this.confirmar(anterior?'Modificar ejemplar':'Registrar ejemplar','¿Deseas guardar el número de inventario '+inv+'?',()=>this.api.inventario(id,anterior,inv));
  }
  estadoCopia(c:Copia,estado:number){this.confirmar(estado?'Habilitar ejemplar':'Dar de baja el ejemplar','¿Deseas '+(estado?'habilitar':'dar de baja')+' el ejemplar '+c.codinv+'?',()=>this.api.estadoCopia(c.codt,c.codinv,estado));}
  private confirmar(titulo:string,pregunta:string,accion:()=>Promise<ApiMessage>){this.errorModal.set('');this.confirmacion.set({titulo,pregunta,accion});}
  aceptar(){const c=this.confirmacion();if(!c)return;return this.ejecutar(async()=>{
    try{
      const r=await c.accion();this.auth.fecha.set(r.fecha);this.aviso.set(r.mensaje);this.modal.set(null);
      if(this.esTexto)await this.cargar(this.lista?.pagina??1);else await this.cargarCopias(this.copias?.pagina??1);
    }finally{this.confirmacion.set(null);}
  });}
  descargar(){const d=this.detalle;if(!d?.docum)return;return this.ejecutar(async()=>{
    const url=URL.createObjectURL(await this.api.descargar(d.codt));
    const a=document.createElement('a');a.href=url;a.download=d.docum!;a.click();setTimeout(()=>URL.revokeObjectURL(url),30000);
  });}
  imprimir(){
    if(!this.fichaImprimir)return;
    this.marco?.remove();const marco=document.createElement('iframe');this.marco=marco;
    marco.title='Ficha para imprimir';marco.style.cssText='position:fixed;width:0;height:0;border:0';document.body.appendChild(marco);
    const doc=marco.contentDocument;if(!doc)return;doc.title='Ficha de texto · Biblioteca Lemons';
    const estilo=doc.createElement('style');estilo.textContent='@page{margin:20mm}body{font:15px/1.6 Georgia,serif;color:#243c38}dt{font-weight:bold}dd{margin:0 0 6px;white-space:pre-wrap;overflow-wrap:anywhere}';doc.head.appendChild(estilo);
    doc.body.appendChild(this.fichaImprimir.nativeElement.cloneNode(true));marco.contentWindow?.focus();marco.contentWindow?.print();
  }
}
