import { CommonModule, DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import {
  LucideAngularModule,
  Users,
  UserPlus,
  RefreshCcw,
  Search,
  Mail,
  Phone,
  MapPin,
  X,
  ShieldCheck,
  Cog,
  UserCircle2,
  Pencil,
} from 'lucide-angular';
import { ApiService } from '../api.service';
import { AuthService } from '../auth.service';
import { ClientCreateRequest, ClientResponse, ClientUpdateRequest, ROLE_LABEL } from '../models';
import { ToastService } from '../shared/toast.service';
import { extractApiErrorMessage, extractFieldErrors } from '../shared/error.util';
import { EmptyStateComponent } from '../shared/empty-state.component';
import { StatCardComponent } from '../shared/stat-card.component';

@Component({
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    DatePipe,
    LucideAngularModule,
    EmptyStateComponent,
    StatCardComponent,
  ],
  template: `
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-end sm:justify-between gap-4 mb-6">
      <div>
        <p class="text-xs font-semibold uppercase tracking-wider text-brand-600 mb-1.5">Ügyfelek</p>
        <h1 class="text-2xl sm:text-3xl font-bold text-ink-900">Ügyfél nyilvántartás</h1>
        <p class="text-ink-500 mt-1.5 text-sm">
          Új feladók és címzettek felvétele a rendszerbe.
        </p>
      </div>
      <div class="flex items-center gap-2">
        <button class="btn-secondary" (click)="refresh()" [disabled]="loading()">
          <lucide-angular [img]="RefreshIcon" [size]="16" [class.animate-spin]="loading()"></lucide-angular>
          <span class="hidden sm:inline">Frissítés</span>
        </button>
        @if (canCreate()) {
          <button class="btn-primary" (click)="openCreate()">
            <lucide-angular [img]="UserPlusIcon" [size]="16"></lucide-angular>
            Új ügyfél
          </button>
        }
      </div>
    </div>

    <!-- Statisztikák -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
      <app-stat-card label="Összes ügyfél" [value]="clients().length" tone="brand" [icon]="UsersIcon" />
      <app-stat-card label="Adminisztrátor" [value]="byRole('ADMIN')" tone="accent" [icon]="ShieldIcon" />
      <app-stat-card label="Operátor" [value]="byRole('OPERATOR')" tone="warning" [icon]="CogIcon" />
      <app-stat-card label="Vásárló" [value]="byRole('CLIENT')" tone="success" [icon]="UserIcon" />
    </div>

    <!-- Kereső -->
    <div class="card mb-6 p-4">
      <div class="relative">
        <span class="absolute left-3.5 top-1/2 -translate-y-1/2 text-ink-400">
          <lucide-angular [img]="SearchIcon" [size]="16"></lucide-angular>
        </span>
        <input
          type="search"
          class="form-input pl-10"
          placeholder="Keresés név, e-mail vagy város szerint..."
          [(ngModel)]="search"
        />
      </div>
    </div>

    <!-- Lista -->
    @if (filteredClients().length === 0 && !loading()) {
      <div class="card">
        <app-empty-state
          [title]="search() ? 'Nincs találat' : 'Nincs még ügyfél'"
          [description]="search() ? 'Próbálj más keresést.' : 'Hozz létre egy új ügyfelet.'"
          [icon]="UsersIcon"
        />
      </div>
    } @else {
      <div class="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
        @for (c of filteredClients(); track c.id) {
          <div class="card p-5 hover:shadow-elevated transition-shadow">
            <div class="flex items-start gap-3">
              <div class="w-12 h-12 rounded-2xl bg-gradient-to-br from-brand-400 to-brand-700 flex items-center justify-center text-white font-bold flex-shrink-0">
                {{ initials(c.clientName) }}
              </div>
              <div class="flex-1 min-w-0">
                <p class="text-base font-semibold text-ink-900 truncate">{{ c.clientName }}</p>
                <p class="text-xs text-ink-500 mt-0.5 flex items-center gap-1.5">
                  <span class="badge-info">{{ roleLabel(c.role) }}</span>
                  @if (c.status === 'ACTIVE') {
                    <span class="badge-success">Aktív</span>
                  } @else {
                    <span class="badge-neutral">{{ c.status }}</span>
                  }
                </p>
              </div>
            </div>

            <div class="mt-4 space-y-1.5 text-sm">
              <div class="flex items-center gap-2 text-ink-600">
                <lucide-angular [img]="MailIcon" [size]="13" class="text-ink-400 flex-shrink-0"></lucide-angular>
                <span class="truncate">{{ c.email }}</span>
              </div>
              <div class="flex items-center gap-2 text-ink-600">
                <lucide-angular [img]="PhoneIcon" [size]="13" class="text-ink-400 flex-shrink-0"></lucide-angular>
                <span>{{ c.phone }}</span>
              </div>
              <div class="flex items-start gap-2 text-ink-600">
                <lucide-angular [img]="PinIcon" [size]="13" class="text-ink-400 mt-0.5 flex-shrink-0"></lucide-angular>
                <span class="truncate">{{ c.zipcode }} {{ c.city }}, {{ c.address }}</span>
              </div>
            </div>

            <div class="flex items-center justify-between mt-3 pt-3 border-t border-ink-100">
              <p class="text-[11px] text-ink-400">
                Regisztrálva: {{ c.createdAt | date: 'yyyy.MM.dd. HH:mm' }}
              </p>
              @if (auth.isAdmin) {
                <button
                  type="button"
                  class="btn-ghost btn-sm"
                  (click)="openEdit(c)"
                  title="Szerepkör módosítása"
                >
                  <lucide-angular [img]="EditIcon" [size]="13"></lucide-angular>
                  Szerepkör
                </button>
              }
            </div>
          </div>
        }
      </div>
    }

    <!-- Szerkesztés modal -->
    @if (editOpen()) {
      <div class="fixed inset-0 bg-ink-900/50 backdrop-blur-sm z-50 flex items-end sm:items-center justify-center p-0 sm:p-6 animate-fade-in">
        <div class="bg-white w-full sm:max-w-md sm:rounded-2xl rounded-t-2xl shadow-elevated max-h-[90vh] overflow-y-auto">
          <div class="card-header sticky top-0 bg-white">
            <div>
              <h2 class="text-base font-semibold text-ink-900">Ügyfél szerkesztése</h2>
              @if (editingClient(); as e) {
                <p class="text-xs text-ink-500 mt-0.5">{{ e.clientName }} — {{ e.email }}</p>
              }
            </div>
            <button class="btn-ghost !p-2" (click)="closeEdit()" aria-label="Bezár">
              <lucide-angular [img]="CloseIcon" [size]="18"></lucide-angular>
            </button>
          </div>

          <form class="p-6 space-y-4" (ngSubmit)="saveEdit()">
            <div>
              <label class="form-label">Teljes név</label>
              <input
                class="form-input"
                [class.error]="!!editFieldErrors()['clientName']"
                [(ngModel)]="editForm.clientName"
                name="editClientName"
              />
              @if (editFieldErrors()['clientName']) {
                <p class="form-error">{{ editFieldErrors()['clientName'] }}</p>
              }
            </div>

            <div>
              <label class="form-label">Telefonszám</label>
              <input
                class="form-input"
                [class.error]="!!editFieldErrors()['phone']"
                [(ngModel)]="editForm.phone"
                name="editPhone"
              />
              @if (editFieldErrors()['phone']) {
                <p class="form-error">{{ editFieldErrors()['phone'] }}</p>
              }
            </div>

            <div>
              <label class="form-label">Cím</label>
              <input
                class="form-input"
                [(ngModel)]="editForm.address"
                name="editAddress"
              />
            </div>

            <div class="grid grid-cols-3 gap-4">
              <div>
                <label class="form-label">Irányítószám</label>
                <input
                  class="form-input"
                  [(ngModel)]="editForm.zipcode"
                  name="editZipcode"
                />
              </div>
              <div class="col-span-2">
                <label class="form-label">Város</label>
                <input
                  class="form-input"
                  [(ngModel)]="editForm.city"
                  name="editCity"
                />
              </div>
            </div>

            <div>
              <label class="form-label">Szerepkör</label>
              <select class="form-select" [(ngModel)]="editForm.role" name="editRole">
                <option value="CLIENT">Vásárló</option>
                <option value="OPERATOR">Operátor</option>
                <option value="ADMIN">Adminisztrátor</option>
              </select>
              <p class="form-hint">A szerepkör csak nyilvántartási célt szolgál (nem auth-fiók).</p>
            </div>

            <div class="flex items-center justify-end gap-2 pt-2">
              <button type="button" class="btn-secondary" (click)="closeEdit()">Mégse</button>
              <button type="submit" class="btn-primary" [disabled]="actionLoading()">
                Mentés
              </button>
            </div>
          </form>
        </div>
      </div>
    }

    <!-- Új ügyfél modal -->
    @if (createOpen()) {
      <div class="fixed inset-0 bg-ink-900/50 backdrop-blur-sm z-50 flex items-end sm:items-center justify-center p-0 sm:p-6 animate-fade-in">
        <div class="bg-white w-full sm:max-w-lg sm:rounded-2xl rounded-t-2xl shadow-elevated max-h-[90vh] overflow-y-auto">
          <div class="card-header sticky top-0 bg-white">
            <div>
              <h2 class="text-base font-semibold text-ink-900">Új ügyfél felvétele</h2>
              <p class="text-xs text-ink-500 mt-0.5">A megadott e-mail cím egyedi kell legyen.</p>
            </div>
            <button class="btn-ghost !p-2" (click)="closeCreate()" aria-label="Bezár">
              <lucide-angular [img]="CloseIcon" [size]="18"></lucide-angular>
            </button>
          </div>

          <form class="p-6 space-y-4" (ngSubmit)="createClient()">
            <div>
              <label class="form-label">Teljes név</label>
              <input
                class="form-input"
                [class.error]="!!fieldErrors()['clientName']"
                placeholder="Pl. Nagy Anna"
                [(ngModel)]="form.clientName"
                name="clientName"
              />
              @if (fieldErrors()['clientName']) {
                <p class="form-error">{{ fieldErrors()['clientName'] }}</p>
              }
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label class="form-label">E-mail cím</label>
                <input
                  type="email"
                  class="form-input"
                  [class.error]="!!fieldErrors()['email']"
                  placeholder="anna@example.com"
                  [(ngModel)]="form.email"
                  name="email"
                />
                @if (fieldErrors()['email']) {
                  <p class="form-error">{{ fieldErrors()['email'] }}</p>
                }
              </div>
              <div>
                <label class="form-label">Telefonszám</label>
                <input
                  class="form-input"
                  [class.error]="!!fieldErrors()['phone']"
                  placeholder="+36301234567"
                  [(ngModel)]="form.phone"
                  name="phone"
                />
                @if (fieldErrors()['phone']) {
                  <p class="form-error">{{ fieldErrors()['phone'] }}</p>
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
              <label class="form-label">Szerepkör</label>
              <select class="form-select" [(ngModel)]="form.role" name="role">
                <option value="CLIENT">Vásárló (alapértelmezett)</option>
                <option value="OPERATOR">Operátor</option>
                <option value="ADMIN">Adminisztrátor</option>
              </select>
              <p class="form-hint">A szerepkör csak nyilvántartási célt szolgál a rendszerben.</p>
            </div>

            <div class="flex items-center justify-end gap-2 pt-2">
              <button type="button" class="btn-secondary" (click)="closeCreate()">Mégse</button>
              <button type="submit" class="btn-primary" [disabled]="actionLoading()">
                <lucide-angular [img]="UserPlusIcon" [size]="16"></lucide-angular>
                Létrehozás
              </button>
            </div>
          </form>
        </div>
      </div>
    }
  `,
})
export class ClientsPageComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly auth = inject(AuthService);
  private readonly toast = inject(ToastService);

  readonly clients = signal<ClientResponse[]>([]);
  readonly loading = signal(false);
  readonly actionLoading = signal(false);
  readonly createOpen = signal(false);
  readonly editOpen = signal(false);
  readonly editingClient = signal<ClientResponse | null>(null);
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly editFieldErrors = signal<Record<string, string>>({});
  readonly search = signal('');

  form: ClientCreateRequest = this.emptyForm();
  editForm: ClientUpdateRequest = this.emptyEditForm();

  readonly UsersIcon = Users;
  readonly UserPlusIcon = UserPlus;
  readonly RefreshIcon = RefreshCcw;
  readonly SearchIcon = Search;
  readonly MailIcon = Mail;
  readonly PhoneIcon = Phone;
  readonly PinIcon = MapPin;
  readonly CloseIcon = X;
  readonly ShieldIcon = ShieldCheck;
  readonly CogIcon = Cog;
  readonly UserIcon = UserCircle2;
  readonly EditIcon = Pencil;

  readonly filteredClients = computed(() => {
    const term = this.search().trim().toLowerCase();
    if (!term) return this.clients();
    return this.clients().filter((c) =>
      c.clientName.toLowerCase().includes(term) ||
      c.email.toLowerCase().includes(term) ||
      (c.city ?? '').toLowerCase().includes(term)
    );
  });

  ngOnInit(): void {
    void this.refresh();
  }

  canCreate(): boolean {
    return this.auth.isAdmin || this.auth.isOperator;
  }

  byRole(role: string): number {
    return this.clients().filter((c) => c.role === role).length;
  }

  initials(name: string): string {
    return (name || '?')
      .split(/\s+/)
      .filter(Boolean)
      .map((s) => s[0])
      .slice(0, 2)
      .join('')
      .toUpperCase();
  }

  roleLabel(role: string): string {
    return ROLE_LABEL[role] ?? role;
  }

  async refresh(): Promise<void> {
    if (!this.auth.token) return;
    this.loading.set(true);
    try {
      this.clients.set(await firstValueFrom(this.api.getClients(this.auth.token)));
    } catch (err) {
      this.toast.error('Nem sikerült betölteni az ügyfeleket', extractApiErrorMessage(err));
    } finally {
      this.loading.set(false);
    }
  }

  async createClient(): Promise<void> {
    if (!this.canCreate()) return;
    this.actionLoading.set(true);
    this.fieldErrors.set({});
    try {
      const created = await firstValueFrom(this.api.createClient(this.auth.token, this.form));
      this.toast.success('Ügyfél létrehozva', `${created.clientName} sikeresen mentve.`);
      this.closeCreate();
      await this.refresh();
    } catch (err) {
      this.fieldErrors.set(extractFieldErrors(err));
      this.toast.error('A létrehozás sikertelen', extractApiErrorMessage(err));
    } finally {
      this.actionLoading.set(false);
    }
  }

  openCreate(): void {
    this.form = this.emptyForm();
    this.fieldErrors.set({});
    this.createOpen.set(true);
  }

  closeCreate(): void {
    this.createOpen.set(false);
  }

  openEdit(c: ClientResponse): void {
    this.editingClient.set(c);
    this.editForm = {
      id: c.id,
      clientName: c.clientName,
      address: c.address,
      zipcode: c.zipcode,
      city: c.city,
      phone: c.phone,
      role: c.role,
    };
    this.editFieldErrors.set({});
    this.editOpen.set(true);
  }

  closeEdit(): void {
    this.editOpen.set(false);
    this.editingClient.set(null);
  }

  async saveEdit(): Promise<void> {
    if (!this.auth.isAdmin) return;
    this.actionLoading.set(true);
    this.editFieldErrors.set({});
    try {
      const updated = await firstValueFrom(this.api.updateClient(this.auth.token, this.editForm));
      this.toast.success('Mentve', `${updated.clientName} adatai frissítve.`);
      this.closeEdit();
      await this.refresh();
    } catch (err) {
      this.editFieldErrors.set(extractFieldErrors(err));
      this.toast.error('A mentés nem sikerült', extractApiErrorMessage(err));
    } finally {
      this.actionLoading.set(false);
    }
  }

  private emptyForm(): ClientCreateRequest {
    return {
      clientName: '',
      address: '',
      zipcode: '',
      city: '',
      phone: '',
      email: '',
      role: 'CLIENT',
    };
  }

  private emptyEditForm(): ClientUpdateRequest {
    return {
      id: 0,
      clientName: '',
      address: '',
      zipcode: '',
      city: '',
      phone: '',
      role: 'CLIENT',
    };
  }
}
