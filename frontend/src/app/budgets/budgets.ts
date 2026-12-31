import {
  ChangeDetectorRef,
  Component,
  DestroyRef,
  ElementRef,
  inject,
  signal,
  viewChild,
  computed,
} from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Session } from '../session';
import { Appearance } from '../theme';
import { magnitude } from '../accounts/account-api';
import { BudgetApi, Budget, Change, Target } from './budget-api';

@Component({
  imports: [FormsModule, RouterLink],
  templateUrl: './budgets.html',
  styleUrl: './budgets.css',
})
export class Budgets {
  private readonly view = inject(ChangeDetectorRef);
  private readonly api = inject(BudgetApi);
  private readonly session = inject(Session);
  private readonly router = inject(Router);
  private readonly destroy = inject(DestroyRef);
  private readonly monthInput = viewChild.required<ElementRef<HTMLInputElement>>('monthInput');
  private readonly amount = viewChild<ElementRef<HTMLInputElement>>('amount');
  private readonly target = viewChild<ElementRef<HTMLSelectElement>>('target');
  private readonly heading = viewChild.required<ElementRef<HTMLElement>>('heading');
  private opener?: HTMLElement;
  private intent?: { key: string; payload: string };
  private readonly appearance = inject(Appearance);
  readonly privacy = this.appearance.privacy;
  readonly cop = this.appearance.money;
  readonly states = {
    BELOW: 'Dentro del presupuesto',
    WARNING: 'Alerta de consumo',
    AT_LIMIT: 'Límite alcanzado',
    EXCEEDED: 'Límite superado',
  };
  threshold = 80;
  private readonly alertInput = viewChild<ElementRef<HTMLInputElement>>('alertInput');
  readonly loading = signal(false);
  readonly failed = signal(false);
  readonly busy = signal(false);
  readonly conflict = signal(false);
  readonly error = signal('');
  readonly invalid = signal('');
  readonly message = signal('');
  readonly rows = signal<Budget[]>([]);
  readonly targets = signal<Target[]>([]);
  readonly options = computed(() => {
    const assigned = new Set(this.rows().map((r) => r.targetId));
    return this.targets().filter((t) => !t.archived && !assigned.has(t.id));
  });
  readonly groups = [
    { kind: 'EXPENSE', title: 'Categorías de gasto' },
    { kind: 'TAG', title: 'Etiquetas' },
  ] as const;
  readonly current = new Intl.DateTimeFormat('sv-SE', {
    timeZone: this.session.profile()?.timeZone ?? 'America/Bogota',
  })
    .format(new Date())
    .slice(0, 7);
  readonly formatter = new Intl.DateTimeFormat('es-CO', {
    month: 'long',
    year: 'numeric',
    timeZone: 'UTC',
  });
  month = this.current;
  filter = this.month;
  monthError = false;
  selected?: Budget;
  targetId = '';
  limit = '';
  constructor() {
    this.load();
  }
  period() {
    return this.formatter.format(new Date(this.month + '-01T00:00:00Z'));
  }
  label(id: string) {
    return this.targets().find((t) => t.id === id);
  }
  private expired(e: HttpErrorResponse) {
    if (e.status !== 401) return false;
    this.session.profile.set(null);
    void this.router.navigateByUrl('/acceso', { replaceUrl: true });
    return true;
  }
  load() {
    if (this.busy() || this.loading()) return;
    this.monthError =
      !/^\d{4}-(0[1-9]|1[0-2])$/.test(this.filter) || this.filter.startsWith('0000');
    if (this.monthError) {
      this.view.detectChanges();
      this.monthInput().nativeElement.focus();
      return;
    }
    this.month = this.filter;
    this.reset();
    this.message.set('');
    this.failed.set(false);
    this.loading.set(true);
    this.api
      .list(this.month)
      .pipe(takeUntilDestroyed(this.destroy))
      .subscribe({
        next: (r) => {
          this.rows.set(r.budgets);
          this.targets.set(r.targets);
          this.loading.set(false);
        },
        error: (e: HttpErrorResponse) => {
          this.loading.set(false);
          if (!this.expired(e)) this.failed.set(true);
        },
      });
  }
  private reset() {
    this.threshold = 80;
    this.selected = undefined;
    this.intent = undefined;
    this.targetId = '';
    this.limit = '';
    this.conflict.set(false);
    this.error.set('');
    this.invalid.set('');
  }
  edit(row: Budget, button: HTMLElement) {
    this.reset();
    this.message.set('');
    this.opener = button;
    this.selected = row;
    this.threshold = row.threshold;
    this.targetId = row.targetId;
    this.limit = row.limit.replace('.', ',');
    this.view.detectChanges();
    this.amount()?.nativeElement.focus();
    this.amount()?.nativeElement.select();
  }
  cancel() {
    this.reset();
    this.opener?.focus();
    this.opener = undefined;
  }
  save() {
    if (this.busy() || this.loading() || this.conflict() || this.filter !== this.month) return;
    this.invalid.set('');
    this.error.set('');
    this.message.set('');
    if (!this.targetId) {
      this.invalid.set('target');
      this.error.set('Elige una categoría de gasto o una etiqueta.');
      this.view.detectChanges();
      this.target()?.nativeElement.focus();
      return;
    }
    const limit = magnitude(this.limit);
    if (!limit || limit === '0.00') {
      this.invalid.set('limit');
      this.error.set(
        'Escribe un límite mayor que cero, sin separadores de miles y con hasta dos decimales.',
      );
      this.view.detectChanges();
      this.amount()?.nativeElement.focus();
      return;
    }
    if (!Number.isInteger(this.threshold) || this.threshold < 1 || this.threshold > 100) {
      this.invalid.set('threshold');
      this.error.set('Usa un porcentaje entero entre 1 y 100.');
      this.view.detectChanges();
      this.alertInput()?.nativeElement.focus();
      return;
    }
    const body: Change = {
      threshold: this.threshold,
      month: this.month,
      targetId: this.targetId,
      currency: 'COP',
      limit,
      version: this.selected?.version ?? 0,
    };
    const payload = JSON.stringify(body);
    if (this.intent?.payload !== payload) this.intent = { key: crypto.randomUUID(), payload };
    this.busy.set(true);
    this.api
      .save(body, this.intent.key)
      .pipe(takeUntilDestroyed(this.destroy))
      .subscribe({
        next: (rows) => {
          this.busy.set(false);
          this.rows.set(rows);
          this.message.set(
            'Límite guardado para ' +
              this.label(body.targetId)?.name +
              ' · ' +
              this.cop(body.limit),
          );
          this.reset();
          this.opener = undefined;
          this.heading().nativeElement.focus();
        },
        error: (e: HttpErrorResponse) => {
          this.busy.set(false);
          if (this.expired(e)) return;
          if (e.status === 409 || e.status === 404 || e.error?.code === 'INVALID_TARGET') {
            this.conflict.set(true);
            this.error.set(
              'El presupuesto o la clasificación cambió. Actualiza la lista antes de continuar.',
            );
          } else if (e.status === 400 || e.status === 422) {
            this.error.set('Revisa la clasificación y el límite.');
          } else
            this.error.set('No pudimos confirmar el cambio. Reintenta sin modificar los datos.');
        },
      });
  }
}
