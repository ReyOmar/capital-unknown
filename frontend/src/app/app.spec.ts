import { HttpClient } from '@angular/common/http';
import { MovementApi } from './movements/movement-api';
import { CatalogApi } from './catalog/catalog-api';
import { AccountApi } from './accounts/account-api';
import { Session } from './session';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { App } from './app';
import { routes } from './app.routes';
import { sections } from './sections';

describe('Application shell', () => {
  beforeEach(() => {
    vi.spyOn(window, 'scrollTo').mockImplementation(() => {});
    localStorage.removeItem('cu-theme');
    TestBed.configureTestingModule({
      imports: [App],
      providers: [
        provideRouter(routes),
        {
          provide: HttpClient,
          useValue: {
            get: (url: string) =>
              of(
                url === '/api/v1/reports' || url === '/api/v1/goals'
                  ? null
                  : url === '/api/v1/budgets' || url === '/api/v1/recurring'
                    ? []
                    : { accounts: [] },
              ),
          },
        },
        {
          provide: MovementApi,
          useValue: {
            choices: () => of({ accounts: [], categories: [], tags: [] }),
            list: () => of({ items: [], page: 0, size: 10, total: 0 }),
          },
        },
        { provide: CatalogApi, useValue: { list: () => of([]) } },
        { provide: AccountApi, useValue: { list: () => of([]) } },
        {
          provide: Session,
          useValue: { load: () => of({}), profile: () => ({}), busy: () => false, error: () => '' },
        },
      ],
    });
  });
  afterEach(() => {
    localStorage.removeItem('cu-theme');
    vi.restoreAllMocks();
    delete document.documentElement.dataset['theme'];
  });

  async function render(path: string) {
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    const router = TestBed.inject(Router);
    await router.navigateByUrl(path);
    await fixture.whenStable();
    return { fixture, router, el: fixture.nativeElement as HTMLElement };
  }

  it('marks the current link and gives each page a unique heading and title', async () => {
    const { router, fixture, el } = await render('/');
    for (const section of sections) {
      await router.navigateByUrl('/' + section.path);
      await fixture.whenStable();
      expect(el.querySelectorAll('h1')).toHaveLength(1);
      expect(el.querySelector('h1')?.textContent).toBe(section.title);
      expect(document.title).toBe(section.title + ' · Capital Unknown');
      expect(el.querySelector('nav [aria-current="page"]')?.textContent?.trim()).toBe(
        section.title,
      );
    }
  });

  it('redirects unknown locations to the start page and provides a skip target', async () => {
    const { router, el } = await render('/unknown');
    expect(router.url).toBe('/inicio');
    const link = el.querySelector('a.skip') as HTMLAnchorElement;
    expect(el.querySelector(link.hash)?.tagName).toBe('MAIN');
  });

  it('loads and changes the browser appearance preference', async () => {
    localStorage.setItem('cu-theme', 'dark');
    const { fixture, el } = await render('/configuracion');
    expect(document.documentElement.dataset['theme']).toBe('dark');
    el.querySelectorAll('input')[1].click();
    await fixture.whenStable();
    expect(document.documentElement.dataset['theme']).toBe('light');
    expect(localStorage.getItem('cu-theme')).toBe('light');
  });

  it('navigates all guide steps and dismisses the dialog', async () => {
    const { fixture, el } = await render('/');
    el.querySelector<HTMLButtonElement>('.hero button')!.click();
    await fixture.whenStable();
    for (const topic of ['Cuentas', 'Movimientos', 'Presupuestos']) {
      expect(document.querySelector('.guide h3')?.textContent).toBe(topic);
      document.querySelector<HTMLButtonElement>('.guide .primary')!.click();
      await fixture.whenStable();
    }
    expect(document.querySelector('.guide')).toBeNull();
  });
});
