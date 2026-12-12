import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Observable } from 'rxjs';
import { ApiService } from './api.service';

/**
 * API-szerződés a kliens oldalán: minden hívás a dokumentált végpontra és metódussal
 * megy (docs/03_design/api.md), a backend ContractIT tesztjének párja.
 */
describe('ApiService', () => {
  let api: ApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    api = TestBed.inject(ApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  const cases: [string, (api: ApiService) => Observable<unknown>, string, string, unknown?][] = [
    ['login', (a) => a.login({ username: 'u', password: 'p' }), 'POST', '/auth/login', { username: 'u', password: 'p' }],
    ['me', (a) => a.me(), 'GET', '/auth/me'],
    ['activeApmCount', (a) => a.activeApmCount(), 'GET', '/public/stats/active-apm-count'],
    ['dashboard', (a) => a.getDashboardSummary(), 'GET', '/dashboard/summary'],
    ['getApms', (a) => a.getApms(), 'GET', '/apms'],
    ['createApm', (a) => a.createApm({ apmCode: 'APM-X1', name: 'n', address: 'a', zipcode: '1', city: 'c', capacity: 1 }), 'POST', '/apms'],
    ['setApmActive', (a) => a.setApmActive(3, false), 'PATCH', '/apms/3/active?value=false'],
    ['getClients', (a) => a.getClients(), 'GET', '/clients'],
    ['createClient', (a) => a.createClient({ clientName: 'n', address: 'a', zipcode: '1', city: 'c', phone: '1', email: 'e' }), 'POST', '/clients'],
    ['updateClient', (a) => a.updateClient(4, { city: 'Szeged' }), 'PUT', '/clients/4', { city: 'Szeged' }],
    ['deactivateClient', (a) => a.deactivateClient(4), 'DELETE', '/clients/4'],
    ['topSenders', (a) => a.getTopSenders(), 'GET', '/clients/stats/top-senders'],
    ['inactiveSenders', (a) => a.getInactiveSenders(), 'GET', '/clients/stats/inactive-last-month'],
    ['getParcels', (a) => a.getParcels(), 'GET', '/parcels'],
    ['createParcel', (a) => a.createParcel({ parcelNumber: 'PCL-X', senderEmail: 's', receiverEmail: 'r', targetApmId: 1, weight: 1, sizeCategory: 'SMALL' }), 'POST', '/parcels'],
    ['updateParcel', (a) => a.updateParcel(9, { weight: 2 }), 'PUT', '/parcels/9', { weight: 2 }],
    ['changeStatus', (a) => a.changeParcelStatus(9, 'AT_DEPOT'), 'PATCH', '/parcels/9/status', { status: 'AT_DEPOT' }],
    ['deliver', (a) => a.deliverParcel(9, 2), 'PATCH', '/parcels/9/deliver-to-apm', { apmId: 2 }],
    ['pickup', (a) => a.pickupParcel(9, 'ABCD2345'), 'PATCH', '/parcels/9/pickup', { pickupCode: 'ABCD2345' }],
    ['return', (a) => a.returnParcel(9), 'PATCH', '/parcels/9/return'],
    ['delete', (a) => a.deleteParcel(9), 'DELETE', '/parcels/9'],
    ['pickupCode', (a) => a.getPickupCode(9), 'GET', '/parcels/9/pickup-code'],
    ['trackings', (a) => a.getTrackings(9, 'asc'), 'GET', '/parcels/9/trackings?sort=asc'],
    ['audit', (a) => a.getParcelAudit(9), 'GET', '/parcels/9/audit'],
    ['myNotifications', (a) => a.getMyNotifications(), 'GET', '/notifications/me'],
    ['clientNotifications', (a) => a.getNotificationsForClient(5), 'GET', '/notifications?clientId=5'],
    ['markRead', (a) => a.markNotificationRead(6), 'PATCH', '/notifications/6/read'],
    ['getUsers', (a) => a.getUsers(), 'GET', '/users'],
    ['createUser', (a) => a.createUser({ username: 'u', password: 'p', role: 'OPERATOR', clientId: null }), 'POST', '/users'],
    ['setUserEnabled', (a) => a.setUserEnabled(8, true), 'PATCH', '/users/8/enabled?value=true'],
  ];

  it.each(cases)('%s → %s', (_name, call, method, path, body) => {
    call(api).subscribe();
    const request = http.expectOne((req) => req.urlWithParams === `/gateway-api/v1${path}`);
    expect(request.request.method).toBe(method);
    if (body !== undefined) {
      expect(request.request.body).toEqual(body);
    }
    request.flush(null);
  });
});
