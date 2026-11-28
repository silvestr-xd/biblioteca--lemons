import { Component, Input, Output, EventEmitter } from '@angular/core';
@Component({selector:'app-paginador',template:`
  <nav [attr.aria-label]="etiqueta">
    <button type="button" aria-label="Primera página" [disabled]="ocupado || actual<=1" (click)="ir.emit(1)">«</button>
    <button type="button" aria-label="Página anterior" [disabled]="ocupado || actual<=1" (click)="ir.emit(actual-1)">‹</button>
    @for(n of numeros;track n){<button type="button" [disabled]="ocupado || n===actual" [attr.aria-label]="'Página '+n" [attr.aria-current]="actual===n?'page':null" (click)="ir.emit(n)">{{n}}</button>}
    <button type="button" aria-label="Página siguiente" [disabled]="ocupado || actual>=paginas" (click)="ir.emit(actual+1)">›</button>
    <button type="button" aria-label="Última página" [disabled]="ocupado || actual>=paginas" (click)="ir.emit(paginas)">»</button>
  </nav>`,styles:[`nav{display:flex;gap:5px;flex-wrap:wrap}button{min-width:32px;min-height:34px;border:1px solid #d9dfb5;background:#fffef9;color:#31502e;border-radius:6px}button[aria-current=page]{background:#31502e;color:white;opacity:1}button:disabled{cursor:default}`]})
export class PaginadorComponent {
  @Input() actual=1; @Input() paginas=1; @Input() ocupado=false; @Input() etiqueta='Paginación';
  @Output() ir=new EventEmitter<number>();
  get numeros(){const inicio=Math.max(1,Math.min(this.actual-2,this.paginas-4));return Array.from({length:Math.min(this.paginas,5)},(_,i)=>inicio+i);}
}
