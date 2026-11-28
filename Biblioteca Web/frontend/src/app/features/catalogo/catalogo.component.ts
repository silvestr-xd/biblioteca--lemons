import { Component, ElementRef, OnDestroy, OnInit, ViewChild, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { ModalComponent } from '../../shared/ui/modal.component';
import { CatalogoInput, CatalogoResult, CatalogoService, GrupoCatalogo, RegistroCatalogo } from './catalogo.service';

const CATALOGOS = {
  roles: { titulo: 'Gestión de roles', nuevo: 'Nuevo rol', campo: 'Nombre del rol', singular: 'rol', plural: 'roles' },
  menus: { titulo: 'Gestión de menús', nuevo: 'Nuevo menú', campo: 'Nombre del menú', singular: 'menú', plural: 'menús' },
  areas: { titulo: 'Gestión áreas', nuevo: 'Nueva área', campo: 'Nombre del área', singular: 'área', plural: 'áreas' },
  editoriales: { titulo: 'Gestión editoriales', nuevo: 'Nueva editorial', campo: 'Nombre de la editorial', singular: 'editorial', plural: 'editoriales' },
  tipos: { titulo: 'Gestión de tipos', nuevo: 'Nuevo tipo', campo: 'Nombre del tipo', singular: 'tipo', plural: 'tipos' },
  autores: { titulo: 'Gestión autores', nuevo: 'Nuevo autor', campo: 'Nombre(s)', singular: 'autor', plural: 'autores' }
};

@Component({
  selector: 'app-catalogo', imports: [FormsModule, ModalComponent],
  templateUrl: './catalogo.component.html', styleUrl: './catalogo.component.css'
})
export class CatalogoComponent implements OnInit, OnDestroy {
  readonly auth = inject(AuthService);
  private api = inject(CatalogoService);
  private router = inject(Router);
  readonly grupo = inject(ActivatedRoute).snapshot.data['catalogo'] as GrupoCatalogo;
  readonly config = CATALOGOS[this.grupo];
  readonly esAutor = this.grupo === 'autores';
  readonly esTipo = this.grupo === 'tipos';
  readonly seguridad = this.grupo === 'roles' || this.grupo === 'menus';
  registros = signal<RegistroCatalogo[]>([]);
  page = signal(1); pages = signal(1); total = signal(0);
  loading = signal(false); busy = signal(false);
  error = signal(''); notice = signal(''); modalError = signal('');
  modal = signal<'form' | 'detail' | null>(null);
  confirmation = signal<{ titulo: string; texto: string; ejecutar: () => Promise<CatalogoResult> } | null>(null);
  pageNumbers = computed(() => {
    const start = Math.max(1, Math.min(this.page() - 2, this.pages() - 4));
    return Array.from({ length: Math.min(5, this.pages()) }, (_, i) => start + i);
  });
  search = ''; state = '1'; private appliedSearch = '';
  selected: RegistroCatalogo | null = null;
  form = { nombre: '', ap: '', am: '', genero: '', conDocumento: false };
  private alive = true; private request = 0;
  private printFrame: HTMLIFrameElement | null = null;
  @ViewChild('sheet') sheet?: ElementRef<HTMLElement>;

  ngOnInit() { this.auth.notice.set(''); void this.load(); }
  ngOnDestroy() { this.alive = false; this.printFrame?.remove(); }
  full(r: RegistroCatalogo) { return [r.nombre, r.ap, r.am].filter(Boolean).join(' '); }
  display(r: RegistroCatalogo) { return this.esAutor ? [r.ap, r.am, r.nombre].filter(Boolean).join(' ') : r.nombre; }
  async load(page = 1) {
    const request = ++this.request;
    this.loading.set(true); this.error.set('');
    try {
      const result = await this.api.list(this.grupo, this.appliedSearch, this.state, page);
      if (!this.alive || request !== this.request) return;
      this.registros.set(result.registros); this.page.set(result.pagina); this.pages.set(result.totalPaginas);
      this.total.set(result.total); this.auth.fecha.set(result.fecha);
    } catch (e) {
      if (this.alive && request === this.request) { this.registros.set([]); this.total.set(0); this.error.set(this.auth.error(e)); }
    } finally { if (this.alive && request === this.request) this.loading.set(false); }
  }
  filter() {
    if (this.loading() || this.busy()) return;
    this.appliedSearch = this.search.trim(); void this.load();
  }
  async open(kind: 'form' | 'detail', row?: RegistroCatalogo) {
    if (this.busy() || this.loading()) return;
    this.error.set(''); this.modalError.set(''); this.selected = null;
    this.form = { nombre: '', ap: '', am: '', genero: '', conDocumento: false };
    if (row) {
      this.busy.set(true);
      try {
        const result = await this.api.get(this.grupo, row.id);
        if (!this.alive) return;
        this.selected = result.registro; this.auth.fecha.set(result.fecha);
        const r = result.registro;
        this.form = { nombre: r.nombre, ap: r.ap || '', am: r.am || '', genero: r.genero || '', conDocumento: r.sw === 1 };
      } catch (e) { if (this.alive) this.error.set(this.auth.error(e)); return; }
      finally { if (this.alive) this.busy.set(false); }
    }
    if (this.alive) this.modal.set(kind);
  }
  close() { if (!this.busy() && !this.confirmation()) { this.modal.set(null); this.modalError.set(''); } }
  prepare() {
    if (this.busy() || this.confirmation()) return;
    this.modalError.set('');
    const normalizar = (value: string) => value.normalize('NFC').trim().replace(/ +/g, ' ');
    const nombre = normalizar(this.form.nombre), ap = normalizar(this.form.ap), am = normalizar(this.form.am);
    const max = this.esAutor ? 60 : 40;
    if (!nombre) { this.modalError.set('El nombre es obligatorio.'); return; }
    if (nombre.length > max) { this.modalError.set('El nombre admite hasta ' + max + ' caracteres.'); return; }
    if (/[\u0000-\u001f\u007f-\u009f]/.test(nombre)) { this.modalError.set('El nombre no admite saltos de línea ni caracteres de control.'); return; }
    const data: CatalogoInput = { nombre };
    if (this.esAutor) {
      if (!ap && !am) { this.modalError.set('Ingresa al menos un apellido: paterno o materno.'); return; }
      const patron = /^\p{L}[\p{L}\p{M}]*(?:[ '’-]\p{L}[\p{L}\p{M}]*)*$/u;
      for (const [label, value, limit] of [['El nombre', nombre, 60], ['El apellido paterno', ap, 40], ['El apellido materno', am, 40]] as const) {
        if (value.length > limit) { this.modalError.set(label + ' admite hasta ' + limit + ' caracteres.'); return; }
        if (value && !patron.test(value)) { this.modalError.set(label + ' solo admite letras, espacios, guiones y apóstrofos entre letras.'); return; }
      }
      if (!['F', 'M'].includes(this.form.genero)) { this.modalError.set('Selecciona el género.'); return; }
      data.ap = ap || null; data.am = am || null; data.genero = this.form.genero || null;
    } else if (this.esTipo) data.sw = this.form.conDocumento ? 1 : 0;
    const id = this.selected?.id ?? null;
    this.confirmation.set({
      titulo: id === null ? 'Confirmar registro' : 'Confirmar modificación',
      texto: '¿Deseas ' + (id === null ? 'registrar ' : 'modificar ') + [nombre, data.ap, data.am].filter(Boolean).join(' ') + '?',
      ejecutar: () => this.api.save(this.grupo, id, data)
    });
  }
  changeState(r: RegistroCatalogo, estado: number) {
    if (this.busy() || this.loading()) return;
    this.confirmation.set({
      titulo: estado === 1 ? 'Habilitar registro' : 'Dar de baja',
      texto: '¿Deseas ' + (estado === 1 ? 'habilitar ' : 'dar de baja a ') + this.full(r) + '?' + (estado === 0 ? ' Sus datos se conservarán.' : ''),
      ejecutar: () => this.api.state(this.grupo, r.id, estado)
    });
  }
  cancelConfirmation() { if (!this.busy()) this.confirmation.set(null); }
  async accept() {
    const pending = this.confirmation();
    if (!pending || this.busy()) return;
    this.busy.set(true); this.modalError.set(''); this.error.set('');
    try {
      const result = await pending.ejecutar();
      if (!this.alive) return;
      this.auth.fecha.set(result.fecha); this.notice.set(result.mensaje);
      this.confirmation.set(null); this.modal.set(null);
      if (this.seguridad && !await this.auth.actualizarPermisos(this.grupo==='roles'?15:16)) {
        if(this.alive) await this.router.navigateByUrl('/');
        return;
      }
      await this.load(this.page());
    } catch (e) {
      if (this.alive) { this.confirmation.set(null); (this.modal() ? this.modalError : this.error).set(this.auth.error(e)); }
    } finally { if (this.alive) this.busy.set(false); }
  }
  print() {
    if (!this.sheet) return;
    this.modalError.set(''); this.printFrame?.remove();
    const frame = document.createElement('iframe');
    this.printFrame = frame; frame.title = 'Ficha de autor para imprimir';
    frame.style.cssText = 'position:fixed;width:0;height:0;border:0';
    document.body.appendChild(frame);
    try {
      const doc = frame.contentDocument!;
      doc.open();
      doc.write('<!doctype html><html lang="es"><head><meta charset="utf-8"><title>Ficha de autor - Biblioteca Lemons</title><style>@page{size:A4;margin:20mm}body{font:14px/1.6 Arial,sans-serif;color:#243c38}h2{font:28px Georgia,serif}dl{display:grid;grid-template-columns:150px 1fr;gap:12px}dt{font-weight:bold}dd{margin:0;overflow-wrap:anywhere}.sheet-brand{border-bottom:2px solid #31502e;padding-bottom:12px}</style></head><body></body></html>');
      doc.close(); doc.body.appendChild(this.sheet.nativeElement.cloneNode(true));
      frame.contentWindow!.focus(); frame.contentWindow!.print();
    } catch { this.modalError.set('No se pudo preparar la impresión. Intenta nuevamente.'); }
  }
}
