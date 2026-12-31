import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Appearance } from '../theme';
import { Reports, width } from './reports';

const empty = { income: '0.00', expenses: '0.00', balance: '0.00' };
const totals = { income: '200.00', expenses: '100.00', balance: '100.00' };
const response = {
  from: '2025-01',
  to: '2025-01',
  previousFrom: '2024-12',
  previousTo: '2024-12',
  current: totals,
  previous: empty,
  change: totals,
  months: [{ period: '2025-01', totals }],
  categories: [{ name: 'Comida', amount: '100.00', share: '100.00' }],
  tags: ['A', 'B'].map((name) => ({ name, amount: '100.00', share: '100.00' })),
};
describe('Reports', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [Reports],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
  });
  afterEach(() => TestBed.inject(HttpTestingController).verify());
  function render() {
    const f = TestBed.createComponent(Reports);
    const http = TestBed.inject(HttpTestingController);
    f.detectChanges();
    const request = http.expectOne((r) => r.url === '/api/v1/reports');
    return { f, vm: f.componentInstance, http, request, el: f.nativeElement as HTMLElement };
  }
  it('omits bar widths, shares and table amounts when privacy is on', () => {
    const { request, f, el } = render();
    request.flush(response);
    f.detectChanges();
    const appearance = TestBed.inject(Appearance);
    appearance.restore('a', { ...appearance.settings(), privacy: true });
    f.detectChanges();
    expect(el.querySelector('.track')).toBeNull();
    expect(el.innerHTML).not.toMatch(/\$|100[.,]00|200[.,]00/);
    expect(el.querySelector('table')?.textContent).toContain('Importe oculto');
  });
  it('shows matching bars and table values with overlapping tags', () => {
    const { request, f, el } = render();
    request.flush(response);
    f.detectChanges();
    expect(el.querySelectorAll('table')).toHaveLength(3);
    expect(el.querySelectorAll('.breakdowns table')[1].querySelectorAll('tbody tr')).toHaveLength(
      2,
    );
    expect(el.querySelector('.metrics .card:nth-child(2) strong')?.textContent).toContain(
      '$100,00 COP',
    );
    expect(el.querySelector('.spend')?.parentElement?.textContent).toContain('$100,00 COP');
    expect(el.querySelector<HTMLElement>('.spend i')?.style.width).toBe('50%');
    expect(el.querySelector<HTMLElement>('.breakdowns i')?.style.width).toBe('100%');
  });
  it('focuses and describes just the missing month', () => {
    const { request, vm, f, el } = render();
    request.flush(response);
    f.detectChanges();
    for (const field of ['from', 'to'] as const) {
      vm[field] = '';
      vm.load();
      expect(document.activeElement).toBe(el.querySelector('[name=' + field + ']'));
      expect(document.activeElement?.getAttribute('aria-describedby')).toBe('period-error');
      expect(el.querySelectorAll('[aria-invalid="true"]')).toHaveLength(1);
      expect(el.querySelectorAll('[aria-describedby="period-error"]')).toHaveLength(1);
      vm[field] = vm.today;
    }
  });
  it('rejects long or reversed periods and retries a failed query', () => {
    const { request, vm, f, http, el } = render();
    request.flush(null, { status: 503, statusText: 'Unavailable' });
    f.detectChanges();
    expect(el.textContent).toContain('Reintentar');
    vm.from = '2025-03';
    vm.to = '2025-01';
    vm.load();
    expect(vm.invalid()).toBeTruthy();
    vm.from = '2024-01';
    vm.load();
    expect(vm.invalid()).toContain('12');
    vm.from = '2025-01';
    vm.load();
    http.expectOne('/api/v1/reports?from=2025-01&to=2025-01').flush({
      ...response,
      current: empty,
      months: [{ period: '2025-01', totals: empty }],
      categories: [],
      tags: [],
    });
    f.detectChanges();
    expect(el.textContent).toContain('Sin gastos para distribuir');
    expect(el.querySelectorAll('table')).toHaveLength(1);
  });
  it('scales large values without converting money to floating point', () => {
    expect(width('0.00', 0n)).toBe('0%');
    expect(width('99999999999999999.98', 9999999999999999999n)).toBe('99.99%');
  });
});
