import { CommonModule, DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import {
  LucideAngularModule,
  Package,
  PackageCheck,
  PackageOpen,
  Boxes,
  Users,
  Bell,
  AlertTriangle,
  TrendingUp,
  Clock,
  RefreshCcw,
  ArrowRight,
  CalendarDays,
  Truck,
} from 'lucide-angular';
import { ApiService } from '../api.service';
import { AuthService } from '../auth.service';
import { DashboardSummary, PARCEL_STATUS_LABEL, PARCEL_STATUS_TONE } from '../models';
import { ToastService } from '../shared/toast.service';
import { extractApiErrorMessage } from '../shared/error.util';
import { StatCardComponent } from '../shared/stat-card.component';
import { StatusBadgeComponent } from '../shared/status-badge.component';
import { EmptyStateComponent } from '../shared/empty-state.component';
import { firstValueFrom } from 'rxjs';

interface ChartBar {
  label: string;
  count: number;
  height: number;
  date: string;
}

@Component({
  standalone: true,
  imports: [
    CommonModule,
    RouterLink,
    DatePipe,
    DecimalPipe,
    LucideAngularModule,
    StatCardComponent,
    StatusBadgeComponent,
    EmptyStateComponent,
  ],
  template: `
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-end sm:justify-between gap-4 mb-8">
      <div>
        <p class="text-xs font-semibold uppercase tracking-wider text-brand-600 mb-1.5">Áttekintés</p>
        <h1 class="text-2xl sm:text-3xl font-bold text-ink-900">
          Üdv, <span class="text-brand-700">{{ auth.usernameSig() }}</span>!
        </h1>
        <p class="text-ink-500 mt-1.5 text-sm sm:text-base">
          Forgalom, automaták és értesítések egy helyen — gyors betekintés a mai eseményekbe.
        </p>
      </div>
      <button class="btn-secondary" (click)="refresh()" [disabled]="loading()">
        <lucide-angular [img]="RefreshIcon" [size]="16" [class.animate-spin]="loading()"></lucide-angular>
        Frissítés
      </button>
    </div>

    @if (loading() && !summary()) {
      <div class="grid grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
        @for (i of [1,2,3,4]; track i) {
          <div class="card p-5">
            <div class="skeleton h-3 w-20 mb-3"></div>
            <div class="skeleton h-8 w-16 mb-2"></div>
            <div class="skeleton h-3 w-24"></div>
          </div>
        }
      </div>
    }

    @if (summary(); as s) {
      <div class="grid grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
        <app-stat-card
          label="Összes csomag"
          [value]="s.totalParcels"
          [sublabel]="(s.parcelsCreatedToday | number) + ' új ma'"
          tone="brand"
          [icon]="PackageIcon"
        />
        <app-stat-card
          label="Aktív csomagok"
          [value]="s.activeParcels"
          sublabel="Folyamatban lévő"
          tone="accent"
          [icon]="TruckIcon"
        />
        <app-stat-card
          label="Átvehető"
          [value]="s.readyForPickup"
          sublabel="Automatában várakozik"
          tone="success"
          [icon]="PickupIcon"
        />
        <app-stat-card
          label="Lejárt"
          [value]="s.expiredParcels"
          sublabel="3 napos határidő után"
          tone="danger"
          [icon]="AlertIcon"
        />
      </div>

      <div class="grid grid-cols-2 lg:grid-cols-4 gap-4 mb-8">
        <app-stat-card label="Aktív automaták" [value]="s.activeApms" tone="brand" [icon]="BoxesIcon" />
        <app-stat-card label="Telített automaták" [value]="s.fullApms" tone="warning" [icon]="AlertIcon" />
        <app-stat-card label="Aktív ügyfelek" [value]="s.activeClients" tone="neutral" [icon]="UsersIcon" />
        <app-stat-card label="Olvasatlan értesítés" [value]="s.unreadNotifications" sublabel="Az összes ügyfélnél együtt" tone="accent" [icon]="BellIcon" />
      </div>

      <div class="grid grid-cols-1 lg:grid-cols-3 gap-6 mb-6">
        <!-- Forgalmi grafikon -->
        <div class="card lg:col-span-2">
          <div class="card-header">
            <div class="flex items-center gap-2">
              <lucide-angular [img]="TrendIcon" [size]="18" class="text-brand-600"></lucide-angular>
              <h2 class="text-base font-semibold text-ink-900">14 napos forgalom</h2>
            </div>
            <span class="badge-info">{{ totalLast14() }} csomag</span>
          </div>
          <div class="p-6">
            @if (chartBars().length > 0) {
              <div class="flex items-end gap-1.5" style="height: 200px;">
                @for (bar of chartBars(); track bar.date) {
                  <div class="group flex-1 flex flex-col justify-end items-center gap-1.5 relative h-full">
                    <div class="hidden group-hover:block absolute -top-9 px-2 py-1 rounded-md bg-ink-900 text-white text-xs whitespace-nowrap z-10 shadow-elevated">
                      {{ bar.count }} csomag
                    </div>
                    <div
                      class="w-full rounded-t-lg bg-gradient-to-t from-brand-200 to-brand-500 transition-all duration-300 hover:from-brand-300 hover:to-brand-600"
                      [style.height.px]="bar.height"
                    ></div>
                    <span class="text-[10px] text-ink-400 font-medium">{{ bar.label }}</span>
                  </div>
                }
              </div>
            }
          </div>
        </div>

        <!-- Státusz lebontás -->
        <div class="card">
          <div class="card-header">
            <h2 class="text-base font-semibold text-ink-900">Státusz lebontás</h2>
          </div>
          <div class="card-body space-y-3">
            @for (entry of statusEntries(); track entry.key) {
              <div>
                <div class="flex items-center justify-between text-sm mb-1.5">
                  <div class="flex items-center gap-2">
                    <span class="dot" [ngClass]="dotClass(entry.key)"></span>
                    <span class="text-ink-700">{{ statusLabel(entry.key) }}</span>
                  </div>
                  <span class="font-semibold text-ink-900 text-sm">{{ entry.value }}</span>
                </div>
                <div class="h-1.5 rounded-full bg-ink-100 overflow-hidden">
                  <div
                    class="h-full rounded-full transition-all duration-500"
                    [ngClass]="barClass(entry.key)"
                    [style.width.%]="percent(entry.value, s.totalParcels)"
                  ></div>
                </div>
              </div>
            }
            @if (statusEntries().length === 0) {
              <p class="text-sm text-ink-500 text-center py-6">Nincs még csomag.</p>
            }
          </div>
        </div>
      </div>

      <div class="grid grid-cols-1 lg:grid-cols-2 gap-6 mb-6">
        <!-- Top APM -->
        <div class="card">
          <div class="card-header">
            <div class="flex items-center gap-2">
              <lucide-angular [img]="BoxesIcon" [size]="18" class="text-brand-600"></lucide-angular>
              <h2 class="text-base font-semibold text-ink-900">Legkihasználtabb automaták</h2>
            </div>
            <a routerLink="/apms" class="link text-xs flex items-center gap-1">
              Mind <lucide-angular [img]="ArrowIcon" [size]="12"></lucide-angular>
            </a>
          </div>
          @if (s.topApmsByUtilization && s.topApmsByUtilization.length > 0) {
            <div class="divide-y divide-ink-100">
              @for (apm of s.topApmsByUtilization; track apm.apmId) {
                <div class="px-6 py-3.5">
                  <div class="flex items-center justify-between mb-2">
                    <div class="min-w-0">
                      <p class="text-sm font-semibold text-ink-900 truncate">{{ apm.name }}</p>
                      <p class="text-xs text-ink-500 truncate">
                        <span class="font-mono">{{ apm.apmCode }}</span> • {{ apm.city }}
                      </p>
                    </div>
                    <span class="text-sm font-bold flex-shrink-0 ml-4" [ngClass]="utilColor(apm.utilizationPercent)">
                      {{ apm.utilizationPercent | number:'1.0-1' }}%
                    </span>
                  </div>
                  <div class="h-1.5 rounded-full bg-ink-100 overflow-hidden">
                    <div
                      class="h-full rounded-full transition-all duration-500"
                      [ngClass]="utilBg(apm.utilizationPercent)"
                      [style.width.%]="apm.utilizationPercent"
                    ></div>
                  </div>
                  <p class="text-xs text-ink-500 mt-1.5">
                    {{ apm.currentLoad }} / {{ apm.capacity }} csomag
                  </p>
                </div>
              }
            </div>
          } @else {
            <app-empty-state title="Nincs aktív automata" description="Még nincs aktív automata a rendszerben." [icon]="BoxesIcon" />
          }
        </div>

        <!-- Legutóbbi csomagok -->
        <div class="card">
          <div class="card-header">
            <div class="flex items-center gap-2">
              <lucide-angular [img]="ClockIcon" [size]="18" class="text-brand-600"></lucide-angular>
              <h2 class="text-base font-semibold text-ink-900">Legutóbbi csomagok</h2>
            </div>
            <a routerLink="/parcels" class="link text-xs flex items-center gap-1">
              Mind <lucide-angular [img]="ArrowIcon" [size]="12"></lucide-angular>
            </a>
          </div>
          @if (s.recentParcels && s.recentParcels.length > 0) {
            <div class="divide-y divide-ink-100">
              @for (p of s.recentParcels; track p.id) {
                <a [routerLink]="['/parcels']" [queryParams]="{ select: p.id }" class="flex items-center gap-3 px-6 py-3 hover:bg-ink-50 transition-colors">
                  <div class="w-9 h-9 rounded-xl bg-brand-50 text-brand-600 flex items-center justify-center flex-shrink-0">
                    <lucide-angular [img]="PackageIcon" [size]="16"></lucide-angular>
                  </div>
                  <div class="flex-1 min-w-0">
                    <p class="text-sm font-semibold text-ink-900 font-mono truncate">{{ p.parcelNumber }}</p>
                    <p class="text-xs text-ink-500 truncate">{{ p.senderEmail }} → {{ p.receiverEmail }}</p>
                  </div>
                  <div class="text-right flex-shrink-0">
                    <app-status-badge [status]="p.currentStatus"></app-status-badge>
                    <p class="text-[11px] text-ink-400 mt-1">{{ p.createdAt | date: 'MM.dd. HH:mm' }}</p>
                  </div>
                </a>
              }
            </div>
          } @else {
            <app-empty-state title="Nincs még csomag" description="Hozz létre egy csomagot, hogy itt megjelenjen." [icon]="PackageIcon" />
          }
        </div>
      </div>
    }

    @if (errorMessage(); as err) {
      <div class="card p-4 border-l-4 border-l-danger-500 flex items-start gap-3 animate-fade-in">
        <lucide-angular [img]="AlertIcon" [size]="18" class="text-danger-600 flex-shrink-0 mt-0.5"></lucide-angular>
        <div>
          <p class="text-sm font-semibold text-ink-900">A dashboard betöltése sikertelen</p>
          <p class="text-sm text-ink-600 mt-0.5">{{ err }}</p>
        </div>
      </div>
    }
  `,
})
export class DashboardPageComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly auth = inject(AuthService);
  private readonly toast = inject(ToastService);

  readonly summary = signal<DashboardSummary | null>(null);
  readonly loading = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly PackageIcon = Package;
  readonly PickupIcon = PackageCheck;
  readonly TruckIcon = Truck;
  readonly OpenIcon = PackageOpen;
  readonly BoxesIcon = Boxes;
  readonly UsersIcon = Users;
  readonly BellIcon = Bell;
  readonly AlertIcon = AlertTriangle;
  readonly TrendIcon = TrendingUp;
  readonly ClockIcon = Clock;
  readonly RefreshIcon = RefreshCcw;
  readonly ArrowIcon = ArrowRight;
  readonly CalendarIcon = CalendarDays;

  ngOnInit(): void {
    void this.refresh();
  }

  async refresh(): Promise<void> {
    this.loading.set(true);
    this.errorMessage.set(null);
    try {
      const data = await firstValueFrom(this.api.getDashboardSummary(this.auth.token));
      this.summary.set(data);
    } catch (err) {
      const msg = extractApiErrorMessage(err);
      this.errorMessage.set(msg);
      this.toast.error('Nem sikerült betölteni az adatokat', msg);
    } finally {
      this.loading.set(false);
    }
  }

  readonly chartBars = computed<ChartBar[]>(() => {
    const series = this.summary()?.parcelsLast14Days ?? [];
    if (series.length === 0) return [];
    const max = Math.max(...series.map((s) => s.count), 1);
    // 0 érték: 4 px-es vékony csík, hogy érzékelhető legyen.
    // egyébként arányosan, max 170 px (a 200 px-es kontainerből marad hely a label-nek).
    const maxBarPx = 170;
    return series.map((s) => ({
      label: this.formatChartLabel(s.date),
      count: s.count,
      height: s.count === 0 ? 4 : Math.max(Math.round((s.count / max) * maxBarPx), 8),
      date: s.date,
    }));
  });

  readonly totalLast14 = computed(() => {
    const series = this.summary()?.parcelsLast14Days ?? [];
    return series.reduce((acc, s) => acc + s.count, 0);
  });

  readonly statusEntries = computed(() => {
    const map = this.summary()?.parcelsByStatus ?? {};
    return Object.entries(map)
      .filter(([_, value]) => value > 0)
      .sort((a, b) => b[1] - a[1])
      .map(([key, value]) => ({ key, value }));
  });

  statusLabel(key: string): string {
    return PARCEL_STATUS_LABEL[key] ?? key;
  }

  percent(value: number, total: number): number {
    if (!total) return 0;
    return Math.min(100, Math.max(0, (value / total) * 100));
  }

  dotClass(key: string): string {
    const tone = PARCEL_STATUS_TONE[key] ?? 'neutral';
    return tone === 'success' ? 'bg-success-500'
      : tone === 'info' ? 'bg-brand-500'
      : tone === 'warning' ? 'bg-warning-500'
      : tone === 'danger' ? 'bg-danger-500'
      : tone === 'accent' ? 'bg-accent-500'
      : 'bg-ink-400';
  }

  barClass(key: string): string {
    return this.dotClass(key);
  }

  utilColor(p: number): string {
    if (p >= 90) return 'text-danger-600';
    if (p >= 70) return 'text-warning-600';
    return 'text-success-600';
  }

  utilBg(p: number): string {
    if (p >= 90) return 'bg-danger-500';
    if (p >= 70) return 'bg-warning-500';
    return 'bg-success-500';
  }

  private formatChartLabel(iso: string): string {
    if (!iso) return '';
    const d = new Date(iso);
    const month = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${month}.${day}`;
  }
}
