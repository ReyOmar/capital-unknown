import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import {
  ChangeDetectorRef,
  Component,
  DestroyRef,
  ElementRef,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { forkJoin, switchMap } from 'rxjs';
import { Account, AccountApi, magnitude } from '../accounts/account-api';
import { CatalogApi, Label } from '../catalog/catalog-api';
import { Session } from '../session';
import { Appearance } from '../theme';

const frequencies = {
  WEEKLY: 'Semanal',
  EVERY_15_DAYS: 'Quincenal (cada 15 días)',
  MONTHLY: 'Mensual',
  YEARLY: 'Anual',
};
type Kind = 'INCOME' | 'EXPENSE';
interface Reminder {
  id: string;
  description: string;
  accountId: string;
  categoryId: string;
  kind: Kind;
  amount: string;
  frequency: keyof typeof frequencies;
  nextDate: string;
  due: boolean;
  paused: boolean;
  version: number;
}

@Component({
  imports: [FormsModule, RouterLink],
  templateUrl: './recurring.html',
  styleUrl: './recurring.css',
})
export class Recurring {
  private readonly http = inject(HttpClient);
  private readonly accounts = inject(AccountApi);
  private readonly catalog = inject(CatalogApi);
  private readonly session = inject(Session);
  private readonly router = inject(Router);
  private readonly destroy = inject(DestroyRef);
  private readonly view = inject(ChangeDetectorRef);
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('editor');
  private readonly status = viewChild.required<ElementRef<HTMLElement>>('status');
  private readonly url = '/api/v1/recurring';
  private intent?: { payload: string; key: string };
  readonly data = signal<{ items: Reminder[]; accounts: Account[]; categories: Label[] } | null>(
    null,
  );
  readonly busy = signal(false);
  readonly failed = signal(false);
  readonly message = signal('');
  readonly error = signal('');
  readonly invalid = signal('');
  private readonly appearance = inject(Appearance);
  readonly privacy = this.appearance.privacy;
  readonly cop = this.appearance.money;
  readonly frequencies = frequencies;
  readonly options = Object.entries(frequencies);
  selected?: Reminder;
  kind: Kind = 'EXPENSE';
  accountId = '';
  categoryId = '';
  description = '';
  amount = '';
  firstDate = '';
  frequency = 'MONTHLY';

  constructor() {
    this.load();
  }
  load() {
    this.busy.set(true);
    this.failed.set(false);
    forkJoin({
      items: this.http.get<Reminder[]>(this.url),
      accounts: this.accounts.list(false),
      categories: this.catalog.list('EXPENSE', false),
    })
      .pipe(takeUntilDestroyed(this.destroy))
      .subscribe({
        next: (data) => {
          this.data.set(data);
          this.busy.set(false);
        },
        error: (e: HttpErrorResponse) => {
          this.busy.set(false);
          if (!this.expire(e)) this.failed.set(true);
        },
      });
  }
  private expire(e: HttpErrorResponse) {
    if (e.status !== 401) return false;
    this.session.profile.set(null);
    void this.router.navigateByUrl('/acceso', { replaceUrl: true });
    return true;
  }
  account(item: Reminder) {
    return this.data()?.accounts.find((a) => a.id === item.accountId)?.name;
  }
  category(item: Reminder) {
    return this.data()?.categories.find((c) => c.id === item.categoryId)?.name;
  }
  date(value: string) {
    return value.split('-').reverse().join('/');
  }
  open(item?: Reminder) {
    this.selected = item;
    this.kind = 'EXPENSE';
    this.frequency = 'MONTHLY';
    this.description = this.amount = this.accountId = this.categoryId = this.firstDate = '';
    this.message.set('');
    this.clearIssue();
    this.view.detectChanges();
    this.dialog().nativeElement.showModal();
  }
  clearIssue() {
    this.error.set('');
    this.invalid.set('');
  }
  close() {
    if (!this.busy()) this.dialog().nativeElement.close();
  }
  private issue(field: string, message: string) {
    this.invalid.set(field);
    this.error.set(message);
    this.view.detectChanges();
    this.dialog()
      .nativeElement.querySelector<HTMLElement>('#' + field)
      ?.focus();
  }
  toggle(item: Reminder) {
    this.send(
      '/' + item.id + '/status',
      { paused: !item.paused, version: item.version },
      item.paused ? 'Recordatorio reanudado.' : 'Recordatorio en pausa.',
    );
  }
  save() {
    if (this.selected) {
      const item = this.selected;
      return this.send(
        '/' + item.id + '/occurrences',
        { dueDate: item.nextDate },
        'Movimiento registrado el ' + this.date(item.nextDate) + '.',
      );
    }
    const amount = magnitude(this.amount);
    if (!this.description.trim()) return this.issue('description', 'Escribe una descripción.');
    if (!amount || amount === '0.00')
      return this.issue('amount', 'Usa un importe positivo sin miles y con hasta dos decimales.');
    if (!this.accountId) return this.issue('account', 'Selecciona una cuenta compatible.');
    if (!this.categoryId) return this.issue('category', 'Selecciona una categoría.');
    if (!/^[0-9]{4}-[0-9]{2}-[0-9]{2}$/.test(this.firstDate))
      return this.issue('first', 'Indica la primera fecha.');
    this.send(
      '',
      {
        description: this.description.trim(),
        amount,
        currency: 'COP',
        accountId: this.accountId,
        categoryId: this.categoryId,
        kind: this.kind,
        frequency: this.frequency,
        firstDate: this.firstDate,
      },
      'Recordatorio creado. Tu saldo sigue igual.',
    );
  }
  private send(path: string, body: object, success: string) {
    if (this.busy()) return;
    const payload = JSON.stringify([path, body]);
    if (this.intent?.payload !== payload) this.intent = { key: crypto.randomUUID(), payload };
    const key = this.intent.key;
    this.busy.set(true);
    this.message.set('');
    this.clearIssue();
    this.http
      .get<{ token: string }>('/api/v1/auth/csrf')
      .pipe(
        switchMap(({ token }) =>
          this.http.post(this.url + path, body, {
            headers: { 'X-CSRF-TOKEN': token, 'Idempotency-Key': key },
          }),
        ),
        takeUntilDestroyed(this.destroy),
      )
      .subscribe({
        next: () => {
          this.intent = undefined;
          this.busy.set(false);
          this.close();
          this.message.set(success);
          this.status().nativeElement.focus();
          this.load();
        },
        error: (e: HttpErrorResponse) => {
          this.busy.set(false);
          if (this.expire(e)) return;
          if (e.status === 409) {
            this.close();
            this.message.set('El recordatorio cambió. Revisa la fecha antes de continuar.');
            this.status().nativeElement.focus();
            this.load();
            return;
          }
          this.error.set(
            e.status === 0 || e.status >= 500
              ? 'No pudimos confirmar el cambio. Vuelve a intentarlo con los mismos datos.'
              : 'Revisa la fecha, la cuenta y la categoría e inténtalo de nuevo.',
          );
        },
      });
  }
}
