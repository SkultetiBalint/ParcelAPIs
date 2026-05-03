import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { ApiService } from './api.service';
import { LoginRequest, LoginResponse } from './models';

const TOKEN_KEY = 'parcel_gateway_token';
const ROLE_KEY = 'parcel_gateway_role';
const USERNAME_KEY = 'parcel_gateway_username';

@Injectable({
  providedIn: 'root',
})
export class AuthService {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);

  // Signal-alapú állapot — a komponensek reaktívan figyelhetik.
  private readonly _token = signal<string>(localStorage.getItem(TOKEN_KEY) ?? '');
  private readonly _role = signal<string>(localStorage.getItem(ROLE_KEY) ?? '');
  private readonly _username = signal<string>(localStorage.getItem(USERNAME_KEY) ?? '');

  readonly tokenSig = this._token.asReadonly();
  readonly roleSig = this._role.asReadonly();
  readonly usernameSig = this._username.asReadonly();

  readonly isAuthenticatedSig = computed(() => !!this._token());
  readonly isAdminSig = computed(() => this._role() === 'ADMIN');
  readonly isOperatorSig = computed(() => this._role() === 'OPERATOR');
  readonly isClientSig = computed(() => this._role() === 'CLIENT');

  // === Kompatibilitás miatti getterek (a meglévő guard-ok használhatják) ===
  get token(): string { return this._token(); }
  get role(): string { return this._role(); }
  get username(): string { return this._username(); }
  get isAuthenticated(): boolean { return this.isAuthenticatedSig(); }
  get isAdmin(): boolean { return this.isAdminSig(); }
  get isOperator(): boolean { return this.isOperatorSig(); }
  get isClient(): boolean { return this.isClientSig(); }
  hasAnyRole(roles: string[]): boolean { return roles.includes(this._role()); }

  async login(request: LoginRequest): Promise<LoginResponse> {
    const response = await firstValueFrom(this.api.login(request));
    localStorage.setItem(TOKEN_KEY, response.token);
    localStorage.setItem(ROLE_KEY, response.role);
    localStorage.setItem(USERNAME_KEY, response.username);
    this._token.set(response.token);
    this._role.set(response.role);
    this._username.set(response.username);
    return response;
  }

  logout(): void {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(ROLE_KEY);
    localStorage.removeItem(USERNAME_KEY);
    this._token.set('');
    this._role.set('');
    this._username.set('');
    void this.router.navigate(['/login']);
  }
}
