import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { kinds, Kind } from '../accounts/account-api';
import { Icon } from '../icon';
import { Session } from '../session';
import { Appearance } from '../theme';

interface Summary {
  month: string;
  currency: 'COP';
  netWorth: string;
  available: string;
  reserved: string;
  income: string;
  expenses: string;
  balance: string;
  savingsRate?: string;
  accounts: { id: string; name: string; balance: string; kind: Kind; archived: boolean }[];
  recent: {
    id: string;
    kind: 'INCOME' | 'EXPENSE' | 'TRANSFER';
    amount: string;
    effectiveDate: string;
    description: string;
    source: string;
    destination?: string;
  }[];
}

@Component({
  selector: 'cu-dashboard',
  imports: [RouterLink, Icon],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css',
})
export class Dashboard {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly session = inject(Session);
  private readonly destroy = inject(DestroyRef);
  readonly summary = signal<Summary | null>(null);
  readonly failed = signal(false);
  private readonly appearance = inject(Appearance);
  readonly privacy = this.appearance.privacy;
  readonly cop = this.appearance.money;
  readonly kinds = kinds;
  readonly labels = { INCOME: 'Ingreso', EXPENSE: 'Gasto', TRANSFER: 'Transferencia' };
  readonly month = new Intl.DateTimeFormat('es-CO', {
    month: 'long',
    year: 'numeric',
    timeZone: 'UTC',
  });
  constructor() {
    this.load();
  }
  load() {
    this.failed.set(false);
    this.http
      .get<Summary>('/api/v1/dashboard')
      .pipe(takeUntilDestroyed(this.destroy))
      .subscribe({
        next: (data) => this.summary.set(data),
        error: (e: HttpErrorResponse) => {
          if (e.status === 401) {
            this.session.profile.set(null);
            void this.router.navigateByUrl('/acceso', { replaceUrl: true });
          } else this.failed.set(true);
        },
      });
  }
  period(value: string) {
    return this.month.format(new Date(value + '-01T00:00:00Z'));
  }
  date(value: string) {
    return value.split('-').reverse().join('/');
  }
}
