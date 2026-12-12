import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { IconComponent, IconNode } from '../shared/icon.component';
import { AuthService } from '../auth.service';
import { ROLE_LABEL, UserRole } from '../models';
import { Icons } from '../shared/icons';

interface NavItem {
  label: string;
  path: string;
  icon: IconNode;
  roles?: UserRole[];
}

const NAV: NavItem[] = [
  { label: 'Áttekintés', path: '/dashboard', icon: Icons.Dashboard, roles: ['ADMIN', 'OPERATOR'] },
  { label: 'Csomagok', path: '/parcels', icon: Icons.Package },
  { label: 'Automaták', path: '/apms', icon: Icons.Boxes, roles: ['ADMIN', 'OPERATOR'] },
  { label: 'Ügyfelek', path: '/clients', icon: Icons.Users, roles: ['ADMIN', 'OPERATOR'] },
  { label: 'Értesítések', path: '/notifications', icon: Icons.Bell },
  { label: 'Felhasználók', path: '/users', icon: Icons.UserCog, roles: ['ADMIN'] },
];

/** Bejelentkezés utáni keret: oldalsáv (szerepkör szerint szűrt menü), fejléc, tartalom. */
@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, IconComponent],
  templateUrl: './app-shell.component.html',
  styleUrl: './app-shell.component.css',
  // Mobilon a megnyitott menü Esc-re is bezárul (billentyűzetes használat).
  host: { '(document:keydown.escape)': 'mobileOpen.set(false)' },
})
export class AppShellComponent {
  protected readonly auth = inject(AuthService);
  protected readonly icons = Icons;
  protected readonly mobileOpen = signal(false);

  protected readonly visibleNav = computed(() => {
    const role = this.auth.role();
    return NAV.filter((item) => !item.roles || (role !== null && item.roles.includes(role)));
  });

  protected readonly initials = computed(() => (this.auth.username() || '?').slice(0, 2).toUpperCase());
  protected readonly roleLabel = computed(() => {
    const role = this.auth.role();
    return role ? ROLE_LABEL[role] : '';
  });

  protected logout(): void {
    this.auth.logout();
  }
}
