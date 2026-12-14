import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { ApiService } from './api.service';
import { LoginRequest, LoginResponse, UserRole } from './models';

/** A munkamenet adatai. A token csak a böngészőfül élettartamáig él (sessionStorage). */
export interface Session {
  token: string;
  expiresAt: string;
  username: string;
  role: UserRole;
  clientId: number | null;
}

const SESSION_KEY = 'parcelapi.session';

/**
 * Bejelentkezés, kijelentkezés és a munkamenet állapota (signalok).
 *
 * <ul>
 *   <li>A token sessionStorage-ban van: a fül bezárásával a munkamenet megszűnik.</li>
 *   <li>Lejárt tokent nem tölt vissza; a lejárat pillanatában automatikusan kiléptet.</li>
 *   <li>401-es API-válasz esetén (pl. letiltott fiók) az unauthorizedInterceptor hívja a
 *       {@link sessionExpired} metódust.</li>
 * </ul>
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);

  private readonly session = signal<Session | null>(null);
  private expiryTimer: ReturnType<typeof setTimeout> | null = null;

  readonly isAuthenticated = computed(() => this.session() !== null);
  readonly username = computed(() => this.session()?.username ?? '');
  readonly role = computed<UserRole | null>(() => this.session()?.role ?? null);
  readonly clientId = computed(() => this.session()?.clientId ?? null);
  readonly isAdmin = computed(() => this.role() === 'ADMIN');
  readonly isStaff = computed(() => this.role() === 'ADMIN' || this.role() === 'OPERATOR');
  readonly isClient = computed(() => this.role() === 'CLIENT');

  constructor() {
    this.restore();
  }

  /** Az aktuális token (vagy null), az authInterceptor használja. */
  token(): string | null {
    return this.session()?.token ?? null;
  }

  hasAnyRole(roles: readonly UserRole[]): boolean {
    const role = this.role();
    return role !== null && roles.includes(role);
  }

  /** Bejelentkezés után ide érkezik a felhasználó (szerepkör szerint). */
  homeUrl(): string {
    return this.isClient() ? '/parcels' : '/dashboard';
  }

  async login(request: LoginRequest): Promise<LoginResponse> {
    const response = await firstValueFrom(this.api.login(request));
    this.start({
      token: response.token,
      expiresAt: response.expiresAt,
      username: response.username,
      role: response.role,
      clientId: response.clientId,
    });
    return response;
  }

  logout(): void {
    this.clear();
    void this.router.navigate(['/login']);
  }

  /** Lejárt vagy visszavont munkamenet: kiléptetés, visszatérési címmel. */
  sessionExpired(): void {
    if (!this.session()) {
      return;
    }
    const returnUrl = this.router.url;
    this.clear();
    void this.router.navigate(['/login'], {
      queryParams: { reason: 'expired', returnUrl: returnUrl.startsWith('/login') ? null : returnUrl },
    });
  }

  private start(session: Session): void {
    this.session.set(session);
    sessionStorage.setItem(SESSION_KEY, JSON.stringify(session));
    this.scheduleExpiry(session);
  }

  private clear(): void {
    if (this.expiryTimer) {
      clearTimeout(this.expiryTimer);
      this.expiryTimer = null;
    }
    sessionStorage.removeItem(SESSION_KEY);
    this.session.set(null);
  }

  private restore(): void {
    const raw = sessionStorage.getItem(SESSION_KEY);
    if (!raw) {
      return;
    }
    try {
      const stored = JSON.parse(raw) as Session;
      if (stored.token && new Date(stored.expiresAt).getTime() > Date.now()) {
        this.session.set(stored);
        this.scheduleExpiry(stored);
        return;
      }
    } catch {
      // sérült tárolt adat: tiszta lappal indul a munkamenet
    }
    sessionStorage.removeItem(SESSION_KEY);
  }

  private scheduleExpiry(session: Session): void {
    if (this.expiryTimer) {
      clearTimeout(this.expiryTimer);
    }
    const remaining = new Date(session.expiresAt).getTime() - Date.now();
    // setTimeout legfeljebb ~24,8 napot tud várni; a tokenek ennél jóval rövidebbek
    this.expiryTimer = setTimeout(() => this.sessionExpired(), Math.max(0, Math.min(remaining, 2_147_000_000)));
  }
}
