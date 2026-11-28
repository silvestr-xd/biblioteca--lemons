import { AfterViewInit, Component, ElementRef, EventEmitter, Input, OnDestroy, Output, inject } from '@angular/core';

@Component({selector:'app-modal',template:`
  <div class="modal-shade" (keydown)="key($event)">
    <section class="modal-box" role="dialog" aria-modal="true" [attr.aria-label]="title" [class.wide]="wide" tabindex="-1">
      <div class="modal-heading"><h2>{{title}}</h2><button type="button" aria-label="Cerrar ventana" [disabled]="busy" (click)="closed.emit()">×</button></div>
      <ng-content />
    </section>
  </div>`,styles:[`
  :host{position:relative;z-index:30}.modal-shade{position:fixed;inset:0;background:#142c287d;display:flex;align-items:center;justify-content:center;padding:20px;overflow:auto}
  .modal-box{width:min(100%,450px);max-height:calc(100dvh - 40px);overflow:auto;padding:28px;background:#fffef9;border:1px solid #dce1c7;border-radius:16px;box-shadow:0 24px 80px #15382938;outline:none}
  .modal-box.wide{width:min(100%,650px)}.modal-heading{display:flex;align-items:flex-start;justify-content:space-between;gap:16px;margin-bottom:22px}
  h2{margin:0;font:normal 27px/1.2 Georgia,serif;color:#243c38}.modal-heading button{border:0;background:transparent;font-size:28px;line-height:1;color:#31502e;padding:0 5px}
  @media(max-width:600px){.modal-shade{padding:12px}.modal-box{padding:20px;max-height:calc(100dvh - 24px)}h2{font-size:24px}}
  `]})
export class ModalComponent implements AfterViewInit,OnDestroy {
  private static opened:HTMLElement[]=[];private static bodyOverflow='';
  @Input() title=''; @Input() wide=false; @Input() busy=false; @Output() closed=new EventEmitter<void>();
  private host=inject<ElementRef<HTMLElement>>(ElementRef); private previous=document.activeElement as HTMLElement|null;
  private frame=0;
  ngAfterViewInit(){
    if(!ModalComponent.opened.length)ModalComponent.bodyOverflow=document.body.style.overflow;
    ModalComponent.opened.push(this.host.nativeElement);document.body.style.overflow='hidden';
    this.frame=requestAnimationFrame(()=>{const host=this.host.nativeElement;(host.querySelector<HTMLElement>('[data-first-focus]')??host.querySelector<HTMLElement>('.modal-box'))?.focus();});
  }
  ngOnDestroy(){
    cancelAnimationFrame(this.frame);ModalComponent.opened=ModalComponent.opened.filter(el=>el!==this.host.nativeElement);
    if(!ModalComponent.opened.length)document.body.style.overflow=ModalComponent.bodyOverflow;
    const previous=this.previous;requestAnimationFrame(()=>{if(previous?.isConnected && !previous.closest('[inert]'))previous.focus();});
  }
  key(event:KeyboardEvent){
    if(ModalComponent.opened.at(-1)!==this.host.nativeElement)return;
    if(event.key==='Escape'){event.stopPropagation();if(!this.busy)this.closed.emit();return;}
    if(event.key!=='Tab')return;
    const nodes=Array.from(this.host.nativeElement.querySelectorAll<HTMLElement>('button:not(:disabled),input:not(:disabled),select:not(:disabled),textarea:not(:disabled),a[href]')).filter(el=>el.offsetParent!==null);
    if(!nodes.length){event.preventDefault();return;}
    const first=nodes[0],last=nodes[nodes.length-1];
    if(event.shiftKey && (document.activeElement===first || !nodes.includes(document.activeElement as HTMLElement))){event.preventDefault();last.focus();}
    else if(!event.shiftKey && (document.activeElement===last || !nodes.includes(document.activeElement as HTMLElement))){event.preventDefault();first.focus();}
  }
}
