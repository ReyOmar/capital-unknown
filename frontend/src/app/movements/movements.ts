import {
  ChangeDetectorRef,
  Component,
  DestroyRef,
  ElementRef,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin, of } from 'rxjs';
import { Session } from '../session';
import { Appearance } from '../theme';
import { Account, magnitude } from '../accounts/account-api';
import {
  blankFilters,
  Choices,
  Entry,
  Fields,
  filterError,
  Mode,
  Movement,
  MovementApi,
  Page,
  Payload,
} from './movement-api';

@Component({
  imports: [FormsModule, RouterLink],
  templateUrl: './movements.html',
  styleUrl: './movements.css',
})
export class Movements {
  private readonly api = inject(MovementApi);
  private readonly session = inject(Session);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly destroy = inject(DestroyRef);
  private readonly view = inject(ChangeDetectorRef);
  private readonly host: ElementRef<HTMLElement> = inject(ElementRef);
  private readonly editor = viewChild.required<ElementRef<HTMLDialogElement>>('editor');
  private intent?: { payload: string; key: string };
  private quick = false;
  private opener?: HTMLElement;
  private readonly appearance = inject(Appearance);
  readonly privacy = this.appearance.privacy;
  readonly cop = this.appearance.money;
  readonly loading = signal(false);
  readonly failed = signal(false);
  readonly busy = signal(false);
  readonly message = signal('');
  readonly error = signal('');
  readonly invalid = signal('');
  readonly conflict = signal(false);
  readonly filterIssue = signal<string[] | null>(null);
  readonly choices = signal<Choices>({ accounts: [], categories: [], tags: [] });
  readonly result = signal<Page>({ items: [], total: 0, page: 0, size: 10 });
  readonly revisions = signal<Movement[]>([]);
  readonly historyLoading = signal(false);
  readonly mode = signal<Mode>('create');
  readonly titles = {
    create: 'Nuevo movimiento',
    edit: 'Corregir movimiento',
    void: 'Anular movimiento',
    history: 'Detalle e historial',
  };
  readonly reviewing = signal(false);
  readonly kinds = { TRANSFER: 'Transferencia', INCOME: 'Ingreso', EXPENSE: 'Gasto' };
  selected?: Movement;
  draft = this.empty();
  filters = blankFilters();
  applied = blankFilters();
  size = 10;
  readonly today = new Intl.DateTimeFormat('sv-SE', {
    timeZone: this.session.profile()?.timeZone ?? 'America/Bogota',
  }).format(new Date());

