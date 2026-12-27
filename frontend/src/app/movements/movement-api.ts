import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { forkJoin, map, switchMap } from 'rxjs';
import { AccountApi, Account, magnitude } from '../accounts/account-api';
import { CatalogApi, Label } from '../catalog/catalog-api';

export type Kind = 'INCOME' | 'EXPENSE' | 'TRANSFER';
export interface Fields {
  amount: string;
  categoryId?: string;
  destinationId?: string;
  tagIds: string[];
  effectiveDate: string;
  description: string;
  notes?: string;
  currency: 'COP';
}
export interface Entry extends Fields {
  accountId: string;
  kind: Kind;
}
export interface Movement extends Entry {
  id: string;
  version: number;
  status: 'POSTED' | 'VOIDED';
  createdAt: string;
  updatedAt: string;
}
export interface Page {
  items: Movement[];
  page: number;
  size: number;
  total: number;
}
export interface Choices {
  accounts: Account[];
  categories: Label[];
  tags: Label[];
}
export type Mode = 'create' | 'edit' | 'void' | 'history';
export type Transfer = Omit<Fields, 'tagIds' | 'categoryId'> & {
  accountId: string;
  destinationId: string;
};
export type Payload = Transfer | Entry | (Fields & { version: number }) | { version: number };

export function blankFilters() {
  return {
    q: '',
    accountId: '',
    categoryId: '',
    tagId: [] as string[],
    from: '',
    to: '',
    minAmount: '',
    maxAmount: '',
    status: '',
    sort: 'effectiveDate,desc',
  };
}
export type Filters = ReturnType<typeof blankFilters>;

export function compareMoney(a: string, b: string) {
  return a.padStart(20, '0').localeCompare(b.padStart(20, '0'), 'en', { numeric: false });
}

export function filterError(f: Filters) {
  if (f.from && f.to && f.from > f.to)
    return ['from', 'La fecha inicial debe ser anterior o igual a la final.'];
  if (f.minAmount && !magnitude(f.minAmount))
    return ['minAmount', 'Escribe un mínimo válido sin separadores de miles.'];
  if (f.maxAmount && !magnitude(f.maxAmount))
    return ['maxAmount', 'Escribe un máximo válido sin separadores de miles.'];
  if (
    f.minAmount &&
    f.maxAmount &&
    compareMoney(magnitude(f.minAmount)!, magnitude(f.maxAmount)!) > 0
  )
    return ['minAmount', 'El importe mínimo no puede superar al máximo.'];
  return null;
}

@Injectable({ providedIn: 'root' })
export class MovementApi {
  private readonly http = inject(HttpClient);
  private readonly accounts = inject(AccountApi);
  private readonly catalog = inject(CatalogApi);
  private readonly url = '/api/v1/transactions';

  choices() {
    return forkJoin({
      active: this.accounts.list(false),
      archived: this.accounts.list(true),
      categories: this.catalog.list('EXPENSE', false),
      oldCategories: this.catalog.list('EXPENSE', true),
      tags: this.catalog.list('TAG', false),
      oldTags: this.catalog.list('TAG', true),
    }).pipe(
      map((r) => ({
        accounts: [...r.active, ...r.archived],
        categories: [...r.categories, ...r.oldCategories],
        tags: [...r.tags, ...r.oldTags],
      })),
    );
  }

  list(filters: Filters, page: number, size: number) {
    const params: Record<string, string | string[]> = { page: String(page), size: String(size) };
    const values = {
      ...filters,
      q: filters.q.trim(),
      minAmount: magnitude(filters.minAmount),
      maxAmount: magnitude(filters.maxAmount),
    };
    for (const [key, value] of Object.entries(values)) {
      if (value?.length) params[key] = value;
    }
    return this.http.get<Page>(this.url, { params });
  }

  history(id: string) {
    return this.http.get<Movement[]>(this.url + '/' + id + '/history');
  }

  save(mode: Exclude<Mode, 'history'>, id: string | undefined, body: Payload, key: string) {
    const path =
      mode === 'create'
        ? 'destinationId' in body
          ? '/api/v1/transfers'
          : this.url
        : this.url + '/' + id + (mode === 'void' ? '/void' : '');
    return this.http.get<{ token: string }>('/api/v1/auth/csrf').pipe(
      switchMap(({ token }) =>
        this.http.request<Movement>(mode === 'edit' ? 'PATCH' : 'POST', path, {
          body,
          headers: { 'X-CSRF-TOKEN': token, 'Idempotency-Key': key },
        }),
      ),
    );
  }
}
