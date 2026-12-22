import { Injectable, computed, effect, signal, inject, DestroyRef } from '@angular/core';

export type Theme = 'system' | 'light' | 'dark';

@Injectable({ providedIn: 'root' })
export class Appearance {
  private readonly media = window.matchMedia?.('(prefers-color-scheme: dark)');
  private readonly systemDark = signal(this.media?.matches ?? false);
  readonly choice = signal<Theme>(this.read());
  readonly dark = computed(
    () => this.choice() === 'dark' || (this.choice() === 'system' && this.systemDark()),
  );
  constructor() {
    const sync = () => this.systemDark.set(!!this.media?.matches);
    this.media?.addEventListener('change', sync);
    inject(DestroyRef).onDestroy(() => this.media?.removeEventListener('change', sync));
    effect(() => {
      const dark = this.dark();
      document.documentElement.dataset['theme'] = dark ? 'dark' : 'light';
    });
  }
  select(value: Theme) {
    this.choice.set(value);
    try {
      localStorage.setItem('cu-theme', value);
    } catch {
      /* Session-only fallback. */
    }
  }
  private read(): Theme {
    try {
      const mode = localStorage.getItem('cu-theme');
      if (mode === 'dark' || mode === 'light') return mode;
    } catch {
      // Storage can be unavailable when browser privacy settings restrict access.
    }
    return 'system';
  }
}
