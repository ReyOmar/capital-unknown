import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { switchMap } from 'rxjs';

export type Group = 'EXPENSE' | 'INCOME' | 'TAG';
export interface LabelStyle {
  name: string;
  color: string;
  icon: string;
}
export interface Label extends LabelStyle {
  id: string;
  kind?: 'EXPENSE' | 'INCOME';
  version: number;
  archived: boolean;
}

@Injectable({ providedIn: 'root' })
export class CatalogApi {
  private readonly http = inject(HttpClient);
  private path(group: Group) {
    return '/api/v1/' + (group === 'TAG' ? 'tags' : 'categories');
  }
  list(group: Group, archived: boolean) {
    return this.http.get<Label[]>(this.path(group), { params: { archived } });
  }
  save(group: Group, item: Label | undefined, style: LabelStyle, archive: boolean, key: string) {
    const body = item
      ? { ...style, archived: archive, version: item.version }
      : group === 'TAG'
        ? style
        : { ...style, kind: group };
    return this.http
      .get<{ token: string }>('/api/v1/auth/csrf')
      .pipe(
        switchMap(({ token }) =>
          this.http.request<Label>(
            item ? 'PATCH' : 'POST',
            this.path(group) + (item ? '/' + item.id : ''),
            { body, headers: { 'X-CSRF-TOKEN': token, 'Idempotency-Key': key } },
          ),
        ),
      );
  }
}
