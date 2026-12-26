import { Session } from './session';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterOutlet } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Dialog, DialogModule } from '@angular/cdk/dialog';
import { Navigation } from './navigation';
import { Icon } from './icon';
import { Appearance } from './theme';

@Component({
  selector: 'app-root',
  imports: [RouterLink, RouterOutlet, Navigation, Icon, DialogModule],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  readonly session = inject(Session);
  readonly theme = inject(Appearance);
  readonly menuOpen = signal(false);
  private readonly dialog = inject(Dialog);
  constructor() {
    const router = inject(Router);
    router.events.pipe(takeUntilDestroyed()).subscribe((event) => {
      if (event instanceof NavigationEnd && event.id > 1) {
        window.scrollTo(0, 0);
        document.getElementById('contenido')?.focus({ preventScroll: true });
      }
    });
    const desktop = window.matchMedia?.('(min-width: 60rem)');
    const close = () => {
      if (desktop?.matches) this.dialog.getDialogById('mobile-menu')?.close();
    };
    desktop?.addEventListener('change', close);
    inject(DestroyRef).onDestroy(() => desktop?.removeEventListener('change', close));
  }
  openMenu() {
    const ref = this.dialog.open(Navigation, {
      id: 'mobile-menu',
      ariaLabel: 'Menú principal',
      panelClass: 'drawer',
      maxWidth: '100vw',
      width: '21rem',
    });
    this.menuOpen.set(true);
    ref.closed.subscribe(() => this.menuOpen.set(false));
  }
}
