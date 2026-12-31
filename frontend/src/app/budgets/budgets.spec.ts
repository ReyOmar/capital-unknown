import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Budgets } from './budgets';

const url = '/api/v1/budgets';
const row = {
  threshold: 80,
  spent: '110.00',
  remaining: '-10.00',
  percent: '110.00',
  previous: '80.00',
  change: '30.00',
  status: 'EXCEEDED',
  targetId: 'tag',
  month: '2026-01',
  limit: '100.00',
  currency: 'COP',
  version: 1,
  kind: 'TAG',
};
describe('Budgets', () => {
  let http: HttpTestingController;
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [Budgets],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());
  function render(rows: (typeof row)[] = []) {
    const f = TestBed.createComponent(Budgets);
    const vm = f.componentInstance;
    f.detectChanges();
    http
      .expectOne(url + '?month=' + vm.current)
      .flush(rows.map((r) => ({ ...r, month: vm.current })));
    for (const archived of [true, false]) {
      http.expectOne('/api/v1/categories?archived=' + archived).flush(
        archived
          ? []
          : [
              { id: 'food', name: 'Comida', kind: 'EXPENSE', archived },
              { id: 'pay', kind: 'INCOME', archived },
            ],
      );
      http
        .expectOne('/api/v1/tags?archived=' + archived)
        .flush([{ id: archived ? 'old' : 'tag', name: archived ? 'Anterior' : 'Viaje', archived }]);
    }
    f.detectChanges();
    return { f, vm, el: f.nativeElement as HTMLElement };
  }
  function put() {
    http.expectOne('/api/v1/auth/csrf').flush({ token: 'sample' });
    const req = http.expectOne({ method: 'PUT', url });
    expect(req.request.headers.get('X-CSRF-TOKEN')).toBe('sample');
    return req;
  }
  it('returns focus to an invalid month before querying', () => {
    const { vm, el } = render();
    vm.filter = '';
    vm.load();
    expect(document.activeElement).toBe(el.querySelector('[name=month]'));
    expect(document.activeElement?.getAttribute('aria-invalid')).toBe('true');
    expect(el.querySelector('#month-error')?.textContent).toContain('Elige un mes');
  });
  it('only offers active unassigned targets and rejects zero before sending', () => {
    const { vm } = render([row]);
    expect(vm.options().map((t) => t.id)).toEqual(['food']);
    vm.save();
    expect(vm.invalid()).toBe('target');
    vm.targetId = 'food';
    vm.limit = '0,00';
    vm.save();
    expect(vm.invalid()).toBe('limit');
    expect(document.activeElement?.getAttribute('aria-describedby')).toBe('budget-error');
    expect(document.querySelectorAll('[aria-describedby="budget-error"]')).toHaveLength(1);
    expect(document.activeElement?.getAttribute('name')).toBe('limit');
  });
  it('retains exact decimal values and retry keys', () => {
    const { vm } = render();
    vm.targetId = 'tag';
    vm.limit = '99999999999999999,99';
    vm.save();
    vm.save();
    const first = put();
    const key = first.request.headers.get('Idempotency-Key');
    expect(key).toBeTruthy();
    expect(first.request.body).toEqual({
      month: vm.month,
      threshold: 80,
      targetId: 'tag',
      version: 0,
      currency: 'COP',
      limit: '99999999999999999.99',
    });
    first.flush(null, { status: 503, statusText: 'Unavailable' });
    vm.save();
    const retry = put();
    expect(retry.request.headers.get('Idempotency-Key')).toBe(key);
    retry.flush({ ...row, ...retry.request.body, version: 1 });
    http
      .expectOne(url + '?month=' + vm.month)
      .flush([{ ...row, ...retry.request.body, version: 1 }]);
    expect(vm.rows()).toHaveLength(1);
    expect(vm.options().map((t) => t.id)).toEqual(['food']);
  });
  it('keeps archived limits visible and locks stale edits', () => {
    const { vm, el, f } = render([row, { ...row, targetId: 'old' }]);
    expect(el.textContent).toContain('Archivada');
    expect(el.textContent).toContain('Límite superado');
    expect(el.textContent).toContain('−$10,00 COP');
    expect(el.querySelectorAll('.edit')).toHaveLength(1);
    el.querySelector<HTMLButtonElement>('.edit')!.click();
    f.detectChanges();
    const field = el.querySelector<HTMLInputElement>('input[name="limit"]')!;
    expect(document.activeElement).toBe(field);
    expect(field.value).toBe('100,00');
    expect(field.selectionStart).toBe(0);
    expect(field.selectionEnd).toBe(field.value.length);
    field.value = '150';
    field.dispatchEvent(new Event('input'));
    vm.save();
    const req = put();
    expect(req.request.body.version).toBe(1);
    req.flush({ code: 'STALE_VERSION' }, { status: 409, statusText: 'Conflict' });
    expect(vm.conflict()).toBe(true);
    vm.save();
    expect(vm.rows()[0].limit).toBe('100.00');
  });
});
