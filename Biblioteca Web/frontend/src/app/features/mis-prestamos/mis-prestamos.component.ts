import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { BehaviorSubject, EMPTY, catchError, distinctUntilChanged, map, switchMap } from 'rxjs';
import { AuthService } from '../../core/services/auth.service';
import { Detalle } from '../circulacion/circulacion.service';
import { PaginadorComponent } from '../fondo/paginador.component';
import { MisPrestamos, MisPrestamosService } from './mis-prestamos.service';

@Component({
  selector: 'app-mis-prestamos',
  imports: [DatePipe, PaginadorComponent],
  templateUrl: './mis-prestamos.component.html',
  styleUrl: './mis-prestamos.component.css'
})
export class MisPrestamosComponent {
  readonly auth = inject(AuthService);
  private api = inject(MisPrestamosService);
  private ruta = inject(ActivatedRoute);
  private router = inject(Router);
  private seleccion = new BehaviorSubject<number | null>(null);
  readonly lista = signal<MisPrestamos | null>(null);
  readonly detalle = signal<Detalle | null>(null);
  readonly seleccionado = signal<number | null>(null);
  readonly error = signal('');
  readonly errorDetalle = signal('');

  constructor() {
    this.ruta.queryParamMap.pipe(
      map(params => params.get('pagina') ?? '1'),
      distinctUntilChanged(),
      switchMap(pagina => {
        this.seleccion.next(null);
        this.lista.set(null);
        this.error.set('');
        return this.api.listar(pagina).pipe(catchError(e => {
          this.error.set(this.auth.error(e));
          return EMPTY;
        }));
      }),
      takeUntilDestroyed()
    ).subscribe(lista => this.lista.set(lista));

    this.seleccion.pipe(
      switchMap(id => {
        this.seleccionado.set(id);
        this.detalle.set(null);
        this.errorDetalle.set('');
        if (id === null) return EMPTY;
        return this.api.detalle(id).pipe(catchError(e => {
          this.errorDetalle.set(this.auth.error(e));
          return EMPTY;
        }));
      }),
      takeUntilDestroyed()
    ).subscribe(detalle => this.detalle.set(detalle));
  }

  abrir(id: number) { this.seleccion.next(this.seleccionado() === id ? null : id); }
  reintentar(id: number) { this.seleccion.next(id); }

  paginar(pagina: number) {
    void this.router.navigate([], { relativeTo: this.ruta, queryParams: { pagina: pagina > 1 ? pagina : null } });
  }
}
