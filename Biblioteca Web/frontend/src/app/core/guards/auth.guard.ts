import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { HttpErrorResponse } from '@angular/common/http';
export const authGuard: CanActivateFn = async route => {
    const auth = inject(AuthService), router = inject(Router);
    try {
        if (!auth.user()) await auth.restore();
        if (!auth.user()) { auth.loginRequested.set(true); return router.createUrlTree(['/']); }
        if (route.data['cuenta'] !== true) {
            await auth.proceso(Number(route.data['proceso'] ?? route.paramMap.get('codigo')));
        }
        return true;
    } catch (e) {
        if (e instanceof HttpErrorResponse && e.status === 403) {
            try { await auth.restore(); } catch { /* Se mantiene el motivo de la denegación. */ }
        }
        auth.notice.set(auth.error(e)); return router.createUrlTree(['/']);
    }
};
