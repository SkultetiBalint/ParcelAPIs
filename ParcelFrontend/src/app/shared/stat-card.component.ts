import { CommonModule } from '@angular/common';
import { Component, Input } from '@angular/core';
import { LucideAngularModule } from 'lucide-angular';

export type StatTone = 'brand' | 'accent' | 'success' | 'warning' | 'danger' | 'neutral';

/**
 * Általános statisztika kártya: fő szám, kontextus, ikon és trend (opcionális).
 */
@Component({
  selector: 'app-stat-card',
  standalone: true,
  imports: [CommonModule, LucideAngularModule],
  template: `
    <div class="stat-card hover:shadow-elevated transition-shadow">
      <div class="flex items-start justify-between gap-3">
        <div class="min-w-0">
          <p class="text-xs font-medium uppercase tracking-wider text-ink-500">{{ label }}</p>
          <p class="text-3xl font-bold text-ink-900 mt-1.5 leading-none">{{ value }}</p>
          @if (sublabel) {
            <p class="text-xs text-ink-500 mt-2">{{ sublabel }}</p>
          }
        </div>
        @if (icon) {
          <div class="stat-card-icon" [ngClass]="iconWrapperClass()">
            <lucide-angular [img]="icon" [size]="20"></lucide-angular>
          </div>
        }
      </div>
      @if (trend !== null && trend !== undefined) {
        <div class="flex items-center gap-1.5 text-xs">
          <span [ngClass]="trend >= 0 ? 'text-success-700' : 'text-danger-700'">
            {{ trend >= 0 ? '+' : '' }}{{ trend }}%
          </span>
          <span class="text-ink-500">előző periódushoz</span>
        </div>
      }
    </div>
  `,
})
export class StatCardComponent {
  @Input({ required: true }) label = '';
  @Input({ required: true }) value: string | number = 0;
  @Input() sublabel?: string;
  @Input() trend?: number | null;
  @Input() tone: StatTone = 'brand';
  @Input() icon?: any;

  iconWrapperClass(): string {
    switch (this.tone) {
      case 'brand':   return 'bg-brand-50 text-brand-600';
      case 'accent':  return 'bg-accent-50 text-accent-600';
      case 'success': return 'bg-success-50 text-success-600';
      case 'warning': return 'bg-warning-50 text-warning-600';
      case 'danger':  return 'bg-danger-50 text-danger-600';
      default:        return 'bg-ink-100 text-ink-700';
    }
  }
}
