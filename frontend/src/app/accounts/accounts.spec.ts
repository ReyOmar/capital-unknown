import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Accounts } from './accounts';
import { Account, cop, magnitude } from './account-api';

const url = '/api/v1/accounts';
const row: Account = {
  id: 'one',
  name: 'Viajes',
  kind: 'SAVINGS',
  currency: 'COP',
  archived: false,
  version: 1,
  signedOpening: '100.00',
  balance: '100.00',
  createdAt: '2026-01-02T02:00:00Z',
};

describe('Accounts', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [Accounts],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
  });
  afterEach(() => TestBed.inject(HttpTestingController).verify());

  function render(rows: Account[] = []) {
    const f = TestBed.createComponent(Accounts);
    const el = f.nativeElement as HTMLElement;
    const http = TestBed.inject(HttpTestingController);
    f.detectChanges();
    const dialog = el.querySelector('dialog')!;
    // DOM test environments may omit native dialog methods.
    dialog.showModal ??= () => {
      dialog.open = true;
    };
    dialog.close ??= () => {
      dialog.open = false;
    };
    http.expectOne(url + '?archived=false').flush(rows);
    f.detectChanges();
    const click = (text: string) => {
      const button = [...el.querySelectorAll('button')].find((b) =>
        b.textContent?.trim().includes(text),
      );
      expect(button).toBeTruthy();
      button!.click();
      f.detectChanges();
    };
    const input = (id: string, value: string) => {
      const field = el.querySelector<HTMLInputElement>('#' + id)!;
      field.value = value;
      field.dispatchEvent(new Event('input'));
    };
    const send = (id = '') => {
      http.expectOne('/api/v1/auth/csrf').flush({ token: 'fresh' });
      const req = http.expectOne(url + id);
      expect(req.request.headers.get('X-CSRF-TOKEN')).toBe('fresh');
      expect(req.request.method).toBe(id ? 'PATCH' : 'POST');
      return req;
    };
    return { http, click, el, dialog, input, send, refresh: () => f.detectChanges() };
  }

  it('keeps exact COP amounts and rejects ambiguous formats', () => {
    expect(cop('99999999999999999.99')).toBe('$99.999.999.999.999.999,99 COP');
    expect(cop('-40.00')).toBe('−$40,00 COP');
    expect(magnitude('0')).toBe('0.00');
    expect(magnitude('12,3')).toBe('12.30');
    for (const input of ['', '-1', '1e3', '1.000', '2,222', '1.000,00', '100000000000000000'])
      expect(magnitude(input)).toBeNull();
  });

  it('focuses the first invalid field without sending the form', () => {
    const { click, el, input } = render();
    click('Nueva cuenta');
    click('Crear cuenta');
    expect(document.activeElement?.id).toBe('account-name');
    expect(el.querySelector('#name-error')?.textContent).toContain('nombre');
    input('account-name', 'Caja');
    input('opening', '-3');
    click('Crear cuenta');
    expect(document.activeElement?.id).toBe('opening');
    expect(document.activeElement?.getAttribute('aria-describedby')).toContain('amount-error');
  });

  it('reuses the intent on retry and refreshes the list after confirmation', () => {
    const { http, click, el, input, send, refresh } = render();
    click('Nueva cuenta');
    input('account-name', ' Viajes ');
    input('opening', '100,0');
    click('Crear cuenta');
    const first = send();
    expect(first.request.body).toEqual({
      name: 'Viajes',
      currency: 'COP',
      kind: 'CASH',
      opening: '100.00',
    });
    first.flush({}, { status: 503, statusText: 'Unavailable' });
    refresh();
    click('Crear cuenta');
    const retry = send();
    expect(retry.request.headers.get('Idempotency-Key')).toBeTruthy();
    expect(retry.request.headers.get('Idempotency-Key')).toBe(
      first.request.headers.get('Idempotency-Key'),
    );
    retry.flush(row);
    http.expectOne(url + '?archived=false').flush([row]);
    refresh();
    expect(el.querySelector('.balance')?.textContent).toContain('$100,00 COP');
  });

  it('sends only editable fields and reloads after a conflict', () => {
    const { http, click, el, input, send, refresh } = render([row]);
    click('Editar');
    input('account-name', 'Nuevo');
    click('Guardar cambios');
    const req = send('/one');
    expect(req.request.body).toEqual({ name: 'Nuevo', archived: false, version: 1 });
    req.flush({ code: 'STALE_VERSION' }, { status: 409, statusText: 'Conflict' });
    refresh();
    click('Recargar cuentas');
    http.expectOne(url + '?archived=false').flush([{ ...row, name: 'Otro' }]);
    refresh();
    expect(el.querySelector('li h2')?.textContent).toBe('Otro');
  });

  it('allows Escape unless a write is pending', () => {
    const { click, dialog, send, refresh } = render([row]);
    const escape = () => dialog.dispatchEvent(new Event('cancel', { cancelable: true }));
    click('Archivar');
    expect(escape()).toBe(true);
    click('Confirmar archivo');
    expect(escape()).toBe(false);
    send('/one').flush({}, { status: 503, statusText: 'Unavailable' });
    refresh();
    expect(escape()).toBe(true);
  });

  it('distinguishes a failed query from an empty list and retries the same filter', () => {
    const { click, el, http, refresh } = render([row]);
    click('Archivadas');
    http.expectOne(url + '?archived=true').flush({}, { status: 503, statusText: 'Unavailable' });
    refresh();
    expect(el.textContent).toContain('No pudimos consultar');
    expect(el.querySelector('.empty')).toBeNull();
    click('Reintentar');
    http.expectOne(url + '?archived=true').flush([]);
    refresh();
    expect(el.textContent).toContain('No tienes cuentas archivadas');
  });

  it('requires confirmation and shows archived accounts read-only', () => {
    const { http, click, el, send, refresh, dialog } = render([row]);
    click('Archivar');
    click('Cancelar');
    expect(dialog.open).toBe(false);
    click('Archivar');
    click('Confirmar archivo');
    const req = send('/one');
    expect(req.request.body).toEqual({ name: 'Viajes', archived: true, version: 1 });
    const archived = { ...row, archived: true, version: 2 };
    req.flush(archived);
    http.expectOne(url + '?archived=false').flush([]);
    refresh();
    click('Archivadas');
    http.expectOne(url + '?archived=true').flush([archived]);
    refresh();
    expect(el.querySelector('li')?.textContent).toContain('Viajes');
    expect(el.querySelector('li button')).toBeNull();
  });
});
