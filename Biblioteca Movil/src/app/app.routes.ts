import { inject } from '@angular/core';
import { Router, Routes } from '@angular/router';
import { SessionService } from './session.service';

export const routes: Routes = [
  {
    path: 'login',
    title: 'Iniciar sesión · Biblioteca Lemons',
    canActivate: [() => !inject(SessionService).token() || inject(Router).createUrlTree(['/prestamos'])],
    loadComponent: () => import('./login/login.component').then(module => module.LoginComponent)
  },
  {
    path: 'prestamos',
    title: 'Mis préstamos · Biblioteca Lemons',
    canActivate: [() => !!inject(SessionService).token() || inject(Router).createUrlTree(['/login'])],
    loadComponent: () => import('./prestamos/prestamos.component').then(module => module.PrestamosComponent)
  },
  { path: '', pathMatch: 'full', redirectTo: 'prestamos' },
  { path: '**', redirectTo: 'prestamos' }
];
