import { Injectable, signal } from '@angular/core';

export type ToastTone = 'info' | 'success' | 'warning' | 'danger';

export interface Toast {
  id: number;
  tone: ToastTone;
  title: string;
  message?: string;
  durationMs: number;
}

/**
 * Egyszerű toast szolgáltatás. A {@link ToastContainerComponent} olvas a `toasts`
 * signalból és felelős a megjelenítésért. Az api hívók a service-en keresztül adnak hírt
 * a sikerről / hibáról, így minden oldal egyformán működik.
 */
@Injectable({ providedIn: 'root' })
export class ToastService {
  readonly toasts = signal<Toast[]>([]);
  private nextId = 1;

  show(tone: ToastTone, title: string, message?: string, durationMs = 4500): void {
    const toast: Toast = { id: this.nextId++, tone, title, message, durationMs };
    this.toasts.update((arr) => [...arr, toast]);
    if (durationMs > 0) {
      setTimeout(() => this.dismiss(toast.id), durationMs);
    }
  }

  success(title: string, message?: string): void { this.show('success', title, message); }
  info(title: string, message?: string): void    { this.show('info', title, message); }
  warning(title: string, message?: string): void { this.show('warning', title, message); }
  error(title: string, message?: string): void   { this.show('danger', title, message, 6000); }

  dismiss(id: number): void {
    this.toasts.update((arr) => arr.filter((t) => t.id !== id));
  }

  clear(): void {
    this.toasts.set([]);
  }
}
