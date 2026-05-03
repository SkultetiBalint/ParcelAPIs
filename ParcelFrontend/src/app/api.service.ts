import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  ApmResponse,
  ApmCreateRequest,
  AuditLogResponse,
  ClientCreateRequest,
  ClientResponse,
  ClientUpdateRequest,
  DashboardSummary,
  LoginRequest,
  LoginResponse,
  NotificationResponse,
  ParcelCreateRequest,
  ParcelDeliverRequest,
  ParcelPickupRequest,
  ParcelResponse,
  TrackingResponse,
} from './models';

@Injectable({
  providedIn: 'root',
})
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly gatewayBaseUrl = 'http://localhost:8082/gateway-api';
  private readonly authBaseUrl = 'http://localhost:8082/gateway-api/auth';

  // === Auth ===
  login(body: LoginRequest): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(this.authBaseUrl + '/login', body);
  }

  // === Dashboard ===
  getDashboardSummary(token: string): Observable<DashboardSummary> {
    return this.http.get<DashboardSummary>(this.gatewayBaseUrl + '/dashboard/summary', {
      headers: this.buildAuthHeaders(token),
    });
  }

  // === APMs ===
  getApms(token: string): Observable<ApmResponse[]> {
    return this.http.get<ApmResponse[]>(this.gatewayBaseUrl + '/apms', {
      headers: this.buildAuthHeaders(token),
    });
  }

  createApm(token: string, body: ApmCreateRequest, performedBy: string): Observable<ApmResponse> {
    return this.http.post<ApmResponse>(
      this.gatewayBaseUrl + `/apms?performedBy=${encodeURIComponent(performedBy)}`,
      body,
      { headers: this.buildAuthHeaders(token) }
    );
  }

  setApmActive(token: string, apmId: number, value: boolean, performedBy: string): Observable<ApmResponse> {
    return this.http.patch<ApmResponse>(
      this.gatewayBaseUrl + `/apms/${apmId}/active?value=${value}&performedBy=${encodeURIComponent(performedBy)}`,
      {},
      { headers: this.buildAuthHeaders(token) }
    );
  }

  // === Clients ===
  getClients(token: string): Observable<ClientResponse[]> {
    return this.http.get<ClientResponse[]>(this.gatewayBaseUrl + '/clients', {
      headers: this.buildAuthHeaders(token),
    });
  }

  createClient(token: string, body: ClientCreateRequest): Observable<ClientResponse> {
    return this.http.post<ClientResponse>(this.gatewayBaseUrl + '/clients', body, {
      headers: this.buildAuthHeaders(token),
    });
  }

  updateClient(token: string, body: ClientUpdateRequest): Observable<ClientResponse> {
    return this.http.put<ClientResponse>(this.gatewayBaseUrl + '/clients', body, {
      headers: this.buildAuthHeaders(token),
    });
  }

  // === Parcels ===
  getParcels(token: string): Observable<ParcelResponse[]> {
    return this.http.get<ParcelResponse[]>(this.gatewayBaseUrl + '/parcels', {
      headers: this.buildAuthHeaders(token),
    });
  }

  createParcel(token: string, body: ParcelCreateRequest): Observable<ParcelResponse> {
    return this.http.post<ParcelResponse>(this.gatewayBaseUrl + '/parcels', body, {
      headers: this.buildAuthHeaders(token),
    });
  }

  deliverParcel(token: string, parcelId: number, body: ParcelDeliverRequest): Observable<ParcelResponse> {
    return this.http.patch<ParcelResponse>(
      this.gatewayBaseUrl + `/parcels/${parcelId}/deliver-to-apm`,
      body,
      { headers: this.buildAuthHeaders(token) }
    );
  }

  pickupParcel(token: string, parcelId: number, body: ParcelPickupRequest): Observable<ParcelResponse> {
    return this.http.patch<ParcelResponse>(
      this.gatewayBaseUrl + `/parcels/${parcelId}/pickup`,
      body,
      { headers: this.buildAuthHeaders(token) }
    );
  }

  // === Tracking & audit ===
  getTrackings(token: string, parcelId: number): Observable<TrackingResponse[]> {
    return this.http.get<TrackingResponse[]>(this.gatewayBaseUrl + `/parcels/${parcelId}/trackings`, {
      headers: this.buildAuthHeaders(token),
    });
  }

  getAuditLogs(token: string, parcelId: number): Observable<AuditLogResponse[]> {
    return this.http.get<AuditLogResponse[]>(this.gatewayBaseUrl + `/parcels/${parcelId}/audit`, {
      headers: this.buildAuthHeaders(token),
    });
  }

  // === Notifications ===
  getNotifications(token: string, clientId: number): Observable<NotificationResponse[]> {
    return this.http.get<NotificationResponse[]>(this.gatewayBaseUrl + `/clients/${clientId}/notifications`, {
      headers: this.buildAuthHeaders(token),
    });
  }

  markNotificationRead(token: string, notificationId: number): Observable<NotificationResponse> {
    return this.http.patch<NotificationResponse>(
      this.gatewayBaseUrl + `/notifications/${notificationId}/read`,
      {},
      { headers: this.buildAuthHeaders(token) }
    );
  }

  private buildAuthHeaders(token: string): HttpHeaders {
    return new HttpHeaders({
      Authorization: `Bearer ${token}`,
    });
  }
}
