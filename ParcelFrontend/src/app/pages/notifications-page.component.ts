import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { IconComponent, IconNode } from '../shared/icon.component';
import { firstValueFrom } from 'rxjs';
import { ApiService } from '../api.service';
import { AuthService } from '../auth.service';
import { ClientResponse, NotificationResponse } from '../models';
import { EmptyStateComponent } from '../shared/empty-state.component';
import { extractApiErrorMessage } from '../shared/error.util';
import { Icons } from '../shared/icons';
import { ToastService } from '../shared/toast.service';
import { UtcDatePipe } from '../shared/utc-date.pipe';

type Tab = 'all' | 'unread' | 'read';

const TYPE_STYLE: Record<string, { icon: IconNode; css: string }> = {
  PARCEL_CREATED: { icon: Icons.Package, css: 'bg-brand-50 text-brand-700' },
  STATUS_CHANGED: { icon: Icons.Truck, css: 'bg-brand-50 text-brand-700' },
  PARCEL_READY_FOR_PICKUP: { icon: Icons.PackageCheck, css: 'bg-success-50 text-success-700' },
  PICKUP_CONFIRMED: { icon: Icons.Check, css: 'bg-success-50 text-success-700' },
  PICKUP_EXPIRED: { icon: Icons.Warning, css: 'bg-danger-50 text-danger-700' },
  PARCEL_RETURNED: { icon: Icons.Undo, css: 'bg-warning-50 text-warning-800' },
};

/**
 * Értesítések. Ügyfél a saját értesítéseit látja; munkatárs ügyfelet választ, és
 * annak értesítéseit tekinti meg. Olvasottnak jelölni a sajátot (ügyfél) vagy
 * bármelyiket (munkatárs) lehet.
 */
@Component({
  selector: 'app-notifications-page',
  imports: [RouterLink, IconComponent, EmptyStateComponent, UtcDatePipe],
  templateUrl: './notifications-page.component.html',
  styleUrl: './notifications-page.component.css',
})
export class NotificationsPageComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  protected readonly auth = inject(AuthService);
  protected readonly icons = Icons;
  protected readonly tabs: { key: Tab; label: string }[] = [
    { key: 'all', label: 'Mind' },
    { key: 'unread', label: 'Olvasatlan' },
    { key: 'read', label: 'Olvasott' },
  ];

  protected readonly clients = signal<ClientResponse[]>([]);
  protected readonly selectedClientId = signal<number | null>(null);
  protected readonly notifications = signal<NotificationResponse[]>([]);
  protected readonly tab = signal<Tab>('all');
  protected readonly loading = signal(false);
  protected readonly errorMessage = signal<string | null>(null);

  protected readonly unreadCount = computed(() => this.notifications().filter((n) => !n.read).length);
  protected readonly visible = computed(() => {
    const list = this.notifications();
    const tab = this.tab();
    return tab === 'all' ? list : list.filter((n) => n.read === (tab === 'read'));
  });

  async ngOnInit(): Promise<void> {
    if (this.auth.isStaff()) {
      try {
        const clients = await firstValueFrom(this.api.getClients());
        this.clients.set(clients);
        this.selectedClientId.set(clients[0]?.id ?? null);
      } catch (err) {
        this.errorMessage.set(extractApiErrorMessage(err));
        return;
      }
    }
    await this.load();
  }

  protected async selectClient(value: string): Promise<void> {
    this.selectedClientId.set(value ? Number(value) : null);
    await this.load();
  }

  protected async load(): Promise<void> {
    const clientId = this.selectedClientId();
    if (this.auth.isStaff() && clientId === null) {
      this.notifications.set([]);
      return;
    }
    this.loading.set(true);
    this.errorMessage.set(null);
    try {
      const request = this.auth.isStaff()
        ? this.api.getNotificationsForClient(clientId as number)
        : this.api.getMyNotifications();
      this.notifications.set(await firstValueFrom(request));
    } catch (err) {
      this.notifications.set([]);
      this.errorMessage.set(extractApiErrorMessage(err));
    } finally {
      this.loading.set(false);
    }
  }

  protected async markRead(notification: NotificationResponse): Promise<void> {
    try {
      const updated = await firstValueFrom(this.api.markNotificationRead(notification.id));
      this.notifications.update((list) => list.map((n) => (n.id === updated.id ? updated : n)));
    } catch (err) {
      this.toast.error('Nem sikerült olvasottnak jelölni', extractApiErrorMessage(err));
    }
  }

  protected style(type: string): { icon: IconNode; css: string } {
    return TYPE_STYLE[type] ?? { icon: Icons.Bell, css: 'bg-ink-100 text-ink-700' };
  }

  protected channelLabel(channel: string): string {
    return { IN_APP: 'Felületen', EMAIL: 'E-mail', SMS: 'SMS' }[channel] ?? channel;
  }
}
