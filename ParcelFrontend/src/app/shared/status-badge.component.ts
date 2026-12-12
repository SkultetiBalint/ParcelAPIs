import { Component, computed, input } from '@angular/core';
import { PARCEL_STATUS_LABEL, PARCEL_STATUS_TONE, ParcelStatus, Tone } from '../models';

const BADGE_CLASS: Record<Tone, string> = {
  success: 'bg-success-50 text-success-700',
  info: 'bg-brand-50 text-brand-700',
  warning: 'bg-warning-50 text-warning-800',
  danger: 'bg-danger-50 text-danger-700',
  accent: 'bg-accent-50 text-accent-800',
  neutral: 'bg-ink-100 text-ink-700',
};

const DOT_CLASS: Record<Tone, string> = {
  success: 'bg-success-500',
  info: 'bg-brand-500',
  warning: 'bg-warning-500',
  danger: 'bg-danger-500',
  accent: 'bg-accent-500',
  neutral: 'bg-ink-400',
};

/** Csomagállapot magyar címkével és színnel (a szín mellett mindig szöveg is van). */
@Component({
  selector: 'app-status-badge',
  template: `
    <span class="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-medium whitespace-nowrap"
          [class]="badgeClass()">
      <span class="dot" [class]="dotClass()" aria-hidden="true"></span>
      {{ label() }}
    </span>
  `,
})
export class StatusBadgeComponent {
  readonly status = input.required<ParcelStatus>();

  protected readonly label = computed(() => PARCEL_STATUS_LABEL[this.status()] ?? this.status());
  private readonly tone = computed<Tone>(() => PARCEL_STATUS_TONE[this.status()] ?? 'neutral');
  protected readonly badgeClass = computed(() => BADGE_CLASS[this.tone()]);
  protected readonly dotClass = computed(() => DOT_CLASS[this.tone()]);
}
