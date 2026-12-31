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
import { HttpErrorResponse } from '@angular/common/http';
import { Router } from '@angular/router';
import { Icon } from '../icon';
import { Session } from '../session';
import { Appearance } from '../theme';
import { AccountApi, Account, Change, Kind, kinds, magnitude } from './account-api';

type Mode = 'create' | 'edit' | 'archive';

@Component({
  imports: [Icon],
  templateUrl: './accounts.html',
  styleUrl: './accounts.css',
})
export class Accounts {
  private readonly view = inject(ChangeDetectorRef);
  private readonly api = inject(AccountApi);
  private readonly router = inject(Router);
  private readonly session = inject(Session);
  private readonly destroy = inject(DestroyRef);
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('editor');
  private readonly nameInput = viewChild<ElementRef<HTMLInputElement>>('name');
  private readonly amountInput = viewChild<ElementRef<HTMLInputElement>>('amount');
  private readonly heading = viewChild.required<ElementRef<HTMLElement>>('heading');
  private intent?: { payload: string; key: string };
  readonly date = new Intl.DateTimeFormat('es-CO', {
    dateStyle: 'medium',
    timeZone: 'America/Bogota',
  });
  readonly kinds = kinds;
  readonly choices = Object.keys(kinds) as Kind[];
  private readonly appearance = inject(Appearance);
  readonly privacy = this.appearance.privacy;
  readonly cop = this.appearance.money;
  readonly accounts = signal<Account[]>([]);
  readonly loading = signal(false);
  readonly failed = signal(false);
  readonly archived = signal(false);
  readonly message = signal('');
  readonly current = signal<Account | undefined>(undefined);
  readonly mode = signal<Mode>('create');
  readonly kind = signal<Kind>('CASH');
  readonly busy = signal(false);
  readonly nameError = signal('');
  readonly amountError = signal('');
  readonly error = signal('');
  readonly conflict = signal(false);
  readonly titles = { create: 'Nueva cuenta', edit: 'Editar cuenta', archive: 'Archivar cuenta' };
  readonly actions = {
    create: 'Crear cuenta',
    edit: 'Guardar cambios',
    archive: 'Confirmar archivo',
  };

  constructor() {
    this.load();
  }

  load(archived = this.archived(), notice = '') {
    if (this.loading()) return;
    this.message.set(notice);
    this.archived.set(archived);
    this.accounts.set([]);
    this.failed.set(false);
    this.loading.set(true);
    this.api
      .list(archived)
      .pipe(takeUntilDestroyed(this.destroy))
      .subscribe({
        next: (rows) => {
          this.accounts.set(rows);
          this.loading.set(false);
        },
        error: (e: HttpErrorResponse) => {
          this.loading.set(false);
          if (e.status === 401) this.expire();
          else this.failed.set(true);
        },
      });
  }

  created(value: string) {
    return this.date.format(new Date(value));
  }

  open(mode: Mode, account?: Account) {
    this.current.set(account);
    this.mode.set(mode);
    this.kind.set(account?.kind ?? 'CASH');
    this.nameError.set('');
    this.amountError.set('');
    this.error.set('');
    this.message.set('');
    this.conflict.set(false);
    this.intent = undefined;
    // Let Angular render the relevant fields before moving focus.
    this.view.detectChanges();
    const dialog = this.dialog().nativeElement;
    dialog.showModal();
    const name = this.nameInput()?.nativeElement;
    if (name) {
      name.value = account?.name ?? '';
      name.focus();
    }
    const amount = this.amountInput()?.nativeElement;
    if (amount) amount.value = '';
  }

  onCancel(event: Event) {
    if (this.busy()) event.preventDefault();
  }

  private expire() {
    this.dialog().nativeElement.close();
    this.session.profile.set(null);
    void this.router.navigateByUrl('/acceso', { replaceUrl: true });
  }

  refresh(notice = '') {
    this.dialog().nativeElement.close();
    this.heading().nativeElement.focus();
    this.load(false, notice);
  }

  submit() {
    if (this.busy() || this.conflict()) return;
    const account = this.current();
    const name = this.nameInput()?.nativeElement.value.trim() ?? account?.name ?? '';
    const opening = magnitude(this.amountInput()?.nativeElement.value ?? '');
    this.nameError.set(
      !name
        ? 'Escribe un nombre.'
        : Array.from(name).length > 150
          ? 'Usa hasta 150 caracteres.'
          : '',
    );
    this.amountError.set(
      !account && !opening
        ? 'Escribe un importe desde cero, con hasta 17 enteros y 2 decimales, sin separadores de miles.'
        : '',
    );
    this.error.set('');
    if (this.nameError() || this.amountError()) {
      this.view.detectChanges();
      (this.nameError() ? this.nameInput() : this.amountInput())?.nativeElement.focus();
      return;
    }
    const change: Change = account
      ? { name, version: account.version, archived: this.mode() === 'archive' }
      : { name, currency: 'COP', kind: this.kind(), opening: opening! };
    const payload = JSON.stringify(change);
    if (this.intent?.payload !== payload) this.intent = { payload, key: crypto.randomUUID() };
    this.busy.set(true);
    this.api
      .save(account?.id, change, this.intent.key)
      .pipe(takeUntilDestroyed(this.destroy))
      .subscribe({
        next: (saved) => {
          this.busy.set(false);
          this.refresh(
            saved.archived
              ? 'Cuenta archivada. Puedes consultarla en Archivadas.'
              : account
                ? 'Cambios guardados.'
                : 'Cuenta creada.',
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
            this.error.set('Los datos cambiaron. Recarga la lista antes de continuar.');
          } else if (e.error?.code === 'INVALID_NAME') {
            this.nameError.set('Revisa el nombre de la cuenta.');
            this.view.detectChanges();
            this.nameInput()?.nativeElement.focus();
          } else if (e.error?.code === 'INVALID_OPENING') {
            this.amountError.set('Revisa el importe inicial.');
            this.view.detectChanges();
            this.amountInput()?.nativeElement.focus();
          } else
            this.error.set(
              'No pudimos confirmar el cambio. Reintenta con los mismos datos para evitar duplicados.',
            );
        },
      });
  }
}
