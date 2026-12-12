import { DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { IconComponent } from '../shared/icon.component';
import { firstValueFrom } from 'rxjs';
import { ApiService } from '../api.service';
import { AuthService } from '../auth.service';
import { ApmResponse } from '../models';
import { EmptyStateComponent } from '../shared/empty-state.component';
import { extractApiErrorMessage, extractFieldErrors } from '../shared/error.util';
import { utilizationPercent, utilizationTone } from '../shared/format';
import { Icons } from '../shared/icons';
import { ModalComponent } from '../shared/modal.component';
import { StatCardComponent } from '../shared/stat-card.component';
import { ToastService } from '../shared/toast.service';

type ApmField = 'apmCode' | 'name' | 'address' | 'zipcode' | 'city' | 'capacity';

/** Budapesti kerületek: a kiválasztott kerület kitölti az irányítószámot. */
const BUDAPEST_DISTRICTS = [
  ['1011', 'I.'], ['1024', 'II.'], ['1031', 'III.'], ['1041', 'IV.'], ['1051', 'V.'], ['1062', 'VI.'],
  ['1073', 'VII.'], ['1085', 'VIII.'], ['1093', 'IX.'], ['1101', 'X.'], ['1112', 'XI.'], ['1124', 'XII.'],
  ['1131', 'XIII.'], ['1141', 'XIV.'], ['1151', 'XV.'], ['1163', 'XVI.'], ['1171', 'XVII.'], ['1181', 'XVIII.'],
  ['1192', 'XIX.'], ['1203', 'XX.'], ['1211', 'XXI.'], ['1221', 'XXII.'], ['1237', 'XXIII.'],
].map(([zipcode, numeral]) => ({ zipcode, label: `${numeral} kerület` }));

/** Automaták: kihasználtság, keresés; ADMIN létrehozhat, aktiválhat és inaktiválhat. */
@Component({
  selector: 'app-apms-page',
  imports: [DecimalPipe, ReactiveFormsModule, IconComponent, StatCardComponent, EmptyStateComponent, ModalComponent],
  templateUrl: './apms-page.component.html',
  styleUrl: './apms-page.component.css',
})
export class ApmsPageComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  protected readonly auth = inject(AuthService);
  protected readonly icons = Icons;
  protected readonly districts = BUDAPEST_DISTRICTS;

  protected readonly apms = signal<ApmResponse[]>([]);
  protected readonly loading = signal(false);
  protected readonly busy = signal(false);
  protected readonly createOpen = signal(false);
  protected readonly submitted = signal(false);
  protected readonly fieldErrors = signal<Record<string, string>>({});
  protected readonly search = signal('');

  protected readonly form = inject(FormBuilder).nonNullable.group({
    apmCode: ['', [Validators.required, Validators.pattern(/^APM-[A-Z0-9-]{2,20}$/i)]],
    name: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(200)]],
    address: ['', [Validators.required, Validators.minLength(4), Validators.maxLength(255)]],
    zipcode: ['', [Validators.required, Validators.pattern(/^[0-9]{4,10}$/)]],
    city: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(120)]],
    capacity: [20, [Validators.required, Validators.min(1), Validators.max(1000)]],
  });

  private readonly city = toSignal(this.form.controls.city.valueChanges, { initialValue: '' });
  protected readonly isBudapest = computed(() => this.city().trim().toLowerCase() === 'budapest');

  protected readonly activeCount = computed(() => this.apms().filter((apm) => apm.active).length);
  protected readonly fullCount = computed(
    () => this.apms().filter((apm) => apm.active && apm.currentLoad >= apm.capacity).length,
  );
  protected readonly nearlyFullCount = computed(
    () =>
      this.apms().filter((apm) => {
        const percent = this.percent(apm);
        return apm.active && percent >= 80 && percent < 100;
      }).length,
  );
  protected readonly filtered = computed(() => {
    const term = this.search().trim().toLowerCase();
    return this.apms().filter(
      (apm) => !term || [apm.apmCode, apm.name, apm.city, apm.address].some((v) => v.toLowerCase().includes(term)),
    );
  });

  ngOnInit(): void {
    void this.refresh();
  }

  protected async refresh(): Promise<void> {
    this.loading.set(true);
    try {
      this.apms.set(await firstValueFrom(this.api.getApms()));
    } catch (err) {
      this.toast.error('Nem sikerült betölteni az automatákat', extractApiErrorMessage(err));
    } finally {
      this.loading.set(false);
    }
  }

  protected openCreate(): void {
    this.form.reset();
    this.submitted.set(false);
    this.fieldErrors.set({});
    this.createOpen.set(true);
  }

  protected invalid(name: ApmField): boolean {
    const control = this.form.controls[name];
    return (control.invalid && (control.touched || this.submitted())) || !!this.fieldErrors()[name];
  }

  protected selectDistrict(zipcode: string): void {
    if (zipcode) {
      this.form.controls.zipcode.setValue(zipcode);
    }
  }

  protected async create(): Promise<void> {
    this.submitted.set(true);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.busy.set(true);
    this.fieldErrors.set({});
    try {
      const value = this.form.getRawValue();
      const created = await firstValueFrom(this.api.createApm({ ...value, apmCode: value.apmCode.trim().toUpperCase() }));
      this.toast.success('Automata létrehozva', `${created.name} (${created.apmCode})`);
      this.createOpen.set(false);
      await this.refresh();
    } catch (err) {
      this.fieldErrors.set(extractFieldErrors(err));
      this.toast.error('A létrehozás nem sikerült', extractApiErrorMessage(err));
    } finally {
      this.busy.set(false);
    }
  }

  protected async toggleActive(apm: ApmResponse): Promise<void> {
    this.busy.set(true);
    try {
      const updated = await firstValueFrom(this.api.setApmActive(apm.id, !apm.active));
      this.apms.update((list) => list.map((item) => (item.id === updated.id ? updated : item)));
      this.toast.success(updated.active ? 'Automata aktiválva' : 'Automata inaktiválva', updated.name);
    } catch (err) {
      this.toast.error('A művelet nem sikerült', extractApiErrorMessage(err));
    } finally {
      this.busy.set(false);
    }
  }

  protected percent(apm: ApmResponse): number {
    return utilizationPercent(apm.currentLoad, apm.capacity);
  }

  protected utilClass(apm: ApmResponse, kind: 'text' | 'bg'): string {
    const tone = utilizationTone(this.percent(apm));
    const text = { danger: 'text-danger-700', warning: 'text-warning-800', success: 'text-success-700' };
    const bg = { danger: 'bg-danger-500', warning: 'bg-warning-500', success: 'bg-success-500' };
    return (kind === 'text' ? text : bg)[tone];
  }
}
