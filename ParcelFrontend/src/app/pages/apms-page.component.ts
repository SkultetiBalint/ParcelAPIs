import { CommonModule, DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import {
  LucideAngularModule,
  Boxes,
  Plus,
  RefreshCcw,
  MapPin,
  Hash,
  Package,
  AlertTriangle,
  X,
  Search,
  CheckCircle2,
  AlertCircle,
  Power,
  PowerOff,
} from 'lucide-angular';
import { ApiService } from '../api.service';
import { AuthService } from '../auth.service';
import { ApmCreateRequest, ApmResponse } from '../models';
import { ToastService } from '../shared/toast.service';
import { extractApiErrorMessage, extractFieldErrors } from '../shared/error.util';
import { StatCardComponent } from '../shared/stat-card.component';
import { EmptyStateComponent } from '../shared/empty-state.component';

@Component({
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    DecimalPipe,
    LucideAngularModule,
    StatCardComponent,
    EmptyStateComponent,
  ],
  template: `
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-end sm:justify-between gap-4 mb-6">
      <div>
        <p class="text-xs font-semibold uppercase tracking-wider text-brand-600 mb-1.5">Hálózat</p>
        <h1 class="text-2xl sm:text-3xl font-bold text-ink-900">Csomagautomaták</h1>
        <p class="text-ink-500 mt-1.5 text-sm">
          A hálózat aktuális állapota és kihasználtsága.
        </p>
      </div>
      <div class="flex items-center gap-2">
        <button class="btn-secondary" (click)="refresh()" [disabled]="loading()">
          <lucide-angular [img]="RefreshIcon" [size]="16" [class.animate-spin]="loading()"></lucide-angular>
          <span class="hidden sm:inline">Frissítés</span>
        </button>
        @if (auth.isAdmin) {
          <button class="btn-primary" (click)="openCreate()">
            <lucide-angular [img]="PlusIcon" [size]="16"></lucide-angular>
            Új automata
          </button>
        }
      </div>
    </div>

    <!-- Stat sor -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
      <app-stat-card label="Összesen" [value]="apms().length" tone="brand" [icon]="BoxesIcon" />
      <app-stat-card label="Aktív" [value]="activeCount()" tone="success" [icon]="CheckIcon" />
      <app-stat-card label="Közel telített" [value]="nearlyFullCount()" sublabel="≥ 80% kihasználtság" tone="warning" [icon]="AlertIcon" />
      <app-stat-card label="Telített" [value]="fullCount()" tone="danger" [icon]="AlertIcon" />
    </div>

    <!-- Kereső -->
    <div class="card mb-6">
      <div class="p-4">
        <div class="relative">
          <span class="absolute left-3.5 top-1/2 -translate-y-1/2 text-ink-400">
            <lucide-angular [img]="SearchIcon" [size]="16"></lucide-angular>
          </span>
          <input
            type="search"
            class="form-input pl-10"
            placeholder="Keresés kód / név / város szerint..."
            [(ngModel)]="search"
          />
        </div>
      </div>
    </div>

    <!-- Lista -->
    @if (filteredApms().length === 0 && !loading()) {
      <div class="card">
        <app-empty-state
          [title]="search() ? 'Nincs találat' : 'Nincs még automata'"
          [description]="search() ? 'Próbálj más keresést.' : (auth.isAdmin ? 'Hozz létre egy új automatát.' : 'Hamarosan elérhetőek lesznek.')"
          [icon]="BoxesIcon"
        />
      </div>
    } @else {
      <div class="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
        @for (apm of filteredApms(); track apm.id) {
          <div class="card overflow-hidden hover:shadow-elevated transition-shadow">
            <!-- Top: ikon + cím -->
            <div class="p-5 pb-3 flex items-start gap-3">
              <div
                class="w-12 h-12 rounded-2xl flex items-center justify-center flex-shrink-0"
                [class.bg-brand-50]="apm.active"
                [class.text-brand-600]="apm.active"
                [class.bg-ink-100]="!apm.active"
                [class.text-ink-400]="!apm.active"
              >
                <lucide-angular [img]="BoxesIcon" [size]="22"></lucide-angular>
              </div>
              <div class="flex-1 min-w-0">
                <div class="flex items-start justify-between gap-2 mb-1">
                  <p class="text-base font-semibold text-ink-900 truncate">{{ apm.name }}</p>
                  @if (apm.active) {
                    <span class="badge-success">Aktív</span>
                  } @else {
                    <span class="badge-neutral">Inaktív</span>
                  }
                </div>
                <p class="text-xs text-ink-500 flex items-center gap-1.5 truncate font-mono">
                  <lucide-angular [img]="HashIcon" [size]="11"></lucide-angular>
                  {{ apm.apmCode }}
                </p>
                <p class="text-xs text-ink-500 mt-1 flex items-center gap-1.5 truncate">
                  <lucide-angular [img]="PinIcon" [size]="11"></lucide-angular>
                  {{ apm.zipcode }} {{ apm.city }}, {{ apm.address }}
                </p>
              </div>
            </div>

            <!-- Kihasználtság vizualizáció + admin gombok -->
            <div class="px-5 pb-5">
              <div class="flex items-center justify-between mb-1.5">
                <span class="text-xs font-medium text-ink-600 flex items-center gap-1">
                  <lucide-angular [img]="PackageIcon" [size]="12"></lucide-angular>
                  Kihasználtság
                </span>
                <span class="text-sm font-bold" [ngClass]="utilColor(percent(apm))">
                  {{ percent(apm) | number:'1.0-1' }}%
                </span>
              </div>
              <div class="h-2 rounded-full bg-ink-100 overflow-hidden">
                <div
                  class="h-full rounded-full transition-all duration-500"
                  [ngClass]="utilBg(percent(apm))"
                  [style.width.%]="percent(apm)"
                ></div>
              </div>
              <p class="text-xs text-ink-500 mt-2">
                {{ apm.currentLoad }} / {{ apm.capacity }} csomag
              </p>

              @if (auth.isAdmin) {
                <div class="mt-4 pt-3 border-t border-ink-100 flex items-center justify-between gap-2">
                  <span class="text-xs text-ink-500">Admin műveletek</span>
                  @if (apm.active) {
                    <button
                      type="button"
                      class="btn-ghost btn-sm !text-warning-700 hover:!bg-warning-50"
                      [disabled]="actionLoading()"
                      (click)="toggleActive(apm)"
                      [title]="apm.currentLoad > 0 ? 'Az automatában még csomagok vannak' : 'Inaktiválás'"
                    >
                      <lucide-angular [img]="PowerOffIcon" [size]="13"></lucide-angular>
                      Inaktiválás
                    </button>
                  } @else {
                    <button
                      type="button"
                      class="btn-ghost btn-sm !text-success-700 hover:!bg-success-50"
                      [disabled]="actionLoading()"
                      (click)="toggleActive(apm)"
                      title="Aktiválás"
                    >
                      <lucide-angular [img]="PowerIcon" [size]="13"></lucide-angular>
                      Aktiválás
                    </button>
                  }
                </div>
              }
            </div>
          </div>
        }
      </div>
    }

    <!-- Új automata modal -->
    @if (createOpen()) {
      <div class="fixed inset-0 bg-ink-900/50 backdrop-blur-sm z-50 flex items-end sm:items-center justify-center p-0 sm:p-6 animate-fade-in">
        <div class="bg-white w-full sm:max-w-lg sm:rounded-2xl rounded-t-2xl shadow-elevated max-h-[90vh] overflow-y-auto">
          <div class="card-header sticky top-0 bg-white">
            <div>
              <h2 class="text-base font-semibold text-ink-900">Új automata létrehozása</h2>
              <p class="text-xs text-ink-500 mt-0.5">Add meg az új automata adatait.</p>
            </div>
            <button class="btn-ghost !p-2" (click)="closeCreate()" aria-label="Bezár">
              <lucide-angular [img]="CloseIcon" [size]="18"></lucide-angular>
            </button>
          </div>

          <form class="p-6 space-y-4" (ngSubmit)="createApm()">
            <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label class="form-label">APM kód</label>
                <input
                  class="form-input font-mono uppercase"
                  [class.error]="!!fieldErrors()['apmCode']"
                  placeholder="APM-BP01"
                  [(ngModel)]="form.apmCode"
                  name="apmCode"
                />
                @if (fieldErrors()['apmCode']) {
                  <p class="form-error">{{ fieldErrors()['apmCode'] }}</p>
                }
              </div>
              <div>
                <label class="form-label">Név</label>
                <input
                  class="form-input"
                  [class.error]="!!fieldErrors()['name']"
                  placeholder="Budapest, Astoria"
                  [(ngModel)]="form.name"
                  name="name"
                />
                @if (fieldErrors()['name']) {
                  <p class="form-error">{{ fieldErrors()['name'] }}</p>
                }
              </div>
            </div>

            <div>
              <label class="form-label">Cím</label>
              <input
                class="form-input"
                [class.error]="!!fieldErrors()['address']"
                placeholder="Rákóczi út 1."
                [(ngModel)]="form.address"
                name="address"
              />
              @if (fieldErrors()['address']) {
                <p class="form-error">{{ fieldErrors()['address'] }}</p>
              }
            </div>

            @if (isBudapest()) {
              <div>
                <label class="form-label">Kerület</label>
                <select
                  class="form-select"
                  [(ngModel)]="selectedDistrict"
                  (ngModelChange)="onDistrictChange($event)"
                  name="district"
                >
                  <option [ngValue]="null">— Válassz kerületet —</option>
                  @for (d of budapestDistricts; track d.value) {
                    <option [ngValue]="d.value">{{ d.label }}</option>
                  }
                </select>
                <p class="form-hint">A kerület kiválasztása az irányítószámot is automatikusan kitölti.</p>
              </div>
            }

            <div class="grid grid-cols-3 gap-4">
              <div>
                <label class="form-label">Irányítószám</label>
                <input
                  class="form-input"
                  [class.error]="!!fieldErrors()['zipcode']"
                  placeholder="1088"
                  [(ngModel)]="form.zipcode"
                  name="zipcode"
                />
                @if (fieldErrors()['zipcode']) {
                  <p class="form-error">{{ fieldErrors()['zipcode'] }}</p>
                }
              </div>
              <div class="col-span-2">
                <label class="form-label">Város</label>
                <input
                  class="form-input"
                  [class.error]="!!fieldErrors()['city']"
                  placeholder="Budapest"
                  [(ngModel)]="form.city"
                  name="city"
                />
                @if (fieldErrors()['city']) {
                  <p class="form-error">{{ fieldErrors()['city'] }}</p>
                }
              </div>
            </div>

            <div>
              <label class="form-label">Kapacitás</label>
              <input
                type="number"
                min="1"
                max="1000"
                class="form-input"
                [class.error]="!!fieldErrors()['capacity']"
                placeholder="20"
                [(ngModel)]="form.capacity"
                name="capacity"
              />
              @if (fieldErrors()['capacity']) {
                <p class="form-error">{{ fieldErrors()['capacity'] }}</p>
              } @else {
                <p class="form-hint">1 és 1000 közötti egész szám.</p>
              }
            </div>

            <div class="flex items-center justify-end gap-2 pt-2">
              <button type="button" class="btn-secondary" (click)="closeCreate()">Mégse</button>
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
export class ApmsPageComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly auth = inject(AuthService);
  private readonly toast = inject(ToastService);

  readonly apms = signal<ApmResponse[]>([]);
  readonly loading = signal(false);
  readonly actionLoading = signal(false);
  readonly createOpen = signal(false);
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly search = signal('');

  form: ApmCreateRequest = this.emptyForm();
  selectedDistrict: string | null = null;

  /** Budapesti kerületek — érték = irányítószám alapja, label = római számos forma. */
  readonly budapestDistricts = [
    { value: '1011', label: 'I. kerület — Budavár' },
    { value: '1024', label: 'II. kerület' },
    { value: '1031', label: 'III. kerület — Óbuda-Békásmegyer' },
    { value: '1041', label: 'IV. kerület — Újpest' },
    { value: '1051', label: 'V. kerület — Belváros-Lipótváros' },
    { value: '1062', label: 'VI. kerület — Terézváros' },
    { value: '1073', label: 'VII. kerület — Erzsébetváros' },
    { value: '1085', label: 'VIII. kerület — Józsefváros' },
    { value: '1093', label: 'IX. kerület — Ferencváros' },
    { value: '1101', label: 'X. kerület — Kőbánya' },
    { value: '1112', label: 'XI. kerület — Újbuda' },
    { value: '1124', label: 'XII. kerület — Hegyvidék' },
    { value: '1131', label: 'XIII. kerület' },
    { value: '1141', label: 'XIV. kerület — Zugló' },
    { value: '1151', label: 'XV. kerület' },
    { value: '1163', label: 'XVI. kerület' },
    { value: '1171', label: 'XVII. kerület — Rákosmente' },
    { value: '1181', label: 'XVIII. kerület — Pestszentlőrinc' },
    { value: '1192', label: 'XIX. kerület — Kispest' },
    { value: '1203', label: 'XX. kerület — Pesterzsébet' },
    { value: '1211', label: 'XXI. kerület — Csepel' },
    { value: '1221', label: 'XXII. kerület — Budafok-Tétény' },
    { value: '1237', label: 'XXIII. kerület — Soroksár' },
  ];

  readonly BoxesIcon = Boxes;
  readonly PlusIcon = Plus;
  readonly RefreshIcon = RefreshCcw;
  readonly PinIcon = MapPin;
  readonly HashIcon = Hash;
  readonly PackageIcon = Package;
  readonly AlertIcon = AlertTriangle;
  readonly CloseIcon = X;
  readonly SearchIcon = Search;
  readonly CheckIcon = CheckCircle2;
  readonly InfoIcon = AlertCircle;
  readonly PowerIcon = Power;
  readonly PowerOffIcon = PowerOff;

  readonly activeCount = computed(() => this.apms().filter((a) => a.active).length);
  readonly fullCount = computed(() => this.apms().filter((a) => a.active && a.capacity > 0 && a.currentLoad >= a.capacity).length);
  readonly nearlyFullCount = computed(
    () => this.apms().filter((a) => a.active && a.capacity > 0 && a.currentLoad / a.capacity >= 0.8 && a.currentLoad < a.capacity).length
  );

  readonly filteredApms = computed(() => {
    const term = this.search().trim().toLowerCase();
    if (!term) return this.apms();
    return this.apms().filter((a) =>
      a.apmCode.toLowerCase().includes(term) ||
      a.name.toLowerCase().includes(term) ||
      a.city.toLowerCase().includes(term)
    );
  });

  ngOnInit(): void {
    void this.refresh();
  }

  async refresh(): Promise<void> {
    if (!this.auth.token) return;
    this.loading.set(true);
    try {
      this.apms.set(await firstValueFrom(this.api.getApms(this.auth.token)));
    } catch (err) {
      this.toast.error('Nem sikerült betölteni az automatákat', extractApiErrorMessage(err));
    } finally {
      this.loading.set(false);
    }
  }

  async createApm(): Promise<void> {
    if (!this.auth.isAdmin) return;
    this.actionLoading.set(true);
    this.fieldErrors.set({});
    try {
      const created = await firstValueFrom(
        this.api.createApm(this.auth.token, this.form, this.auth.username || 'admin')
      );
      this.toast.success('Automata létrehozva', `${created.name} (${created.apmCode}) sikeresen mentve.`);
      this.closeCreate();
      await this.refresh();
    } catch (err) {
      this.fieldErrors.set(extractFieldErrors(err));
      this.toast.error('A létrehozás sikertelen', extractApiErrorMessage(err));
    } finally {
      this.actionLoading.set(false);
    }
  }

  isBudapest(): boolean {
    return (this.form.city ?? '').trim().toLowerCase() === 'budapest';
  }

  onDistrictChange(zip: string | null): void {
    this.selectedDistrict = zip;
    if (zip) {
      this.form.zipcode = zip;
    }
  }

  async toggleActive(apm: ApmResponse): Promise<void> {
    if (!this.auth.isAdmin) return;
    this.actionLoading.set(true);
    try {
      const updated = await firstValueFrom(
        this.api.setApmActive(this.auth.token, apm.id, !apm.active, this.auth.username || 'admin')
      );
      this.apms.update((list) => list.map((a) => (a.id === updated.id ? updated : a)));
      this.toast.success(
        updated.active ? 'Automata aktiválva' : 'Automata inaktiválva',
        `${updated.name} (${updated.apmCode})`
      );
    } catch (err) {
      this.toast.error('A művelet nem sikerült', extractApiErrorMessage(err));
    } finally {
      this.actionLoading.set(false);
    }
  }

  openCreate(): void {
    this.form = this.emptyForm();
    this.selectedDistrict = null;
    this.fieldErrors.set({});
    this.createOpen.set(true);
  }

  closeCreate(): void {
    this.createOpen.set(false);
  }

  percent(apm: ApmResponse): number {
    if (!apm.capacity) return 0;
    return Math.min(100, (apm.currentLoad / apm.capacity) * 100);
  }

  utilColor(p: number): string {
    if (p >= 100) return 'text-danger-600';
    if (p >= 80) return 'text-warning-600';
    if (p >= 50) return 'text-brand-600';
    return 'text-success-600';
  }

  utilBg(p: number): string {
    if (p >= 100) return 'bg-danger-500';
    if (p >= 80) return 'bg-warning-500';
    if (p >= 50) return 'bg-brand-500';
    return 'bg-success-500';
  }

  private emptyForm(): ApmCreateRequest {
    return {
      apmCode: '',
      name: '',
      address: '',
      zipcode: '',
      city: '',
      capacity: null,
    };
  }
}
