import type { Routes } from '@angular/router';
import { sections } from './sections';
import { Page } from './page';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'inicio' },
  ...sections.map((section) => ({
    path: section.path,
    title: section.title + ' · Capital Unknown',
    component: Page,
    data: { section },
  })),
  { path: '**', redirectTo: 'inicio' },
];
