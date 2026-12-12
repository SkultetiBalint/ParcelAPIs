import { DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { IconComponent } from '../shared/icon.component';
import { firstValueFrom } from 'rxjs';
import { ApiService } from '../api.service';
import { AuthService } from '../auth.service';
import { DashboardSummary, PARCEL_STATUS_LABEL, PARCEL_STATUS_TONE, ParcelStatus } from '../models';
import { EmptyStateComponent } from '../shared/empty-state.component';
import { extractApiErrorMessage } from '../shared/error.util';
import { utilizationTone } from '../shared/format';
import { Icons } from '../shared/icons';
import { StatCardComponent } from '../shared/stat-card.component';
import { StatusBadgeComponent } from '../shared/status-badge.component';
import { UtcDatePipe } from '../shared/utc-date.pipe';

interface ChartBar {
  date: string;
  label: string;
  count: number;
  heightPx: number;
}

const TONE_BG: Record<string, string> = {
  success: 'bg-success-500',
  info: 'bg-brand-500',
  warning: 'bg-warning-500',
  danger: 'bg-danger-500',
  accent: 'bg-accent-500',
  neutral: 'bg-ink-400',
};

/** Áttekintő oldal (ADMIN, OPERATOR): forgalom, állapotok, automaták, legutóbbi csomagok. */
@Component({
  selector: 'app-dashboard-page',
  imports: [
    DecimalPipe,
    RouterLink,
    IconComponent,
    StatCardComponent,
    StatusBadgeComponent,
    EmptyStateComponent,
    UtcDatePipe,
  ],
  templateUrl: './dashboard-page.component.html',
  styleUrl: './dashboard-page.component.css',
})
export class DashboardPageComponent implements OnInit {
  private readonly api = inject(ApiService);
  protected readonly auth = inject(AuthService);
  protected readonly icons = Icons;

  protected readonly summary = signal<DashboardSummary | null>(null);
  protected readonly loading = signal(false);
  protected readonly errorMessage = signal<string | null>(null);

  protected readonly chartBars = computed<ChartBar[]>(() => {
    const series = this.summary()?.parcelsLast14Days ?? [];
    const max = Math.max(1, ...series.map((day) => day.count));
    return series.map((day) => ({
      date: day.date,
      label: day.date.slice(5).replace('-', '.'),
      count: day.count,
      heightPx: day.count === 0 ? 4 : Math.max(8, Math.round((day.count / max) * 170)),
    }));
  });

  protected readonly totalLast14 = computed(() =>
    (this.summary()?.parcelsLast14Days ?? []).reduce((sum, day) => sum + day.count, 0),
  );

  protected readonly statusEntries = computed(() =>
    Object.entries(this.summary()?.parcelsByStatus ?? {})
      .filter(([, count]) => count > 0)
      .sort((a, b) => b[1] - a[1])
      .map(([status, count]) => ({ status: status as ParcelStatus, count })),
  );

  ngOnInit(): void {
    void this.refresh();
  }

  protected async refresh(): Promise<void> {
    this.loading.set(true);
    this.errorMessage.set(null);
    try {
      this.summary.set(await firstValueFrom(this.api.getDashboardSummary()));
    } catch (err) {
      this.errorMessage.set(extractApiErrorMessage(err));
    } finally {
      this.loading.set(false);
    }
  }

  protected statusLabel(status: ParcelStatus): string {
    return PARCEL_STATUS_LABEL[status] ?? status;
  }

  protected statusBg(status: ParcelStatus): string {
    return TONE_BG[PARCEL_STATUS_TONE[status] ?? 'neutral'];
  }

  protected percentOf(value: number, total: number): number {
    return total ? Math.min(100, (value / total) * 100) : 0;
  }

  protected utilText(percent: number): string {
    return { danger: 'text-danger-700', warning: 'text-warning-800', success: 'text-success-700' }[
      utilizationTone(percent)
    ];
  }

  protected utilBg(percent: number): string {
    return TONE_BG[utilizationTone(percent)];
  }
}
