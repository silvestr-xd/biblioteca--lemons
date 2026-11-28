import { inject } from '@angular/core';
import { HttpErrorResponse, HttpInterceptorFn, HttpResponse } from '@angular/common/http';
import { catchError, tap, throwError } from 'rxjs';
import { TokenStore } from '../services/token-store.service';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
    if (!request.url.startsWith('/api/')) return next(request);
    const store = inject(TokenStore);
    const consultaPublica = request.url === '/api/digitales' || request.url.startsWith('/api/digitales/');
    const token = request.url === '/api/auth/login' || consultaPublica ? null : store.token();
    const authenticated = token ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : request;
    return next(authenticated).pipe(
        tap(event => {
            if (event instanceof HttpResponse && event.body && !(event.body instanceof Blob)) {
                const body = event.body as { fecha?: string; estado?: string; mensaje?: string; token?: string };
                console.info(`[API] ${request.method} ${request.url}`, {
                    http: event.status, fecha: body.fecha, estado: body.estado, mensaje: body.mensaje,
                    ...(body.token ? { tokenRecibido: true } : {})
                });
            }
        }),
        catchError((error: unknown) => {
            if (error instanceof HttpErrorResponse) {
                console.error(`[API] ${request.method} ${request.url}`, {
                    http: error.status, fecha: error.error?.fecha, estado: error.error?.estado,
                    mensaje: error.error?.mensaje || 'No se pudo conectar con el servidor.'
                });
                if (token && error.status === 401 && store.token() === token) store.clear();
            }
            return throwError(() => error);
        })
    );
};
