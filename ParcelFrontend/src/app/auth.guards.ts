import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';
import { UserRole } from './models';

/** Csak bejelentkezett felhasználó; különben a bejelentkezésre irányít (visszatérési címmel). */
export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  if (auth.isAuthenticated()) {
    return true;
  }
  return inject(Router).createUrlTree(['/login'], { queryParams: { returnUrl: state.url } });
};

/** A bejelentkezési oldal csak kijelentkezett állapotban érhető el. */
export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.isAuthenticated() ? inject(Router).parseUrl(auth.homeUrl()) : true;
};

/**
 * Szerepkör-alapú hozzáférés (route data: roles). Ez csak a felület kényelmi szűrése:
 * a tényleges jogosultság-ellenőrzést minden kérésnél a backend végzi.
 */
export const roleGuard: CanActivateFn = (route) => {
  const auth = inject(AuthService);
  const roles = (route.data['roles'] as UserRole[] | undefined) ?? [];
  if (roles.length === 0 || auth.hasAnyRole(roles)) {
    return true;
  }
  return inject(Router).parseUrl(auth.homeUrl());
};
