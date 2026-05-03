import { CommonModule } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import {
  LucideAngularModule,
  LayoutDashboard,
  Package,
  Boxes,
  Bell,
  Users,
  LogOut,
  Menu,
  X,
  Sparkles,
  ShieldCheck,
  UserCircle2,
} from 'lucide-angular';
import { AuthService } from '../auth.service';
import { ROLE_LABEL } from '../models';

interface NavItem {
  label: string;
  path: string;
  icon: any;
  roles?: string[];
}

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [CommonModule, RouterOutlet, RouterLink, RouterLinkActive, LucideAngularModule],
  template: `
    <div class="min-h-screen flex">
      <!-- Mobil overlay -->
      @if (mobileOpen()) {
        <div
          class="fixed inset-0 bg-ink-900/40 backdrop-blur-sm z-40 lg:hidden animate-fade-in"
          (click)="mobileOpen.set(false)"
        ></div>
      }

      <!-- Sidebar -->
      <aside
        class="fixed lg:sticky top-0 left-0 h-screen w-72 bg-white border-r border-ink-100 z-50 flex flex-col
               transition-transform duration-300 lg:translate-x-0"
        [class.translate-x-0]="mobileOpen()"
        [class.-translate-x-full]="!mobileOpen()"
      >
        <!-- Brand -->
        <div class="flex items-center gap-3 px-6 py-5 border-b border-ink-100">
          <div class="w-10 h-10 rounded-xl bg-gradient-to-br from-brand-500 to-brand-700 flex items-center justify-center shadow-soft">
            <lucide-angular [img]="BoxesIcon" [size]="22" class="text-white"></lucide-angular>
          </div>
          <div class="min-w-0">
            <h1 class="text-base font-bold text-ink-900 leading-tight truncate">ParcelAPI</h1>
            <p class="text-xs text-ink-500">Csomagautomata kezelő</p>
          </div>
          <button class="ml-auto lg:hidden btn-ghost !p-1.5" (click)="mobileOpen.set(false)" aria-label="Bezár">
            <lucide-angular [img]="CloseIcon" [size]="18"></lucide-angular>
          </button>
        </div>

        <!-- Nav -->
        <nav class="flex-1 px-4 py-5 overflow-y-auto">
          <p class="px-3 text-[11px] font-semibold uppercase tracking-wider text-ink-400 mb-2">Menü</p>
          <ul class="space-y-1">
            @for (item of visibleNav(); track item.path) {
              <li>
                <a
                  [routerLink]="item.path"
                  routerLinkActive="active"
                  class="nav-item"
                  (click)="mobileOpen.set(false)"
                >
                  <lucide-angular [img]="item.icon" [size]="18"></lucide-angular>
                  <span>{{ item.label }}</span>
                </a>
              </li>
            }
          </ul>

          @if (auth.isAdminSig()) {
            <div class="mt-6 mx-2 p-4 rounded-2xl bg-gradient-to-br from-brand-50 to-accent-50 border border-brand-100">
              <div class="flex items-center gap-2 text-brand-700 mb-1.5">
                <lucide-angular [img]="SparklesIcon" [size]="16"></lucide-angular>
                <span class="text-xs font-semibold uppercase tracking-wider">Admin tipp</span>
              </div>
              <p class="text-xs text-ink-600 leading-relaxed">
                Az adminisztrátor új automatákat hozhat létre, és minden ügyfél értesítéseit elérheti.
              </p>
            </div>
          }
        </nav>

        <!-- User profil -->
        <div class="px-4 py-4 border-t border-ink-100">
          <div class="flex items-center gap-3 p-2.5 rounded-xl bg-ink-50">
            <div class="w-9 h-9 rounded-full bg-gradient-to-br from-ink-700 to-ink-900 flex items-center justify-center text-white font-semibold text-sm">
              {{ initials() }}
            </div>
            <div class="flex-1 min-w-0">
              <p class="text-sm font-semibold text-ink-900 truncate">{{ auth.usernameSig() }}</p>
              <p class="text-xs text-ink-500 flex items-center gap-1 truncate">
                <lucide-angular [img]="ShieldIcon" [size]="11"></lucide-angular>
                {{ roleLabel() }}
              </p>
            </div>
            <button
              type="button"
              class="btn-ghost !p-2 !text-ink-500 hover:!text-danger-600"
              title="Kijelentkezés"
              (click)="logout()"
            >
              <lucide-angular [img]="LogOutIcon" [size]="16"></lucide-angular>
            </button>
          </div>
        </div>
      </aside>

      <!-- Tartalom -->
      <div class="flex-1 min-w-0 flex flex-col">
        <!-- Mobil topbar -->
        <header class="lg:hidden sticky top-0 z-30 bg-white/80 backdrop-blur border-b border-ink-100 px-4 py-3 flex items-center gap-3">
          <button class="btn-ghost !p-2" (click)="mobileOpen.set(true)" aria-label="Menü">
            <lucide-angular [img]="MenuIcon" [size]="20"></lucide-angular>
          </button>
          <div class="flex items-center gap-2 min-w-0">
            <div class="w-7 h-7 rounded-lg bg-gradient-to-br from-brand-500 to-brand-700 flex items-center justify-center">
              <lucide-angular [img]="BoxesIcon" [size]="14" class="text-white"></lucide-angular>
            </div>
            <span class="text-sm font-bold text-ink-900 truncate">ParcelAPI</span>
          </div>
          <div class="ml-auto text-xs text-ink-500 truncate">{{ auth.usernameSig() }}</div>
        </header>

        <main class="flex-1 px-4 sm:px-6 lg:px-10 py-6 lg:py-10 max-w-7xl w-full mx-auto">
          <router-outlet></router-outlet>
        </main>

        <footer class="px-6 py-4 text-center text-xs text-ink-400">
          ParcelAPI © 2026 — Csomagautomata kezelő rendszer
        </footer>
      </div>
    </div>
  `,
})
export class AppShellComponent {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly mobileOpen = signal(false);

  readonly DashboardIcon = LayoutDashboard;
  readonly PackageIcon = Package;
  readonly BoxesIcon = Boxes;
  readonly BellIcon = Bell;
  readonly UsersIcon = Users;
  readonly LogOutIcon = LogOut;
  readonly MenuIcon = Menu;
  readonly CloseIcon = X;
  readonly SparklesIcon = Sparkles;
  readonly ShieldIcon = ShieldCheck;
  readonly UserIcon = UserCircle2;

  private readonly nav: NavItem[] = [
    { label: 'Áttekintés', path: '/dashboard', icon: this.DashboardIcon },
    { label: 'Csomagok', path: '/parcels', icon: this.PackageIcon },
    { label: 'Automaták', path: '/apms', icon: this.BoxesIcon, roles: ['ADMIN', 'OPERATOR'] },
    { label: 'Ügyfelek', path: '/clients', icon: this.UsersIcon, roles: ['ADMIN', 'OPERATOR'] },
    { label: 'Értesítések', path: '/notifications', icon: this.BellIcon },
  ];

  readonly visibleNav = computed<NavItem[]>(() => {
    const role = this.auth.roleSig();
    return this.nav.filter((item) => !item.roles || item.roles.includes(role));
  });

  readonly initials = computed(() => {
    const name = this.auth.usernameSig() || '?';
    return name.trim().slice(0, 2).toUpperCase();
  });

  readonly roleLabel = computed(() => ROLE_LABEL[this.auth.roleSig()] ?? 'Vendég');

  logout(): void {
    this.auth.logout();
  }
}
