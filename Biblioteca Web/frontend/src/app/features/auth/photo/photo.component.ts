import { Component, inject, signal, output, OnDestroy } from '@angular/core';
import { AuthService } from '../../../core/services/auth.service';
@Component({ selector: 'app-photo', templateUrl: './photo.component.html', styleUrls: ['../login/login.component.css', './photo.component.css'] })
export class PhotoComponent implements OnDestroy {
    readonly auth = inject(AuthService); closed = output<void>();
    busy = signal(false); error = signal(''); preview = signal(''); file: File | null = null;
    select(event: Event) {
        this.clearPreview(); this.file = null; this.error.set('');
        const file = (event.target as HTMLInputElement).files?.[0];
        if (!file) return;
        if (!['image/jpeg', 'image/png'].includes(file.type) || file.size > 2 * 1024 * 1024) { this.error.set('Selecciona una imagen PNG o JPEG de hasta 2 MB.'); return; }
        this.file = file; this.preview.set(URL.createObjectURL(file));
    }
    private clearPreview() { if (this.preview()) URL.revokeObjectURL(this.preview()); this.preview.set(''); }
    ngOnDestroy() { this.clearPreview(); }
    cancel() { if (!this.busy()) this.closed.emit(); }
    trap(event: KeyboardEvent) {
        if (event.key === 'Escape') { this.cancel(); return; }
        if (event.key !== 'Tab') return;
        const elements = Array.from(document.querySelectorAll<HTMLElement>('.photo-dialog button:not(:disabled), .photo-dialog input:not(:disabled)'));
        const first = elements[0], last = elements[elements.length - 1];
        if (event.shiftKey && document.activeElement === first) { event.preventDefault(); last?.focus(); }
        else if (!event.shiftKey && document.activeElement === last) { event.preventDefault(); first?.focus(); }
    }
    async save() {
        if (this.busy()) return;
        if (!this.file) { this.error.set('Selecciona una fotografía.'); return; }
        this.busy.set(true); this.error.set('');
        try { await this.auth.upload(this.file); this.closed.emit(); }
        catch (e) { this.error.set(this.auth.error(e)); }
        finally { this.busy.set(false); }
    }
}
