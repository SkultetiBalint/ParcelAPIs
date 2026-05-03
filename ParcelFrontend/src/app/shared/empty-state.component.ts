import { Component, Input } from '@angular/core';
import { LucideAngularModule, Inbox } from 'lucide-angular';

/**
 * Üres állapot kompozit komponens: ikonnal, címmel és alcímmel.
 */
@Component({
  selector: 'app-empty-state',
  standalone: true,
  imports: [LucideAngularModule],
  template: `
    <div class="flex flex-col items-center justify-center text-center py-12 px-6">
      <div class="w-14 h-14 rounded-2xl bg-ink-100 text-ink-400 flex items-center justify-center mb-4">
        <lucide-angular [img]="icon ?? defaultIcon" [size]="28"></lucide-angular>
      </div>
      <h3 class="text-base font-semibold text-ink-900">{{ title }}</h3>
      @if (description) {
        <p class="text-sm text-ink-500 mt-1.5 max-w-sm">{{ description }}</p>
      }
      <ng-content></ng-content>
    </div>
  `,
})
export class EmptyStateComponent {
  @Input({ required: true }) title = '';
  @Input() description?: string;
  @Input() icon?: any;
  readonly defaultIcon = Inbox;
}
