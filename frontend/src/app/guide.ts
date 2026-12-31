import { Component, inject, signal } from '@angular/core';
import { DialogRef } from '@angular/cdk/dialog';
import { Icon } from './icon';
import { Appearance } from './theme';
import { steps } from './sections';

@Component({
  imports: [Icon],
  template: ` <div class="guide">
    <div class="flex items-center justify-between gap-4">
      <h2 id="guide-title">Guía rápida</h2>
      <button class="square" aria-label="Cerrar guía" (click)="ref.close()">
        <cu-icon name="close" />
      </button>
    </div>
    <div aria-live="polite" aria-atomic="true">
      <p class="eyebrow">Paso {{ index() + 1 }} de {{ steps.length }}</p>
      <h3>{{ steps[index()].title }}</h3>
      <p>{{ steps[index()].intro }} {{ privacy() ? '' : steps[index()].example }}</p>
    </div>
    <div class="flex flex-wrap justify-between gap-2 mt-6">
      <button class="secondary" [disabled]="index() === 0" (click)="index.set(index() - 1)">
        Anterior
      </button>
      <button
        class="primary"
        (click)="index() === steps.length - 1 ? ref.close() : index.set(index() + 1)"
      >
        {{ index() === steps.length - 1 ? 'Finalizar' : 'Siguiente' }}
      </button>
    </div>
  </div>`,
})
export class Guide {
  readonly ref = inject(DialogRef);
  readonly privacy = inject(Appearance).privacy;
  readonly steps = steps;
  readonly index = signal(0);
}
