import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { DialogRef } from '@angular/cdk/dialog';
import { Icon } from './icon';
import { sections } from './sections';

@Component({
  selector: 'cu-navigation',
  imports: [Icon, RouterLink, RouterLinkActive],
  template: ` <div class="brand flex items-center gap-3">
      <img src="mark.svg" alt="" width="38" height="38" />
      <span>Capital Unknown</span>
      @if (dialog) {
        <button class="square ml-auto" aria-label="Cerrar menú" (click)="dialog.close()">
          <cu-icon name="close" />
        </button>
      }
    </div>
    <nav aria-label="Navegación principal" class="flex flex-col gap-1">
      @for (item of sections; track item.path) {
        <a
          [routerLink]="['/', item.path]"
          routerLinkActive="active"
          ariaCurrentWhenActive="page"
          (click)="dialog?.close()"
          [class.settings]="item.path === 'configuracion'"
        >
          <cu-icon [name]="item.icon" />{{ item.title }}
        </a>
      }
    </nav>`,
})
export class Navigation {
  readonly sections = sections;
  readonly dialog = inject(DialogRef, { optional: true });
}
