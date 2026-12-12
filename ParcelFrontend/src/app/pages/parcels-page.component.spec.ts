import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../auth.service';
import { ParcelResponse, UserRole } from '../models';
import { parcel, settle } from '../../testing/test-data';
import { ParcelsPageComponent } from './parcels-page.component';

const API = '/gateway-api/v1';

describe('ParcelsPageComponent', () => {
  let fixture: ComponentFixture<ParcelsPageComponent>;
  let http: HttpTestingController;

  async function render(role: UserRole, parcels: ParcelResponse[], clientId: number | null = null) {
    TestBed.configureTestingModule({
      imports: [ParcelsPageComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        {
          provide: AuthService,
          useValue: {
            isStaff: () => role !== 'CLIENT',
            isAdmin: () => role === 'ADMIN',
            isClient: () => role === 'CLIENT',
            clientId: () => clientId,
            token: () => 't',
          },
        },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(ParcelsPageComponent);
    fixture.detectChanges();

    http.expectOne(`${API}/parcels`).flush(parcels);
    http.expectOne(`${API}/apms`).flush([]);
    if (role !== 'CLIENT') {
      http.expectOne(`${API}/clients`).flush([]);
    }
    await settle(fixture);
    if (parcels.length > 0) {
      http.expectOne((req) => req.url === `${API}/parcels/${parcels[0].id}/trackings`).flush([]);
      if (role !== 'CLIENT') {
        http.expectOne(`${API}/parcels/${parcels[0].id}/audit`).flush([]);
      }
    }
    await settle(fixture);
  }

  const actionTexts = () =>
    Array.from(fixture.nativeElement.querySelectorAll('[data-testid="parcel-actions"] button')).map((b) =>
      (b as HTMLElement).textContent!.trim(),
    );

  afterEach(() => http.verify());

  it('REGISTERED csomagnál az operátor szállítási lépéseket, kiszállítást, szerkesztést lát – törlést nem', async () => {
    await render('OPERATOR', [parcel({ currentStatus: 'REGISTERED' })]);

    expect(actionTexts()).toEqual(['Úton van', 'Telephelyre érkezett', 'Kiszállítás automatába', 'Szerkesztés']);
  });

  it('REGISTERED csomagot az admin törölhet is', async () => {
    await render('ADMIN', [parcel({ currentStatus: 'REGISTERED' })]);

    expect(actionTexts()).toContain('Törlés');
  });

  it('átvehető csomagnál csak az átvétel rögzítése érhető el', async () => {
    await render('OPERATOR', [parcel({ currentStatus: 'READY_FOR_PICKUP', pickupDeadline: '2026-03-05T10:00:00Z' })]);

    expect(actionTexts()).toEqual(['Átvétel rögzítése']);
  });

  it('lejárt csomag visszaküldhető', async () => {
    await render('OPERATOR', [parcel({ currentStatus: 'EXPIRED' })]);

    expect(actionTexts()).toEqual(['Visszaküldés a feladónak']);
  });

  it('lezárt csomagnál nincs művelet', async () => {
    await render('OPERATOR', [parcel({ currentStatus: 'PICKED_UP' })]);

    expect(actionTexts()).toEqual([]);
    expect(fixture.nativeElement.textContent).toContain('életciklusa lezárult');
  });

  it('állapotváltás a megfelelő végpontot hívja és frissít', async () => {
    await render('OPERATOR', [parcel({ currentStatus: 'REGISTERED' })]);
    const button = Array.from(fixture.nativeElement.querySelectorAll('[data-testid="parcel-actions"] button')).find(
      (b) => (b as HTMLElement).textContent!.includes('Úton van'),
    ) as HTMLButtonElement;

    button.click();
    const request = http.expectOne(`${API}/parcels/1/status`);
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body).toEqual({ status: 'IN_TRANSIT' });
    request.flush(parcel({ currentStatus: 'IN_TRANSIT' }));
    await settle(fixture);

    http.expectOne(`${API}/parcels`).flush([parcel({ currentStatus: 'IN_TRANSIT' })]);
    http.expectOne(`${API}/apms`).flush([]);
    http.expectOne(`${API}/clients`).flush([]);
    await settle(fixture);
    http.expectOne((req) => req.url === `${API}/parcels/1/trackings`).flush([]);
    http.expectOne(`${API}/parcels/1/audit`).flush([]);
  });

  it('ügyfél: munkatársi művelet és auditnapló nincs; címzettként lekérheti az átvételi kódot', async () => {
    await render('CLIENT', [parcel({ currentStatus: 'READY_FOR_PICKUP', receiverId: 20 })], 20);

    expect(fixture.nativeElement.querySelector('[data-testid="parcel-actions"]')).toBeNull();
    expect(fixture.nativeElement.textContent).not.toContain('Auditnapló');

    (fixture.nativeElement.querySelector('[data-testid="show-pickup-code"]') as HTMLButtonElement).click();
    http.expectOne(`${API}/parcels/1/pickup-code`).flush({
      parcelId: 1,
      parcelNumber: 'PCL-TEST01',
      pickupCode: 'K7M2Q9XA',
      pickupDeadline: '2026-03-05T10:00:00.000Z',
      apmCode: 'APM-T5',
      apmName: 'Teszt automata',
      apmAddress: 'Fő utca 1., Budapest',
    });
    await settle(fixture);

    expect(fixture.nativeElement.querySelector('[data-testid="pickup-code"]').textContent).toContain('K7M2Q9XA');
  });

  it('ügyfél feladóként nem kap átvételi kód gombot', async () => {
    await render('CLIENT', [parcel({ currentStatus: 'READY_FOR_PICKUP', senderId: 20, receiverId: 30 })], 20);

    expect(fixture.nativeElement.querySelector('[data-testid="show-pickup-code"]')).toBeNull();
  });

  it('kereső és állapotszűrő', async () => {
    await render('OPERATOR', [
      parcel({ id: 1, parcelNumber: 'PCL-AAA111', currentStatus: 'REGISTERED' }),
      parcel({ id: 2, parcelNumber: 'PCL-BBB222', currentStatus: 'EXPIRED' }),
    ]);
    const items = () => fixture.nativeElement.querySelectorAll('[data-testid="parcel-list"] li').length;
    expect(items()).toBe(2);

    const search = fixture.nativeElement.querySelector('#parcel-search') as HTMLInputElement;
    search.value = 'bbb';
    search.dispatchEvent(new Event('input'));
    await settle(fixture);
    expect(items()).toBe(1);
  });

  it('új csomag: beküldéskor a hibás mezők megjelölve, a hibaüzenet a mezőhöz kötve (képernyőolvasó)', async () => {
    await render('OPERATOR', []);
    (fixture.nativeElement.querySelector('[data-testid="new-parcel"]') as HTMLButtonElement).click();
    await settle(fixture);
    (fixture.nativeElement.querySelector('[role="dialog"] form') as HTMLFormElement).dispatchEvent(new Event('submit'));
    await settle(fixture);

    const sender = fixture.nativeElement.querySelector('#senderEmail') as HTMLSelectElement;
    expect(sender.getAttribute('aria-invalid')).toBe('true');
    const described = sender.getAttribute('aria-describedby')!;
    expect(fixture.nativeElement.querySelector(`#${described}`).textContent).toContain('Válaszd ki a feladót.');
  });
});
