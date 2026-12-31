import { Component, inject } from '@angular/core';
import { Session } from './session';
import { Appearance } from './theme';
import { Icon } from './icon';

@Component({
  selector: 'cu-settings',
  imports: [Icon],
  templateUrl: './settings.html',
  styleUrl: './settings.css',
})
export class Settings {
  readonly session = inject(Session);
  readonly appearance = inject(Appearance);
  readonly values = this.appearance.settings;
  readonly themes = [
    ['SYSTEM', 'Del sistema', 'settings'],
    ['LIGHT', 'Claro', 'sun'],
    ['DARK', 'Oscuro', 'moon'],
  ] as const;
  readonly sizes = [
    ['NORMAL', 'Normal', '100 %'],
    ['LARGE', 'Grande', '125 %'],
    ['EXTRA_LARGE', 'Muy grande', '150 %'],
  ] as const;
}
