import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Movements } from './movements';
import { blankFilters, filterError, Movement, MovementApi } from './movement-api';

const url = '/api/v1/transactions';
const row: Movement = {
  id: 'one',
  version: 1,
  kind: 'EXPENSE',
  accountId: 'cash',
  categoryId: 'food',
  tagIds: ['old'],
  currency: 'COP',
  description: 'Pan',
  amount: '10.00',
  effectiveDate: '2026-01-01',
  createdAt: '2026-01-01T12:00:00Z',
  updatedAt: '2026-01-01T12:00:00Z',
  status: 'POSTED',
};
describe('Movements', () => {
  let http: HttpTestingController;
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [Movements],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());
  function refresh(balance = '90.00') {
    for (const archived of [true, false]) {
      http.expectOne('/api/v1/accounts?archived=' + archived).flush(
        archived
          ? []
          : [
              { id: 'cash', kind: 'CASH', balance, name: 'Caja' },
              { id: 'card', kind: 'CREDIT_CARD', balance: '-40.00', name: 'Tarjeta' },
            ],
      );
      http
        .expectOne('/api/v1/categories?archived=' + archived)
        .flush(archived ? [] : [{ id: 'food', kind: 'EXPENSE', name: 'Comida' }]);
      http
        .expectOne('/api/v1/tags?archived=' + archived)
        .flush(archived ? [{ id: 'old', archived: true, name: 'Anterior' }] : []);
    }
    http.expectOne((r) => r.url === url).flush({ items: [row], page: 0, total: 1, size: 10 });
  }
  function render() {
    const f = TestBed.createComponent(Movements);
    f.detectChanges();
    refresh();
    f.detectChanges();
    const el = f.nativeElement as HTMLElement;
    const dialog = el.querySelector('dialog')!;
    dialog.showModal ??= () => {
      dialog.open = true;
    };
    dialog.close ??= () => {
      dialog.open = false;
    };
    return { vm: f.componentInstance, dialog };
  }
  it('reviews both accounts before sending a payment without a category', () => {
    const { vm } = render();
    vm.open('create');
    vm.draft.kind = 'TRANSFER';
    vm.changeKind();
    expect(vm.availableAccounts().map((a) => a.id)).toEqual(['cash']);
    Object.assign(vm.draft, { amount: '30', description: 'Pago', destinationId: 'cash' });
    vm.submit();
    expect(vm.invalid()).toBe('destination');
    vm.draft.destinationId = 'card';
    vm.submit();
    expect(vm.reviewing()).toBe(true);
    expect(document.activeElement?.id).toBe('review');
    http.expectNone('/api/v1/auth/csrf');
    vm.submit();
    http.expectOne('/api/v1/auth/csrf').flush({ token: 'example' });
    const req = http.expectOne({ method: 'POST', url: '/api/v1/transfers' });
    expect(req.request.body).toEqual({
      amount: '30.00',
      currency: 'COP',
      description: 'Pago',
      accountId: 'cash',
      destinationId: 'card',
      effectiveDate: vm.today,
    });
    req.flush({ code: 'OVERPAYMENT' }, { status: 422, statusText: 'Unprocessable' });
    expect(vm.reviewing()).toBe(false);
    expect(vm.invalid()).toBe('amount');
    expect(vm.draft.destinationId).toBe('card');
  });
  function mutation(method: string, path: string) {
    http.expectOne('/api/v1/auth/csrf').flush({ token: 'example' });
    const req = http.expectOne({ method, url: url + path });
    expect(req.request.headers.get('X-CSRF-TOKEN')).toBe('example');
    return req;
  }
  it('compares cents beyond floating point precision and rejects reversed dates', () => {
    const f = blankFilters();
    f.minAmount = '99999999999999999,99';
    f.maxAmount = '99999999999999999.98';
    expect(filterError(f)?.[0]).toBe('minAmount');
    f.maxAmount = f.minAmount;
    expect(filterError(f)).toBeNull();
    f.from = '2026-02-01';
    f.to = '2026-01-01';
    expect(filterError(f)?.[0]).toBe('from');
  });
  it('sends repeated tags and exact decimal bounds on later pages', () => {
    TestBed.inject(MovementApi)
      .list({ ...blankFilters(), q: ' pan ', tagId: ['a', 'b'], minAmount: '2,5' }, 2, 5)
      .subscribe();
    const r = http.expectOne((r) => r.url === url);
    expect(r.request.params.getAll('tagId')).toEqual(['a', 'b']);
    expect(r.request.params.get('q')).toBe('pan');
    expect(r.request.params.get('page')).toBe('2');
    expect(r.request.params.get('minAmount')).toBe('2.50');
    r.flush({});
  });
  it('focuses errors and retries a single intent before reading the updated balance', () => {
    const { vm, dialog } = render();
    vm.open('create');
    vm.submit();
    expect(document.activeElement?.id).toBe('amount');
    expect(vm.tags()).toEqual([]);
    Object.assign(vm.draft, { description: ' Pan ', amount: '10,5', categoryId: 'food' });
    vm.submit();
    vm.submit();
    const first = mutation('POST', '');
    expect(first.request.body).toMatchObject({
      description: 'Pan',
      amount: '10.50',
      accountId: 'cash',
    });
    const key = first.request.headers.get('Idempotency-Key');
    expect(key).toBeTruthy();
    first.flush(null, { status: 503, statusText: 'Unavailable' });
    expect(dialog.open).toBe(true);
    vm.submit();
    const retry = mutation('POST', '');
    expect(retry.request.headers.get('Idempotency-Key')).toBe(key);
    retry.flush({ ...row, amount: '10.50' });
    refresh('79.50');
    expect(vm.message()).toContain('$79,50 COP');
    expect(dialog.open).toBe(false);
  });
  it('keeps assigned archived tags and blocks stale edits', () => {
    const { vm } = render();
    vm.open('edit', row);
    expect(vm.tags()[0].id).toBe('old');
    vm.submit();
    const req = mutation('PATCH', '/one');
    expect(req.request.body).toMatchObject({ version: 1, tagIds: ['old'] });
    expect(req.request.body.accountId).toBeUndefined();
    expect(req.request.body.kind).toBeUndefined();
    req.flush(null, { status: 409, statusText: 'Conflict' });
    expect(vm.conflict()).toBe(true);
    vm.submit();
  });
  it('loads history without writing and only voids on confirmation', () => {
    const { vm } = render();
    vm.open('history', row);
    http.expectOne(url + '/one/history').flush([row]);
    expect(vm.revisions()).toEqual([row]);
    vm.close();
    vm.open('void', row);
    vm.close();
    vm.open('void', row);
    vm.submit();
    const req = mutation('POST', '/one/void');
    expect(req.request.body).toEqual({ version: 1 });
    req.flush({ ...row, status: 'VOIDED', version: 2 });
    refresh('100.00');
    expect(vm.message()).toContain('Movimiento anulado');
  });
});
