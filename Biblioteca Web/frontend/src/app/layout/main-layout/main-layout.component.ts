import { Component, inject, signal, OnInit, effect, computed } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { LoginComponent } from '../../features/auth/login/login.component';
import { PhotoComponent } from '../../features/auth/photo/photo.component';

@Component({ selector: 'app-main-layout', imports: [LoginComponent, PhotoComponent, RouterLink, RouterLinkActive, RouterOutlet], templateUrl: './main-layout.component.html' })
export class MainLayoutComponent implements OnInit {
    readonly auth = inject(AuthService); private router = inject(Router);
    readonly user = this.auth.user; readonly notice = this.auth.notice;
    readonly loginOpen = this.auth.loginRequested;
    profileOpen = signal(false); menu = signal(false); photoOpen = signal(false);
    busy = signal(false); checking = signal(true);
    readonly fecha = computed(() => this.auth.fecha() ? new Intl.DateTimeFormat('es-BO', { dateStyle: 'full' }).format(new Date(this.auth.fecha() + 'T12:00:00')) : 'Cargando fecha…');
    constructor() {
        effect(() => {
            if (!this.user()) {
                this.profileOpen.set(false);
                this.photoOpen.set(false);
                if (!this.checking() && (this.router.url.startsWith('/procesos/') || this.router.url.startsWith('/mis-prestamos'))) {
                    void this.router.navigateByUrl('/');
                }
            }
        });
    }
    async ngOnInit() {
        try { await this.auth.estado(); await this.auth.restore(); }
        catch (e) { if (!(e instanceof HttpErrorResponse) || e.status !== 401) this.notice.set(this.auth.error(e)); }
        finally { this.checking.set(false); }
    }
    go() { this.menu.set(false); this.profileOpen.set(false); }
    open() { this.go(); this.loginOpen.set(true); setTimeout(() => document.getElementById('login')?.focus()); }
    signedIn() { this.loginOpen.set(false); void this.router.navigateByUrl('/mis-prestamos'); }
    photo() { this.profileOpen.set(false); this.photoOpen.set(true); setTimeout(() => document.getElementById('photo-file')?.focus()); }
    async role(id: string) {
        this.busy.set(true);
        try { await this.auth.role(Number(id)); this.go(); await this.router.navigateByUrl('/'); }
        catch (e) { this.notice.set(this.auth.error(e)); }
        finally { this.busy.set(false); }
    }
    async logout() {
        this.busy.set(true);
        try { await this.auth.logout(); this.go(); await this.router.navigateByUrl('/'); }
        catch (e) { this.notice.set(this.auth.error(e)); }
        finally { this.busy.set(false); }
    }
}
