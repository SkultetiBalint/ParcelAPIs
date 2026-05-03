import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { LucideAngularModule, CheckCircle2, Info, AlertTriangle, XCircle, X } from 'lucide-angular';
import { ToastService } from './toast.service';

/**
 * Globális toast tároló — a layout-ban kerül elhelyezésre, a jobb-felső sarokban jelenik meg.
 */
@Component({
  selector: 'app-toast-container',
  standalone: true,
  imports: [CommonModule, LucideAngularModule],
  template: `
    <div class="fixed top-4 right-4 z-[100] flex flex-col gap-3 w-full max-w-sm pointer-events-none">
      @for (toast of toastService.toasts(); track toast.id) {
        <div
          class="pointer-events-auto card overflow-hidden animate-slide-in-right"
          [class.border-success-500]="toast.tone === 'success'"
          [class.border-brand-500]="toast.tone === 'info'"
          [class.border-warning-500]="toast.tone === 'warning'"
          [class.border-danger-500]="toast.tone === 'danger'"
        >
          <div class="flex gap-3 p-4 items-start">
            <div
              class="flex-shrink-0 w-9 h-9 rounded-xl flex items-center justify-center"
              [class.bg-success-50]="toast.tone === 'success'"
              [class.text-success-600]="toast.tone === 'success'"
              [class.bg-brand-50]="toast.tone === 'info'"
              [class.text-brand-600]="toast.tone === 'info'"
              [class.bg-warning-50]="toast.tone === 'warning'"
              [class.text-warning-600]="toast.tone === 'warning'"
              [class.bg-danger-50]="toast.tone === 'danger'"
              [class.text-danger-600]="toast.tone === 'danger'"
            >
              @switch (toast.tone) {
                @case ('success') { <lucide-angular [img]="CheckCircle" [size]="18"></lucide-angular> }
                @case ('info')    { <lucide-angular [img]="InfoIcon"     [size]="18"></lucide-angular> }
                @case ('warning') { <lucide-angular [img]="AlertIcon"    [size]="18"></lucide-angular> }
                @case ('danger')  { <lucide-angular [img]="XCircleIcon"  [size]="18"></lucide-angular> }
              }
            </div>
            <div class="flex-1 min-w-0">
              <p class="text-sm font-semibold text-ink-900">{{ toast.title }}</p>
              @if (toast.message) {
                <p class="text-sm text-ink-600 mt-0.5 break-words">{{ toast.message }}</p>
              }
            </div>
            <button
              type="button"
              class="flex-shrink-0 text-ink-400 hover:text-ink-700 transition-colors"
              (click)="toastService.dismiss(toast.id)"
              aria-label="Bezárás"
            >
              <lucide-angular [img]="CloseIcon" [size]="16"></lucide-angular>
            </button>
          </div>
        </div>
      }
    </div>
  `,
})
export class ToastContainerComponent {
  readonly toastService = inject(ToastService);

  readonly CheckCircle = CheckCircle2;
  readonly InfoIcon = Info;
  readonly AlertIcon = AlertTriangle;
  readonly XCircleIcon = XCircle;
  readonly CloseIcon = X;
}
