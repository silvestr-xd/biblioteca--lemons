import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';
export const routes: Routes = [
    { path: '', pathMatch: 'full', loadComponent: () => import('./features/inicio/inicio.component').then(m => m.InicioComponent) },
    { path: 'digitales/:id', loadComponent: () => import('./features/inicio/vista-digital.component').then(m => m.VistaDigitalComponent) },
    { path: 'mis-prestamos', data: { cuenta: true }, canActivate: [authGuard], loadComponent: () => import('./features/mis-prestamos/mis-prestamos.component').then(m => m.MisPrestamosComponent) },
    { path: 'procesos/4', data: { proceso: 4 }, canActivate: [authGuard], loadComponent: () => import('./features/personas/personas.component').then(m => m.PersonasComponent) },
    { path: 'procesos/6', data: { proceso: 6, catalogo: 'areas' }, canActivate: [authGuard], loadComponent: () => import('./features/catalogo/catalogo.component').then(m => m.CatalogoComponent) },
    { path: 'procesos/7', data: { proceso: 7, catalogo: 'editoriales' }, canActivate: [authGuard], loadComponent: () => import('./features/catalogo/catalogo.component').then(m => m.CatalogoComponent) },
    { path: 'procesos/8', data: { proceso: 8, catalogo: 'tipos' }, canActivate: [authGuard], loadComponent: () => import('./features/catalogo/catalogo.component').then(m => m.CatalogoComponent) },
    { path: 'procesos/9', data: { proceso: 9, catalogo: 'autores' }, canActivate: [authGuard], loadComponent: () => import('./features/catalogo/catalogo.component').then(m => m.CatalogoComponent) },
    { path: 'procesos/10', data: { proceso: 10 }, canActivate: [authGuard], loadComponent: () => import('./features/fondo/fondo.component').then(m => m.FondoComponent) },
    { path: 'procesos/11', data: { proceso: 11 }, canActivate: [authGuard], loadComponent: () => import('./features/fondo/fondo.component').then(m => m.FondoComponent) },
    { path: 'procesos/12', data: { proceso: 12, vista: 'prestamos' }, canActivate: [authGuard], loadComponent: () => import('./features/circulacion/circulacion.component').then(m => m.CirculacionComponent) },
    { path: 'procesos/13', data: { proceso: 13, vista: 'devoluciones' }, canActivate: [authGuard], loadComponent: () => import('./features/circulacion/circulacion.component').then(m => m.CirculacionComponent) },
    { path: 'procesos/14', data: { proceso: 14, vista: 'anulaciones' }, canActivate: [authGuard], loadComponent: () => import('./features/circulacion/circulacion.component').then(m => m.CirculacionComponent) },
    { path: 'procesos/15', data: { proceso: 15, catalogo: 'roles' }, canActivate: [authGuard], loadComponent: () => import('./features/catalogo/catalogo.component').then(m => m.CatalogoComponent) },
    { path: 'procesos/16', data: { proceso: 16, catalogo: 'menus' }, canActivate: [authGuard], loadComponent: () => import('./features/catalogo/catalogo.component').then(m => m.CatalogoComponent) },
    { path: 'procesos/17', data: { proceso: 17, relacion: 'menu-procesos' }, canActivate: [authGuard], loadComponent: () => import('./features/seguridad/asignaciones.component').then(m => m.AsignacionesComponent) },
    { path: 'procesos/18', data: { proceso: 18, relacion: 'rol-menus' }, canActivate: [authGuard], loadComponent: () => import('./features/seguridad/asignaciones.component').then(m => m.AsignacionesComponent) },
    { path: 'procesos/19', data: { proceso: 19, relacion: 'usuario-roles' }, canActivate: [authGuard], loadComponent: () => import('./features/seguridad/asignaciones.component').then(m => m.AsignacionesComponent) },
    { path: 'procesos/20', data: { proceso: 20 }, canActivate: [authGuard], loadComponent: () => import('./features/inicio/inicio.component').then(m => m.InicioComponent) },
    { path: 'procesos/20/:id', data: { proceso: 20 }, canActivate: [authGuard], loadComponent: () => import('./features/inicio/vista-digital.component').then(m => m.VistaDigitalComponent) },
    { path: 'procesos/:codigo', canActivate: [authGuard], loadComponent: () => import('./features/navegacion/proceso.component').then(m => m.ProcesoComponent) },
    { path: '**', redirectTo: '' }
];
