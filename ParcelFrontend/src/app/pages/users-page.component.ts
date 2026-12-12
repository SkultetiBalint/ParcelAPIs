import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { IconComponent } from '../shared/icon.component';
import { firstValueFrom } from 'rxjs';
import { ApiService } from '../api.service';
import { AuthService } from '../auth.service';
import { ClientResponse, ROLE_LABEL, UserResponse, UserRole } from '../models';
import { EmptyStateComponent } from '../shared/empty-state.component';
import { extractApiErrorMessage, extractFieldErrors } from '../shared/error.util';
import { Icons } from '../shared/icons';
import { ModalComponent } from '../shared/modal.component';
import { ToastService } from '../shared/toast.service';
import { UtcDatePipe } from '../shared/utc-date.pipe';

type UserField = 'username' | 'password' | 'role' | 'clientId';

/**
 * Felhasználói fiókok kezelése (csak ADMIN): fiók létrehozása szerepkörrel
 * (CLIENT fiókhoz ügyfél tartozik), fiók letiltása és engedélyezése.
 */
@Component({
  selector: 'app-users-page',
  imports: [ReactiveFormsModule, IconComponent, EmptyStateComponent, ModalComponent, UtcDatePipe],
  templateUrl: './users-page.component.html',
  styleUrl: './users-page.component.css',
})
export class UsersPageComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  protected readonly auth = inject(AuthService);
  protected readonly icons = Icons;
  protected readonly roles: UserRole[] = ['ADMIN', 'OPERATOR', 'CLIENT'];
  protected readonly roleLabel = ROLE_LABEL;

  protected readonly users = signal<UserResponse[]>([]);
  protected readonly clients = signal<ClientResponse[]>([]);
  protected readonly loading = signal(false);
  protected readonly busy = signal(false);
  protected readonly createOpen = signal(false);
  protected readonly submitted = signal(false);
  protected readonly fieldErrors = signal<Record<string, string>>({});

  protected readonly form = inject(FormBuilder).group({
    username: ['', [Validators.required, Validators.pattern(/^[a-z0-9._-]{3,64}$/)]],
    password: [
      '',
      [Validators.required, Validators.minLength(8), Validators.maxLength(128), Validators.pattern(/^(?=.*[A-Za-z])(?=.*[0-9]).*$/)],
    ],
    role: ['OPERATOR' as UserRole, Validators.required],
    clientId: [null as number | null],
  });

  private readonly role = toSignal(this.form.controls.role.valueChanges, { initialValue: 'OPERATOR' as UserRole | null });
  protected readonly needsClient = computed(() => this.role() === 'CLIENT');

  /** Ügyfelek, akikhez még nem tartozik fiók. */
  protected readonly availableClients = computed(() => {
    const taken = new Set(this.users().map((user) => user.clientId).filter((id) => id !== null));
    return this.clients().filter((client) => !taken.has(client.id));
  });

  ngOnInit(): void {
    void this.refresh();
  }

  protected async refresh(): Promise<void> {
    this.loading.set(true);
    try {
      const [users, clients] = await Promise.all([firstValueFrom(this.api.getUsers()), firstValueFrom(this.api.getClients())]);
      this.users.set(users);
      this.clients.set(clients);
    } catch (err) {
      this.toast.error('Nem sikerült betölteni a fiókokat', extractApiErrorMessage(err));
    } finally {
      this.loading.set(false);
    }
  }

  protected openCreate(): void {
    this.form.reset({ username: '', password: '', role: 'OPERATOR', clientId: null });
    this.submitted.set(false);
    this.fieldErrors.set({});
    this.createOpen.set(true);
  }

  protected invalid(name: UserField): boolean {
    const control = this.form.controls[name];
    const clientMissing = name === 'clientId' && this.needsClient() && control.value === null;
    return ((control.invalid || clientMissing) && (control.touched || this.submitted())) || !!this.fieldErrors()[name];
  }

  protected async create(): Promise<void> {
    this.submitted.set(true);
    const value = this.form.getRawValue();
    if (this.form.invalid || (this.needsClient() && value.clientId === null)) {
      this.form.markAllAsTouched();
      return;
    }
    this.busy.set(true);
    this.fieldErrors.set({});
    try {
      const created = await firstValueFrom(
        this.api.createUser({
          username: value.username ?? '',
          password: value.password ?? '',
          role: value.role ?? 'OPERATOR',
          clientId: value.role === 'CLIENT' ? value.clientId : null,
        }),
      );
      this.toast.success('Fiók létrehozva', created.username);
      this.createOpen.set(false);
      await this.refresh();
    } catch (err) {
      this.fieldErrors.set(extractFieldErrors(err));
      this.toast.error('A fiók létrehozása nem sikerült', extractApiErrorMessage(err));
    } finally {
      this.busy.set(false);
    }
  }

  protected async toggle(user: UserResponse): Promise<void> {
    this.busy.set(true);
    try {
      const updated = await firstValueFrom(this.api.setUserEnabled(user.id, !user.enabled));
      this.users.update((list) => list.map((item) => (item.id === updated.id ? updated : item)));
      this.toast.success(updated.enabled ? 'Fiók engedélyezve' : 'Fiók letiltva', updated.username);
    } catch (err) {
      this.toast.error('A művelet nem sikerült', extractApiErrorMessage(err));
    } finally {
      this.busy.set(false);
    }
  }
}
