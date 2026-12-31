import { Dashboard } from './dashboard/dashboard';
import { Component, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { map } from 'rxjs';
import { Dialog } from '@angular/cdk/dialog';
import { Icon } from './icon';
import { Guide } from './guide';
import { Settings } from './settings';
import { Section, steps } from './sections';

@Component({
  imports: [Icon, RouterLink, Dashboard, Settings],
  templateUrl: './page.html',
})
export class Page {
  readonly section = toSignal(
    inject(ActivatedRoute).data.pipe(map((d) => d['section'] as Section)),
    { requireSync: true },
  );
  readonly steps = steps;
  private readonly dialog = inject(Dialog);
  readonly date = new Intl.DateTimeFormat('es-CO', {
    dateStyle: 'full',
    timeZone: 'America/Bogota',
  }).format(new Date());
  openGuide() {
    this.dialog.open(Guide, { ariaLabelledBy: 'guide-title', width: '30rem', maxWidth: '94vw' });
  }
}
