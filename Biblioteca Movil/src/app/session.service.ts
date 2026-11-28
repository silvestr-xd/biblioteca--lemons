import { HttpClient, HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, tap, throwError } from 'rxjs';

interface LoginResponse {
  token: string;
}

const SESSION_KEY = 'biblioteca-movil.sesion';

@Injectable({ providedIn: 'root' })
export class SessionService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly jwt = signal(sessionStorage.getItem(SESSION_KEY));
  readonly token = this.jwt.asReadonly();
  readonly aviso = signal('');

  login(login: string, password: string) {
    return this.http.post<LoginResponse>('/api/auth/login', { login, password }).pipe(
      tap(({ token }) => {
        sessionStorage.setItem(SESSION_KEY, token);
        this.jwt.set(token);
        this.aviso.set('');
      })
    );
  }

  logout() {
    return this.http.post('/api/auth/logout', {}).pipe(
      tap(() => this.cerrar('Has cerrado sesión.'))
    );
  }

  cerrar(aviso: string) {
    sessionStorage.removeItem(SESSION_KEY);
    this.jwt.set(null);
    this.aviso.set(aviso);
    void this.router.navigateByUrl('/login', { replaceUrl: true });
  }
}

export const sessionInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith('/api/') || request.url === '/api/auth/login') {
    return next(request);
  }

  const session = inject(SessionService);
  const token = session.token();
  if (!token) return next(request);

  return next(request.clone({ setHeaders: { Authorization: 'Bearer ' + token } })).pipe(
    catchError(error => {
      if (error instanceof HttpErrorResponse && error.status === 401 && session.token() === token) {
        session.cerrar('Tu sesión ya no está activa. Inicia sesión de nuevo.');
      }
      return throwError(() => error);
    })
  );
};

export function mensajeApi(error: unknown): string {
  if (!(error instanceof HttpErrorResponse)) return 'No se pudo completar la operación.';
  if (typeof error.error?.mensaje === 'string') return error.error.mensaje;
  if (error.status === 0 || error.status === 502 || error.status === 504) {
    return 'No se pudo conectar con la biblioteca. Vuelve a intentarlo.';
  }
  return 'El servidor no pudo completar la operación.';
}
