import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, InjectionToken, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  ApmCreateRequest,
  ApmResponse,
  AuditLogResponse,
  ClientCreateRequest,
  ClientResponse,
  ClientUpdateRequest,
  CurrentUser,
  DashboardSummary,
  LoginRequest,
  LoginResponse,
  NotificationResponse,
  ParcelCreateRequest,
  ParcelResponse,
  ParcelStatus,
  ParcelUpdateRequest,
  PickupCodeResponse,
  TopSender,
  TrackingResponse,
  UserCreateRequest,
  UserResponse,
} from './models';

/**
 * A gateway API alap-útvonala. Relatív, így fejlesztésben a dev-server proxy
 * (proxy.conf.json), élesben a reverse proxy (Caddy) továbbítja a gateway felé –
 * a böngésző szemszögéből minden ugyanarról az originről jön, nincs szükség CORS-ra.
 */
export const API_BASE_URL = new InjectionToken<string>('API_BASE_URL', {
  providedIn: 'root',
  factory: () => '/gateway-api/v1',
});

/**
 * A ParcelAPI végpontjainak típusos elérése. A JWT-t az authInterceptor teszi a
 * kérésekre, a 401-es választ az unauthorizedInterceptor, a többi hibát a hívó oldal kezeli.
 */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly base = inject(API_BASE_URL);

  // ---- Hitelesítés ----
  login(body: LoginRequest): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${this.base}/auth/login`, body);
  }

  me(): Observable<CurrentUser> {
    return this.http.get<CurrentUser>(`${this.base}/auth/me`);
  }

  // ---- Publikus ----
  activeApmCount(): Observable<{ count: number }> {
    return this.http.get<{ count: number }>(`${this.base}/public/stats/active-apm-count`);
  }

  // ---- Dashboard (ADMIN, OPERATOR) ----
  getDashboardSummary(): Observable<DashboardSummary> {
    return this.http.get<DashboardSummary>(`${this.base}/dashboard/summary`);
  }

  // ---- Automaták ----
  getApms(): Observable<ApmResponse[]> {
    return this.http.get<ApmResponse[]>(`${this.base}/apms`);
  }

  createApm(body: ApmCreateRequest): Observable<ApmResponse> {
    return this.http.post<ApmResponse>(`${this.base}/apms`, body);
  }

  setApmActive(apmId: number, value: boolean): Observable<ApmResponse> {
    return this.http.patch<ApmResponse>(`${this.base}/apms/${apmId}/active`, null, {
      params: new HttpParams().set('value', value),
    });
  }

  // ---- Ügyfelek (ADMIN, OPERATOR) ----
  getClients(): Observable<ClientResponse[]> {
    return this.http.get<ClientResponse[]>(`${this.base}/clients`);
  }

  createClient(body: ClientCreateRequest): Observable<ClientResponse> {
    return this.http.post<ClientResponse>(`${this.base}/clients`, body);
  }

  updateClient(id: number, body: ClientUpdateRequest): Observable<ClientResponse> {
    return this.http.put<ClientResponse>(`${this.base}/clients/${id}`, body);
  }

  deactivateClient(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/clients/${id}`);
  }

  getTopSenders(): Observable<TopSender[]> {
    return this.http.get<TopSender[]>(`${this.base}/clients/stats/top-senders`);
  }

  getInactiveSenders(): Observable<string[]> {
    return this.http.get<string[]>(`${this.base}/clients/stats/inactive-last-month`);
  }

  // ---- Csomagok ----
  getParcels(): Observable<ParcelResponse[]> {
    return this.http.get<ParcelResponse[]>(`${this.base}/parcels`);
  }

  createParcel(body: ParcelCreateRequest): Observable<ParcelResponse> {
    return this.http.post<ParcelResponse>(`${this.base}/parcels`, body);
  }

  updateParcel(id: number, body: ParcelUpdateRequest): Observable<ParcelResponse> {
    return this.http.put<ParcelResponse>(`${this.base}/parcels/${id}`, body);
  }

  changeParcelStatus(id: number, status: ParcelStatus): Observable<ParcelResponse> {
    return this.http.patch<ParcelResponse>(`${this.base}/parcels/${id}/status`, { status });
  }

  deliverParcel(id: number, apmId: number): Observable<ParcelResponse> {
    return this.http.patch<ParcelResponse>(`${this.base}/parcels/${id}/deliver-to-apm`, { apmId });
  }

  pickupParcel(id: number, pickupCode: string): Observable<ParcelResponse> {
    return this.http.patch<ParcelResponse>(`${this.base}/parcels/${id}/pickup`, { pickupCode });
  }

  returnParcel(id: number): Observable<ParcelResponse> {
    return this.http.patch<ParcelResponse>(`${this.base}/parcels/${id}/return`, null);
  }

  deleteParcel(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/parcels/${id}`);
  }

  getPickupCode(id: number): Observable<PickupCodeResponse> {
    return this.http.get<PickupCodeResponse>(`${this.base}/parcels/${id}/pickup-code`);
  }

  getTrackings(id: number, sort: 'asc' | 'desc' = 'desc'): Observable<TrackingResponse[]> {
    return this.http.get<TrackingResponse[]>(`${this.base}/parcels/${id}/trackings`, {
      params: new HttpParams().set('sort', sort),
    });
  }

  getParcelAudit(id: number): Observable<AuditLogResponse[]> {
    return this.http.get<AuditLogResponse[]>(`${this.base}/parcels/${id}/audit`);
  }

  // ---- Értesítések ----
  getMyNotifications(): Observable<NotificationResponse[]> {
    return this.http.get<NotificationResponse[]>(`${this.base}/notifications/me`);
  }

  getNotificationsForClient(clientId: number): Observable<NotificationResponse[]> {
    return this.http.get<NotificationResponse[]>(`${this.base}/notifications`, {
      params: new HttpParams().set('clientId', clientId),
    });
  }

  markNotificationRead(id: number): Observable<NotificationResponse> {
    return this.http.patch<NotificationResponse>(`${this.base}/notifications/${id}/read`, null);
  }

  // ---- Felhasználói fiókok (ADMIN) ----
  getUsers(): Observable<UserResponse[]> {
    return this.http.get<UserResponse[]>(`${this.base}/users`);
  }

  createUser(body: UserCreateRequest): Observable<UserResponse> {
    return this.http.post<UserResponse>(`${this.base}/users`, body);
  }

  setUserEnabled(id: number, value: boolean): Observable<UserResponse> {
    return this.http.patch<UserResponse>(`${this.base}/users/${id}/enabled`, null, {
      params: new HttpParams().set('value', value),
    });
  }
}
