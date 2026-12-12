import { Component, computed, input } from '@angular/core';
import { IconComponent, IconNode } from './icon.component';

export type StatTone = 'brand' | 'accent' | 'success' | 'warning' | 'danger' | 'neutral';

const ICON_CLASS: Record<StatTone, string> = {
  brand: 'bg-brand-50 text-brand-600',
  accent: 'bg-accent-50 text-accent-600',
  success: 'bg-success-50 text-success-600',
  warning: 'bg-warning-50 text-warning-600',
  danger: 'bg-danger-50 text-danger-600',
  neutral: 'bg-ink-100 text-ink-700',
};

/** Statisztikai kártya: címke, fő érték, opcionális magyarázat és ikon. */
@Component({
  selector: 'app-stat-card',
  imports: [IconComponent],
  template: `
    <div class="stat-card hover:shadow-elevated transition-shadow h-full">
      <div class="flex items-start justify-between gap-3">
        <div class="min-w-0">
          <p class="text-xs font-medium uppercase tracking-wider text-ink-600">{{ label() }}</p>
          <p class="text-3xl font-bold text-ink-900 mt-1.5 leading-none">{{ value() }}</p>
          @if (sublabel()) {
            <p class="text-xs text-ink-600 mt-2">{{ sublabel() }}</p>
          }
        </div>
        @if (icon(); as iconValue) {
          <div class="stat-card-icon" [class]="iconClass()">
            <svg [appIcon]="iconValue" [size]="20"></svg>
          </div>
        }
      </div>
    </div>
  `,
})
export class StatCardComponent {
  readonly label = input.required<string>();
  readonly value = input.required<string | number>();
  readonly sublabel = input<string>();
  readonly tone = input<StatTone>('brand');
  readonly icon = input<IconNode>();

  protected readonly iconClass = computed(() => ICON_CLASS[this.tone()]);
}
