import { DatePipe } from '@angular/common';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { IonButton, IonContent, IonHeader, IonTitle, IonToolbar } from '@ionic/angular/standalone';
import { BehaviorSubject, EMPTY, catchError, finalize, switchMap } from 'rxjs';
import { mensajeApi, SessionService } from '../session.service';
import { DetallePrestamo, PaginaPrestamos, PrestamosService } from './prestamos.service';

@Component({
  selector: 'app-prestamos',
  imports: [DatePipe, IonButton, IonContent, IonHeader, IonTitle, IonToolbar],
  host: { class: 'ion-page' },
  templateUrl: './prestamos.component.html'
})
export class PrestamosComponent {
  private readonly api = inject(PrestamosService);
  private readonly session = inject(SessionService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly peticionPagina = new BehaviorSubject(1);
  private readonly peticionDetalle = new BehaviorSubject<number | null>(null);
  readonly lista = signal<PaginaPrestamos | null>(null);
  readonly detalle = signal<DetallePrestamo | null>(null);
  readonly abierto = signal<number | null>(null);
  readonly errorLista = signal('');
  readonly errorDetalle = signal('');
  readonly errorSalida = signal('');
  readonly saliendo = signal(false);

  constructor() {
    this.peticionDetalle.pipe(
      switchMap(id => {
        this.abierto.set(id);
        this.detalle.set(null);
        this.errorDetalle.set('');
        if (id === null) return EMPTY;

        return this.api.detalle(id).pipe(catchError(error => {
          this.errorDetalle.set(mensajeApi(error));
          return EMPTY;
        }));
      }),
      takeUntilDestroyed()
    ).subscribe(detalle => this.detalle.set(detalle));

    this.peticionPagina.pipe(
      switchMap(pagina => {
        this.peticionDetalle.next(null);
        this.lista.set(null);
        this.errorLista.set('');
        return this.api.listar(pagina).pipe(catchError(error => {
          this.errorLista.set(mensajeApi(error));
          return EMPTY;
        }));
      }),
      takeUntilDestroyed()
    ).subscribe(lista => this.lista.set(lista));
  }

  cargarPagina(pagina = this.peticionPagina.value) {
    this.peticionPagina.next(pagina);
  }

  alternar(id: number) {
    this.peticionDetalle.next(this.abierto() === id ? null : id);
  }

  reintentarDetalle(id: number) {
    this.peticionDetalle.next(id);
  }

  salir() {
    if (this.saliendo()) return;

    this.saliendo.set(true);
    this.errorSalida.set('');
    this.session.logout().pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.saliendo.set(false))
    ).subscribe({
      error: error => this.errorSalida.set(mensajeApi(error))
    });
  }
}
