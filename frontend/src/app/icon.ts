import { Component, input } from '@angular/core';

const paths = {
  tag: 'M3 3h9l9 9-9 9-9-9Z M8 7a1 1 0 1 0 0 2 1 1 0 0 0 0-2',
  home: 'M3 10 12 3l9 7v10a1 1 0 0 1-1 1h-5v-7H9v7H4a1 1 0 0 1-1-1Z',
  moves: 'M3 7h17l-4-4m5 14H4l4 4',
  wallet: 'M20 8V6H5a2 2 0 0 1 0-4h12v4M3 4v15a2 2 0 0 0 2 2h15V8M21 11h-5a2 2 0 0 0 0 5h5Z',
  pie: 'M10 3a9 9 0 1 0 11 11H10ZM14 2v8h8a9 9 0 0 0-8-8Z',
  goal: 'M21 12a9 9 0 1 1-9-9m5 9a5 5 0 1 1-5-5m0 5 6-6m0 0V3l3-2v3h2l-2 2Z',
  repeat: 'M3 11a9 9 0 0 1 16-5l2 2m0-5v5h-5m5 5a9 9 0 0 1-16 5l-2-2m0 5v-5h5',
  chart: 'M4 20V10m8 10V4m8 16v-7',
  settings:
    'M4 7h3m5 0h8M7 7a2.5 2.5 0 1 0 5 0 2.5 2.5 0 1 0-5 0M4 17h9m5 0h2m-7 0a2.5 2.5 0 1 0 5 0 2.5 2.5 0 1 0-5 0',
  menu: 'M3 6h18M3 12h18M3 18h18',
  close: 'M6 6l12 12M6 18 18 6',
  arrow: 'M4 12h16m-6-6 6 6-6 6',
  next: 'M9 5l7 7-7 7',
  moon: 'M20.7 14A9 9 0 0 1 10 3a9 9 0 1 0 10.7 11Z',
  sun: 'M17 12a5 5 0 1 1-10 0 5 5 0 1 1 10 0M12 1v2m0 18v2M1 12h2m18 0h2M4 4l2 2m12 12 2 2M4 20l2-2M18 6l2-2',
  calendar: 'M4 5h16v16H4ZM8 3v4m8-4v4M4 10h16',
  book: 'M12 6c-3-2-6-2-10-1v14c4-1 7-1 10 1 3-2 6-2 10-1V5c-4-1-7-1-10 1v14',
};
export type IconName = keyof typeof paths;

@Component({
  selector: 'cu-icon',
  host: { 'aria-hidden': 'true' },
  template: `<svg
    viewBox="0 0 24 24"
    width="22"
    height="22"
    fill="none"
    stroke="currentColor"
    stroke-width="1.85"
    stroke-linejoin="round"
    stroke-linecap="round"
  >
    <path [attr.d]="paths[name()]" />
  </svg>`,
})
export class Icon {
  readonly paths = paths;
  readonly name = input.required<IconName>();
}
