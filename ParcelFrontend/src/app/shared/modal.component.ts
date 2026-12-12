import {
  Component,
  ElementRef,
  OnDestroy,
  afterNextRender,
  input,
  output,
  viewChild,
} from '@angular/core';
import { IconComponent } from './icon.component';
import { Icons } from './icons';

let nextModalId = 0;

const FOCUSABLE =
  'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])';

/**
 * Akadálymentes modális ablak: role="dialog", aria-modal, címhez kötött aria-labelledby,
 * Escape-re és a háttérre kattintva bezárul, a fókusz az ablakon belül marad, bezáráskor
 * visszakerül a megnyitó elemre.
 */
@Component({
  selector: 'app-modal',
  imports: [IconComponent],
  host: {
    class: 'modal-backdrop',
    '(click)': 'onBackdropClick($event)',
    '(document:keydown.escape)': 'close()',
  },
  template: `
      <div #panel class="modal-panel" [class.modal-wide]="wide()" role="dialog" aria-modal="true"
           [attr.aria-labelledby]="titleId" [attr.aria-describedby]="subtitle() ? subtitleId : null"
           tabindex="-1" (keydown)="trapFocus($event)">
        <div class="card-header sticky top-0 bg-white z-10">
          <div class="min-w-0">
            <h2 [id]="titleId" class="text-base font-semibold text-ink-900">{{ title() }}</h2>
            @if (subtitle()) {
              <p [id]="subtitleId" class="text-xs text-ink-600 mt-0.5">{{ subtitle() }}</p>
            }
          </div>
          <button type="button" class="btn-ghost !p-2" (click)="close()" aria-label="Ablak bezárása">
            <svg [appIcon]="icons.Close" [size]="18"></svg>
          </button>
        </div>
        <ng-content />
      </div>
  `,
})
export class ModalComponent implements OnDestroy {
  readonly title = input.required<string>();
  readonly subtitle = input<string>();
  readonly wide = input(false);
  readonly closed = output<void>();

  protected readonly icons = Icons;
  protected readonly titleId = `modal-title-${++nextModalId}`;
  protected readonly subtitleId = `modal-subtitle-${nextModalId}`;

  private readonly panel = viewChild.required<ElementRef<HTMLElement>>('panel');
  private readonly previouslyFocused = document.activeElement as HTMLElement | null;

  constructor() {
    afterNextRender(() => {
      const panel = this.panel().nativeElement;
      const firstField = panel.querySelector<HTMLElement>('input, select, textarea');
      (firstField ?? panel).focus();
    });
  }

  close(): void {
    this.closed.emit();
  }

  protected onBackdropClick(event: MouseEvent): void {
    if (event.target === event.currentTarget) {
      this.close();
    }
  }

  protected trapFocus(event: KeyboardEvent): void {
    if (event.key !== 'Tab') {
      return;
    }
    const focusable = Array.from(this.panel().nativeElement.querySelectorAll<HTMLElement>(FOCUSABLE));
    if (focusable.length === 0) {
      return;
    }
    const first = focusable[0];
    const last = focusable[focusable.length - 1];
    if (event.shiftKey && document.activeElement === first) {
      last.focus();
      event.preventDefault();
    } else if (!event.shiftKey && document.activeElement === last) {
      first.focus();
      event.preventDefault();
    }
  }

  ngOnDestroy(): void {
    this.previouslyFocused?.focus?.();
  }
}
