import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Recurring } from './recurring';

const url = '/api/v1/recurring';
const item = {
  id: 'series',
  description: 'Agua',
  accountId: 'cash',
  categoryId: 'cat',
  kind: 'EXPENSE' as const,
  amount: '20.01',
  frequency: 'MONTHLY' as const,
  nextDate: '2025-01-31',
  paused: false,
  due: true,
  version: 1,
};

describe('Recurring', () => {
  let http: HttpTestingController;
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [Recurring],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());
  function flush(items: (typeof item)[]) {
    http.expectOne(url).flush(items);
    http
      .expectOne('/api/v1/accounts?archived=false')
      .flush([{ name: 'Caja', id: 'cash', kind: 'CASH' }]);
    http
      .expectOne('/api/v1/categories?archived=false')
      .flush([{ id: 'cat', name: 'Hogar', kind: 'EXPENSE' }]);
  }
  function render() {
    const f = TestBed.createComponent(Recurring);
    f.detectChanges();
    flush([item]);
    f.detectChanges();
    const el = f.nativeElement as HTMLElement;
    const dialog = el.querySelector('dialog')!;
    dialog.showModal ??= () => {
      dialog.open = true;
    };
    dialog.close ??= () => {
      dialog.open = false;
    };
    return { el, vm: f.componentInstance, f };
  }
  function write(path: string) {
    http.expectOne('/api/v1/auth/csrf').flush({ token: 'token' });
    const req = http.expectOne(url + path);
    expect(req.request.headers.get('X-CSRF-TOKEN')).toBe('token');
    return req;
  }
  it('requires explicit review, retries the same date and shows the next reminder', () => {
    const { vm, el, f } = render();
    expect(el.textContent).toContain('31/01/2025');
    vm.open(item);
    expect(el.textContent).toContain('Gasto de $20,01 COP');
    vm.save();
    vm.save();
    const req = write('/series/occurrences');
    expect(req.request.body).toEqual({ dueDate: '2025-01-31' });
    const key = req.request.headers.get('Idempotency-Key');
    expect(key).toBeTruthy();
    req.flush({}, { status: 503, statusText: 'Unavailable' });
    vm.save();
    const retry = write('/series/occurrences');
    expect(retry.request.headers.get('Idempotency-Key')).toBe(key);
    retry.flush({ id: 'posted' });
    flush([{ ...item, nextDate: '2025-02-28', due: false }]);
    f.detectChanges();
    expect(el.textContent).toContain('28/02/2025');
    expect(el.querySelector('article .primary')).toBeNull();
  });
  it('allows Escape during review and prevents cancellation only while saving', () => {
    const { vm, el } = render();
    vm.open(item);
    const cancel = () =>
      el.querySelector('dialog')!.dispatchEvent(new Event('cancel', { cancelable: true }));
    expect(cancel()).toBe(true);
    vm.busy.set(true);
    expect(cancel()).toBe(false);
  });
  it('pauses with version and hides confirmation', () => {
    const { vm, el, f } = render();
    vm.toggle(item);
    const req = write('/series/status');
    expect(req.request.body).toEqual({ version: 1, paused: true });
    req.flush(null);
    flush([{ ...item, paused: true, due: false, version: 2 }]);
    f.detectChanges();
    expect(el.textContent).toContain('Reanudar');
    expect(el.querySelector('article .primary')).toBeNull();
  });
  it('focuses missing inputs and creates without posting or losing cents', () => {
    const { vm } = render();
    vm.open();
    vm.save();
    expect(document.activeElement?.id).toBe('description');
    vm.description = 'Agua';
    vm.amount = '99999999999999999,01';
    vm.accountId = 'cash';
    vm.categoryId = 'cat';
    vm.firstDate = '2025-01-31';
    vm.save();
    const req = write('');
    expect(req.request.body.amount).toBe('99999999999999999.01');
    expect(req.request.body.frequency).toBe('MONTHLY');
    req.flush({ id: 'series' });
    flush([item]);
  });
});
