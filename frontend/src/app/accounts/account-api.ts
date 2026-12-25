import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { switchMap } from 'rxjs';

export const kinds = {
  CASH: 'Efectivo',
  SAVINGS: 'Cuenta de ahorros',
  CHECKING: 'Cuenta corriente',
  WALLET: 'Billetera digital',
  CREDIT_CARD: 'Tarjeta de crédito',
  OTHER: 'Otro activo',
};
export type Kind = keyof typeof kinds;

export interface Account {
  id: string;
  name: string;
  kind: Kind;
  currency: 'COP';
  signedOpening: string;
  balance: string;
  archived: boolean;
  version: number;
  createdAt: string;
}
export type Change =
  | { name: string; kind: Kind; currency: 'COP'; opening: string }
  | { name: string; archived: boolean; version: number };

export function magnitude(input: string): string | null {
  const match = /^(0|[1-9][0-9]{0,16})(?:[.,]([0-9]{1,2}))?$/.exec(input.trim());
  return match ? match[1] + '.' + (match[2] ?? '').padEnd(2, '0') : null;
}

export function cop(amount: string): string {
  const [whole, fraction] = amount.replace(/^-/, '').split('.');
  const grouped = whole.replace(/\B(?=(\d{3})+(?!\d))/g, '.');
  return (amount.startsWith('-') ? '−' : '') + '$' + grouped + ',' + fraction + ' COP';
}

@Injectable({ providedIn: 'root' })
export class AccountApi {
  private readonly http = inject(HttpClient);
  private readonly url = '/api/v1/accounts';

  list(archived: boolean) {
    return this.http.get<Account[]>(this.url, { params: { archived } });
  }

  save(id: string | undefined, change: Change, key: string) {
    return this.http.get<{ token: string }>('/api/v1/auth/csrf').pipe(
      switchMap(({ token }) =>
        this.http.request<Account>(id ? 'PATCH' : 'POST', id ? this.url + '/' + id : this.url, {
          body: change,
          headers: { 'X-CSRF-TOKEN': token, 'Idempotency-Key': key },
        }),
      ),
    );
  }
}
