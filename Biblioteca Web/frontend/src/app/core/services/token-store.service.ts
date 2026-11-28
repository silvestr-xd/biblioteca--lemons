import { Injectable, signal, OnDestroy } from '@angular/core';
@Injectable({ providedIn: 'root' })
export class TokenStore implements OnDestroy {
    private readonly key = 'lemons.access_token';
    readonly token = signal<string | null>(null);
    private timer?: ReturnType<typeof setTimeout>;

    constructor() { const saved = sessionStorage.getItem(this.key); if (saved) this.set(saved); }

    set(value: string) {
        // La lectura local de exp sirve para la interfaz; Spring valida firma y permisos.
        let remaining: number;
        try {
            const payload = JSON.parse(atob(value.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')));
            remaining = Number(payload.exp) * 1000 - Date.now();
        } catch { this.clear(); return; }
        if (!Number.isFinite(remaining) || remaining <= 0) { this.clear(); return; }
        clearTimeout(this.timer);
        sessionStorage.setItem(this.key, value);
        this.token.set(value);
        this.timer = setTimeout(() => this.clear(), Math.min(remaining, 2147483647));
    }

    ngOnDestroy() { clearTimeout(this.timer); }

    clear() {
        clearTimeout(this.timer);
        sessionStorage.removeItem(this.key);
        this.token.set(null);
    }
}

