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
import { Router } from '@angular/router';
import { switchMap } from 'rxjs';
import { Session } from '../session';
import { Appearance } from '../theme';
import { magnitude } from '../accounts/account-api';

interface Goal {
  id: string;
  name: string;
  description: string;
  target: string;
  reserved: string;
  progress: string;
  status: 'ACTIVE' | 'REACHED' | 'OVERDUE';
  dueDate?: string;
  monthly?: string;
}
interface Overview {
  available: string;
  reserved: string;
  items: Goal[];
}
type Mode = 'CREATE' | 'CONTRIBUTE' | 'WITHDRAW';

@Component({ imports: [FormsModule], templateUrl: './goals.html', styleUrl: './goals.css' })
export class Goals {
  private readonly http = inject(HttpClient);
  private readonly session = inject(Session);
  private readonly router = inject(Router);
  private readonly destroy = inject(DestroyRef);
  private readonly view = inject(ChangeDetectorRef);
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('editor');
  private readonly url = '/api/v1/goals';
  private intent?: { payload: string; key: string };
  readonly data = signal<Overview | null>(null);
  readonly busy = signal(false);
  readonly loading = signal(false);
  readonly failed = signal(false);
  readonly message = signal('');
  readonly error = signal('');
  readonly invalid = signal('');
  private readonly appearance = inject(Appearance);
  readonly privacy = this.appearance.privacy;
  readonly cop = this.appearance.money;
  readonly titles = {
    CREATE: 'Crear meta',
    CONTRIBUTE: 'Registrar aporte',
    WITHDRAW: 'Retirar reserva',
  };
  readonly states = { ACTIVE: 'En curso', REACHED: 'Objetivo alcanzado', OVERDUE: 'Fecha vencida' };
  mode: Mode = 'CREATE';
  selected?: Goal;
  name = '';
  description = '';
  amount = '';
  dueDate = '';
  constructor() {
    this.load();
  }
  date(value: string) {
    return value.split('-').reverse().join('/');
  }
  load() {
    this.loading.set(true);
    this.failed.set(false);
    this.http
      .get<Overview>(this.url)
      .pipe(takeUntilDestroyed(this.destroy))
      .subscribe({
        next: (r) => {
          this.data.set(r);
          this.loading.set(false);
        },
        error: (e: HttpErrorResponse) => {
          this.loading.set(false);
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
  open(mode: Mode, goal?: Goal) {
    this.mode = mode;
    this.selected = goal;
    this.intent = undefined;
    this.name = this.description = this.amount = this.dueDate = '';
    this.invalid.set('');
    this.error.set('');
    this.message.set('');
    this.view.detectChanges();
    this.dialog().nativeElement.showModal();
  }
  close() {
    if (!this.busy()) this.dialog().nativeElement.close();
  }
  private issue(field: string, reason: string) {
    this.invalid.set(field);
    this.error.set(reason);
    this.view.detectChanges();
    this.dialog()
      .nativeElement.querySelector<HTMLInputElement>('#' + field)
      ?.focus();
  }
  save() {
    if (this.busy()) return;
    this.error.set('');
    this.invalid.set('');
    if (!this.selected && !this.name.trim())
      return this.issue('goal-name', 'Escribe un nombre para la meta.');
    const amount = magnitude(this.amount);
    if (!amount || amount === '0.00')
      return this.issue(
        'goal-amount',
        'Usa un importe positivo, sin miles y con hasta dos decimales.',
      );
    const path = this.selected ? this.url + '/' + this.selected.id + '/entries' : this.url;
    const body = this.selected
      ? { kind: this.mode, amount, currency: 'COP' }
      : {
          name: this.name.trim(),
          description: this.description.trim(),
          currency: 'COP',
          target: amount,
          ...(this.dueDate ? { dueDate: this.dueDate } : {}),
        };
    const payload = JSON.stringify([path, body]);
    if (this.intent?.payload !== payload) this.intent = { key: crypto.randomUUID(), payload };
    const key = this.intent.key;
    this.busy.set(true);
    this.http
      .get<{ token: string }>('/api/v1/auth/csrf')
      .pipe(
        switchMap(({ token }) =>
          this.http.post(path, body, {
            headers: { 'X-CSRF-TOKEN': token, 'Idempotency-Key': key },
          }),
        ),
        takeUntilDestroyed(this.destroy),
      )
      .subscribe({
        next: () => {
          this.busy.set(false);
          this.close();
          this.message.set(
            {
              CREATE: 'Meta creada',
              CONTRIBUTE: 'Aporte registrado',
              WITHDRAW: 'Retiro registrado',
            }[this.mode] +
              ' · ' +
              (this.selected?.name ?? this.name) +
              ' · ' +
              this.cop(amount),
          );
          this.load();
        },
        error: (e: HttpErrorResponse) => {
          this.busy.set(false);
          if (this.expire(e)) return;
          if (e.error?.code === 'INSUFFICIENT_AVAILABLE')
            this.issue('goal-amount', 'El aporte supera el dinero disponible.');
          else if (e.error?.code === 'INSUFFICIENT_RESERVED')
            this.issue('goal-amount', 'El retiro supera la reserva de esta meta.');
          else
            this.error.set(
              e.status === 0 || e.status >= 500
                ? 'No pudimos confirmar el cambio. Reintenta sin modificar los datos.'
                : 'Revisa los datos o vuelve a consultar tus metas.',
            );
        },
      });
  }
}
