import { NgTemplateOutlet } from '@angular/common';
import { Component, inject } from '@angular/core';
import { IconComponent } from './icon.component';
import { Icons } from './icons';
import { ToastService, ToastTone } from './toast.service';

const TONE_CLASS: Record<ToastTone, string> = {
  success: 'bg-success-50 text-success-700',
  info: 'bg-brand-50 text-brand-700',
  warning: 'bg-warning-50 text-warning-800',
  danger: 'bg-danger-50 text-danger-700',
};

/**
 * Globális értesítő buborékok (jobb felső sarok). A sikeres/informáló üzenetek
 * udvarias (polite), a hibák azonnali (assertive) élő régióban jelennek meg,
 * így a képernyőolvasó is felolvassa őket.
 */
@Component({
  selector: 'app-toast-container',
  imports: [IconComponent, NgTemplateOutlet],
  template: `
    <div class="fixed top-4 right-4 z-[100] flex flex-col gap-3 w-full max-w-sm pointer-events-none">
      <div aria-live="polite" class="contents">
        @for (toast of toastService.toasts(); track toast.id) {
          @if (toast.tone !== 'danger') {
            <ng-container [ngTemplateOutlet]="toastTpl" [ngTemplateOutletContext]="{ $implicit: toast }" />
          }
        }
      </div>
      <div aria-live="assertive" role="alert" class="contents">
        @for (toast of toastService.toasts(); track toast.id) {
          @if (toast.tone === 'danger') {
            <ng-container [ngTemplateOutlet]="toastTpl" [ngTemplateOutletContext]="{ $implicit: toast }" />
          }
        }
      </div>
    </div>

    <ng-template #toastTpl let-toast>
      <div class="pointer-events-auto card overflow-hidden animate-slide-in-right" data-testid="toast">
        <div class="flex gap-3 p-4 items-start">
          <div class="flex-shrink-0 w-9 h-9 rounded-xl flex items-center justify-center" [class]="toneClassFor(toast.tone)">
            <svg [appIcon]="iconFor(toast.tone)" [size]="18"></svg>
          </div>
          <div class="flex-1 min-w-0">
            <p class="text-sm font-semibold text-ink-900">{{ toast.title }}</p>
            @if (toast.message) {
              <p class="text-sm text-ink-700 mt-0.5 break-words">{{ toast.message }}</p>
            }
          </div>
          <button type="button" class="flex-shrink-0 text-ink-500 hover:text-ink-800 transition-colors"
                  (click)="toastService.dismiss(toast.id)" aria-label="Értesítés bezárása">
            <svg [appIcon]="icons.Close" [size]="16"></svg>
          </button>
        </div>
      </div>
    </ng-template>
  `,
})
export class ToastContainerComponent {
  protected readonly toastService = inject(ToastService);
  protected readonly icons = Icons;

  protected toneClassFor(tone: ToastTone): string {
    return TONE_CLASS[tone];
  }

  protected iconFor(tone: ToastTone) {
    switch (tone) {
      case 'success':
        return Icons.Check;
      case 'warning':
        return Icons.Warning;
      case 'danger':
        return Icons.Error;
      default:
        return Icons.Info;
    }
  }
}
