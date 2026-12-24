import { Login } from './login';
import { requireSession } from './session';
import type { Routes } from '@angular/router';
import { sections } from './sections';
import { Page } from './page';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'inicio' },
  { path: 'acceso', title: 'Acceso · Capital Unknown', component: Login },
  ...sections.map((section) => ({
    path: section.path,
    title: section.title + ' · Capital Unknown',
    component: Page,
    canActivate: [requireSession],
    data: { section },
  })),
  { path: '**', redirectTo: 'inicio' },
];