  constructor() {
    this.route.queryParamMap.pipe(takeUntilDestroyed()).subscribe((params) => {
      if (params.get('registro') === '1') {
        this.quick = true;
        void this.router.navigate([], {
          relativeTo: this.route,
          queryParams: {},
          replaceUrl: true,
        });
        if (this.loaded && !this.loading()) this.openQuick();
      }
    });
    this.load(0, true);
  }
  loaded = false;
  readonly active = (a: Account) => !a.archived;
  readonly stamp = new Intl.DateTimeFormat('es-CO', {
    dateStyle: 'medium',
    timeStyle: 'short',
    timeZone: this.session.profile()?.timeZone ?? 'America/Bogota',
  });
  timestamp(value: string) {
    return this.stamp.format(new Date(value));
  }
  private empty(): Entry {
    return {
      kind: 'EXPENSE',
      accountId: '',
      amount: '',
      currency: 'COP',
      description: '',
      effectiveDate: '',
      categoryId: '',
      tagIds: [],
      notes: '',
    };
  }
  private openQuick() {
    this.quick = false;
    if (this.privacy()) return;
    this.open('create', undefined, document.getElementById('quick-entry') ?? undefined);
  }
  account(id: string) {
    return this.choices().accounts.find((a) => a.id === id);
  }
  category(id?: string) {
    return this.choices().categories.find((c) => c.id === id)?.name ?? 'Categoría no disponible';
  }
  tag(id: string) {
    return this.choices().tags.find((t) => t.id === id)?.name ?? 'Etiqueta no disponible';
  }
  availableAccounts() {
    return this.choices().accounts.filter(
      (a) => !a.archived && (this.draft.kind === 'EXPENSE' || a.kind !== 'CREDIT_CARD'),
    );
  }
  destinations() {
    return this.choices().accounts.filter((a) => !a.archived && a.id !== this.draft.accountId);
  }
  routeLabel(row: Entry) {
    const source = this.account(row.accountId)?.name;
    return row.destinationId ? source + ' → ' + this.account(row.destinationId)?.name : source;
  }
  destinationBalance(id?: string) {
    const a = id && this.account(id);
    if (!a) return '';
    if (a.kind === 'CREDIT_CARD' && (a.balance.startsWith('-') || a.balance === '0.00')) {
      return '. Deuda de ' + a.name + ': ' + this.cop(a.balance.replace('-', ''));
    }
    return '. Saldo de ' + a.name + ': ' + this.cop(a.balance) + this.warning(a);
  }
  reviewAmount() {
    return this.cop(magnitude(this.draft.amount) ?? '0.00');
  }
  back() {
    this.reviewing.set(false);
    this.focus('amount');
  }
  categories() {
    return this.choices().categories.filter(
      (c) => c.kind === this.draft.kind && (!c.archived || c.id === this.selected?.categoryId),
    );
  }
  tags() {
    return this.choices().tags.filter((t) => !t.archived || this.selected?.tagIds.includes(t.id));
  }
  changeKind() {
    this.draft.destinationId = '';
    if (!this.availableAccounts().some((a) => a.id === this.draft.accountId))
      this.draft.accountId = this.availableAccounts()[0]?.id ?? '';
    this.draft.categoryId = '';
  }
  toggle(ids: string[], id: string) {
    const i = ids.indexOf(id);
    if (i === -1) ids.push(id);
    else ids.splice(i, 1);
  }
  date(value: string) {
    return value.split('-').reverse().join('/');
  }
  signed(row: Movement) {
    if (this.privacy()) return 'Importe oculto';
    if (row.kind === 'TRANSFER') return this.cop(row.amount);
    return (row.kind === 'EXPENSE' ? '−' : '+') + this.cop(row.amount);
  }
  hasFilters() {
    return Object.entries(this.applied).some(([key, value]) => key !== 'sort' && value.length > 0);
  }
  get lastPage() {
    return Math.max(1, Math.ceil(this.result().total / this.result().size));
  }

