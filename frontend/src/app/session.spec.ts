import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { routes } from './app.routes';
import { Appearance } from './theme';
import { Session } from './session';
import { vi } from 'vitest';

describe('Session', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter(routes)],
    });
  });
  afterEach(() => TestBed.inject(HttpTestingController).verify());
  it('redirects private routes when the session expires', async () => {
    const router = TestBed.inject(Router);
    const navigation = router.navigateByUrl('/cuentas');
    const http = TestBed.inject(HttpTestingController);
    await vi.waitFor(() =>
      expect(
        http
          .match('/api/v1/users/me')
          .map((r) => r.flush(null, { status: 401, statusText: 'Unauthorized' })),
      ).toHaveLength(1),
    );
    await navigation;
    expect(router.url).toBe('/acceso');
  });
  it('requests fresh CSRF tokens and clears the profile on logout', async () => {
    const session = TestBed.inject(Session);
    const http = TestBed.inject(HttpTestingController);
    vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    session.login('user@example.test', 'sample');
    http.expectOne('/api/v1/auth/csrf').flush({ token: 'one' });
    const login = http.expectOne('/api/v1/auth/login');
    expect(login.request.headers.get('X-CSRF-TOKEN')).toBe('one');
    login.flush(null);
    http.expectOne('/api/v1/users/me').flush({
      id: 'owner',
      name: 'Demo',
      preferences: { ...TestBed.inject(Appearance).settings(), privacy: true },
    });
    expect(TestBed.inject(Appearance).privacy()).toBe(true);
    expect(session.profile()?.name).toBe('Demo');
    session.logout();
    http.expectOne('/api/v1/auth/csrf').flush({ token: 'two' });
    const logout = http.expectOne('/api/v1/auth/logout');
    expect(logout.request.headers.get('X-CSRF-TOKEN')).toBe('two');
    logout.flush(null);
    expect(session.profile()).toBeNull();
    expect(TestBed.inject(Appearance).privacy()).toBe(true);
    await Promise.resolve();
    expect(TestBed.inject(Appearance).privacy()).toBe(false);
  });
});
