import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Goals } from './goals';

const url = '/api/v1/goals';
const goal = {
  id: 'a',
  name: 'Viaje',
  description: '',
  target: '60.00',
  reserved: '30.00',
  progress: '50.00',
  status: 'ACTIVE' as const,
};
describe('Goals', () => {
  let http: HttpTestingController;
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [Goals],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());
  function render() {
    const f = TestBed.createComponent(Goals);
    f.detectChanges();
    http.expectOne(url).flush({ available: '70.00', reserved: '30.00', items: [goal] });
    f.detectChanges();
    const el = f.nativeElement as HTMLElement;
    const dialog = el.querySelector('dialog')!;
    dialog.showModal ??= () => {
      dialog.open = true;
    };
    dialog.close ??= () => {
      dialog.open = false;
    };
    return { vm: f.componentInstance, f, el };
  }
  it('shows progress, omits an unavailable projection and focuses an invalid withdrawal', () => {
    const { vm, el } = render();
    expect(el.textContent).toContain('50,00 %');
    expect(el.textContent).not.toContain('Ahorro mensual estimado');
    vm.open('WITHDRAW', goal);
    vm.amount = '31';
    vm.save();
    http.expectOne('/api/v1/auth/csrf').flush({ token: 'token' });
    const req = http.expectOne(url + '/a/entries');
    expect(req.request.body).toEqual({ currency: 'COP', kind: 'WITHDRAW', amount: '31.00' });
    expect(req.request.headers.get('X-CSRF-TOKEN')).toBe('token');
    req.flush({ code: 'INSUFFICIENT_RESERVED' }, { status: 422, statusText: 'Invalid' });
    expect(vm.invalid()).toBe('goal-amount');
    expect(vm.error()).toContain('supera la reserva');
  });
  it('retains the key after a lost response and reloads confirmed balances', () => {
    const { vm } = render();
    vm.open('CREATE');
    vm.save();
    expect(vm.invalid()).toBe('goal-name');
    vm.name = 'Fondo';
    vm.amount = '10,25';
    vm.save();
    http.expectOne('/api/v1/auth/csrf').flush({ token: 'token' });
    const req = http.expectOne(url);
    const key = req.request.headers.get('Idempotency-Key');
    expect(key).toBeTruthy();
    expect(req.request.body.target).toBe('10.25');
    req.flush(null, { status: 503, statusText: 'Unavailable' });
    vm.save();
    http.expectOne('/api/v1/auth/csrf').flush({ token: 'token' });
    const retry = http.expectOne(url);
    expect(retry.request.headers.get('Idempotency-Key')).toBe(key);
    retry.flush({ id: 'b' });
    http.expectOne(url).flush({ available: '70.00', reserved: '30.00', items: [goal] });
    expect(vm.message()).toContain('Meta creada');
  });
});
