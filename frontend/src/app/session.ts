import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of, switchMap, tap } from 'rxjs';

interface Profile {
  id: string;
  name: string;
  email: string;
  currency: string;
  timeZone: string;
}

@Injectable({ providedIn: 'root' })
export class Session {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  readonly profile = signal<Profile | null>(null);
  readonly error = signal('');
  readonly busy = signal(false);

  load() {
    return this.http.get<Profile>('/api/v1/users/me').pipe(tap((p) => this.profile.set(p)));
  }

  private send(action: string, body: unknown) {
    this.error.set('');
    this.busy.set(true);
    return this.http
      .get<{ token: string }>('/api/v1/auth/csrf')
      .pipe(
        switchMap(({ token }) =>
          this.http.post<void>('/api/v1/auth/' + action, body, {
            headers: { 'X-CSRF-TOKEN': token },
          }),
        ),
      );
  }

  login(email: string, password: string) {
    this.send('login', { email, password })
      .pipe(switchMap(() => this.load()))
      .subscribe({
        next: () => {
          this.busy.set(false);
          void this.router.navigateByUrl('/inicio', { replaceUrl: true });
        },
        error: (e) => {
          this.busy.set(false);
          this.error.set(
            e.status === 401
              ? 'Correo o contraseña incorrectos.'
              : 'No pudimos iniciar sesión. Vuelve a intentarlo.',
          );
        },
      });
  }

  logout() {
    const clear = () => {
      this.busy.set(false);
      this.profile.set(null);
      void this.router.navigateByUrl('/acceso', { replaceUrl: true });
    };
    this.send('logout', null).subscribe({
      next: clear,
      error: (e) => {
        if (e.status === 401) {
          clear();
          return;
        }
        this.busy.set(false);
        this.error.set('No se pudo cerrar la sesión. Inténtalo de nuevo.');
      },
    });
  }
}

export const requireSession: CanActivateFn = () => {
  const session = inject(Session);
  const router = inject(Router);
  return session.load().pipe(
    map(() => true),
    catchError(() => {
      session.profile.set(null);
      return of(router.parseUrl('/acceso'));
    }),
  );
};
