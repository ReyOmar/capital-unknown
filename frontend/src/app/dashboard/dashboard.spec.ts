import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Appearance } from '../theme';
import { Dashboard } from './dashboard';

const url = '/api/v1/dashboard';
const data = {
  month: '2026-01',
  currency: 'COP',
  netWorth: '100000000000000000.01',
  available: '-30.00',
  reserved: '30.00',
  income: '0.00',
  expenses: '30.00',
  balance: '-30.00',
  accounts: [{ id: '1', name: 'Visa', archived: true, balance: '-40.00', kind: 'CREDIT_CARD' }],
  recent: [],
};
describe('Dashboard', () => {
  beforeEach(() =>
    TestBed.configureTestingModule({
      imports: [Dashboard],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }),
  );
  afterEach(() => TestBed.inject(HttpTestingController).verify());
  function render() {
    const f = TestBed.createComponent(Dashboard);
    const http = TestBed.inject(HttpTestingController);
    f.detectChanges();
    return { f, http, el: f.nativeElement as HTMLElement };
  }
  it('shows loading and retries errors without replacing failed totals with zero', () => {
    const { f, http, el } = render();
    expect(el.querySelector('[role=status]')).toBeTruthy();
    http.expectOne(url).flush(null, { status: 503, statusText: 'Unavailable' });
    f.detectChanges();
    expect(el.querySelector('[role=alert]')).toBeTruthy();
    expect(el.textContent).not.toContain('COP');
    el.querySelector('button')!.click();
    http.expectOne(url).flush(data);
    f.detectChanges();
    expect(el.textContent).toContain('Sin ingresos');
    expect(el.textContent).not.toContain('%');
    expect(el.textContent).toContain('−$30,00 COP');
    expect(el.textContent).toContain('$100.000.000.000.000.000,01 COP');
    expect(el.textContent).toContain('Archivada');
    expect(el.textContent).toContain('enero de 2026');
    expect(el.querySelector('a.primary')).toBeTruthy();
  });
  it('removes balances, recent amounts and rates from the rendered and accessible content', () => {
    const appearance = TestBed.inject(Appearance);
    appearance.restore('a', { ...appearance.settings(), privacy: true });
    const { f, http, el } = render();
    http.expectOne(url).flush({
      ...data,
      savingsRate: '73.39',
      recent: [
        {
          id: 'r',
          description: 'Pago de $12.345,67',
          effectiveDate: '2026-01-03',
          source: 'Caja',
          amount: '12345.67',
          kind: 'INCOME',
        },
      ],
    });
    f.detectChanges();
    expect(el.textContent).toContain('Importe oculto');
    expect(el.innerHTML).not.toMatch(/\$|73[.,]39|345[.,]67|40[.,]00|30[.,]00/);
    expect(el.querySelector('a.primary')).toBeNull();
  });
  it('renders exact rates and transfer routes without an income sign', () => {
    const { f, http, el } = render();
    http.expectOne(url).flush({
      ...data,
      income: '100.00',
      balance: '70.00',
      savingsRate: '70.00',
      recent: [
        {
          id: 'a',
          kind: 'TRANSFER',
          description: 'Pago',
          source: 'Caja',
          destination: 'Visa',
          amount: '10.00',
          effectiveDate: '2026-01-20',
        },
      ],
    });
    f.detectChanges();
    expect(el.textContent).toContain('70,00 %');
    expect(el.querySelector('.lists li p')?.textContent).toMatch(/Caja\s+→\s+Visa/);
    expect(el.textContent).not.toContain('+$10');
    expect(el.textContent).toContain('20/01/2026');
  });
});
