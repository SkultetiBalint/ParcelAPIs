import { CommonModule, DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import {
  LucideAngularModule,
  Package,
  Plus,
  Search,
  RefreshCcw,
  Truck,
  PackageCheck,
  CheckCircle2,
  Copy,
  Mail,
  ArrowRight,
  Calendar,
  Weight,
  Box,
  X,
  History,
  ScrollText,
  AlertCircle,
} from 'lucide-angular';
import { ApiService } from '../api.service';
import { AuthService } from '../auth.service';
import {
  ApmResponse,
  AuditLogResponse,
  ParcelCreateRequest,
  ParcelResponse,
  TrackingResponse,
  PARCEL_SIZE_LABEL,
} from '../models';
import { ToastService } from '../shared/toast.service';
import { extractApiErrorMessage, extractFieldErrors } from '../shared/error.util';
import { StatusBadgeComponent } from '../shared/status-badge.component';
import { EmptyStateComponent } from '../shared/empty-state.component';

@Component({
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    DatePipe,
    DecimalPipe,
    LucideAngularModule,
    StatusBadgeComponent,
    EmptyStateComponent,
  ],
  template: `
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-end sm:justify-between gap-4 mb-6">
      <div>
        <p class="text-xs font-semibold uppercase tracking-wider text-brand-600 mb-1.5">Csomagok</p>
        <h1 class="text-2xl sm:text-3xl font-bold text-ink-900">Csomagkezelés</h1>
        <p class="text-ink-500 mt-1.5 text-sm">
          Új csomagok rögzítése, automatába kihelyezés, átvétel.
        </p>
      </div>
      <div class="flex items-center gap-2">
        <button class="btn-secondary" (click)="refresh()" [disabled]="loading()">
          <lucide-angular [img]="RefreshIcon" [size]="16" [class.animate-spin]="loading()"></lucide-angular>
          <span class="hidden sm:inline">Frissítés</span>
        </button>
        @if (canCreate()) {
          <button class="btn-primary" (click)="openCreateModal()">
            <lucide-angular [img]="PlusIcon" [size]="16"></lucide-angular>
            Új csomag
          </button>
        }
      </div>
    </div>

    <div class="grid grid-cols-1 lg:grid-cols-12 gap-6">
      <!-- Csomag lista -->
      <div class="lg:col-span-5 xl:col-span-4">
        <div class="card overflow-hidden">
          <!-- Search & filter -->
          <div class="p-4 border-b border-ink-100 space-y-3">
            <div class="relative">
              <span class="absolute left-3.5 top-1/2 -translate-y-1/2 text-ink-400">
                <lucide-angular [img]="SearchIcon" [size]="16"></lucide-angular>
              </span>
              <input
                type="search"
                class="form-input pl-10"
                placeholder="Keresés csomagszám / e-mail szerint..."
                [(ngModel)]="searchTerm"
                (ngModelChange)="onSearchChange($event)"
              />
            </div>
            <div class="flex items-center gap-2 overflow-x-auto pb-1">
              @for (filter of statusFilters; track filter.value) {
                <button
                  type="button"
                  class="px-3 py-1.5 rounded-full text-xs font-medium whitespace-nowrap transition-colors"
                  [class.bg-brand-600]="activeFilter() === filter.value"
                  [class.text-white]="activeFilter() === filter.value"
                  [class.bg-ink-100]="activeFilter() !== filter.value"
                  [class.text-ink-700]="activeFilter() !== filter.value"
                  [class.hover:bg-ink-200]="activeFilter() !== filter.value"
                  (click)="setFilter(filter.value)"
                >
                  {{ filter.label }}
                </button>
              }
            </div>
          </div>

          <!-- Lista -->
          <div class="max-h-[60vh] lg:max-h-[calc(100vh-22rem)] overflow-y-auto">
            @if (filteredParcels().length === 0 && !loading()) {
              <app-empty-state
                title="Nincs találat"
                description="Nincs csomag a megadott szűrésnek megfelelően."
                [icon]="PackageIcon"
              />
            }
            @for (parcel of filteredParcels(); track parcel.id) {
              <button
                type="button"
                class="w-full text-left p-4 border-b border-ink-100 transition-colors hover:bg-ink-50"
                [class.bg-brand-50]="parcel.id === selectedId()"
                [class.border-l-4]="parcel.id === selectedId()"
                [class.border-l-brand-500]="parcel.id === selectedId()"
                (click)="selectParcel(parcel.id)"
              >
                <div class="flex items-start gap-3">
                  <div class="w-9 h-9 rounded-xl bg-brand-50 text-brand-600 flex items-center justify-center flex-shrink-0">
                    <lucide-angular [img]="PackageIcon" [size]="16"></lucide-angular>
                  </div>
                  <div class="flex-1 min-w-0">
                    <div class="flex items-start justify-between gap-2">
                      <p class="text-sm font-semibold text-ink-900 font-mono truncate">{{ parcel.parcelNumber }}</p>
                      <app-status-badge [status]="parcel.currentStatus"></app-status-badge>
                    </div>
                    <p class="text-xs text-ink-500 mt-1 truncate">
                      {{ parcel.senderEmail }} → {{ parcel.receiverEmail }}
                    </p>
                    <p class="text-[11px] text-ink-400 mt-1">
                      {{ parcel.createdAt | date: 'yyyy.MM.dd. HH:mm' }}
                    </p>
                  </div>
                </div>
              </button>
            }
          </div>
        </div>
      </div>

      <!-- Részletek -->
      <div class="lg:col-span-7 xl:col-span-8">
        @if (selectedParcel(); as parcel) {
          <!-- Részletek kártya -->
          <div class="card mb-6">
            <div class="card-header">
              <div class="min-w-0">
                <p class="font-mono text-base font-semibold text-ink-900 truncate">
                  {{ parcel.parcelNumber }}
                </p>
                <p class="text-xs text-ink-500 mt-0.5">
                  Létrehozva: {{ parcel.createdAt | date: 'yyyy.MM.dd. HH:mm' }}
                </p>
              </div>
              <app-status-badge [status]="parcel.currentStatus"></app-status-badge>
            </div>
            <div class="card-body grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div class="flex items-start gap-3">
                <div class="w-9 h-9 rounded-xl bg-ink-100 text-ink-600 flex items-center justify-center flex-shrink-0">
                  <lucide-angular [img]="MailIcon" [size]="14"></lucide-angular>
                </div>
                <div class="min-w-0 flex-1">
                  <p class="text-xs text-ink-500">Feladó</p>
                  <p class="text-sm font-medium text-ink-900 truncate">{{ parcel.senderEmail }}</p>
                </div>
              </div>

              <div class="flex items-start gap-3">
                <div class="w-9 h-9 rounded-xl bg-ink-100 text-ink-600 flex items-center justify-center flex-shrink-0">
                  <lucide-angular [img]="MailIcon" [size]="14"></lucide-angular>
                </div>
                <div class="min-w-0 flex-1">
                  <p class="text-xs text-ink-500">Címzett</p>
                  <p class="text-sm font-medium text-ink-900 truncate">{{ parcel.receiverEmail }}</p>
                </div>
              </div>

              <div class="flex items-start gap-3">
                <div class="w-9 h-9 rounded-xl bg-ink-100 text-ink-600 flex items-center justify-center flex-shrink-0">
                  <lucide-angular [img]="WeightIcon" [size]="14"></lucide-angular>
                </div>
                <div class="min-w-0 flex-1">
                  <p class="text-xs text-ink-500">Súly</p>
                  <p class="text-sm font-medium text-ink-900">{{ parcel.weight | number:'1.2-2' }} kg</p>
                </div>
              </div>

              <div class="flex items-start gap-3">
                <div class="w-9 h-9 rounded-xl bg-ink-100 text-ink-600 flex items-center justify-center flex-shrink-0">
                  <lucide-angular [img]="BoxIcon" [size]="14"></lucide-angular>
                </div>
                <div class="min-w-0 flex-1">
                  <p class="text-xs text-ink-500">Méret</p>
                  <p class="text-sm font-medium text-ink-900">{{ sizeLabel(parcel.sizeCategory) }}</p>
                </div>
              </div>

              <div class="flex items-start gap-3 sm:col-span-2">
                <div class="w-9 h-9 rounded-xl bg-brand-50 text-brand-600 flex items-center justify-center flex-shrink-0">
                  <lucide-angular [img]="TruckIcon" [size]="14"></lucide-angular>
                </div>
                <div class="min-w-0 flex-1">
                  <p class="text-xs text-ink-500">Cél automata</p>
                  <p class="text-sm font-medium text-ink-900">
                    {{ parcel.targetApmCode || '—' }}
                  </p>
                </div>
              </div>

              @if (parcel.pickupCode) {
                <div class="sm:col-span-2 p-4 rounded-2xl bg-gradient-to-br from-success-50 to-brand-50 border border-success-100">
                  <div class="flex items-center justify-between gap-3">
                    <div class="min-w-0">
                      <p class="text-xs font-semibold uppercase tracking-wider text-success-700 flex items-center gap-1">
                        <lucide-angular [img]="CheckIcon" [size]="13"></lucide-angular>
                        Átvételi kód
                      </p>
                      <p class="text-2xl sm:text-3xl font-bold font-mono tracking-widest text-ink-900 mt-1">
                        {{ parcel.pickupCode }}
                      </p>
                      @if (parcel.pickupDeadline) {
                        <p class="text-xs text-ink-500 mt-1.5">
                          Átvehető eddig: {{ parcel.pickupDeadline | date: 'yyyy.MM.dd. HH:mm' }}
                        </p>
                      }
                    </div>
                    <button
                      type="button"
                      class="btn-secondary !p-2.5"
                      (click)="copyToClipboard(parcel.pickupCode!)"
                      title="Másolás vágólapra"
                    >
                      <lucide-angular [img]="CopyIcon" [size]="16"></lucide-angular>
                    </button>
                  </div>
                </div>
              }
            </div>
          </div>

          <!-- Műveletek -->
          @if (canPerformActions()) {
            <div class="grid grid-cols-1 md:grid-cols-2 gap-6 mb-6">
              <!-- Kiszállítás APM-be -->
              <div class="card">
                <div class="card-header">
                  <div class="flex items-center gap-2">
                    <lucide-angular [img]="TruckIcon" [size]="18" class="text-brand-600"></lucide-angular>
                    <h3 class="text-sm font-semibold text-ink-900">Kiszállítás automatába</h3>
                  </div>
                </div>
                <div class="card-body space-y-3">
                  <div>
                    <label class="form-label">Cél automata</label>
                    <select class="form-select" [(ngModel)]="deliverForm.apmId">
                      <option [ngValue]="null">— Válassz automatát —</option>
                      @for (apm of activeApms(); track apm.id) {
                        <option [ngValue]="apm.id">
                          {{ apm.apmCode }} • {{ apm.name }} ({{ apm.currentLoad }}/{{ apm.capacity }})
                        </option>
                      }
                    </select>
                  </div>
                  <div>
                    <label class="form-label">Művelet végrehajtója</label>
                    <input class="form-input" [(ngModel)]="deliverForm.performedBy" />
                  </div>
                  <button
                    class="btn-primary w-full"
                    [disabled]="!deliverForm.apmId || actionLoading()"
                    (click)="deliverToApm()"
                  >
                    <lucide-angular [img]="TruckIcon" [size]="16"></lucide-angular>
                    Kiszállítás megerősítése
                  </button>
                </div>
              </div>

              <!-- Átvétel -->
              <div class="card">
                <div class="card-header">
                  <div class="flex items-center gap-2">
                    <lucide-angular [img]="PickupIcon" [size]="18" class="text-success-600"></lucide-angular>
                    <h3 class="text-sm font-semibold text-ink-900">Átvétel rögzítése</h3>
                  </div>
                </div>
                <div class="card-body space-y-3">
                  <div>
                    <label class="form-label">Átvételi kód</label>
                    <input
                      class="form-input font-mono uppercase tracking-wider"
                      placeholder="ABCD1234"
                      maxlength="16"
                      [(ngModel)]="pickupForm.pickupCode"
                    />
                  </div>
                  <div>
                    <label class="form-label">Átvevő</label>
                    <input class="form-input" [(ngModel)]="pickupForm.performedBy" />
                  </div>
                  <button
                    class="btn-accent w-full"
                    [disabled]="!pickupForm.pickupCode || actionLoading()"
                    (click)="pickupParcel()"
                  >
                    <lucide-angular [img]="CheckIcon" [size]="16"></lucide-angular>
                    Átvétel megerősítése
                  </button>
                </div>
              </div>
            </div>
          }

          <!-- Tracking & audit -->
          <div class="grid grid-cols-1 md:grid-cols-2 gap-6">
            <div class="card">
              <div class="card-header">
                <div class="flex items-center gap-2">
                  <lucide-angular [img]="HistoryIcon" [size]="18" class="text-brand-600"></lucide-angular>
                  <h3 class="text-sm font-semibold text-ink-900">Csomag útja</h3>
                </div>
                <span class="badge-neutral">{{ trackings().length }}</span>
              </div>
              <div class="card-body">
                @if (trackings().length === 0) {
                  <p class="text-sm text-ink-500 text-center py-4">Nincs még tracking esemény.</p>
                } @else {
                  <ol class="relative border-l-2 border-ink-100 ml-2 space-y-4">
                    @for (track of trackings(); track track.id; let i = $index) {
                      <li class="ml-5 relative">
                        <span class="absolute -left-[1.6rem] top-1 w-3 h-3 rounded-full ring-4 ring-white"
                              [class.bg-brand-500]="i === 0"
                              [class.bg-ink-300]="i !== 0"></span>
                        <p class="text-sm font-semibold text-ink-900">{{ track.eventType }}</p>
                        <p class="text-xs text-ink-600 mt-0.5">{{ track.eventDescription }}</p>
                        <p class="text-[11px] text-ink-400 mt-1">
                          {{ track.eventDate | date: 'yyyy.MM.dd. HH:mm' }} • {{ track.createdBy }}
                        </p>
                      </li>
                    }
                  </ol>
                }
              </div>
            </div>

            <div class="card">
              <div class="card-header">
                <div class="flex items-center gap-2">
                  <lucide-angular [img]="ScrollIcon" [size]="18" class="text-brand-600"></lucide-angular>
                  <h3 class="text-sm font-semibold text-ink-900">Audit napló</h3>
                </div>
                <span class="badge-neutral">{{ auditLogs().length }}</span>
              </div>
              <div class="card-body">
                @if (auditLogs().length === 0) {
                  <p class="text-sm text-ink-500 text-center py-4">Nincs még audit bejegyzés.</p>
                } @else {
                  <ul class="space-y-3">
                    @for (log of auditLogs(); track log.id) {
                      <li class="flex items-start gap-3 p-3 rounded-xl bg-ink-50">
                        <span class="badge-info text-[10px]">{{ log.action }}</span>
                        <div class="flex-1 min-w-0">
                          <p class="text-sm text-ink-700">{{ log.details }}</p>
                          <p class="text-[11px] text-ink-400 mt-1">
                            {{ log.createdAt | date: 'yyyy.MM.dd. HH:mm' }} • {{ log.performedBy }}
                          </p>
                        </div>
                      </li>
                    }
                  </ul>
                }
              </div>
            </div>
          </div>
        } @else {
          <div class="card">
            <app-empty-state
              title="Válassz egy csomagot"
              description="A bal oldali listából kiválasztva itt jelennek meg a részletek és műveletek."
              [icon]="PackageIcon"
            />
          </div>
        }
      </div>
    </div>

    <!-- Új csomag modal -->
    @if (createOpen()) {
      <div class="fixed inset-0 bg-ink-900/50 backdrop-blur-sm z-50 flex items-end sm:items-center justify-center p-0 sm:p-6 animate-fade-in">
        <div class="bg-white w-full sm:max-w-lg sm:rounded-2xl rounded-t-2xl shadow-elevated max-h-[90vh] overflow-y-auto">
          <div class="card-header sticky top-0 bg-white">
            <div>
              <h2 class="text-base font-semibold text-ink-900">Új csomag létrehozása</h2>
              <p class="text-xs text-ink-500 mt-0.5">Add meg a feladó, címzett és cél automata adatait.</p>
            </div>
            <button class="btn-ghost !p-2" (click)="closeCreateModal()" aria-label="Bezár">
              <lucide-angular [img]="CloseIcon" [size]="18"></lucide-angular>
            </button>
          </div>

          <form class="p-6 space-y-4" (ngSubmit)="createParcel()">
            <div>
              <label class="form-label">Csomagszám</label>
              <input
                class="form-input font-mono uppercase"
                [class.error]="!!fieldErrors()['parcelNumber']"
                placeholder="PCL-ABC123"
                [(ngModel)]="parcelForm.parcelNumber"
                name="parcelNumber"
                required
              />
              @if (fieldErrors()['parcelNumber']) {
                <p class="form-error">
                  <lucide-angular [img]="AlertIcon" [size]="12"></lucide-angular>
                  {{ fieldErrors()['parcelNumber'] }}
                </p>
              } @else {
                <p class="form-hint">Formátum: PCL- előtaggal kezdődik (pl. PCL-ABC123).</p>
              }
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label class="form-label">Feladó e-mail</label>
                <input
                  type="email"
                  class="form-input"
                  [class.error]="!!fieldErrors()['senderEmail']"
                  [(ngModel)]="parcelForm.senderEmail"
                  name="senderEmail"
                  required
                />
                @if (fieldErrors()['senderEmail']) {
                  <p class="form-error">{{ fieldErrors()['senderEmail'] }}</p>
                }
              </div>
              <div>
                <label class="form-label">Címzett e-mail</label>
                <input
                  type="email"
                  class="form-input"
                  [class.error]="!!fieldErrors()['receiverEmail']"
                  [(ngModel)]="parcelForm.receiverEmail"
                  name="receiverEmail"
                  required
                />
                @if (fieldErrors()['receiverEmail']) {
                  <p class="form-error">{{ fieldErrors()['receiverEmail'] }}</p>
                }
              </div>
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label class="form-label">Cél automata</label>
                <select class="form-select" [(ngModel)]="parcelForm.targetApmId" name="apm" required>
                  <option [ngValue]="null">— Válassz —</option>
                  @for (apm of activeApms(); track apm.id) {
                    <option [ngValue]="apm.id">{{ apm.apmCode }} — {{ apm.name }}</option>
                  }
                </select>
                @if (fieldErrors()['targetApmId']) {
                  <p class="form-error">{{ fieldErrors()['targetApmId'] }}</p>
                }
              </div>
              <div>
                <label class="form-label">Méret</label>
                <select class="form-select" [(ngModel)]="parcelForm.sizeCategory" name="size">
                  <option value="SMALL">Kicsi</option>
                  <option value="MEDIUM">Közepes</option>
                  <option value="LARGE">Nagy</option>
                </select>
              </div>
            </div>

            <div>
              <label class="form-label">Súly (kg)</label>
              <input
                type="number"
                step="0.01"
                min="0.01"
                max="50"
                class="form-input"
                [class.error]="!!fieldErrors()['weight']"
                [(ngModel)]="parcelForm.weight"
                name="weight"
                required
              />
              @if (fieldErrors()['weight']) {
                <p class="form-error">{{ fieldErrors()['weight'] }}</p>
              } @else {
                <p class="form-hint">0,01 és 50 kg között.</p>
              }
            </div>

            <div class="flex items-center gap-2 justify-end pt-2">
              <button type="button" class="btn-secondary" (click)="closeCreateModal()">Mégse</button>
              <button type="submit" class="btn-primary" [disabled]="actionLoading()">
                <lucide-angular [img]="PlusIcon" [size]="16"></lucide-angular>
                Létrehozás
              </button>
            </div>
          </form>
        </div>
      </div>
    }
  `,
})
export class ParcelsPageComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly auth = inject(AuthService);
  private readonly toast = inject(ToastService);
  private readonly route = inject(ActivatedRoute);

  readonly parcels = signal<ParcelResponse[]>([]);
  readonly apms = signal<ApmResponse[]>([]);
  readonly trackings = signal<TrackingResponse[]>([]);
  readonly auditLogs = signal<AuditLogResponse[]>([]);
  readonly selectedId = signal<number | null>(null);
  readonly searchTerm = signal('');
  readonly activeFilter = signal<string>('ALL');
  readonly loading = signal(false);
  readonly actionLoading = signal(false);
  readonly createOpen = signal(false);
  readonly fieldErrors = signal<Record<string, string>>({});

  readonly statusFilters = [
    { value: 'ALL', label: 'Mind' },
    { value: 'REGISTERED', label: 'Új' },
    { value: 'READY_FOR_PICKUP', label: 'Átvehető' },
    { value: 'PICKED_UP', label: 'Átvéve' },
    { value: 'EXPIRED', label: 'Lejárt' },
  ];

  parcelForm: ParcelCreateRequest = this.emptyForm();
  deliverForm = { apmId: null as number | null, performedBy: '' };
  pickupForm = { pickupCode: '', performedBy: '' };

  readonly PackageIcon = Package;
  readonly PlusIcon = Plus;
  readonly SearchIcon = Search;
  readonly RefreshIcon = RefreshCcw;
  readonly TruckIcon = Truck;
  readonly PickupIcon = PackageCheck;
  readonly CheckIcon = CheckCircle2;
  readonly CopyIcon = Copy;
  readonly MailIcon = Mail;
  readonly ArrowIcon = ArrowRight;
  readonly CalendarIcon = Calendar;
  readonly WeightIcon = Weight;
  readonly BoxIcon = Box;
  readonly CloseIcon = X;
  readonly HistoryIcon = History;
  readonly ScrollIcon = ScrollText;
  readonly AlertIcon = AlertCircle;

  readonly selectedParcel = computed(() => this.parcels().find((p) => p.id === this.selectedId()));

  readonly activeApms = computed(() => this.apms().filter((a) => a.active));

  readonly filteredParcels = computed(() => {
    const term = this.searchTerm().trim().toLowerCase();
    const filter = this.activeFilter();
    return this.parcels().filter((p) => {
      if (filter !== 'ALL' && p.currentStatus !== filter) return false;
      if (!term) return true;
      return (
        p.parcelNumber.toLowerCase().includes(term) ||
        p.senderEmail.toLowerCase().includes(term) ||
        p.receiverEmail.toLowerCase().includes(term) ||
        (p.targetApmCode ?? '').toLowerCase().includes(term)
      );
    });
  });

  ngOnInit(): void {
    this.deliverForm.performedBy = this.auth.username || 'operator';
    this.pickupForm.performedBy = this.auth.username || 'client';
    void this.refresh();

    this.route.queryParamMap.subscribe((qp) => {
      const sel = qp.get('select');
      if (sel) {
        const id = Number(sel);
        if (!Number.isNaN(id)) {
          this.selectedId.set(id);
          void this.loadDetails(id);
        }
      }
    });
  }

  canCreate(): boolean {
    return this.auth.isAdmin || this.auth.isOperator;
  }

  canPerformActions(): boolean {
    return this.canCreate();
  }

  setFilter(value: string): void {
    this.activeFilter.set(value);
  }

  onSearchChange(value: string): void {
    this.searchTerm.set(value);
  }

  async refresh(): Promise<void> {
    if (!this.auth.token) return;
    this.loading.set(true);
    try {
      const [parcels, apms] = await Promise.all([
        firstValueFrom(this.api.getParcels(this.auth.token)),
        firstValueFrom(this.api.getApms(this.auth.token)),
      ]);
      this.parcels.set(parcels);
      this.apms.set(apms);

      if (!this.selectedId() && parcels.length > 0) {
        await this.selectParcel(parcels[0].id);
      } else if (this.selectedId()) {
        await this.loadDetails(this.selectedId()!);
      }
    } catch (err) {
      this.toast.error('Nem sikerült betölteni az adatokat', extractApiErrorMessage(err));
    } finally {
      this.loading.set(false);
    }
  }

  async selectParcel(id: number): Promise<void> {
    this.selectedId.set(id);
    await this.loadDetails(id);
  }

  async createParcel(): Promise<void> {
    this.fieldErrors.set({});
    this.actionLoading.set(true);
    try {
      const parcel = await firstValueFrom(this.api.createParcel(this.auth.token, this.parcelForm));
      this.toast.success('Csomag rögzítve', `${parcel.parcelNumber} sikeresen létrehozva.`);
      this.closeCreateModal();
      await this.refresh();
      await this.selectParcel(parcel.id);
    } catch (err) {
      this.fieldErrors.set(extractFieldErrors(err));
      this.toast.error('A létrehozás nem sikerült', extractApiErrorMessage(err));
    } finally {
      this.actionLoading.set(false);
    }
  }

  async deliverToApm(): Promise<void> {
    if (!this.selectedId() || !this.deliverForm.apmId) return;
    this.actionLoading.set(true);
    try {
      const parcel = await firstValueFrom(
        this.api.deliverParcel(this.auth.token, this.selectedId()!, {
          apmId: this.deliverForm.apmId,
          performedBy: this.deliverForm.performedBy,
        })
      );
      this.toast.success('Kiszállítva', `${parcel.parcelNumber} bekerült az automatába.`);
      await this.refresh();
    } catch (err) {
      this.toast.error('A kiszállítás nem sikerült', extractApiErrorMessage(err));
    } finally {
      this.actionLoading.set(false);
    }
  }

  async pickupParcel(): Promise<void> {
    if (!this.selectedId() || !this.pickupForm.pickupCode) return;
    this.actionLoading.set(true);
    try {
      const parcel = await firstValueFrom(
        this.api.pickupParcel(this.auth.token, this.selectedId()!, {
          pickupCode: this.pickupForm.pickupCode.toUpperCase().trim(),
          performedBy: this.pickupForm.performedBy,
        })
      );
      this.toast.success('Átvétel rögzítve', `${parcel.parcelNumber} átvétele megtörtént.`);
      this.pickupForm.pickupCode = '';
      await this.refresh();
    } catch (err) {
      this.toast.error('Az átvétel nem sikerült', extractApiErrorMessage(err));
    } finally {
      this.actionLoading.set(false);
    }
  }

  copyToClipboard(text: string): void {
    navigator.clipboard.writeText(text).then(
      () => this.toast.success('Másolva', 'A kód a vágólapon.'),
      () => this.toast.error('Másolás sikertelen')
    );
  }

  openCreateModal(): void {
    this.parcelForm = this.emptyForm();
    this.fieldErrors.set({});
    this.createOpen.set(true);
  }

  closeCreateModal(): void {
    this.createOpen.set(false);
  }

  sizeLabel(size: string): string {
    return PARCEL_SIZE_LABEL[size] ?? size;
  }

  private async loadDetails(parcelId: number): Promise<void> {
    try {
      const [trackings, auditLogs] = await Promise.all([
        firstValueFrom(this.api.getTrackings(this.auth.token, parcelId)),
        firstValueFrom(this.api.getAuditLogs(this.auth.token, parcelId)),
      ]);
      this.trackings.set(trackings);
      this.auditLogs.set(auditLogs);
    } catch (err) {
      this.toast.error('Nem sikerült betölteni az eseményeket', extractApiErrorMessage(err));
    }
  }

  private emptyForm(): ParcelCreateRequest {
    return {
      parcelNumber: '',
      senderEmail: '',
      receiverEmail: '',
      targetApmId: null,
      weight: null,
      sizeCategory: 'MEDIUM',
    };
  }
}
