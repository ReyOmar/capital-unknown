import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, computed, effect, signal, inject, DestroyRef } from '@angular/core';
import { switchMap, Subscription } from 'rxjs';
import { cop } from './accounts/account-api';

export interface Preferences {
  theme: 'SYSTEM' | 'LIGHT' | 'DARK';
  textSize: 'NORMAL' | 'LARGE' | 'EXTRA_LARGE';
  contrast: boolean;
  reducedMotion: boolean;
  privacy: boolean;
  version: number;
}

const defaults: Preferences = {
  theme: 'SYSTEM',
  textSize: 'NORMAL',
  contrast: false,
  reducedMotion: false,
  privacy: false,
  version: 1,
};

@Injectable({ providedIn: 'root' })
export class Appearance {
  private readonly http = inject(HttpClient);
  private readonly media = window.matchMedia?.('(prefers-color-scheme: dark)');
  private readonly systemDark = signal(this.media?.matches ?? false);
  private readonly current = signal(defaults);
  readonly settings = this.current.asReadonly();
  readonly privacy = computed(() => this.settings().privacy);
  readonly money = (amount: string) => (this.privacy() ? 'Importe oculto' : cop(amount));
  readonly dark = computed(
    () =>
      this.settings().theme === 'DARK' || (this.settings().theme === 'SYSTEM' && this.systemDark()),
  );
  readonly saving = signal(false);
  readonly saved = signal(false);
  readonly error = signal('');
  readonly conflict = signal(false);
  private owner?: string;
  private pending?: { value: Preferences; key: string };
  private request?: Subscription;

  constructor() {
    const sync = () => this.systemDark.set(!!this.media?.matches);
    this.media?.addEventListener('change', sync);
    inject(DestroyRef).onDestroy(() => {
      this.media?.removeEventListener('change', sync);
      this.request?.unsubscribe();
    });
    effect(() => {
      const root = document.documentElement;
      root.dataset['theme'] = this.dark() ? 'dark' : 'light';
      root.dataset['size'] = this.settings().textSize;
      root.toggleAttribute('data-contrast', this.settings().contrast);
      root.toggleAttribute('data-reduce-motion', this.settings().reducedMotion);
    });
  }

  reset() {
    this.request?.unsubscribe();
    this.owner = undefined;
    this.pending = undefined;
    this.saving.set(false);
    this.saved.set(false);
    this.error.set('');
    this.conflict.set(false);
    this.current.set(defaults);
  }

  restore(owner: string, preferences: Preferences) {
    if (this.owner !== owner) this.reset();
    else if (this.pending || preferences.version < this.settings().version) return;
    this.owner = owner;
    this.current.set(preferences);
  }

  update(change: Partial<Omit<Preferences, 'version'>>) {
    if (this.conflict()) return;
    this.saved.set(false);
    this.current.update((value) => ({ ...value, ...change }));
    if (!this.pending) this.save();
  }

  private save() {
    this.pending = { key: crypto.randomUUID(), value: this.settings() };
    this.retry();
  }

  retry() {
    const pending = this.pending;
    if (!pending || this.saving() || this.conflict()) return;
    this.saving.set(true);
    this.error.set('');
    this.request = this.http
      .get<{ token: string }>('/api/v1/auth/csrf')
      .pipe(
        switchMap(({ token }) =>
          this.http.put<Preferences>('/api/v1/users/me/preferences', pending.value, {
            headers: { 'X-CSRF-TOKEN': token, 'Idempotency-Key': pending.key },
          }),
        ),
      )
      .subscribe({
        next: (saved) => {
          this.pending = undefined;
          this.saving.set(false);
          if (this.settings() === pending.value) {
            this.current.set(saved);
            this.saved.set(true);
          } else {
            // Serialize rapid changes against the version acknowledged by the server.
            this.current.update((value) => ({ ...value, version: saved.version }));
            this.save();
          }
        },
        error: (e: HttpErrorResponse) => {
          this.saving.set(false);
          if (e.status === 409 || e.status === 401) {
            this.conflict.set(true);
            this.current.update((value) => ({ ...value, privacy: true }));
            this.error.set(
              'El perfil cambió o la sesión terminó. Recarga la página para consultar las preferencias guardadas.',
            );
          } else {
            this.error.set(
              'Los cambios solo se aplicaron en esta página. Reintenta antes de recargar o salir.',
            );
          }
        },
      });
  }
}
