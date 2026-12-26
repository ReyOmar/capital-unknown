import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Catalog } from './catalog';

const tag = { id: 'one', name: 'Viaje', icon: 'T', color: '#123456', archived: false, version: 1 };
const categories = [
  { ...tag, name: 'Salario', kind: 'INCOME' },
  { ...tag, id: 'two', name: 'Salud', kind: 'EXPENSE' },
];
describe('Catalog', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [Catalog],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
  });
  afterEach(() => TestBed.inject(HttpTestingController).verify());

  function render() {
    const f = TestBed.createComponent(Catalog);
    const el = f.nativeElement as HTMLElement;
    const http = TestBed.inject(HttpTestingController);
    const flush = (path: string, rows: unknown[]) => {
      http.expectOne('/api/v1/' + path).flush(rows);
      f.detectChanges();
    };
    flush('categories?archived=false', categories);
    const dialog = el.querySelector('dialog')!;
    dialog.showModal ??= () => {
      dialog.open = true;
    };
    dialog.close ??= () => {
      dialog.open = false;
    };
    const click = (text: string) => {
      const button = [...el.querySelectorAll('button')].find((b) => b.textContent?.includes(text));
      expect(button).toBeTruthy();
      button!.click();
      f.detectChanges();
    };
    const input = (id: string, value: string) => {
      const field = el.querySelector<HTMLInputElement>('#label-' + id)!;
      field.value = value;
      field.dispatchEvent(new Event('input'));
      f.detectChanges();
    };
    function request(path: string) {
      http.expectOne('/api/v1/auth/csrf').flush({ token: 'test' });
      return http.expectOne('/api/v1/' + path);
    }
    return { f, el, http, flush, click, input, request };
  }

  it('separates expense and income categories and creates in the selected group', () => {
    const { el, click, input, request, flush } = render();
    expect(el.querySelector('li h2')?.textContent).toBe('Salud');
    click('Ingresos');
    flush('categories?archived=false', categories);
    expect(el.querySelector('li h2')?.textContent).toBe('Salario');
    click('Nueva categoría');
    input('name', 'Bonos');
    click('Crear');
    const req = request('categories');
    expect(req.request.body.kind).toBe('INCOME');
    expect(req.request.headers.get('X-CSRF-TOKEN')).toBe('test');
    req.flush({ ...tag, kind: 'INCOME' });
    flush('categories?archived=false', categories);
  });

  it('focuses invalid fields and retries the same tag without changing its key', () => {
    const { el, f, click, input, request, flush } = render();
    click('Etiquetas');
    flush('tags?archived=false', []);
    click('Nueva etiqueta');
    click('Crear');
    expect(document.activeElement?.id).toBe('label-name');
    input('name', 'Viaje');
    input('color', 'red');
    click('Crear');
    expect(document.activeElement?.id).toBe('label-color');
    input('color', '#123456');
    input('icon', 'T');
    click('Crear');
    const first = request('tags');
    expect(first.request.body).toEqual({ name: 'Viaje', color: '#123456', icon: 'T' });
    first.flush({}, { status: 503, statusText: 'Unavailable' });
    f.detectChanges();
    click('Crear');
    const next = request('tags');
    expect(next.request.headers.get('Idempotency-Key')).toBeTruthy();
    expect(next.request.headers.get('Idempotency-Key')).toBe(
      first.request.headers.get('Idempotency-Key'),
    );
    next.flush(tag);
    flush('tags?archived=false', [tag]);
    expect(el.querySelector('li h2')?.textContent).toBe('Viaje');
  });

  it('reloads after an edit conflict and requires confirmation before archiving', () => {
    const { f, el, click, input, request, flush } = render();
    click('Etiquetas');
    flush('tags?archived=false', [tag]);
    click('Editar');
    input('name', 'Otro');
    click('Guardar cambios');
    const req = request('tags/one');
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body.version).toBe(1);
    req.flush({}, { status: 409, statusText: 'Conflict' });
    f.detectChanges();
    click('Recargar lista');
    flush('tags?archived=false', [tag]);
    click('Archivar');
    click('Cancelar');
    click('Archivar');
    click('Confirmar archivo');
    const archive = request('tags/one');
    expect(archive.request.body.archived).toBe(true);
    archive.flush({ ...tag, archived: true });
    flush('tags?archived=false', []);
    el.querySelector<HTMLInputElement>('.switch input')!.click();
    flush('tags?archived=true', [{ ...tag, archived: true }]);
    expect(el.querySelector('li button')).toBeNull();
  });
});
