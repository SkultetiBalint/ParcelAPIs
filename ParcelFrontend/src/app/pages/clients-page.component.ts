import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { IconComponent } from '../shared/icon.component';
import { firstValueFrom } from 'rxjs';
import { ApiService } from '../api.service';
import { AuthService } from '../auth.service';
import { ClientResponse, TopSender } from '../models';
import { EmptyStateComponent } from '../shared/empty-state.component';
import { extractApiErrorMessage, extractFieldErrors } from '../shared/error.util';
import { Icons } from '../shared/icons';
import { ModalComponent } from '../shared/modal.component';
import { StatCardComponent } from '../shared/stat-card.component';
import { ToastService } from '../shared/toast.service';

type ClientField = 'clientName' | 'address' | 'zipcode' | 'city' | 'phone' | 'email';

/**
 * Ügyfél-nyilvántartás (ADMIN, OPERATOR): felvétel, módosítás (az e-mail nem
 * módosítható, mert a csomagok erre hivatkoznak), inaktiválás (ADMIN), valamint a
 * „legtöbbet feladók” és az „egy hónapja nem feladók” kimutatás.
 */
@Component({
  selector: 'app-clients-page',
  imports: [ReactiveFormsModule, IconComponent, StatCardComponent, EmptyStateComponent, ModalComponent],
  templateUrl: './clients-page.component.html',
  styleUrl: './clients-page.component.css',
})
export class ClientsPageComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  protected readonly auth = inject(AuthService);
  protected readonly icons = Icons;

  protected readonly clients = signal<ClientResponse[]>([]);
  protected readonly topSenders = signal<TopSender[]>([]);
  protected readonly inactiveSenders = signal<string[]>([]);
  protected readonly loading = signal(false);
  protected readonly busy = signal(false);
  protected readonly search = signal('');
  /** null: zárva; 'new': új ügyfél; egyébként a szerkesztett ügyfél. */
  protected readonly editing = signal<ClientResponse | 'new' | null>(null);
  protected readonly deactivating = signal<ClientResponse | null>(null);
  protected readonly submitted = signal(false);
  protected readonly fieldErrors = signal<Record<string, string>>({});

  protected readonly form = inject(FormBuilder).nonNullable.group({
    clientName: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(200)]],
    address: ['', [Validators.required, Validators.minLength(4), Validators.maxLength(255)]],
    zipcode: ['', [Validators.required, Validators.pattern(/^[0-9]{4,10}$/)]],
    city: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(120)]],
    phone: ['', [Validators.required, Validators.pattern(/^\+?[0-9]{9,15}$/)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(255)]],
  });

  protected readonly filtered = computed(() => {
    const term = this.search().trim().toLowerCase();
    return this.clients().filter(
      (client) => !term || [client.clientName, client.email, client.city].some((v) => v.toLowerCase().includes(term)),
    );
  });

  protected readonly isNew = computed(() => this.editing() === 'new');

  ngOnInit(): void {
    void this.refresh();
  }

  protected async refresh(): Promise<void> {
    this.loading.set(true);
    try {
      const [clients, top, inactive] = await Promise.all([
        firstValueFrom(this.api.getClients()),
        firstValueFrom(this.api.getTopSenders()),
        firstValueFrom(this.api.getInactiveSenders()),
      ]);
      this.clients.set(clients);
      this.topSenders.set(top);
      this.inactiveSenders.set(inactive);
    } catch (err) {
      this.toast.error('Nem sikerült betölteni az ügyfeleket', extractApiErrorMessage(err));
    } finally {
      this.loading.set(false);
    }
  }

  protected openCreate(): void {
    this.form.reset();
    this.form.controls.email.enable();
    this.openForm('new');
  }

  protected openEdit(client: ClientResponse): void {
    this.form.reset({
      clientName: client.clientName,
      address: client.address,
      zipcode: client.zipcode,
      city: client.city,
      phone: client.phone,
      email: client.email,
    });
    this.form.controls.email.disable();
    this.openForm(client);
  }

  private openForm(target: ClientResponse | 'new'): void {
    this.submitted.set(false);
    this.fieldErrors.set({});
    this.editing.set(target);
  }

  protected invalid(name: ClientField): boolean {
    const control = this.form.controls[name];
    return (control.invalid && (control.touched || this.submitted())) || !!this.fieldErrors()[name];
  }

  protected async save(): Promise<void> {
    this.submitted.set(true);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const target = this.editing();
    const { email, ...details } = this.form.getRawValue();
    this.busy.set(true);
    this.fieldErrors.set({});
    try {
      if (target === 'new') {
        const created = await firstValueFrom(this.api.createClient({ ...details, email }));
        this.toast.success('Ügyfél létrehozva', created.clientName);
      } else if (target) {
        await firstValueFrom(this.api.updateClient(target.id, details));
        this.toast.success('Ügyfél adatai mentve', details.clientName);
      }
      this.editing.set(null);
      await this.refresh();
    } catch (err) {
      this.fieldErrors.set(extractFieldErrors(err));
      this.toast.error('A mentés nem sikerült', extractApiErrorMessage(err));
    } finally {
      this.busy.set(false);
    }
  }

  protected async deactivate(client: ClientResponse): Promise<void> {
    this.busy.set(true);
    try {
      await firstValueFrom(this.api.deactivateClient(client.id));
      this.toast.success('Ügyfél inaktiválva', `${client.clientName} – a bejelentkezési fiókja is letiltva.`);
      this.deactivating.set(null);
      await this.refresh();
    } catch (err) {
      this.toast.error('Az inaktiválás nem sikerült', extractApiErrorMessage(err));
    } finally {
      this.busy.set(false);
    }
  }

  protected initials(name: string): string {
    return name
      .split(/\s+/)
      .filter(Boolean)
      .map((part) => part[0])
      .slice(0, 2)
      .join('')
      .toUpperCase();
  }
}
