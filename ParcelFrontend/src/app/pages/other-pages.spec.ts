import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Type } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../auth.service';
import { ApmResponse, ClientResponse, DashboardSummary, NotificationResponse, UserResponse, UserRole } from '../models';
import { authStub, settle } from '../../testing/test-data';
import { ApmsPageComponent } from './apms-page.component';
import { ClientsPageComponent } from './clients-page.component';
import { DashboardPageComponent } from './dashboard-page.component';
import { NotificationsPageComponent } from './notifications-page.component';
import { UsersPageComponent } from './users-page.component';

const API = '/gateway-api/v1';

const apm = (overrides: Partial<ApmResponse> = {}): ApmResponse => ({
  id: 1, apmCode: 'APM-BP01', name: 'Astoria', address: 'Rákóczi út 1.', zipcode: '1088', city: 'Budapest',
  capacity: 10, currentLoad: 2, active: true, ...overrides,
});
const client = (overrides: Partial<ClientResponse> = {}): ClientResponse => ({
  id: 1, clientName: 'Nagy Anna', address: 'Fő utca 1.', zipcode: '1011', city: 'Budapest', phone: '+36301234567',
  email: 'anna@example.hu', status: 'ACTIVE', createdAt: '2026-01-01T00:00:00Z', updatedAt: '2026-01-01T00:00:00Z',
  ...overrides,
});

const summary = (): DashboardSummary => ({
  totalParcels: 42, parcelsCreatedToday: 3, activeParcels: 12, readyForPickup: 5, expiredParcels: 1,
  activeApms: 7, fullApms: 1, activeClients: 10, unreadNotifications: 4,
  parcelsByStatus: { REGISTERED: 4, READY_FOR_PICKUP: 5, PICKED_UP: 30 }, parcelsBySize: { SMALL: 20 },
  parcelsLast14Days: [{ date: '2026-03-01', count: 2 }, { date: '2026-03-02', count: 0 }],
  topApmsByUtilization: [{ apmId: 1, apmCode: 'APM-BP01', name: 'Astoria', city: 'Budapest', capacity: 10, currentLoad: 9, utilizationPercent: 90 }],
  recentParcels: [{ id: 3, parcelNumber: 'PCL-R1', senderEmail: 'a@x.hu', receiverEmail: 'b@x.hu', targetApmCode: 'APM-BP01', currentStatus: 'READY_FOR_PICKUP', sizeCategory: 'SMALL', createdAt: '2026-03-02T10:00:00Z' }],
});

