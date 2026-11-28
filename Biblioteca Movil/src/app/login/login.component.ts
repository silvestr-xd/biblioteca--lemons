import { Component, DestroyRef, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { IonButton, IonContent, IonInput } from '@ionic/angular/standalone';
import { finalize } from 'rxjs';
import { mensajeApi, SessionService } from '../session.service';

@Component({
  selector: 'app-login',
  imports: [FormsModule, IonButton, IonContent, IonInput],
  host: { class: 'ion-page' },
  templateUrl: './login.component.html'
})
export class LoginComponent {
  readonly session = inject(SessionService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  readonly error = signal('');
  readonly enviando = signal(false);
  usuario = '';
  clave = '';

  ingresar() {
    if (this.enviando()) return;

    const login = this.usuario.trim();
    this.session.aviso.set('');
    if (!login || !this.clave.trim()) {
      this.error.set('Ingresa tu usuario y contraseña.');
      return;
    }

    this.error.set('');
    this.enviando.set(true);
    this.session.login(login, this.clave).pipe(
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.enviando.set(false))
    ).subscribe({
      next: () => {
        this.clave = '';
        void this.router.navigateByUrl('/prestamos', { replaceUrl: true });
      },
      error: error => {
        this.clave = '';
        this.error.set(mensajeApi(error));
      }
    });
  }
}
