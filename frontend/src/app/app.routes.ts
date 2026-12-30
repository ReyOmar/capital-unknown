import { Login } from './login';
import { requireSession } from './session';
import type { Routes } from '@angular/router';
import { sections } from './sections';
import { Page } from './page';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'inicio' },
  { path: 'acceso', title: 'Acceso · Capital Unknown', component: Login },
  {
    path: 'movimientos/csv',
    title: 'Intercambio CSV · Capital Unknown',
    canActivate: [requireSession],
    loadComponent: () => import('./exchange/exchange').then((m) => m.Exchange),
  },
  ...sections.map((section) => ({
    path: section.path,
    title: section.title + ' · Capital Unknown',
    ...(section.path === 'recurrentes'
      ? { loadComponent: () => import('./recurring/recurring').then((m) => m.Recurring) }
      : section.path === 'metas'
        ? { loadComponent: () => import('./goals/goals').then((m) => m.Goals) }
        : section.path === 'presupuestos'
          ? { loadComponent: () => import('./budgets/budgets').then((m) => m.Budgets) }
          : section.path === 'informes'
            ? { loadComponent: () => import('./reports/reports').then((m) => m.Reports) }
            : section.path === 'movimientos'
              ? { loadComponent: () => import('./movements/movements').then((m) => m.Movements) }
              : section.path === 'cuentas'
                ? { loadComponent: () => import('./accounts/accounts').then((m) => m.Accounts) }
                : section.path === 'clasificaciones'
                  ? { loadComponent: () => import('./catalog/catalog').then((m) => m.Catalog) }
                  : { component: Page }),
    canActivate: [requireSession],
    data: { section },
  })),
  { path: '**', redirectTo: 'inicio' },
];
