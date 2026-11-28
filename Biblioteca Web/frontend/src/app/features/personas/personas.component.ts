import { Component, ElementRef, OnDestroy, OnInit, ViewChild, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { AuthService } from '../../core/services/auth.service';
import { ModalComponent } from '../../shared/ui/modal.component';
import { PersonaFotoComponent } from './persona-foto.component';
import { AccesoInput, Persona, PersonaInput, PersonaResult, PersonasService } from './personas.service';

@Component({selector:'app-personas',imports:[FormsModule,ModalComponent,PersonaFotoComponent],templateUrl:'./personas.component.html',styleUrl:'./personas.component.css'})
export class PersonasComponent implements OnInit,OnDestroy {
  readonly auth=inject(AuthService);private api=inject(PersonasService);
  people=signal<Persona[]>([]);page=signal(1);pages=signal(1);total=signal(0);loading=signal(false);busy=signal(false);photoVersion=signal(0);
  error=signal('');notice=signal('');modalError=signal('');modal=signal<'person'|'access'|'detail'|null>(null);
  confirmation=signal<{title:string;text:string;execute:()=>Promise<PersonaResult>}|null>(null);
  pageNumbers=computed(()=>{const start=Math.max(1,Math.min(this.page()-2,this.pages()-4));return Array.from({length:Math.min(5,this.pages())},(_,i)=>start+i);});
  search='';private appliedSearch='';state='1';type='todos';selected:Persona|null=null;
  form={nombre:'',ap:'',am:'',cedula:'',genero:'',tipoper:'P'};phones:{value:string}[]=[];
  access:AccesoInput={login:'',password:'',repetirPassword:''};showPassword=false;
  file:File|null=null;preview=signal('');printing=signal(false);private printFrame:HTMLIFrameElement|null=null;private alive=true;
  @ViewChild('sheet') sheet?:ElementRef<HTMLElement>;
  ngOnInit(){this.auth.notice.set('');void this.load();}
  ngOnDestroy(){this.alive=false;this.clearPreview();this.printFrame?.remove();}
  full(p:Persona){return [p.nombre,p.ap,p.am].filter(Boolean).join(' ');}
  surnames(p:Persona){return [p.ap,p.am,p.nombre].filter(Boolean).join(' ');}
  async load(page=1){
    this.loading.set(true);this.error.set('');
    try {const result=await this.api.list(this.appliedSearch,this.state,this.type,page);if(!this.alive)return;this.people.set(result.personas);this.page.set(result.pagina);this.pages.set(result.totalPaginas);this.total.set(result.total);this.auth.fecha.set(result.fecha);this.photoVersion.update(n=>n+1);}
    catch(e){if(this.alive){this.people.set([]);this.total.set(0);this.error.set(this.auth.error(e));}}
    finally{if(this.alive)this.loading.set(false);}
  }
  filter(){if(this.loading())return;this.appliedSearch=this.search.trim();void this.load();}
  reset(){this.search='';this.appliedSearch='';this.state='1';this.type='todos';void this.load();}
  async open(kind:'person'|'access'|'detail',person:Persona|null=null){
    if(this.busy())return;this.error.set('');this.modalError.set('');this.clearPreview();this.file=null;this.showPassword=false;
    if(person){this.busy.set(true);try{this.selected=(await this.api.get(person.codper)).persona;}catch(e){this.error.set(this.auth.error(e));return;}finally{this.busy.set(false);}}
    else this.selected=null;
    const p=this.selected;
    this.form={nombre:p?.nombre||'',ap:p?.ap||'',am:p?.am||'',cedula:p?.cedula||'',genero:p?.genero||'',tipoper:p?.tipoper||'P'};
    this.phones=p?.telefonos.map(value=>({value}))||[];
    this.access={login:p?.login||'',password:'',repetirPassword:''};this.modal.set(kind);
  }
  close(){if(this.busy())return;this.modal.set(null);this.clearPreview();this.file=null;this.access.password='';this.access.repetirPassword='';this.printFrame?.remove();this.printFrame=null;}
  private clearPreview(){if(this.preview())URL.revokeObjectURL(this.preview());this.preview.set('');}
  selectPhoto(event:Event){
    this.clearPreview();this.file=null;this.modalError.set('');
    const input=event.target as HTMLInputElement,file=input.files?.[0];if(!file)return;
    if(!['image/png','image/jpeg'].includes(file.type) || file.size>2*1024*1024){this.modalError.set('Selecciona una imagen PNG o JPEG de hasta 2 MB.');input.value='';return;}
    this.file=file;this.preview.set(URL.createObjectURL(file));
  }
  preparePerson(){
    this.modalError.set('');const f=this.form;
    const normalize=(value:string)=>value.normalize('NFC').trim().replace(/ +/g,' ');
    const nombre=normalize(f.nombre),ap=normalize(f.ap),am=normalize(f.am);
    if(!nombre){this.modalError.set('El nombre es obligatorio.');return;}
    const namePattern=/^\p{L}[\p{L}\p{M}]*(?:[ '’-]\p{L}[\p{L}\p{M}]*)*$/u;
    for(const field of [{value:nombre,label:'El nombre',max:60},{value:ap,label:'El apellido paterno',max:40},{value:am,label:'El apellido materno',max:40}]){
      if(field.value.length>field.max){this.modalError.set(`${field.label} admite hasta ${field.max} caracteres.`);return;}
      if(field.value && !namePattern.test(field.value)){this.modalError.set(`${field.label} solo admite letras, espacios, guiones y apóstrofos entre letras.`);return;}
    }
    if(!['F','M'].includes(f.genero)){this.modalError.set('Selecciona el género.');return;}
    if(!['A','P'].includes(f.tipoper)){this.modalError.set('Selecciona el tipo de persona.');return;}
    if(f.cedula && !/^[1-9][0-9]{6,7}$/.test(f.cedula)){this.modalError.set('La cédula debe tener 7 u 8 dígitos, sin espacios ni ceros al inicio.');return;}
    const phones=this.phones.map(p=>p.value);
    const invalidPhone=phones.findIndex(phone=>!/^[0-9]{8}$/.test(phone));
    if(invalidPhone>=0){this.modalError.set(`El teléfono ${invalidPhone+1} debe tener exactamente 8 dígitos, sin espacios ni código de país. Completa el número o retira esa fila.`);return;}
    if(new Set(phones).size!==phones.length){this.modalError.set('No repitas un mismo teléfono para esta persona.');return;}
    const data:PersonaInput={nombre,ap:ap||null,am:am||null,cedula:f.cedula||null,genero:f.genero,tipoper:f.tipoper,telefonos:phones};
    const id=this.selected?.codper??null,file=this.file;
    this.confirmation.set({title:id?'Confirmar modificación':'Confirmar registro',text:`¿Deseas ${id?'modificar los datos de':'registrar a'} ${[data.nombre,data.ap,data.am].filter(Boolean).join(' ')}?`,execute:()=>this.api.save(id,data,file)});
  }
  prepareAccess(){
    this.modalError.set('');const data={...this.access};
    if(!data.login){this.modalError.set('El usuario es obligatorio.');return;}
    if(data.login.length>15){this.modalError.set('El usuario admite hasta 15 caracteres.');return;}
    if(!/^(?:\p{L}\p{M}*|[0-9._])+$/u.test(data.login)){this.modalError.set('El usuario solo admite letras, números, punto y guion bajo, sin espacios.');return;}
    if(!data.password.trim()){this.modalError.set('La contraseña es obligatoria y no puede contener solo espacios.');return;}
    if(data.password.length<12 || new TextEncoder().encode(data.password).length>72){this.modalError.set('La contraseña requiere al menos 12 caracteres y máximo 72 bytes UTF-8.');return;}
    if(data.password!==data.repetirPassword){this.modalError.set('Las contraseñas no coinciden.');return;}
    const p=this.selected!;
    this.confirmation.set({title:p.login?'Confirmar cambio de contraseña':'Confirmar datos de acceso',text:p.login?`¿Deseas cambiar la contraseña de ${p.login}? Sus sesiones anteriores se cerrarán.`:`¿Deseas asignar la cuenta ${data.login} a ${this.full(p)}?`,execute:()=>this.api.access(p.codper,data,!!p.login)});
  }
  changeState(p:Persona,value:number){
    this.confirmation.set({title:value?'Habilitar persona':'Dar de baja a la persona',text:`¿Deseas ${value?'habilitar':'dar de baja a'} ${this.full(p)}?${value?'':' Sus datos se conservarán.'}`,execute:()=>this.api.state(p.codper,value)});
  }
  async accept(){
    const pending=this.confirmation();if(!pending || this.busy())return;
    this.busy.set(true);this.error.set('');this.modalError.set('');
    try {
      const result=await pending.execute();if(!this.alive)return;
      this.auth.fecha.set(result.fecha);this.notice.set(result.mensaje);this.confirmation.set(null);this.modal.set(null);this.clearPreview();this.file=null;
      this.access.password='';this.access.repetirPassword='';
      if(result.persona.login===this.auth.user()?.username){
        try{await this.auth.restore();}
        catch(e){this.auth.notice.set(e instanceof HttpErrorResponse && e.status===401?result.mensaje:this.auth.error(e));return;}
      }
      if(this.alive)await this.load(this.page());
    } catch(e){if(this.alive){this.confirmation.set(null);(this.modal()?this.modalError:this.error).set(this.auth.error(e));}}
    finally{if(this.alive)this.busy.set(false);}
  }
  cancelConfirmation(){if(!this.busy())this.confirmation.set(null);}
  async print(){
    if(!this.sheet || this.printing())return;this.printing.set(true);this.modalError.set('');this.printFrame?.remove();
    const frame=document.createElement('iframe');this.printFrame=frame;frame.title='Ficha de persona para imprimir';frame.style.cssText='position:fixed;width:0;height:0;border:0;';document.body.appendChild(frame);
    try {
      const doc=frame.contentDocument!;
      doc.open();doc.write(`<!doctype html><html lang="es"><head><meta charset="utf-8"><title>Ficha de persona — Biblioteca Lemons</title><style>@page{size:A4;margin:20mm}body{font:14px/1.6 Arial,sans-serif;color:#243c38}h2{font:28px Georgia,serif}h3{font-size:16px}dl{display:grid;grid-template-columns:150px 1fr;gap:10px}dt{font-weight:bold}dd{margin:0;overflow-wrap:anywhere}.detail-photo{width:110px;height:110px}img{width:100%;height:100%;object-fit:contain}ul{padding-left:20px}.sheet-brand{border-bottom:2px solid #31502e;padding-bottom:12px}button{display:none}</style></head><body>${this.sheet.nativeElement.outerHTML}</body></html>`);doc.close();
      await Promise.all(Array.from(doc.images).map(img=>img.decode().catch(()=>{})));
      if(this.alive){frame.contentWindow!.focus();frame.contentWindow!.print();}
    } catch{this.modalError.set('No se pudo preparar la impresión. Intenta nuevamente.');}
    finally{if(this.alive)this.printing.set(false);}
  }
}
