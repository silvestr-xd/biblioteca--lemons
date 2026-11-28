import { Injectable, inject, signal, effect } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { TokenStore } from './token-store.service';
import { SessionUser, ApiMessage, ProcesoResponse } from '../models/auth.model';

@Injectable({ providedIn: 'root' })
export class AuthService {
    private http = inject(HttpClient);
    private tokens = inject(TokenStore);
    readonly user = signal<SessionUser | null>(null);
    readonly fecha = signal('');
    
    readonly notice = signal('');
    readonly loginRequested = signal(false);
    readonly photo = signal('/avatar.svg');
    readonly currentProcess = signal<ProcesoResponse | null>(null);
    constructor() {
        effect(() => { if (!this.tokens.token()) { this.user.set(null); this.clearPhoto(); this.currentProcess.set(null); } });
    }
    private clearPhoto() { if (this.photo().startsWith('blob:')) URL.revokeObjectURL(this.photo()); this.photo.set('/avatar.svg'); }
    async estado() {
        const result = await firstValueFrom(this.http.get<ApiMessage>('/api/estado'));
        this.fecha.set(result.fecha);
    }
    async restore() {
        const token = this.tokens.token();
        if (!token) return;
        const user = await firstValueFrom(this.http.get<SessionUser>('/api/auth/me'));
        if (this.tokens.token() === token) { this.apply(user); await this.loadPhoto(); }
    }
    async actualizarPermisos(proceso: number) {
        const token = this.tokens.token();
        if (!token) return false;
        const perfil = await firstValueFrom(this.http.get<SessionUser>('/api/auth/me'));
        if (this.tokens.token() !== token) return false;
        this.apply(perfil);
        const permitido = perfil.menus.some(menu => menu.procesos.some(p => p.codp === proceso));
        if (!permitido) {
            this.currentProcess.set(null);
            this.notice.set('Los permisos cambiaron. Selecciona una opción disponible.');
        }
        return permitido;
    }
    private apply(user: SessionUser) {
        this.fecha.set(user.fecha); if (user.token) this.tokens.set(user.token);
        this.user.set({ ...user, token: null });
    }
    async login(login: string, password: string) {
        const result = await firstValueFrom(this.http.post<SessionUser>('/api/auth/login', { login: login.trim(), password }));
        this.apply(result); this.notice.set(result.mensaje); await this.loadPhoto();
    }
    async role(id: number) {
        const result = await firstValueFrom(this.http.put<SessionUser>('/api/auth/rol', id));
        this.apply(result); this.currentProcess.set(null); this.notice.set(result.mensaje);
    }
    async logout() {
        const result = await firstValueFrom(this.http.post<ApiMessage>('/api/auth/logout', {}));
        this.tokens.clear(); this.user.set(null); this.clearPhoto(); this.fecha.set(result.fecha); this.notice.set(result.mensaje);
    }
    async loadPhoto() {
        this.clearPhoto(); const token = this.tokens.token();
        if (!this.user()?.foto || !token) return;
        try {
            const result = await firstValueFrom(this.http.get('/api/auth/foto', { responseType: 'blob' }));
            if (this.tokens.token() === token) this.photo.set(URL.createObjectURL(result));
        } catch { /* Si no existe el archivo se conserva la fotografía predeterminada. */ }
    }
    async upload(file: File) {
        const data = new FormData(); data.append('foto', file);
        const result = await firstValueFrom(this.http.put<ApiMessage>('/api/auth/foto', data));
        await this.restore(); this.notice.set(result.mensaje); return result;
    }
    async proceso(id: number) {
        const result = await firstValueFrom(this.http.get<ProcesoResponse>(`/api/navegacion/procesos/${id}`));
        this.fecha.set(result.fecha); this.currentProcess.set(result);
    }
    error(e: unknown) { return e instanceof HttpErrorResponse ? e.error?.mensaje || 'No se pudo conectar con el servidor.' : 'No se pudo completar la operación.'; }
}
