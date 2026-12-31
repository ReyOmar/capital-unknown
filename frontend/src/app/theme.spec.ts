import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Appearance } from './theme';

describe('Profile preferences', () => {
  let http: HttpTestingController;
  let appearance: Appearance;
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    appearance = TestBed.inject(Appearance);
    appearance.restore('a', appearance.settings());
  });
  afterEach(() => http.verify());
  function save() {
    http.expectOne('/api/v1/auth/csrf').flush({ token: 'csrf' });
    const req = http.expectOne('/api/v1/users/me/preferences');
    expect(req.request.method).toBe('PUT');
    expect(req.request.headers.get('X-CSRF-TOKEN')).toBe('csrf');
    return req;
  }
  it('serializes changes and ignores a late profile read', () => {
    const before = appearance.settings();
    appearance.update({ theme: 'DARK' });
    const first = save();
    appearance.update({ privacy: true });
    appearance.restore('a', before);
    expect(appearance.privacy()).toBe(true);
    first.flush({ ...first.request.body, version: 2 });
    const last = save();
    expect(last.request.body).toMatchObject({ theme: 'DARK', privacy: true, version: 2 });
    last.flush({ ...last.request.body, version: 3 });
    appearance.restore('a', before);
    expect(appearance.money('99.99')).toBe('Importe oculto');
    appearance.restore('b', before);
    expect(appearance.money('99.99')).toContain('99,99');
  });
  it('keeps privacy on and reuses the intent when a response is lost', () => {
    appearance.update({ privacy: true });
    const lost = save();
    const key = lost.request.headers.get('Idempotency-Key');
    expect(key).toBeTruthy();
    lost.flush({}, { status: 503, statusText: 'Unavailable' });
    expect(appearance.privacy()).toBe(true);
    expect(appearance.error()).toBeTruthy();
    appearance.retry();
    const retry = save();
    expect(retry.request.headers.get('Idempotency-Key')).toBe(key);
    retry.flush({ ...retry.request.body, version: 2 });
    expect(appearance.saved()).toBe(true);
  });
  it('fails closed when another session saves first', () => {
    appearance.update({ textSize: 'LARGE' });
    save().flush({}, { status: 409, statusText: 'Conflict' });
    expect(appearance.privacy()).toBe(true);
    expect(appearance.conflict()).toBe(true);
  });
});
