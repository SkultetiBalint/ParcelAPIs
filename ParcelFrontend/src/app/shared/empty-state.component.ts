import { Component, input } from '@angular/core';
import { IconComponent, IconNode } from './icon.component';
import { Icons } from './icons';

/** Üres lista vagy kiválasztás nélküli állapot ikonnal és magyarázattal. */
@Component({
  selector: 'app-empty-state',
  imports: [IconComponent],
  template: `
    <div class="flex flex-col items-center justify-center text-center py-12 px-6">
      <div class="w-14 h-14 rounded-2xl bg-ink-100 text-ink-500 flex items-center justify-center mb-4">
        <svg [appIcon]="icon() ?? defaultIcon" [size]="28"></svg>
      </div>
      <p class="text-base font-semibold text-ink-900">{{ title() }}</p>
      @if (description()) {
        <p class="text-sm text-ink-600 mt-1.5 max-w-sm">{{ description() }}</p>
      }
      <ng-content />
    </div>
  `,
})
export class EmptyStateComponent {
  readonly title = input.required<string>();
  readonly description = input<string>();
  readonly icon = input<IconNode>();
  protected readonly defaultIcon = Icons.Inbox;
}
