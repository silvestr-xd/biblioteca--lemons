import { Component, Input, OnChanges, OnDestroy, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Subscription } from 'rxjs';
@Component({selector:'app-persona-foto',template:`<img [src]="url()" [alt]="alt" (error)="fallback()">`,styles:[`:host{display:block;width:100%;height:100%}img{display:block;width:100%;height:100%;object-fit:cover;border-radius:inherit;background:#eef0d4}`]})
export class PersonaFotoComponent implements OnChanges,OnDestroy {
  @Input() id=0; @Input() foto=false; @Input() version=0; @Input() alt='Fotografía de la persona';
  readonly url=signal('/avatar.svg'); readonly loading=signal(false); private http=inject(HttpClient);private request?:Subscription;
  fallback(){if(this.url().startsWith('blob:'))URL.revokeObjectURL(this.url());this.url.set('/avatar.svg');}
  ngOnChanges(){this.request?.unsubscribe();this.fallback();this.loading.set(false);if(this.id && this.foto){this.loading.set(true);this.request=this.http.get(`/api/personas/${this.id}/foto`,{responseType:'blob'}).subscribe({next:file=>{this.url.set(URL.createObjectURL(file));this.loading.set(false);},error:()=>{this.fallback();this.loading.set(false);}});}}
  ngOnDestroy(){this.request?.unsubscribe();this.fallback();}
}
