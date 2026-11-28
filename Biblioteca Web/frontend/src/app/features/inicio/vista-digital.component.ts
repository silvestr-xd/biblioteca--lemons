import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { EMPTY, catchError, switchMap } from 'rxjs';
import { AuthService } from '../../core/services/auth.service';
import { DetalleDigital, DigitalesService } from './digitales.service';

@Component({
  selector: 'app-vista-digital',
  imports: [RouterLink],
  template: `
    <a [routerLink]="volver" queryParamsHandling="preserve">← Volver a los resultados</a>
    @if (detalle(); as libro) {
      <h1>{{ libro.titulo }}</h1>
      @if (libro.vista.startsWith('image/')) {
        <img class="hoja" [src]="archivo + '/vista'" [alt]="libro.titulo">
      } @else if (vista) {
        <iframe [src]="vista" [title]="'Vista del ejemplar: ' + libro.titulo"></iframe>
      } @else {
        <p>Descarga el archivo para abrirlo con una aplicación compatible.</p>
      }
      <div class="acciones">
        @if (vista) { <a [href]="archivo + '/vista'" target="_blank" rel="noopener">Abrir en otra pestaña</a> }
        <a [href]="archivo + '/descarga'" [attr.download]="libro.nombreArchivo">Descargar {{ libro.nombreArchivo }}</a>
      </div>
    } @else if (error()) {
      <p class="error" role="alert">{{ error() }}</p>
    } @else { <p role="status">Cargando ejemplar…</p> }
  `,
  styleUrl: './inicio.component.css'
})
export class VistaDigitalComponent {
  private api = inject(DigitalesService);
  private auth = inject(AuthService);
  private ruta = inject(ActivatedRoute);
  private sanitizer = inject(DomSanitizer);
  readonly volver = this.ruta.snapshot.data['proceso'] === 20 ? '/procesos/20' : '/';
  readonly detalle = signal<DetalleDigital | null>(null);
  readonly error = signal('');
  archivo = '';
  vista: SafeResourceUrl | null = null;

  constructor() {
    this.ruta.paramMap.pipe(switchMap(params => {
      this.detalle.set(null);
      this.error.set('');
      this.vista = null;
      const id = params.get('id') ?? '';
      if (!/^[1-9]\d*$/.test(id)) {
        this.error.set('El identificador del ejemplar no es válido.');
        return EMPTY;
      }
      this.archivo = this.api.ruta + '/' + id;
      return this.api.detalle(id).pipe(catchError(error => {
        this.error.set(this.auth.error(error));
        return EMPTY;
      }));
    }), takeUntilDestroyed()).subscribe(libro => {
      if (libro.vista === 'application/pdf' || libro.vista.startsWith('text/plain')) {
        // El visor usa exclusivamente el endpoint local del identificador numérico ya validado.
        this.vista = this.sanitizer.bypassSecurityTrustResourceUrl(this.archivo + '/vista');
      }
      this.detalle.set(libro);
    });
  }
}