describe('további oldalak', () => {
  let http: HttpTestingController;

  async function render<T>(component: Type<T>, role: UserRole, clientId: number | null = null): Promise<ComponentFixture<T>> {
    TestBed.configureTestingModule({
      imports: [component],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([]),
        { provide: AuthService, useValue: authStub(role, clientId) }],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(component);
    fixture.detectChanges();
    return fixture;
  }

  const text = (fixture: ComponentFixture<unknown>) => (fixture.nativeElement as HTMLElement).textContent ?? '';
  const click = (fixture: ComponentFixture<unknown>, label: string) => {
    const button = Array.from((fixture.nativeElement as HTMLElement).querySelectorAll('button')).find((b) =>
      b.textContent?.includes(label),
    );
    if (!button) {
      throw new Error(`Nincs ilyen gomb: ${label}`);
    }
    button.click();
  };

  afterEach(() => http.verify());

  it('dashboard: összefoglaló számok és legutóbbi csomagok', async () => {
    const fixture = await render(DashboardPageComponent, 'OPERATOR');
    http.expectOne(`${API}/dashboard/summary`).flush(summary());
    await settle(fixture);

    expect(text(fixture)).toContain('42');
    expect(text(fixture)).toContain('PCL-R1');
    expect(text(fixture)).toContain('Astoria');
  });

  it('dashboard: hiba esetén magyar hibaüzenet', async () => {
    const fixture = await render(DashboardPageComponent, 'OPERATOR');
    http.expectOne(`${API}/dashboard/summary`).flush(
      { httpStatusCode: 503, ownStatusCode: 9001, message: 'A szolgáltatás átmenetileg nem érhető el. Próbáld újra később.' },
      { status: 502, statusText: 'Bad Gateway' },
    );
    await settle(fixture);

    expect(fixture.nativeElement.querySelector('[role="alert"]').textContent).toContain('átmenetileg nem érhető el');

    // Helyreállítás: az „Újrapróbálás” újra lekéri az összefoglalót, és a hibadoboz eltűnik.
    (fixture.nativeElement.querySelector('[data-testid="retry"]') as HTMLButtonElement).click();
    http.expectOne(`${API}/dashboard/summary`).flush(summary());
    await settle(fixture);
    expect(fixture.nativeElement.querySelector('[role="alert"]')).toBeNull();
  });

  it('automaták: operátor nem hozhat létre és nem inaktiválhat', async () => {
    const fixture = await render(ApmsPageComponent, 'OPERATOR');
    // Betöltés közben helykitöltő látszik (nem üres állapot), a lista aria-busy.
    const list = fixture.nativeElement.querySelector('[data-testid="apm-list"]') as HTMLElement;
    expect(list.getAttribute('aria-busy')).toBe('true');
    expect(list.querySelectorAll('.skeleton').length).toBeGreaterThan(0);
    expect(text(fixture)).not.toContain('Még nincs automata');

    http.expectOne(`${API}/apms`).flush([apm(), apm({ id: 2, apmCode: 'APM-X', name: 'Telített', currentLoad: 10 })]);
    await settle(fixture);
    expect(list.getAttribute('aria-busy')).toBe('false');
    expect(list.querySelectorAll('.skeleton').length).toBe(0);

    expect(text(fixture)).toContain('Astoria');
    expect(text(fixture)).not.toContain('Új automata');
    expect(text(fixture)).not.toContain('Inaktiválás');
  });

  it('automaták: admin új automatát hoz létre', async () => {
    const fixture = await render(ApmsPageComponent, 'ADMIN');
    http.expectOne(`${API}/apms`).flush([apm({ currentLoad: 0 })]);
    await settle(fixture);

    click(fixture, 'Új automata');
    await settle(fixture);
    const set = (id: string, value: string) => {
      const input = fixture.nativeElement.querySelector(`#${id}`) as HTMLInputElement;
      input.value = value;
      input.dispatchEvent(new Event('input'));
    };
    set('apmCode', 'apm-new1');
    set('apmName', 'Új pont');
    set('apmAddress', 'Fő tér 2.');
    set('apmZip', '6720');
    set('apmCity', 'Szeged');
    set('apmCapacity', '15');
    (fixture.nativeElement.querySelector('form') as HTMLFormElement).dispatchEvent(new Event('submit'));

    const request = http.expectOne(`${API}/apms`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toMatchObject({ apmCode: 'APM-NEW1', city: 'Szeged', capacity: 15 });
    request.flush(apm({ id: 3, apmCode: 'APM-NEW1' }));
    await settle(fixture);
    http.expectOne(`${API}/apms`).flush([]);
    await settle(fixture);
  });

  it('automaták: admin inaktiválja az üres automatát', async () => {
    const fixture = await render(ApmsPageComponent, 'ADMIN');
    http.expectOne(`${API}/apms`).flush([apm({ currentLoad: 0 })]);
    await settle(fixture);

    click(fixture, 'Inaktiválás');
    http.expectOne(`${API}/apms/1/active?value=false`).flush(apm({ currentLoad: 0, active: false }));
    await settle(fixture);

    expect(text(fixture)).toContain('Inaktív');
  });

  it('ügyfelek: lista, statisztikák, szerkesztésnél az e-mail nem módosítható', async () => {
    const fixture = await render(ClientsPageComponent, 'OPERATOR');
    http.expectOne(`${API}/clients`).flush([client()]);
    http.expectOne(`${API}/clients/stats/top-senders`).flush([{ clientName: 'Nagy Anna', parcelCount: 4 }]);
    http.expectOne(`${API}/clients/stats/inactive-last-month`).flush(['regi@example.hu']);
    await settle(fixture);

    expect(text(fixture)).toContain('4 db');
    expect(text(fixture)).toContain('regi@example.hu');
    expect(text(fixture)).not.toContain('Inaktiválás');

    click(fixture, 'Szerkesztés');
    await settle(fixture);
    expect((fixture.nativeElement.querySelector('#clientEmail') as HTMLInputElement).disabled).toBe(true);

    const city = fixture.nativeElement.querySelector('#clientCity') as HTMLInputElement;
    city.value = 'Szeged';
    city.dispatchEvent(new Event('input'));
    (fixture.nativeElement.querySelector('form') as HTMLFormElement).dispatchEvent(new Event('submit'));
    const request = http.expectOne(`${API}/clients/1`);
    expect(request.request.method).toBe('PUT');
    expect(request.request.body.city).toBe('Szeged');
    expect(request.request.body.email).toBeUndefined();
    request.flush(client({ city: 'Szeged' }));
    await settle(fixture);
    http.expectOne(`${API}/clients`).flush([]);
    http.expectOne(`${API}/clients/stats/top-senders`).flush([]);
    http.expectOne(`${API}/clients/stats/inactive-last-month`).flush([]);
    await settle(fixture);
  });

  it('értesítések: ügyfél a sajátjait kéri le és olvasottnak jelöli', async () => {
    const fixture = await render(NotificationsPageComponent, 'CLIENT', 1);
    await settle(fixture);
    const notification: NotificationResponse = {
      id: 9, clientId: 1, parcelId: 3, channel: 'IN_APP', type: 'PARCEL_READY_FOR_PICKUP', title: 'A csomagod átvehető',
      message: 'Átvételi kód: ABCD2345', read: false, sentAt: null, createdAt: '2026-03-02T10:00:00Z',
    };
    http.expectOne(`${API}/notifications/me`).flush([notification]);
    await settle(fixture);
    expect(text(fixture)).toContain('A csomagod átvehető');

    click(fixture, 'Olvasottnak jelölés');
    http.expectOne(`${API}/notifications/9/read`).flush({ ...notification, read: true });
    await settle(fixture);
    expect(text(fixture)).not.toContain('Olvasottnak jelölés');
  });

  it('értesítések: betöltési hiba után újrapróbálható', async () => {
    const fixture = await render(NotificationsPageComponent, 'CLIENT', 1);
    await settle(fixture);
    http.expectOne(`${API}/notifications/me`).flush(
      { httpStatusCode: 502, ownStatusCode: 9001, message: 'A szolgáltatás átmenetileg nem érhető el. Próbáld újra később.' },
      { status: 502, statusText: 'Bad Gateway' },
    );
    await settle(fixture);
    expect(fixture.nativeElement.querySelector('[role="alert"]').textContent).toContain('Az értesítések betöltése nem sikerült');

    (fixture.nativeElement.querySelector('[data-testid="retry"]') as HTMLButtonElement).click();
    http.expectOne(`${API}/notifications/me`).flush([]);
    await settle(fixture);
    expect(fixture.nativeElement.querySelector('[role="alert"]')).toBeNull();
    expect(text(fixture)).toContain('Nincs értesítés');
  });

  it('értesítések: munkatárs ügyfelet választ', async () => {
    const fixture = await render(NotificationsPageComponent, 'OPERATOR');
    http.expectOne(`${API}/clients`).flush([client(), client({ id: 2, clientName: 'Kovács Béla' })]);
    await settle(fixture);
    http.expectOne(`${API}/notifications?clientId=1`).flush([]);
    await settle(fixture);

    const select = fixture.nativeElement.querySelector('#notification-client') as HTMLSelectElement;
    select.value = '2';
    select.dispatchEvent(new Event('change'));
    http.expectOne(`${API}/notifications?clientId=2`).flush([]);
    await settle(fixture);
    expect(text(fixture)).toContain('Nincs értesítés');
  });

  it('felhasználók: ügyfél fiókhoz ügyfél kell, a saját fiók nem tiltható le', async () => {
    const fixture = await render(UsersPageComponent, 'ADMIN');
    const users: UserResponse[] = [
      { id: 1, username: 'admin', role: 'ADMIN', clientId: null, clientName: null, enabled: true, createdAt: '2026-01-01T00:00:00Z' },
      { id: 2, username: 'operator', role: 'OPERATOR', clientId: null, clientName: null, enabled: true, createdAt: '2026-01-01T00:00:00Z' },
    ];
    http.expectOne(`${API}/users`).flush(users);
    http.expectOne(`${API}/clients`).flush([client()]);
    await settle(fixture);

    const rows = fixture.nativeElement.querySelectorAll('tbody tr');
    expect(rows[0].textContent).not.toContain('Letiltás');
    expect(rows[1].textContent).toContain('Letiltás');

    click(fixture, 'Új fiók');
    await settle(fixture);
    const set = (id: string, value: string, event = 'input') => {
      const el = fixture.nativeElement.querySelector(`#${id}`) as HTMLInputElement;
      el.value = value;
      el.dispatchEvent(new Event(event));
    };
    set('newUsername', 'uj.ugyfel');
    set('newPassword', 'Jelszo1234');
    set('newRole', 'CLIENT', 'change');
    await settle(fixture);
    (fixture.nativeElement.querySelector('form') as HTMLFormElement).dispatchEvent(new Event('submit'));
    await settle(fixture);
    expect(text(fixture)).toContain('Ügyfél fiókhoz ügyfelet kell választani.');
    http.expectNone(`${API}/users`);
  });

  it('felhasználók: fiók letiltása', async () => {
    const fixture = await render(UsersPageComponent, 'ADMIN');
    http.expectOne(`${API}/users`).flush([
      { id: 2, username: 'operator', role: 'OPERATOR', clientId: null, clientName: null, enabled: true, createdAt: '2026-01-01T00:00:00Z' },
    ]);
    http.expectOne(`${API}/clients`).flush([]);
    await settle(fixture);

    click(fixture, 'Letiltás');
    http.expectOne(`${API}/users/2/enabled?value=false`).flush({
      id: 2, username: 'operator', role: 'OPERATOR', clientId: null, clientName: null, enabled: false, createdAt: '2026-01-01T00:00:00Z',
    });
    await settle(fixture);
    expect(text(fixture)).toContain('Letiltva');
  });
});
