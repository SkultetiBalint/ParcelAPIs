import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import {
  LucideAngularModule,
  Boxes,
  KeyRound,
  User,
  ShieldCheck,
  Cog,
  UserCircle2,
  ArrowRight,
  Eye,
  EyeOff,
  Sparkles,
} from 'lucide-angular';
import { AuthService } from '../auth.service';
import { ToastService } from '../shared/toast.service';
import { extractApiErrorMessage } from '../shared/error.util';

interface DemoUser {
  role: string;
  username: string;
  password: string;
  description: string;
  icon: any;
  color: string;
}

interface ActiveApmCountResponse {
  count: number;
}

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, LucideAngularModule],
  template: `
    <div class="min-h-screen w-full flex items-stretch">
      <div class="hidden lg:flex flex-col justify-between w-2/5 xl:w-1/2 p-12 relative overflow-hidden bg-gradient-to-br from-brand-700 via-brand-600 to-ink-900">
        <div class="absolute -top-20 -left-20 w-72 h-72 rounded-full bg-brand-400/30 blur-3xl"></div>
        <div class="absolute bottom-0 right-0 w-96 h-96 rounded-full bg-accent-400/20 blur-3xl"></div>
        <div class="absolute top-1/3 right-10 w-56 h-56 rounded-full bg-brand-300/20 blur-2xl"></div>

        <div class="relative z-10">
          <div class="flex items-center gap-3 text-white">
            <div class="w-12 h-12 rounded-2xl bg-white/15 backdrop-blur flex items-center justify-center">
              <lucide-angular [img]="BoxesIcon" [size]="24"></lucide-angular>
            </div>
            <span class="text-xl font-bold">ParcelAPI</span>
          </div>
        </div>

        <div class="relative z-10 text-white">
          <h2 class="text-4xl xl:text-5xl font-bold leading-tight mb-4">
            Csomagautomaták<br/>
            <span class="text-accent-300">egyetlen képernyőn.</span>
          </h2>
          <p class="text-brand-100 text-lg leading-relaxed max-w-lg">
            Kezeld az automatákat, kövesd nyomon a csomagok útját, küldj értesítéseket
            az ügyfeleknek — gyorsan, áttekinthetően.
          </p>

          <div class="grid grid-cols-3 gap-4 mt-12 max-w-md">
            <div class="text-center">
              <p class="text-3xl font-bold">3</p>
              <p class="text-xs text-brand-200 mt-1">szerepkör</p>
            </div>
            <div class="text-center">
              <p class="text-3xl font-bold">8</p>
              <p class="text-xs text-brand-200 mt-1">státusz</p>
            </div>
            <div class="text-center">
              <p class="text-3xl font-bold">{{ activeApmCount() ?? '—' }}</p>
              <p class="text-xs text-brand-200 mt-1">aktív automata</p>
            </div>
          </div>
        </div>

        <div class="relative z-10 text-brand-200 text-sm">
          ParcelAPI © 2026 — Szakdolgozati projekt
        </div>
      </div>

      <div class="flex-1 flex items-center justify-center p-6 sm:p-10">
        <div class="w-full max-w-md animate-fade-in">
          <div class="lg:hidden flex items-center gap-3 mb-10">
            <div class="w-11 h-11 rounded-xl bg-gradient-to-br from-brand-500 to-brand-700 flex items-center justify-center">
              <lucide-angular [img]="BoxesIcon" [size]="22" class="text-white"></lucide-angular>
            </div>
            <span class="text-lg font-bold text-ink-900">ParcelAPI</span>
          </div>

          <h1 class="text-2xl sm:text-3xl font-bold text-ink-900">Üdvözlünk újra!</h1>
          <p class="text-ink-500 mt-2">Jelentkezz be a folytatáshoz.</p>

          <form class="mt-8 space-y-4" (ngSubmit)="login()" #loginForm="ngForm" novalidate>
            <div>
              <label for="username" class="form-label">Felhasználónév</label>
              <div class="relative">
                <span class="absolute left-3.5 top-1/2 -translate-y-1/2 text-ink-400">
                  <lucide-angular [img]="UserIcon" [size]="16"></lucide-angular>
                </span>
                <input
                  id="username"
                  name="username"
                  type="text"
                  autocomplete="username"
                  class="form-input pl-10"
                  [class.error]="submitted() && !form.username"
                  placeholder="pl. apiuser"
                  [(ngModel)]="form.username"
                  required
                  minlength="3"
                />
              </div>
              @if (submitted() && !form.username) {
                <p class="form-error">A felhasználónév kötelező.</p>
              }
            </div>

            <div>
              <label for="password" class="form-label">Jelszó</label>
              <div class="relative">
                <span class="absolute left-3.5 top-1/2 -translate-y-1/2 text-ink-400">
                  <lucide-angular [img]="KeyIcon" [size]="16"></lucide-angular>
                </span>
                <input
                  id="password"
                  name="password"
                  [type]="showPassword() ? 'text' : 'password'"
                  autocomplete="current-password"
                  class="form-input pl-10 pr-11"
                  [class.error]="submitted() && !form.password"
                  placeholder="••••••••"
                  [(ngModel)]="form.password"
                  required
                  minlength="4"
                />
                <button
                  type="button"
                  class="absolute right-3 top-1/2 -translate-y-1/2 text-ink-400 hover:text-ink-700 transition-colors"
                  (click)="togglePassword()"
                  [attr.aria-label]="showPassword() ? 'Jelszó elrejtése' : 'Jelszó megjelenítése'"
                >
                  <lucide-angular [img]="showPassword() ? EyeOffIcon : EyeIcon" [size]="16"></lucide-angular>
                </button>
              </div>
              @if (submitted() && !form.password) {
                <p class="form-error">A jelszó kötelező.</p>
              }
            </div>

            <button
              type="submit"
              class="btn-primary w-full !py-3 !text-base"
              [disabled]="isLoading()"
            >
              @if (isLoading()) {
                <span class="inline-block w-4 h-4 border-2 border-white/40 border-t-white rounded-full animate-spin"></span>
                Belépés...
              } @else {
                Belépés
                <lucide-angular [img]="ArrowIcon" [size]="18"></lucide-angular>
              }
            </button>
          </form>

          <div class="mt-10">
            <div class="flex items-center gap-3 mb-4">
              <div class="h-px flex-1 bg-ink-200"></div>
              <span class="text-xs font-semibold uppercase tracking-wider text-ink-500 flex items-center gap-1">
                <lucide-angular [img]="SparklesIcon" [size]="13"></lucide-angular>
                Demo felhasználók
              </span>
              <div class="h-px flex-1 bg-ink-200"></div>
            </div>

            <div class="space-y-2">
              @for (user of demoUsers; track user.username) {
                <button
                  type="button"
                  class="w-full text-left p-3 rounded-xl border border-ink-200 hover:border-brand-300 hover:bg-brand-50/50 transition-all flex items-center gap-3 group"
                  (click)="useDemoUser(user)"
                >
                  <div class="w-9 h-9 rounded-lg flex items-center justify-center flex-shrink-0" [ngClass]="user.color">
                    <lucide-angular [img]="user.icon" [size]="16"></lucide-angular>
                  </div>
                  <div class="flex-1 min-w-0">
                    <p class="text-sm font-semibold text-ink-900">{{ user.role }}</p>
                    <p class="text-xs text-ink-500 truncate">{{ user.description }}</p>
                  </div>
                  <span class="text-ink-400 group-hover:text-brand-600 transition-colors">
                    <lucide-angular [img]="ArrowIcon" [size]="14"></lucide-angular>
                  </span>
                </button>
              }
            </div>
          </div>
        </div>
      </div>
    </div>
  `,
})
export class LoginPageComponent implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly toast = inject(ToastService);
  private readonly http = inject(HttpClient);

  private readonly gatewayBaseUrl = 'http://localhost:8082/gateway-api';

  readonly form = { username: '', password: '' };
  readonly isLoading = signal(false);
  readonly submitted = signal(false);
  readonly showPassword = signal(false);
  readonly activeApmCount = signal<number | null>(null);

  readonly BoxesIcon = Boxes;
  readonly KeyIcon = KeyRound;
  readonly UserIcon = User;
  readonly ShieldIcon = ShieldCheck;
  readonly OperatorIcon = Cog;
  readonly ClientIcon = UserCircle2;
  readonly ArrowIcon = ArrowRight;
  readonly EyeIcon = Eye;
  readonly EyeOffIcon = EyeOff;
  readonly SparklesIcon = Sparkles;

  readonly demoUsers: DemoUser[] = [
    {
      role: 'Adminisztrátor',
      username: 'admin',
      password: 'adminpass',
      description: 'Új automaták felvétele és teljes áttekintés.',
      icon: this.ShieldIcon,
      color: 'bg-brand-50 text-brand-600',
    },
    {
      role: 'Operátor',
      username: 'apiuser',
      password: 'apipass',
      description: 'Csomagok rögzítése és átadása az automatába.',
      icon: this.OperatorIcon,
      color: 'bg-accent-50 text-accent-600',
    },
    {
      role: 'Ügyfél',
      username: 'clientuser',
      password: 'clientpass',
      description: 'Csomagok és átvételi kódok megtekintése.',
      icon: this.ClientIcon,
      color: 'bg-success-50 text-success-700',
    },
  ];

  ngOnInit(): void {
    this.loadActiveApmCount();
  }

  private loadActiveApmCount(): void {
    this.http
      .get<ActiveApmCountResponse>(this.gatewayBaseUrl + '/public/stats/active-apm-count')
      .subscribe({
        next: (res) => {
          this.activeApmCount.set(res.count ?? 0);
        },
        error: () => {
          this.activeApmCount.set(0);
        },
      });
  }

  async login(): Promise<void> {
    this.submitted.set(true);
    if (!this.form.username || !this.form.password) {
      return;
    }
    this.isLoading.set(true);
    try {
      const res = await this.auth.login(this.form);
      this.toast.success('Sikeres bejelentkezés', `Üdv, ${res.username}!`);
      await this.router.navigate(['/dashboard']);
    } catch (err) {
      this.toast.error('Bejelentkezés sikertelen', extractApiErrorMessage(err, 'Hibás felhasználónév vagy jelszó.'));
    } finally {
      this.isLoading.set(false);
    }
  }

  useDemoUser(user: DemoUser): void {
    this.form.username = user.username;
    this.form.password = user.password;
    this.submitted.set(false);
  }

  togglePassword(): void {
    this.showPassword.set(!this.showPassword());
  }
}
