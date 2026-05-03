import { CommonModule, DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import {
  LucideAngularModule,
  Bell,
  BellRing,
  Package,
  CheckCircle2,
  AlertTriangle,
  RefreshCcw,
  User,
  Mail,
  PackageCheck,
  Truck,
  AlertCircle,
} from 'lucide-angular';
import { ApiService } from '../api.service';
import { AuthService } from '../auth.service';
import { ClientResponse, NotificationResponse } from '../models';
import { ToastService } from '../shared/toast.service';
import { extractApiErrorMessage } from '../shared/error.util';
import { EmptyStateComponent } from '../shared/empty-state.component';

@Component({
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    DatePipe,
    LucideAngularModule,
    EmptyStateComponent,
  ],
  template: `
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-end sm:justify-between gap-4 mb-6">
      <div>
        <p class="text-xs font-semibold uppercase tracking-wider text-brand-600 mb-1.5">Kommunikáció</p>
        <h1 class="text-2xl sm:text-3xl font-bold text-ink-900">Értesítések</h1>
        <p class="text-ink-500 mt-1.5 text-sm">
          Az ügyfeleknek küldött rendszerüzenetek áttekintése.
        </p>
      </div>
      <button class="btn-secondary" (click)="loadNotifications()" [disabled]="loading()">
        <lucide-angular [img]="RefreshIcon" [size]="16" [class.animate-spin]="loading()"></lucide-angular>
        <span class="hidden sm:inline">Frissítés</span>
      </button>
    </div>

    <!-- Ügyfél választás -->
    @if (auth.isAdmin || auth.isOperator) {
      <div class="card mb-6 p-4">
        <label class="form-label flex items-center gap-2 mb-2">
          <lucide-angular [img]="UserIcon" [size]="14" class="text-brand-600"></lucide-angular>
          Ügyfél kiválasztása
        </label>
        <select class="form-select" [(ngModel)]="selectedClientId" (ngModelChange)="onClientChange($event)">
          <option [ngValue]="null">— Válassz ügyfelet —</option>
          @for (c of clients(); track c.id) {
            <option [ngValue]="c.id">{{ c.clientName }} • {{ c.email }}</option>
          }
        </select>
      </div>
    }

    <!-- Olvasott / olvasatlan tab -->
    <div class="flex items-center gap-1 mb-4 p-1 bg-ink-100 rounded-xl w-fit">
      <button
        type="button"
        class="px-4 py-1.5 rounded-lg text-sm font-medium transition-colors"
        [class.bg-white]="tab() === 'all'"
        [class.shadow-soft]="tab() === 'all'"
        [class.text-ink-900]="tab() === 'all'"
        [class.text-ink-600]="tab() !== 'all'"
        (click)="tab.set('all')"
      >
        Mind <span class="ml-1 text-xs text-ink-500">({{ notifications().length }})</span>
      </button>
      <button
        type="button"
        class="px-4 py-1.5 rounded-lg text-sm font-medium transition-colors flex items-center gap-1.5"
        [class.bg-white]="tab() === 'unread'"
        [class.shadow-soft]="tab() === 'unread'"
        [class.text-ink-900]="tab() === 'unread'"
        [class.text-ink-600]="tab() !== 'unread'"
        (click)="tab.set('unread')"
      >
        <lucide-angular [img]="BellRingIcon" [size]="13"></lucide-angular>
        Olvasatlan <span class="text-xs text-brand-600 font-bold">({{ unreadCount() }})</span>
      </button>
      <button
        type="button"
        class="px-4 py-1.5 rounded-lg text-sm font-medium transition-colors"
        [class.bg-white]="tab() === 'read'"
        [class.shadow-soft]="tab() === 'read'"
        [class.text-ink-900]="tab() === 'read'"
        [class.text-ink-600]="tab() !== 'read'"
        (click)="tab.set('read')"
      >
        Olvasott <span class="ml-1 text-xs text-ink-500">({{ readCount() }})</span>
      </button>
    </div>

    <!-- Lista -->
    <div class="space-y-3">
      @if (loading() && notifications().length === 0) {
        @for (i of [1,2,3]; track i) {
          <div class="card p-4">
            <div class="flex gap-3">
              <div class="skeleton w-10 h-10 rounded-xl"></div>
              <div class="flex-1 space-y-2">
                <div class="skeleton h-4 w-1/3"></div>
                <div class="skeleton h-3 w-2/3"></div>
              </div>
            </div>
          </div>
        }
      }

      @if (filteredNotifications().length === 0 && !loading()) {
        <div class="card">
          <app-empty-state
            [title]="emptyTitle()"
            [description]="emptyDescription()"
            [icon]="BellIcon"
          />
        </div>
      }

      @for (n of filteredNotifications(); track n.id) {
        <div
          class="card p-4 transition-all"
          [class.border-l-4]="!n.read"
          [class.border-l-brand-500]="!n.read"
          [class.bg-brand-50]="!n.read"
        >
          <div class="flex gap-3">
            <div
              class="w-10 h-10 rounded-xl flex items-center justify-center flex-shrink-0"
              [ngClass]="iconWrapperClass(n.type)"
            >
              <lucide-angular [img]="iconFor(n.type)" [size]="18"></lucide-angular>
            </div>
            <div class="flex-1 min-w-0">
              <div class="flex items-start justify-between gap-2 flex-wrap">
                <div class="min-w-0">
                  <p class="text-sm font-semibold text-ink-900">{{ n.title }}</p>
                  <p class="text-sm text-ink-700 mt-0.5">{{ n.message }}</p>
                </div>
                <div class="flex items-center gap-2 flex-shrink-0">
                  @if (!n.read) {
                    <span class="badge-info">Új</span>
                  }
                  <span class="badge-neutral text-[10px]">{{ channelLabel(n.channel) }}</span>
                </div>
              </div>
              <div class="flex items-center justify-between mt-2 gap-3 flex-wrap">
                <p class="text-[11px] text-ink-400">
                  {{ n.createdAt | date: 'yyyy.MM.dd. HH:mm' }}
                  @if (n.parcelId) {
                    • Csomag: <span class="font-mono">#{{ n.parcelId }}</span>
                  }
                </p>
                @if (!n.read) {
                  <button class="btn-ghost btn-sm" (click)="markRead(n.id)">
                    <lucide-angular [img]="CheckIcon" [size]="13"></lucide-angular>
                    Olvasottnak jelölés
                  </button>
                }
              </div>
            </div>
          </div>
        </div>
      }
    </div>

    @if (errorMessage(); as err) {
      <div class="card p-4 mt-4 border-l-4 border-l-danger-500 flex items-start gap-3">
        <lucide-angular [img]="AlertIcon" [size]="18" class="text-danger-600 flex-shrink-0 mt-0.5"></lucide-angular>
        <div>
          <p class="text-sm font-semibold text-ink-900">Nem sikerült betölteni</p>
          <p class="text-sm text-ink-600 mt-0.5">{{ err }}</p>
        </div>
      </div>
    }
  `,
})
export class NotificationsPageComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly auth = inject(AuthService);
  private readonly toast = inject(ToastService);

  readonly clients = signal<ClientResponse[]>([]);
  readonly notifications = signal<NotificationResponse[]>([]);
  readonly tab = signal<'all' | 'unread' | 'read'>('all');
  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);

  selectedClientId: number | null = null;

  readonly BellIcon = Bell;
  readonly BellRingIcon = BellRing;
  readonly PackageIcon = Package;
  readonly CheckIcon = CheckCircle2;
  readonly AlertIcon = AlertTriangle;
  readonly RefreshIcon = RefreshCcw;
  readonly UserIcon = User;
  readonly MailIcon = Mail;
  readonly PickupIcon = PackageCheck;
  readonly TruckIcon = Truck;
  readonly InfoIcon = AlertCircle;

  readonly unreadCount = computed(() => this.notifications().filter((n) => !n.read).length);
  readonly readCount = computed(() => this.notifications().filter((n) => n.read).length);

  readonly filteredNotifications = computed(() => {
    const list = this.notifications();
    switch (this.tab()) {
      case 'unread': return list.filter((n) => !n.read);
      case 'read':   return list.filter((n) => n.read);
      default:       return list;
    }
  });

  async ngOnInit(): Promise<void> {
    if (!this.auth.token) return;
    try {
      const clients = await firstValueFrom(this.api.getClients(this.auth.token));
      this.clients.set(clients);
      if (clients.length > 0) {
        this.selectedClientId = clients[0].id;
        await this.loadNotifications();
      }
    } catch (err) {
      this.toast.error('Nem sikerült betölteni az ügyfeleket', extractApiErrorMessage(err));
    }
  }

  async onClientChange(id: number | null): Promise<void> {
    this.selectedClientId = id;
    await this.loadNotifications();
  }

  async loadNotifications(): Promise<void> {
    if (!this.auth.token || !this.selectedClientId) {
      this.notifications.set([]);
      return;
    }
    this.loading.set(true);
    this.errorMessage.set(null);
    try {
      const list = await firstValueFrom(this.api.getNotifications(this.auth.token, this.selectedClientId));
      this.notifications.set(list);
    } catch (err) {
      this.notifications.set([]);
      const msg = extractApiErrorMessage(err, 'Az értesítések most nem tölthetők be.');
      this.errorMessage.set(msg);
      this.toast.error('Hiba', msg);
    } finally {
      this.loading.set(false);
    }
  }

  async markRead(id: number): Promise<void> {
    if (!this.auth.token) return;
    try {
      await firstValueFrom(this.api.markNotificationRead(this.auth.token, id));
      this.toast.success('Megjelölve olvasottként');
      await this.loadNotifications();
    } catch (err) {
      this.toast.error('Nem sikerült megjelölni', extractApiErrorMessage(err));
    }
  }

  iconFor(type: string): any {
    switch (type) {
      case 'PARCEL_CREATED':           return this.PackageIcon;
      case 'PARCEL_READY_FOR_PICKUP':  return this.PickupIcon;
      case 'PICKUP_CONFIRMED':         return this.CheckIcon;
      case 'PARCEL_DELIVERED':         return this.TruckIcon;
      default:                         return this.BellIcon;
    }
  }

  iconWrapperClass(type: string): string {
    switch (type) {
      case 'PARCEL_CREATED':           return 'bg-brand-50 text-brand-600';
      case 'PARCEL_READY_FOR_PICKUP':  return 'bg-success-50 text-success-700';
      case 'PICKUP_CONFIRMED':         return 'bg-success-50 text-success-700';
      case 'PARCEL_DELIVERED':         return 'bg-accent-50 text-accent-600';
      default:                         return 'bg-ink-100 text-ink-700';
    }
  }

  channelLabel(channel: string): string {
    return channel === 'EMAIL' ? 'E-mail'
      : channel === 'SMS' ? 'SMS'
      : channel === 'IN_APP' ? 'Felületen'
      : channel;
  }

  emptyTitle(): string {
    if (this.tab() === 'unread') return 'Nincs olvasatlan értesítés';
    if (this.tab() === 'read') return 'Nincs olvasott értesítés';
    return 'Nincs még értesítés';
  }

  emptyDescription(): string {
    if (!this.selectedClientId) {
      return 'Válassz ki egy ügyfelet az értesítések megtekintéséhez.';
    }
    return 'Új értesítések automatikusan megjelennek itt.';
  }
}
