import { Component, inject } from '@angular/core';
import { AuthService } from '../../core/services/auth.service';
@Component({ selector: 'app-proceso', template: `
    <div class="breadcrumb">Biblioteca Lemons <span>/</span> {{ auth.currentProcess()?.proceso?.nombre }}</div>
    <section class="process-content">
        <p class="eyebrow">B-{{ auth.currentProcess()?.proceso?.codp }}</p>
        <h1>{{ auth.currentProcess()?.proceso?.nombre }}</h1>
        <p>Próximamente. Estamos trabajando para habilitar esta funcionalidad.</p>
    </section>` })
export class ProcesoComponent { readonly auth = inject(AuthService); }
