import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Exchange } from './exchange';

const url = '/api/v1/exchange';
const valid = {
  row: 2,
  fields: ['2025-01-01', 'gasto', 'Caja', 'Comida', '', '5', 'Pan', ''],
  error: null,
  duplicate: true,
};
const invalid = { ...valid, row: 3, error: 'DATE', duplicate: false };
const response = { fingerprint: 'a'.repeat(64), rows: [valid, invalid] };
describe('Exchange', () => {
  let http: HttpTestingController;
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [Exchange],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());
  function render() {
    const f = TestBed.createComponent(Exchange);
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
  function post(path: string) {
    http.expectOne('/api/v1/auth/csrf').flush({ token: 'token' });
    const req = http.expectOne(url + path);
    expect(req.request.headers.get('X-CSRF-TOKEN')).toBe('token');
    return req;
  }
  async function review() {
    const ctx = render();
    await ctx.vm.read(new File(['data'], 'test.csv'));
    const req = post('/preview');
    expect(req.request.body).toEqual({ csv: 'data' });
    req.flush(response);
    ctx.f.detectChanges();
    return ctx;
  }
  it('shows warnings without auto-selecting, blocks invalid rows and cancels without posting', async () => {
    const { vm, el } = await review();
    expect(el.textContent).toContain('Posible duplicado');
    expect(el.textContent).toContain('AAAA-MM-DD');
    const inputs = el.querySelectorAll<HTMLInputElement>('input[type=checkbox]');
    expect(inputs[0].checked).toBe(false);
    expect(inputs[1].disabled).toBe(true);
    vm.toggle(invalid);
    expect(vm.selected.size).toBe(0);
    vm.cancel();
    expect(vm.preview()).toBeNull();
  });
  it('sends only the explicit selection and retains its key for retries', async () => {
    const { vm } = await review();
    vm.toggle(valid);
    vm.open(false);
    expect(vm.duplicates()).toBe(1);
    vm.confirm();
    vm.confirm();
    const req = post('/import');
    expect(req.request.body).toEqual({
      csv: 'data',
      fingerprint: response.fingerprint,
      selected: [2],
    });
    const key = req.request.headers.get('Idempotency-Key');
    expect(key).toBeTruthy();
    req.flush({}, { status: 503, statusText: 'Unavailable' });
    vm.confirm();
    const retry = post('/import');
    expect(retry.request.headers.get('Idempotency-Key')).toBe(key);
    retry.flush({ imported: 1 });
    expect(vm.preview()).toBeNull();
    expect(vm.message()).toContain('importados: 1');
  });
  it('requires another selection when warnings change', async () => {
    const { vm } = await review();
    vm.toggle(valid);
    vm.open(false);
    vm.confirm();
    post('/import').flush({}, { status: 409, statusText: 'Conflict' });
    post('/preview').flush(response);
    expect(vm.selected.size).toBe(0);
    expect(vm.message()).toContain('cambiaron');
  });
  it('warns before exporting and rejects large files locally', async () => {
    const { vm, el } = render();
    await vm.read(new File(['x'.repeat(32769)], 'data.csv'));
    expect(vm.error()).toContain('32 KiB');
    vm.open(true);
    expect(el.querySelector('dialog')?.textContent).toContain('importes');
    http.expectNone(url + '/export');
  });
});