  private focus(id: string) {
    this.view.detectChanges();
    this.host.nativeElement.querySelector<HTMLElement>('#' + id)?.focus();
  }
  apply() {
    if (this.loading()) return;
    const issue = filterError(this.filters);
    this.filterIssue.set(issue);
    if (issue) {
      this.host.nativeElement.querySelector('details')!.open = true;
      this.focus(issue[0]);
      return;
    }
    this.applied = { ...this.filters, tagId: [...this.filters.tagId] };
    this.load(0);
  }
  clear() {
    this.filters = blankFilters();
    this.apply();
  }
  load(page: number, refresh = false, saved?: Movement) {
    if (this.loading()) return;
    this.loading.set(true);
    this.failed.set(false);
    if (!saved) this.message.set('');
    forkJoin({
      choices: refresh || !this.loaded ? this.api.choices() : of(this.choices()),
      result: this.api.list(this.applied, page, this.size),
    })
      .pipe(takeUntilDestroyed(this.destroy))
      .subscribe({
        next: ({ choices, result }) => {
          this.loading.set(false);
          this.loaded = true;
          this.choices.set(choices);
          if (!result.items.length && page > 0) {
            this.load(Math.max(0, Math.ceil(result.total / result.size) - 1), false, saved);
            return;
          }
          this.result.set(result);
          if (saved) {
            const a = this.account(saved.accountId);
            const label =
              saved.status === 'VOIDED'
                ? 'Movimiento anulado'
                : saved.version === 1
                  ? 'Movimiento registrado'
                  : 'Movimiento corregido';
            this.message.set(
              label +
                ' · ' +
                saved.description +
                ' · ' +
                this.cop(saved.amount) +
                (a ? '. Saldo de ' + a.name + ': ' + this.cop(a.balance) + this.warning(a) : '') +
                this.destinationBalance(saved.destinationId),
            );
          }
          if (this.quick) this.openQuick();
          else if (this.opener) {
            this.view.detectChanges();
            if (this.opener.isConnected) this.opener.focus();
            else this.focus('movement-title');
            this.opener = undefined;
          }
        },
        error: (e: HttpErrorResponse) => {
          this.loading.set(false);
          if (e.status === 401) {
            this.expire();
            return;
          }
          this.failed.set(true);
          if (saved)
            this.message.set(
              'El cambio se guardó. Recarga el listado para ver el saldo actualizado.',
            );
        },
      });
  }
  private warning(a: Account) {
    if (a.kind === 'CREDIT_CARD')
      return !a.balance.startsWith('-') && a.balance !== '0.00' ? '. Saldo a favor.' : '';
    return a.balance.startsWith('-') ? '. Atención, el saldo es negativo.' : '';
  }
  open(mode: Mode, row?: Movement, trigger?: HTMLElement) {
    if (this.loading() || this.busy()) return;
    this.opener = trigger ?? (document.activeElement as HTMLElement);
    this.selected = row;
    this.mode.set(mode);
    this.reviewing.set(false);
    this.error.set('');
    this.invalid.set('');
    this.conflict.set(false);
    this.intent = undefined;
    this.draft = row
      ? {
          ...row,
          tagIds: [...row.tagIds],
          notes: row.notes ?? '',
          amount: row.amount.replace('.', ','),
        }
      : {
          ...this.empty(),
          effectiveDate: this.today,
          accountId: this.choices().accounts.find((a) => !a.archived)?.id ?? '',
        };
    this.revisions.set([]);
    if (mode === 'history' && row) {
      this.historyLoading.set(true);
      this.api
        .history(row.id)
        .pipe(takeUntilDestroyed(this.destroy))
        .subscribe({
          next: (items) => {
            if (this.selected === row) {
              this.revisions.set(items);
              this.historyLoading.set(false);
            }
          },
          error: (e: HttpErrorResponse) => {
            if (e.status === 401) this.expire();
            else if (this.selected === row) {
              this.historyLoading.set(false);
              this.error.set('No pudimos cargar el historial.');
            }
          },
        });
    }
    this.view.detectChanges();
    this.editor().nativeElement.showModal();
    if (mode === 'create' || mode === 'edit') this.focus('amount');
  }
  close() {
    if (this.busy()) return;
    this.editor().nativeElement.close();
    this.selected = undefined;
    this.opener?.focus();
    this.opener = undefined;
  }
  onCancel(event: Event) {
    event.preventDefault();
    this.close();
  }
  private expire() {
    this.editor().nativeElement.close();
    this.session.profile.set(null);
    void this.router.navigateByUrl('/acceso', { replaceUrl: true });
  }
  reload() {
    this.close();
    this.load(this.result().page, true);
  }
  private issue(id: string, reason: string) {
    this.error.set(reason);
    this.invalid.set(id);
    this.focus(id);
  }
  private body(): Payload | undefined {
    const v = this.draft;
    if (this.mode() === 'void') return { version: this.selected!.version };
    const amount = magnitude(v.amount);
    if (!amount || amount === '0.00') {
      this.issue(
        'amount',
        'Escribe un importe mayor que cero, sin miles y con hasta dos decimales.',
      );
      return;
    }
    if (!v.accountId) {
      this.issue('account', 'Elige una cuenta activa compatible.');
      return;
    }
    if (!v.description.trim() || Array.from(v.description.trim()).length > 150) {
      this.issue('description', 'Escribe una descripción de hasta 150 caracteres.');
      return;
    }
    if (!v.effectiveDate || v.effectiveDate > this.today) {
      this.issue('effective', 'Elige una fecha válida hasta hoy.');
      return;
    }
    if (v.kind !== 'TRANSFER' && !v.categoryId) {
      this.issue('category', 'Elige una categoría.');
      return;
    }
    if (Array.from(v.notes ?? '').length > 1000) {
      this.issue('notes', 'Usa hasta 1000 caracteres.');
      return;
    }
    const common = {
      amount,
      description: v.description.trim(),
      effectiveDate: v.effectiveDate,
      currency: 'COP' as const,
      ...(v.notes ? { notes: v.notes } : {}),
    };
    if (v.kind === 'TRANSFER') {
      if (!v.destinationId || !this.destinations().some((a) => a.id === v.destinationId)) {
        this.issue('destination', 'Elige otra cuenta activa como destino.');
        return;
      }
      return { ...common, accountId: v.accountId, destinationId: v.destinationId };
    }
    const fields: Fields = {
      ...common,
      categoryId: v.categoryId,
      tagIds: [...v.tagIds].sort(),
    };
    return this.selected
      ? { ...fields, version: this.selected.version }
      : { ...fields, kind: v.kind, accountId: v.accountId };
  }
  submit() {
    const mode = this.mode();
    if (this.busy() || this.conflict() || mode === 'history') return;
    this.invalid.set('');
    this.error.set('');
    const body = this.body();
    if (!body) return;
    if (mode === 'create' && this.draft.kind === 'TRANSFER' && !this.reviewing()) {
      this.reviewing.set(true);
      this.focus('review');
      return;
    }
    const payload = JSON.stringify(body);
    if (this.intent?.payload !== payload) this.intent = { payload, key: crypto.randomUUID() };
    this.busy.set(true);
    this.api
      .save(mode, this.selected?.id, body, this.intent.key)
      .pipe(takeUntilDestroyed(this.destroy))
      .subscribe({
        next: (saved) => {
          this.busy.set(false);
          this.editor().nativeElement.close();
          this.selected = undefined;
          this.message.set('Cambio confirmado. Consultando el saldo…');
          if (mode === 'create') {
            this.filters = blankFilters();
            this.applied = blankFilters();
            this.filterIssue.set(null);
          }
          this.load(mode === 'create' ? 0 : this.result().page, true, saved);
        },
        error: (e: HttpErrorResponse) => {
          this.busy.set(false);
          if (e.status === 401) {
            this.expire();
            return;
          }
          if (e.status === 409) {
            this.conflict.set(true);
            this.error.set('El movimiento cambió. Recarga el listado antes de continuar.');
            return;
          }
          if (this.reviewing() && [400, 404, 422].includes(e.status)) this.back();
          if (e.error?.code === 'OVERPAYMENT') {
            this.issue('amount', 'El pago supera la deuda pendiente. Revisa el importe.');
            return;
          }
          if (e.status === 404 || e.error?.code === 'INVALID_ACCOUNT') {
            this.refreshChoices();
            return;
          }
          if (e.error?.code === 'FUTURE_DATE') {
            this.issue('effective', 'Elige una fecha válida hasta hoy.');
            return;
          }
          if (e.error?.code === 'BALANCE_LIMIT') {
            this.issue('amount', 'El saldo resultante supera el límite permitido.');
            return;
          }
          this.error.set(
            e.status === 400 || e.status === 422
              ? 'Revisa los datos del movimiento.'
              : 'No pudimos confirmar el cambio. Reintenta sin modificar los datos.',
          );
        },
      });
  }
  private refreshChoices() {
    this.busy.set(true);
    this.api
      .choices()
      .pipe(takeUntilDestroyed(this.destroy))
      .subscribe({
        next: (choices) => {
          this.busy.set(false);
          this.choices.set(choices);
          if (!this.destinations().some((a) => a.id === this.draft.destinationId))
            this.draft.destinationId = '';
          if (!this.categories().some((c) => c.id === this.draft.categoryId))
            this.draft.categoryId = '';
          this.draft.tagIds = this.draft.tagIds.filter((id) =>
            this.tags().some((t) => t.id === id),
          );
          if (!this.availableAccounts().some((a) => a.id === this.draft.accountId)) {
            if (this.selected) this.conflict.set(true);
            else this.draft.accountId = '';
          }
          this.error.set(
            'La cuenta o la clasificación cambió. Revisa la selección antes de guardar.',
          );
        },
        error: (e: HttpErrorResponse) => {
          this.busy.set(false);
          if (e.status === 401) this.expire();
          else this.error.set('No pudimos actualizar las opciones. Vuelve a intentarlo.');
        },
      });
  }
}
