import { Routes } from '@angular/router';
import { guestGuard, authGuard, roleGuard } from './auth.guards';
import { AppShellComponent } from './layout/app-shell.component';
import { ApmsPageComponent } from './pages/apms-page.component';
import { ClientsPageComponent } from './pages/clients-page.component';
import { DashboardPageComponent } from './pages/dashboard-page.component';
import { LoginPageComponent } from './pages/login-page.component';
import { NotificationsPageComponent } from './pages/notifications-page.component';
import { ParcelsPageComponent } from './pages/parcels-page.component';

export const routes: Routes = [
  {
    path: 'login',
    component: LoginPageComponent,
    canActivate: [guestGuard],
  },
  {
    path: '',
    component: AppShellComponent,
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard', component: DashboardPageComponent },
      { path: 'parcels', component: ParcelsPageComponent },
      {
        path: 'apms',
        component: ApmsPageComponent,
        canActivate: [roleGuard],
        data: { roles: ['ADMIN', 'OPERATOR'] },
      },
      {
        path: 'clients',
        component: ClientsPageComponent,
        canActivate: [roleGuard],
        data: { roles: ['ADMIN', 'OPERATOR'] },
      },
      { path: 'notifications', component: NotificationsPageComponent },
    ],
  },
  {
    path: '**',
    redirectTo: '',
  },
];
