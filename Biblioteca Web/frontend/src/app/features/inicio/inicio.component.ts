import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { BehaviorSubject, EMPTY, catchError, combineLatest, switchMap } from 'rxjs';
import { AuthService } from '../../core/services/auth.service';
import { PaginadorComponent } from '../fondo/paginador.component';
import { DigitalesService, FiltrosDigitales, OpcionesDigitales, ResultadosDigitales } from './digitales.service';

const iniciales: FiltrosDigitales = { titulo: '', autor: '', area: '', editorial: '', tipo: '' };

@Component({
  selector: 'app-inicio',
  imports: [FormsModule, RouterLink, PaginadorComponent],
  templateUrl: './inicio.component.html',
  styleUrl: './inicio.component.css'
})
export class InicioComponent {
  private api = inject(DigitalesService);
  private auth = inject(AuthService);
  private ruta = inject(ActivatedRoute);
  private router = inject(Router);
  private recargar = new BehaviorSubject<void>(undefined);
  readonly baseVisor = this.ruta.snapshot.data['proceso'] === 20 ? '/procesos/20' : '/digitales';
  readonly opciones = signal<OpcionesDigitales | null>(null);
  readonly resultados = signal<ResultadosDigitales | null>(null);
  readonly error = signal('');
  readonly errorOpciones = signal('');
  filtros = { ...iniciales };
  private aplicados = { ...iniciales };

  constructor() {
    this.cargarOpciones();
    combineLatest([this.ruta.queryParamMap, this.recargar]).pipe(switchMap(([params]) => {
      this.aplicados = {
        titulo: params.get('titulo') ?? '', autor: params.get('autor') ?? '',
        area: params.get('area') ?? '', editorial: params.get('editorial') ?? '', tipo: params.get('tipo') ?? ''
      };
      this.filtros = { ...this.aplicados };
      this.error.set('');
      this.resultados.set(null);
      return this.api.buscar(this.aplicados, params.get('pagina') ?? '1').pipe(catchError(e => {
        this.error.set(this.auth.error(e));
        return EMPTY;
      }));
    }), takeUntilDestroyed()).subscribe(pagina => this.resultados.set(pagina));
  }

  cargarOpciones() {
    this.errorOpciones.set('');
    this.api.opciones().subscribe({
      next: opciones => this.opciones.set(opciones),
      error: e => this.errorOpciones.set(this.auth.error(e))
    });
  }

  buscar(pagina = 1, filtros = this.filtros) {
    const queryParams = {
      titulo: filtros.titulo.trim() || null, autor: filtros.autor.trim() || null,
      area: filtros.area || null, editorial: filtros.editorial || null, tipo: filtros.tipo || null,
      pagina: pagina > 1 ? pagina : null
    };
    const url = this.router.createUrlTree([], { relativeTo: this.ruta, queryParams });
    if (this.router.serializeUrl(url) === this.router.url) this.recargar.next();
    else void this.router.navigateByUrl(url);
  }

  paginar(pagina: number) { this.buscar(pagina, this.aplicados); }
  limpiar() { this.buscar(1, iniciales); }
}
