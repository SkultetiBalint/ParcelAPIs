import { inject } from '@angular/core';
import { Routes } from '@angular/router';
import { authGuard, guestGuard, roleGuard } from './auth.guards';
import { AuthService } from './auth.service';
import { AppShellComponent } from './layout/app-shell.component';
import { UserRole } from './models';

const STAFF: UserRole[] = ['ADMIN', 'OPERATOR'];

/**
 * Útvonalak. Az oldalak külön, igény szerint betöltött csomagokban vannak (lazy loading).
 * A szerepkör-szűrés csak kényelmi: a jogosultságot minden kérésnél a backend ellenőrzi.
 */
export const routes: Routes = [
  {
    path: 'login',
    title: 'Bejelentkezés – ParcelAPI',
    canActivate: [guestGuard],
    loadComponent: () => import('./pages/login-page.component').then((m) => m.LoginPageComponent),
  },
  {
    path: '',
    component: AppShellComponent,
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: () => inject(AuthService).homeUrl() },
      {
        path: 'dashboard',
        title: 'Áttekintés – ParcelAPI',
        canActivate: [roleGuard],
        data: { roles: STAFF },
        loadComponent: () => import('./pages/dashboard-page.component').then((m) => m.DashboardPageComponent),
      },
      {
        path: 'parcels',
        title: 'Csomagok – ParcelAPI',
        loadComponent: () => import('./pages/parcels-page.component').then((m) => m.ParcelsPageComponent),
      },
      {
        path: 'apms',
        title: 'Automaták – ParcelAPI',
        canActivate: [roleGuard],
        data: { roles: STAFF },
        loadComponent: () => import('./pages/apms-page.component').then((m) => m.ApmsPageComponent),
      },
      {
        path: 'clients',
        title: 'Ügyfelek – ParcelAPI',
        canActivate: [roleGuard],
        data: { roles: STAFF },
        loadComponent: () => import('./pages/clients-page.component').then((m) => m.ClientsPageComponent),
      },
      {
        path: 'notifications',
        title: 'Értesítések – ParcelAPI',
        loadComponent: () =>
          import('./pages/notifications-page.component').then((m) => m.NotificationsPageComponent),
      },
      {
        path: 'users',
        title: 'Felhasználók – ParcelAPI',
        canActivate: [roleGuard],
        data: { roles: ['ADMIN'] satisfies UserRole[] },
        loadComponent: () => import('./pages/users-page.component').then((m) => m.UsersPageComponent),
      },
    ],
  },
  { path: '**', redirectTo: '' },
];
