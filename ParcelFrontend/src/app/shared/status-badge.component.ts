import { CommonModule } from '@angular/common';
import { Component, Input, computed, signal } from '@angular/core';
import { PARCEL_STATUS_LABEL, PARCEL_STATUS_TONE } from '../models';

/**
 * Csomagstátusz badge — a státusz enum értékét magyar címkével + színkóddal jeleníti meg.
 */
@Component({
  selector: 'app-status-badge',
  standalone: true,
  imports: [CommonModule],
  template: `
    <span class="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-medium"
          [ngClass]="badgeClass()">
      <span class="dot" [ngClass]="dotClass()"></span>
      {{ label() }}
    </span>
  `,
})
export class StatusBadgeComponent {
  private readonly statusSig = signal<string>('');

  @Input({ required: true }) set status(value: string) {
    this.statusSig.set(value);
  }

  readonly label = computed(() => PARCEL_STATUS_LABEL[this.statusSig()] ?? this.statusSig());

  readonly tone = computed(() => PARCEL_STATUS_TONE[this.statusSig()] ?? 'neutral');

  readonly badgeClass = computed(() => {
    switch (this.tone()) {
      case 'success': return 'bg-success-50 text-success-700';
      case 'info':    return 'bg-brand-50 text-brand-700';
      case 'warning': return 'bg-warning-50 text-warning-700';
      case 'danger':  return 'bg-danger-50 text-danger-700';
      case 'accent':  return 'bg-accent-50 text-accent-700';
      default:        return 'bg-ink-100 text-ink-700';
    }
  });

  readonly dotClass = computed(() => {
    switch (this.tone()) {
      case 'success': return 'bg-success-500';
      case 'info':    return 'bg-brand-500';
      case 'warning': return 'bg-warning-500';
      case 'danger':  return 'bg-danger-500';
      case 'accent':  return 'bg-accent-500';
      default:        return 'bg-ink-400';
    }
  });
}
