import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import {
  ChangeDetectorRef,
  Component,
  DestroyRef,
  ElementRef,
  inject,
  signal,
  computed,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Session } from '../session';
import { Appearance } from '../theme';

interface Totals {
  income: string;
  expenses: string;
  balance: string;
}
interface Group {
  name: string;
  amount: string;
  share: string;
}
interface Report {
  from: string;
  to: string;
  previousFrom: string;
  previousTo: string;
  current: Totals;
  previous: Totals;
  change: Totals;
  months: { period: string; totals: Totals }[];
  categories: Group[];
  tags: Group[];
}

function cents(value: string) {
  return BigInt(value.replace('.', ''));
}
export function width(value: string, max: bigint) {
  if (max === 0n) return '0%';
  const scaled = (cents(value) * 10000n) / max;
  return String(scaled / 100n) + '.' + String(scaled % 100n).padStart(2, '0') + '%';
}

@Component({
  imports: [FormsModule, RouterLink],
  templateUrl: './reports.html',
  styleUrl: './reports.css',
})
export class Reports {
  private readonly http = inject(HttpClient);
  private readonly session = inject(Session);
  private readonly router = inject(Router);
  private readonly destroy = inject(DestroyRef);
  readonly today = new Intl.DateTimeFormat('sv-SE', {
    timeZone: this.session.profile()?.timeZone ?? 'America/Bogota',
  })
    .format(new Date())
    .slice(0, 7);
  readonly result = signal<Report | null>(null);
  readonly busy = signal(false);
  readonly error = signal('');
  readonly invalid = signal('');
  readonly invalidField = signal<'from' | 'to' | null>(null);
  private readonly view = inject(ChangeDetectorRef);
  private readonly fromInput = viewChild.required<ElementRef<HTMLInputElement>>('fromInput');
  private readonly toInput = viewChild.required<ElementRef<HTMLInputElement>>('toInput');
  private readonly appearance = inject(Appearance);
  readonly privacy = this.appearance.privacy;
  readonly cop = this.appearance.money;
  readonly metrics = [
    { key: 'income', name: 'Ingresos' },
    { key: 'expenses', name: 'Gastos' },
    { key: 'balance', name: 'Balance' },
  ] as const;
  readonly sections = [
    { key: 'categories', label: 'Categorías' },
    { key: 'tags', label: 'Etiquetas' },
  ] as const;
  readonly width = width;
  readonly peak = computed(
    () =>
      this.result()
        ?.months.flatMap((m) => [cents(m.totals.income), cents(m.totals.expenses)])
        .reduce((a, b) => (a > b ? a : b), 0n) ?? 0n,
  );
  private readonly format = new Intl.DateTimeFormat('es-CO', {
    month: 'short',
    year: 'numeric',
    timeZone: 'UTC',
  });
  from = this.shift(-5);
  to = this.today;
  constructor() {
    this.load();
  }
  month(value: string) {
    return this.format.format(new Date(value + '-01T00:00:00Z'));
  }
  range(from: string, to: string) {
    return from === to ? this.month(from) : this.month(from) + ' – ' + this.month(to);
  }
  private shift(delta: number) {
    const date = new Date(this.today + '-01T00:00:00Z');
    date.setUTCMonth(date.getUTCMonth() + delta);
    return date.toISOString().slice(0, 7);
  }
  preset(months: number) {
    this.to = this.today;
    this.from = this.shift(1 - months);
    this.load();
  }
  private issue(field: 'from' | 'to', message: string) {
    this.invalidField.set(field);
    this.invalid.set(message);
    this.view.detectChanges();
    const input = field === 'from' ? this.fromInput() : this.toInput();
    input.nativeElement.focus();
  }
  load() {
    if (this.busy()) return;
    this.error.set('');
    this.invalid.set('');
    this.invalidField.set(null);
    const { from, to } = this;
    const valid = /^[0-9]{4}-(0[1-9]|1[0-2])$/;
    if (!valid.test(from) || from > this.today)
      return this.issue('from', 'Elige un mes inicial válido hasta el mes actual.');
    if (!valid.test(to) || to > this.today)
      return this.issue('to', 'Elige un mes final válido hasta el mes actual.');
    if (from > to)
      return this.issue('from', 'El mes inicial debe ser anterior o igual al mes final.');
    const start = new Date(from + '-01T00:00:00Z');
    start.setUTCFullYear(start.getUTCFullYear() + 1);
    if (to >= start.toISOString().slice(0, 7)) {
      return this.issue('to', 'Selecciona un máximo de 12 meses.');
    }
    this.busy.set(true);
    this.http
      .get<Report>('/api/v1/reports', { params: { from, to } })
      .pipe(takeUntilDestroyed(this.destroy))
      .subscribe({
        next: (r) => {
          this.result.set(r);
          this.busy.set(false);
        },
        error: (e: HttpErrorResponse) => {
          this.busy.set(false);
          if (e.status === 401) {
            this.session.profile.set(null);
            void this.router.navigateByUrl('/acceso', { replaceUrl: true });
            return;
          }
          this.result.set(null);
          this.error.set(
            e.status === 400 ? 'Revisa los meses seleccionados.' : 'No pudimos cargar el informe.',
          );
        },
      });
  }
}
