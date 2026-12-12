import { DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, effect, inject, input, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { IconComponent } from '../shared/icon.component';
import { Observable, firstValueFrom } from 'rxjs';
import { ApiService } from '../api.service';
import { AuthService } from '../auth.service';
import {
  ApmResponse,
  AUDIT_ACTION_LABEL,
  AuditLogResponse,
  canTransition,
  ClientResponse,
  PARCEL_SIZE_LABEL,
  PARCEL_STATUS_LABEL,
  ParcelResponse,
  ParcelSize,
  ParcelStatus,
  PickupCodeResponse,
  TRACKING_EVENT_LABEL,
  TrackingResponse,
} from '../models';
import { EmptyStateComponent } from '../shared/empty-state.component';
import { extractApiErrorMessage, extractFieldErrors } from '../shared/error.util';
import { Icons } from '../shared/icons';
import { ModalComponent } from '../shared/modal.component';
import { StatusBadgeComponent } from '../shared/status-badge.component';
import { ToastService } from '../shared/toast.service';
import { UtcDatePipe } from '../shared/utc-date.pipe';

type ModalKind = 'create' | 'edit' | 'deliver' | 'pickup' | 'delete' | null;

const ALL_STATUSES: ParcelStatus[] = [
  'REGISTERED',
  'IN_TRANSIT',
  'AT_DEPOT',
  'READY_FOR_PICKUP',
  'PICKED_UP',
  'EXPIRED',
  'RETURNED',
];

/**
 * Csomagok: lista kereséssel és állapotszűrővel, részletek, nyomkövetés, audit,
 * valamint az aktuális állapotban megengedett műveletek (az állapotgép szerint).
 * Munkatárs minden csomagot lát és kezel; ügyfél csak a sajátjait, és a neki címzett
 * átvehető csomagnál lekérheti az átvételi kódot.
 */
@Component({
  selector: 'app-parcels-page',
  imports: [
    DecimalPipe,
    ReactiveFormsModule,
    IconComponent,
    StatusBadgeComponent,
    EmptyStateComponent,
    ModalComponent,
    UtcDatePipe,
  ],
  templateUrl: './parcels-page.component.html',
  styleUrl: './parcels-page.component.css',
})
export class ParcelsPageComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder).nonNullable;
  protected readonly auth = inject(AuthService);

  /** ?select=<id> query paraméter (pl. a dashboardról). */
  readonly select = input<string>();

  protected readonly icons = Icons;
  protected readonly statuses = ALL_STATUSES;
  protected readonly sizes: ParcelSize[] = ['SMALL', 'MEDIUM', 'LARGE'];
  protected readonly statusLabel = PARCEL_STATUS_LABEL;
  protected readonly sizeLabel = PARCEL_SIZE_LABEL;
  protected readonly eventLabel = TRACKING_EVENT_LABEL;
  protected readonly actionLabel = AUDIT_ACTION_LABEL;

  protected readonly parcels = signal<ParcelResponse[]>([]);
  protected readonly apms = signal<ApmResponse[]>([]);
  protected readonly clients = signal<ClientResponse[]>([]);
  protected readonly trackings = signal<TrackingResponse[]>([]);
  protected readonly auditLogs = signal<AuditLogResponse[]>([]);
  protected readonly pickupInfo = signal<PickupCodeResponse | null>(null);
  protected readonly selectedId = signal<number | null>(null);
  protected readonly search = signal('');
  protected readonly statusFilter = signal<ParcelStatus | 'ALL'>('ALL');
  protected readonly loading = signal(false);
  protected readonly busy = signal(false);
  protected readonly modal = signal<ModalKind>(null);
  protected readonly fieldErrors = signal<Record<string, string>>({});
  protected readonly modalSubmitted = signal(false);

  protected readonly createForm = this.fb.group({
    parcelNumber: ['', [Validators.required, Validators.pattern(/^PCL-[A-Z0-9-]{3,30}$/i)]],
    senderEmail: ['', [Validators.required, Validators.email]],
    receiverEmail: ['', [Validators.required, Validators.email]],
    targetApmId: [0, [Validators.required, Validators.min(1)]],
    weight: [1, [Validators.required, Validators.min(0.01), Validators.max(50)]],
    sizeCategory: ['MEDIUM' as ParcelSize, Validators.required],
  });

  protected readonly editForm = this.fb.group({
    targetApmId: [0, [Validators.required, Validators.min(1)]],
    weight: [1, [Validators.required, Validators.min(0.01), Validators.max(50)]],
    sizeCategory: ['MEDIUM' as ParcelSize, Validators.required],
  });

  protected readonly deliverForm = this.fb.group({
    apmId: [0, [Validators.required, Validators.min(1)]],
  });

  protected readonly pickupForm = this.fb.group({
    pickupCode: ['', [Validators.required, Validators.pattern(/^[A-Za-z0-9]{4,16}$/)]],
  });

  protected readonly selected = computed(() => this.parcels().find((p) => p.id === this.selectedId()) ?? null);
  protected readonly activeApms = computed(() => this.apms().filter((apm) => apm.active));

  protected readonly filtered = computed(() => {
    const term = this.search().trim().toLowerCase();
    const status = this.statusFilter();
    return this.parcels().filter(
      (p) =>
        (status === 'ALL' || p.currentStatus === status) &&
        (!term ||
          [p.parcelNumber, p.senderEmail, p.receiverEmail, p.senderName, p.receiverName, p.targetApmCode].some((v) =>
            (v ?? '').toLowerCase().includes(term),
          )),
    );
  });

  protected readonly countByStatus = computed(() => {
    const counts: Partial<Record<ParcelStatus, number>> = {};
    for (const parcel of this.parcels()) {
      counts[parcel.currentStatus] = (counts[parcel.currentStatus] ?? 0) + 1;
    }
    return counts;
  });

  /** A bejelentkezett ügyfél címzettje-e a kiválasztott csomagnak. */
  protected readonly isReceiver = computed(() => {
    const parcel = this.selected();
    return !!parcel && this.auth.isClient() && parcel.receiverId === this.auth.clientId();
  });

  constructor() {
    // Ha a query paraméter változik (pl. visszalépés), a kiválasztás is kövesse.
    effect(() => {
      const id = Number(this.select());
      if (Number.isInteger(id) && id > 0 && id !== this.selectedId()) {
        void this.choose(id, false);
      }
    });
  }

  ngOnInit(): void {
    void this.refresh();
  }

  // ---- Betöltés ----

  protected async refresh(): Promise<void> {
    this.loading.set(true);
    try {
      const requests: Promise<unknown>[] = [
        firstValueFrom(this.api.getParcels()).then((list) => this.parcels.set(list)),
        firstValueFrom(this.api.getApms()).then((list) => this.apms.set(list)),
      ];
      if (this.auth.isStaff()) {
        requests.push(firstValueFrom(this.api.getClients()).then((list) => this.clients.set(list)));
      }
      await Promise.all(requests);
      const current = this.selectedId();
      if (current && this.parcels().some((p) => p.id === current)) {
        await this.loadDetails(current);
      } else if (!current && this.parcels().length > 0) {
        await this.choose(this.parcels()[0].id, false);
      }
    } catch (err) {
      this.toast.error('Nem sikerült betölteni a csomagokat', extractApiErrorMessage(err));
    } finally {
      this.loading.set(false);
    }
  }

  protected async choose(id: number, updateUrl = true): Promise<void> {
    this.selectedId.set(id);
    this.pickupInfo.set(null);
    if (updateUrl) {
      void this.router.navigate([], { queryParams: { select: id }, replaceUrl: true });
    }
    await this.loadDetails(id);
  }

  private async loadDetails(id: number): Promise<void> {
    try {
      const trackings = firstValueFrom(this.api.getTrackings(id, 'desc'));
      const audit = this.auth.isStaff() ? firstValueFrom(this.api.getParcelAudit(id)) : Promise.resolve([]);
      const [trackingList, auditList] = await Promise.all([trackings, audit]);
      if (this.selectedId() === id) {
        this.trackings.set(trackingList);
        this.auditLogs.set(auditList);
      }
    } catch (err) {
      this.toast.error('Nem sikerült betölteni a csomag eseményeit', extractApiErrorMessage(err));
    }
  }

  // ---- Megengedett műveletek (a backend állapotgépének tükre) ----

  protected can(parcel: ParcelResponse, target: ParcelStatus): boolean {
    return this.auth.isStaff() && canTransition(parcel.currentStatus, target);
  }

  protected canEdit(parcel: ParcelResponse): boolean {
    return this.auth.isStaff() && ['REGISTERED', 'IN_TRANSIT', 'AT_DEPOT'].includes(parcel.currentStatus);
  }

  protected canDelete(parcel: ParcelResponse): boolean {
    return this.auth.isAdmin() && parcel.currentStatus === 'REGISTERED';
  }

  protected isClosed(parcel: ParcelResponse): boolean {
    return parcel.currentStatus === 'PICKED_UP' || parcel.currentStatus === 'RETURNED';
  }

  // ---- Modális ablakok ----

  protected open(kind: Exclude<ModalKind, null>): void {
    const parcel = this.selected();
    this.fieldErrors.set({});
    this.modalSubmitted.set(false);
    if (kind === 'create') {
      this.createForm.reset();
    } else if (kind === 'edit' && parcel) {
      this.editForm.reset({ targetApmId: parcel.targetApmId, weight: parcel.weight, sizeCategory: parcel.sizeCategory });
    } else if (kind === 'deliver' && parcel) {
      this.deliverForm.reset({ apmId: parcel.targetApmId });
    } else if (kind === 'pickup') {
      this.pickupForm.reset({ pickupCode: '' });
    }
    this.modal.set(kind);
  }

  protected closeModal(): void {
    this.modal.set(null);
  }

  protected fieldInvalid(form: 'create' | 'edit' | 'deliver' | 'pickup', name: string): boolean {
    const groups: Record<typeof form, AbstractControl> = {
      create: this.createForm,
      edit: this.editForm,
      deliver: this.deliverForm,
      pickup: this.pickupForm,
    };
    const control = groups[form].get(name);
    return (!!control && control.invalid && (control.touched || this.modalSubmitted())) || !!this.fieldErrors()[name];
  }

  // ---- Műveletek ----

  protected async createParcel(): Promise<void> {
    this.modalSubmitted.set(true);
    if (this.createForm.invalid) {
      this.createForm.markAllAsTouched();
      return;
    }
    const value = this.createForm.getRawValue();
    const created = await this.run(
      () => this.api.createParcel({ ...value, parcelNumber: value.parcelNumber.trim().toUpperCase() }),
      'Csomag rögzítve',
      true,
    );
    if (created) {
      this.closeModal();
      await this.refresh();
      await this.choose(created.id);
    }
  }

  protected async updateParcel(parcel: ParcelResponse): Promise<void> {
    this.modalSubmitted.set(true);
    if (this.editForm.invalid) {
      return;
    }
    if (await this.run(() => this.api.updateParcel(parcel.id, this.editForm.getRawValue()), 'Csomag módosítva', true)) {
      this.closeModal();
      await this.refresh();
    }
  }

  protected async changeStatus(parcel: ParcelResponse, status: ParcelStatus): Promise<void> {
    if (await this.run(() => this.api.changeParcelStatus(parcel.id, status), `Új állapot: ${PARCEL_STATUS_LABEL[status]}`)) {
      await this.refresh();
    }
  }

  protected async deliver(parcel: ParcelResponse): Promise<void> {
    this.modalSubmitted.set(true);
    if (this.deliverForm.invalid) {
      return;
    }
    const apmId = this.deliverForm.getRawValue().apmId;
    if (await this.run(() => this.api.deliverParcel(parcel.id, apmId), 'A csomag bekerült az automatába')) {
      this.closeModal();
      await this.refresh();
    }
  }

  protected async pickup(parcel: ParcelResponse): Promise<void> {
    this.modalSubmitted.set(true);
    if (this.pickupForm.invalid) {
      return;
    }
    const code = this.pickupForm.getRawValue().pickupCode.trim().toUpperCase();
    if (await this.run(() => this.api.pickupParcel(parcel.id, code), 'Átvétel rögzítve')) {
      this.closeModal();
      this.pickupInfo.set(null);
      await this.refresh();
    } else {
      // pl. lejárt határidő: a csomag állapota közben megváltozhatott
      await this.refresh();
    }
  }

  protected async returnToSender(parcel: ParcelResponse): Promise<void> {
    if (await this.run(() => this.api.returnParcel(parcel.id), 'A csomag visszaküldve a feladónak')) {
      await this.refresh();
    }
  }

  protected async deleteParcel(parcel: ParcelResponse): Promise<void> {
    if (await this.run(() => this.api.deleteParcel(parcel.id), 'Csomag törölve')) {
      this.closeModal();
      this.selectedId.set(null);
      this.trackings.set([]);
      this.auditLogs.set([]);
      await this.refresh();
    }
  }

  protected async showPickupCode(parcel: ParcelResponse): Promise<void> {
    try {
      this.pickupInfo.set(await firstValueFrom(this.api.getPickupCode(parcel.id)));
    } catch (err) {
      this.toast.error('Az átvételi kód nem kérhető le', extractApiErrorMessage(err));
    }
  }

  protected async copy(text: string): Promise<void> {
    try {
      await navigator.clipboard.writeText(text);
      this.toast.success('Átvételi kód a vágólapra másolva');
    } catch {
      this.toast.warning('A másolás nem sikerült', 'Jelöld ki és másold a kódot kézzel.');
    }
  }

  /** Közös hívás-kezelés: töltésjelzés, siker/hiba üzenet, mezőhibák. */
  private async run<T>(call: () => Observable<T>, successTitle: string, withFieldErrors = false): Promise<T | null> {
    this.busy.set(true);
    this.fieldErrors.set({});
    try {
      const result = await firstValueFrom(call());
      this.toast.success(successTitle);
      return result ?? (true as T);
    } catch (err) {
      if (withFieldErrors) {
        this.fieldErrors.set(extractFieldErrors(err));
      }
      this.toast.error('A művelet nem sikerült', extractApiErrorMessage(err));
      return null;
    } finally {
      this.busy.set(false);
    }
  }
}
