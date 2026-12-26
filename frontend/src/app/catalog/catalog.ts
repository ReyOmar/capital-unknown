import {
  Component,
  ChangeDetectorRef,
  DestroyRef,
  ElementRef,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { Session } from '../session';
import { CatalogApi, Label, Group } from './catalog-api';

@Component({ templateUrl: './catalog.html', styleUrl: './catalog.css' })
export class Catalog {
  private readonly api = inject(CatalogApi);
  private readonly session = inject(Session);
  private readonly router = inject(Router);
  private readonly destroy = inject(DestroyRef);
  private readonly view = inject(ChangeDetectorRef);
  private readonly editor = viewChild.required<ElementRef<HTMLDialogElement>>('editor');
  private readonly heading = viewChild.required<ElementRef<HTMLElement>>('heading');
  private intent?: { payload: string; key: string };
  readonly groups: Group[] = ['EXPENSE', 'INCOME', 'TAG'];
  readonly titles = { EXPENSE: 'Gastos', INCOME: 'Ingresos', TAG: 'Etiquetas' };
  readonly symbols = ['🏷️', '🛒', '🍎', '🚌', '🏠', '💼', '⭐', '📚', '🎁', '🌱'];
  readonly group = signal<Group>('EXPENSE');
  readonly archived = signal(false);
  readonly items = signal<Label[]>([]);
  readonly selected = signal<Label | undefined>(undefined);
  readonly archive = signal(false);
  readonly loading = signal(false);
  readonly failed = signal(false);
  readonly busy = signal(false);
  readonly conflict = signal(false);
  readonly notice = signal('');
  readonly error = signal('');
  readonly invalid = signal('');
  readonly symbol = signal('🏷️');
  readonly color = signal('#047857');
  readonly name = signal('');
  constructor() {
    this.load();
  }
  load(group = this.group(), archived = this.archived(), notice = '') {
    if (this.loading()) return;
    this.group.set(group);
    this.archived.set(archived);
    this.items.set([]);
    this.loading.set(true);
    this.failed.set(false);
    this.notice.set(notice);
    this.api
      .list(group, archived)
      .pipe(takeUntilDestroyed(this.destroy))
      .subscribe({
        next: (rows) => {
          this.items.set(rows.filter((row) => (row.kind ?? 'TAG') === group));
          this.loading.set(false);
        },
        error: (e: HttpErrorResponse) => {
          this.loading.set(false);
          if (e.status === 401) this.expire();
          else this.failed.set(true);
        },
      });
  }
  open(item?: Label, archive = false) {
    this.selected.set(item);
    this.archive.set(archive);
    this.conflict.set(false);
    this.error.set('');
    this.invalid.set('');
    this.intent = undefined;
    this.name.set(item?.name ?? '');
    this.color.set(item?.color ?? '#047857');
    this.symbol.set(item?.icon ?? '🏷️');
    this.view.detectChanges();
    this.editor().nativeElement.showModal();
  }
  onCancel(event: Event) {
    if (this.busy()) event.preventDefault();
  }
  private expire() {
    this.editor().nativeElement.close();
    this.session.profile.set(null);
    void this.router.navigateByUrl('/acceso', { replaceUrl: true });
  }
  refresh(notice = '') {
    this.editor().nativeElement.close();
    this.heading().nativeElement.focus();
    this.load(this.group(), false, notice);
  }
  private issue(field: string, message: string) {
    this.invalid.set(field);
    this.error.set(message);
    this.view.detectChanges();
    this.editor()
      .nativeElement.querySelector<HTMLInputElement>('#' + field)
      ?.focus();
  }
  submit() {
    if (this.busy() || this.conflict()) return;
    const item = this.selected();
    const style = {
      name: this.name().trim(),
      color: this.color().toUpperCase(),
      icon: this.symbol().trim(),
    };
    if (!style.name || Array.from(style.name).length > 150)
      return this.issue('label-name', 'Escribe un nombre de 1 a 150 caracteres.');
    if (!style.icon || Array.from(style.icon).length > 150)
      return this.issue('label-icon', 'Elige o escribe un icono de hasta 150 caracteres.');
    if (!/^#[A-F0-9]{6}$/.test(style.color))
      return this.issue('label-color', 'Usa un color hexadecimal como #047857.');
    this.error.set('');
    this.invalid.set('');
    const payload = JSON.stringify(style);
    if (this.intent?.payload !== payload) this.intent = { payload, key: crypto.randomUUID() };
    this.busy.set(true);
    this.api
      .save(this.group(), item, style, this.archive(), this.intent.key)
      .pipe(takeUntilDestroyed(this.destroy))
      .subscribe({
        next: (saved) => {
          this.busy.set(false);
          this.refresh(
            saved.archived
              ? 'Se archivó correctamente. Puedes consultarla en Archivadas.'
              : 'Cambios guardados.',
          );
        },
        error: (e: HttpErrorResponse) => {
          this.busy.set(false);
          if (e.status === 401) {
            this.expire();
            return;
          }
          if (e.status === 409 || e.status === 404) {
            this.conflict.set(true);
            this.error.set('El catálogo cambió. Recarga la lista para continuar.');
            return;
          }
          if (e.status === 422) {
            this.issue(
              e.error?.code === 'INVALID_ICON'
                ? 'label-icon'
                : e.error?.code === 'INVALID_COLOR'
                  ? 'label-color'
                  : 'label-name',
              'Revisa el campo indicado.',
            );
            return;
          }
          this.error.set('No pudimos confirmar el cambio. Reintenta sin modificar los datos.');
        },
      });
  }
}
