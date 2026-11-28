import { Component, inject, signal, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../../core/services/auth.service';

@Component({ selector: 'app-login', imports: [FormsModule], templateUrl: './login.component.html', styleUrl: './login.component.css' })
export class LoginComponent {
    private auth = inject(AuthService);
    closed = output<void>(); signedIn = output<void>();
    busy = signal(false); error = signal(''); reveal = signal(false);
    login = ''; password = '';
    cancel() { if (!this.busy()) { this.password = ''; this.closed.emit(); } }
    trap(event: KeyboardEvent) {
        if (event.key === 'Escape') { this.cancel(); return; }
        if (event.key !== 'Tab') return;
        const elements = Array.from(document.querySelectorAll<HTMLElement>('.dialog button:not(:disabled), .dialog input:not(:disabled)'));
        const first = elements[0], last = elements[elements.length - 1];
        if (event.shiftKey && document.activeElement === first) { event.preventDefault(); last?.focus(); }
        else if (!event.shiftKey && document.activeElement === last) { event.preventDefault(); first?.focus(); }
    }
    async enter() {
        if (this.busy()) return;
        this.error.set('');
        if (!this.login.trim() || !this.password) { this.error.set('Completa el usuario y la contraseña.'); return; }
        this.busy.set(true);
        try { await this.auth.login(this.login, this.password); this.signedIn.emit(); }
        catch (e) { this.error.set(this.auth.error(e)); }
        finally { this.password = ''; this.busy.set(false); }
    }
}
