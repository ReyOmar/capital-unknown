import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { forkJoin, map, switchMap } from 'rxjs';
import { CatalogApi } from '../catalog/catalog-api';

export interface Change {
  month: string;
  targetId: string;
  threshold: number;
  currency: 'COP';
  limit: string;
  version: number;
}
export interface Budget extends Change {
  spent: string;
  percent: string;
  remaining: string;
  previous: string;
  change: string;
  status: 'BELOW' | 'WARNING' | 'AT_LIMIT' | 'EXCEEDED';
  kind: 'EXPENSE' | 'TAG';
}
export interface Target {
  id: string;
  name: string;
  archived: boolean;
  kind: Budget['kind'];
}

@Injectable({ providedIn: 'root' })
export class BudgetApi {
  private readonly http = inject(HttpClient);
  private readonly catalog = inject(CatalogApi);
  private readonly url = '/api/v1/budgets';
  list(month: string) {
    return forkJoin({
      budgets: this.http.get<Budget[]>(this.url, { params: { month } }),
      categories: this.catalog.list('EXPENSE', false),
      oldCategories: this.catalog.list('EXPENSE', true),
      tags: this.catalog.list('TAG', false),
      oldTags: this.catalog.list('TAG', true),
    }).pipe(
      map((r) => {
        const targets: Target[] = [
          ...[...r.categories, ...r.oldCategories]
            .filter((c) => c.kind === 'EXPENSE')
            .map((c) => ({ ...c, kind: 'EXPENSE' as const })),
          ...[...r.tags, ...r.oldTags].map((t) => ({ ...t, kind: 'TAG' as const })),
        ];
        return { budgets: r.budgets, targets };
      }),
    );
  }
  save(body: Change, key: string) {
    return this.http.get<{ token: string }>('/api/v1/auth/csrf').pipe(
      switchMap(({ token }) =>
        this.http.put<Change>(this.url, body, {
          headers: { 'X-CSRF-TOKEN': token, 'Idempotency-Key': key },
        }),
      ),
      switchMap(() => this.http.get<Budget[]>(this.url, { params: { month: body.month } })),
    );
  }
}
