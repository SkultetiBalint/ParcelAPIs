import { Page } from '@playwright/test';
import { MockApi, setMockNow } from './mock-api';

/**
 * Bővebb, rögzített időpontú demóadatok az E2E álszerverhez. A dokumentáció
 * képernyőképei (ux-screenshots.spec.ts) és az összes oldalra kiterjedő
 * akadálymentességi teszt (app.spec.ts) használja. A szövegek a backend
 * (ParcelService, GlobalExceptionHandler) valódi üzeneteivel egyeznek.
 */

export const BASE = Date.parse('2026-11-13T09:30:00.000Z');
export const at = (hoursFromBase: number) => new Date(BASE + hoursFromBase * 3_600_000).toISOString();


const CLIENTS = [
  [1, 'Nagy Anna', 'anna.nagy@example.hu', 'Budapest', '1011', 'ACTIVE'],
  [2, 'Kovács Béla', 'bela.kovacs@example.hu', 'Budapest', '1137', 'ACTIVE'],
  [3, 'Szabó Csilla', 'csilla.szabo@example.hu', 'Debrecen', '4025', 'ACTIVE'],
  [4, 'Tóth Dávid', 'david.toth@example.hu', 'Szeged', '6720', 'ACTIVE'],
  [5, 'Horváth Eszter', 'eszter.horvath@example.hu', 'Győr', '9021', 'INACTIVE'],
  [6, 'Varga Ferenc', 'ferenc.varga@example.hu', 'Budapest', '1088', 'ACTIVE'],
] as const;

const APMS = [
  { id: 1, apmCode: 'APM-BP01', name: 'Budapest Astoria', address: 'Rákóczi út 1.', zipcode: '1088', city: 'Budapest', capacity: 30, currentLoad: 12, active: true },
  { id: 2, apmCode: 'APM-BP02', name: 'Budapest Nyugati', address: 'Teréz krt. 55.', zipcode: '1062', city: 'Budapest', capacity: 20, currentLoad: 20, active: true },
  { id: 3, apmCode: 'APM-DB01', name: 'Debrecen Fórum', address: 'Csapó u. 30.', zipcode: '4029', city: 'Debrecen', capacity: 24, currentLoad: 7, active: true },
  { id: 4, apmCode: 'APM-SZ01', name: 'Szeged Árkád', address: 'Londoni krt. 3.', zipcode: '6724', city: 'Szeged', capacity: 16, currentLoad: 3, active: true },
  { id: 5, apmCode: 'APM-GY01', name: 'Győr Árkád', address: 'Budai út 1.', zipcode: '9027', city: 'Győr', capacity: 20, currentLoad: 0, active: false },
];

type Spec = [id: number, number: string, sender: number, receiver: number, apm: number, status: string, size: string, weight: number, createdH: number, code?: string];
const PARCELS: Spec[] = [
  [4, 'PCL-DEMO04', 6, 3, 4, 'REGISTERED', 'SMALL', 0.6, -2],
  [3, 'PCL-DEMO03', 1, 4, 3, 'IN_TRANSIT', 'LARGE', 8.75, -8],
  [2, 'PCL-DEMO02', 3, 2, 1, 'AT_DEPOT', 'MEDIUM', 3.2, -26],
  [1, 'PCL-DEMO01', 2, 1, 1, 'READY_FOR_PICKUP', 'SMALL', 1.4, -50, 'K7M2Q9XA'],
  [8, 'PCL-DEMO08', 1, 2, 2, 'READY_FOR_PICKUP', 'SMALL', 0.9, -72, 'R4T8W2NZ'],
  [5, 'PCL-DEMO05', 4, 1, 2, 'PICKED_UP', 'MEDIUM', 2.1, -144],
  [6, 'PCL-DEMO06', 2, 6, 3, 'EXPIRED', 'SMALL', 1.1, -216],
  [7, 'PCL-DEMO07', 3, 4, 3, 'RETURNED', 'LARGE', 6.4, -336],
];

function seed(api: MockApi): void {
  api.clients = CLIENTS.map(([id, clientName, email, city, zipcode, status]) => ({
    id, clientName, email, city, zipcode, status, address: 'Fő utca 1.', phone: '+36301234567', createdAt: at(-24 * 60), updatedAt: at(-24 * 5),
  }));
  api.apms = APMS.map((a) => ({ ...a }));
  api.parcels = PARCELS.map(([id, parcelNumber, s, r, a, currentStatus, sizeCategory, weight, createdH, code]) => {
    const sender = api.clients.find((c) => c.id === s)!;
    const receiver = api.clients.find((c) => c.id === r)!;
    const apm = APMS.find((x) => x.id === a)!;
    const delivered = code || ['PICKED_UP', 'EXPIRED'].includes(currentStatus) ? at(createdH + 30) : null;
    return {
      id, parcelNumber, senderId: s, senderEmail: sender.email, senderName: sender.clientName, receiverId: r,
      receiverEmail: receiver.email, receiverName: receiver.clientName, targetApmId: apm.id, targetApmCode: apm.apmCode,
      targetApmName: apm.name, currentStatus, weight, sizeCategory, pickupCode: code ?? null,
      pickupDeadline: delivered ? at(createdH + 30 + 72) : null, deliveredToApmAt: delivered,
      pickedUpAt: currentStatus === 'PICKED_UP' ? at(createdH + 50) : null, createdAt: at(createdH), updatedAt: at(createdH + 30),
    };
  });
  api.trackings = {
    1: [
      { id: 1, eventType: 'PARCEL_CREATED', eventDescription: 'Csomag rögzítve, cél automata: APM-BP01', createdBy: 'operator', eventDate: at(-50) },
      { id: 2, eventType: 'IN_TRANSIT', eventDescription: 'A csomag úton van', createdBy: 'operator', eventDate: at(-44) },
      { id: 3, eventType: 'AT_DEPOT', eventDescription: 'A csomag a telephelyre érkezett', createdBy: 'operator', eventDate: at(-31) },
      { id: 4, eventType: 'READY_FOR_PICKUP', eventDescription: 'A csomag bekerült a(z) APM-BP01 automatába, átvehető', createdBy: 'operator', eventDate: at(-20) },
    ],
    2: [
      { id: 5, eventType: 'PARCEL_CREATED', eventDescription: 'Csomag rögzítve, cél automata: APM-BP01', createdBy: 'operator', eventDate: at(-26) },
      { id: 6, eventType: 'IN_TRANSIT', eventDescription: 'A csomag úton van', createdBy: 'operator', eventDate: at(-20) },
      { id: 7, eventType: 'AT_DEPOT', eventDescription: 'A csomag a telephelyre érkezett', createdBy: 'operator', eventDate: at(-3) },
    ],
  };
}

const AUDIT = [
  { id: 1, entityType: 'PARCEL', entityId: 1, action: 'CREATE', performedBy: 'operator', details: 'Csomag rögzítve, cél automata: APM-BP01', createdAt: at(-50) },
  { id: 2, entityType: 'PARCEL', entityId: 1, action: 'STATUS_CHANGE', performedBy: 'operator', details: 'Új állapot: IN_TRANSIT', createdAt: at(-44) },
  { id: 3, entityType: 'PARCEL', entityId: 1, action: 'STATUS_CHANGE', performedBy: 'operator', details: 'Új állapot: AT_DEPOT', createdAt: at(-31) },
  { id: 4, entityType: 'PARCEL', entityId: 1, action: 'DELIVER_TO_APM', performedBy: 'operator', details: 'Kiszállítva: APM-BP01', createdAt: at(-20) },
].reverse();

// A szövegek a ParcelService által küldött értesítésekkel egyeznek (Nagy Anna a PCL-DEMO01 címzettje).
export const NOTIFICATIONS = [
  { id: 4, clientId: 1, parcelId: 1, channel: 'IN_APP', type: 'PARCEL_READY_FOR_PICKUP', title: 'A csomagod átvehető', message: 'A(z) PCL-DEMO01 csomag megérkezett a(z) Budapest Astoria automatába (Rákóczi út 1.). Átvételi kód: K7M2Q9XA. Határidő: 2026-11-15.', read: false, sentAt: at(-20), createdAt: at(-20) },
  { id: 3, clientId: 1, parcelId: 1, channel: 'IN_APP', type: 'STATUS_CHANGED', title: 'Csomagod állapota változott', message: 'A(z) PCL-DEMO01: A csomag a telephelyre érkezett.', read: false, sentAt: at(-31), createdAt: at(-31) },
  { id: 2, clientId: 1, parcelId: 1, channel: 'IN_APP', type: 'STATUS_CHANGED', title: 'Csomagod állapota változott', message: 'A(z) PCL-DEMO01: A csomag úton van.', read: true, sentAt: at(-44), createdAt: at(-44) },
  { id: 1, clientId: 1, parcelId: 1, channel: 'IN_APP', type: 'PARCEL_CREATED', title: 'Csomagod érkezik', message: 'A(z) PCL-DEMO01 csomagot rögzítették, cél automata: Budapest Astoria.', read: true, sentAt: at(-50), createdAt: at(-50) },
];

export const USERS = [
  { id: 1, username: 'admin', role: 'ADMIN', clientId: null, clientName: null, enabled: true, createdAt: at(-24 * 60) },
  { id: 2, username: 'operator', role: 'OPERATOR', clientId: null, clientName: null, enabled: true, createdAt: at(-24 * 60) },
  { id: 3, username: 'anna', role: 'CLIENT', clientId: 1, clientName: 'Nagy Anna', enabled: true, createdAt: at(-24 * 45) },
  { id: 4, username: 'bela', role: 'CLIENT', clientId: 2, clientName: 'Kovács Béla', enabled: true, createdAt: at(-24 * 44) },
  { id: 5, username: 'eszter', role: 'CLIENT', clientId: 5, clientName: 'Horváth Eszter', enabled: false, createdAt: at(-24 * 30) },
];

const DAILY = [3, 5, 4, 6, 2, 1, 7, 8, 5, 6, 9, 4, 6, 3];

function summary(api: MockApi) {
  const byStatus: Record<string, number> = {};
  const bySize: Record<string, number> = {};
  for (const p of api.parcels) {
    byStatus[p.currentStatus] = (byStatus[p.currentStatus] ?? 0) + 1;
    bySize[p.sizeCategory] = (bySize[p.sizeCategory] ?? 0) + 1;
  }
  const active = api.apms.filter((a) => a.active);
  return {
    totalParcels: 69, parcelsCreatedToday: 3, activeParcels: 21, readyForPickup: 9, expiredParcels: 2,
    activeApms: active.length, fullApms: active.filter((a) => a.currentLoad >= a.capacity).length,
    activeClients: api.clients.filter((c) => c.status === 'ACTIVE').length, unreadNotifications: 4,
    parcelsByStatus: { REGISTERED: 4, IN_TRANSIT: 5, AT_DEPOT: 3, READY_FOR_PICKUP: 9, PICKED_UP: 41, EXPIRED: 2, RETURNED: 5 },
    parcelsBySize: { SMALL: 34, MEDIUM: 24, LARGE: 11 },
    parcelsLast14Days: DAILY.map((count, i) => ({ date: at(-24 * (13 - i)).slice(0, 10), count })),
    topApmsByUtilization: active
      .map((a) => ({ apmId: a.id, apmCode: a.apmCode, name: a.name, city: a.city, capacity: a.capacity, currentLoad: a.currentLoad, utilizationPercent: Math.round((a.currentLoad / a.capacity) * 1000) / 10 }))
      .sort((x, y) => y.utilizationPercent - x.utilizationPercent),
    recentParcels: api.parcels.slice(0, 5).map((p) => ({
      id: p.id, parcelNumber: p.parcelNumber, senderEmail: p.senderEmail, receiverEmail: p.receiverEmail,
      targetApmCode: p.targetApmCode, currentStatus: p.currentStatus, sizeCategory: p.sizeCategory, createdAt: p.createdAt,
    })),
  };
}

export const json = (body: unknown, status = 200) => ({ status, contentType: 'application/json', body: JSON.stringify(body) });
export const apiError = (status: number, ownStatusCode: number, message: string) =>
  json({ httpStatusCode: status, ownStatusCode, message, timestamp: at(0), requestId: '3f9c2a7e-ux' }, status);

/** A mock-api által nem ismert, csak a képekhez kellő végpontok (a később regisztrált útvonal élvez elsőbbséget). */
async function extraRoutes(page: Page, api: MockApi): Promise<void> {
  await page.route('**/gateway-api/v1/dashboard/summary', (r) => r.fulfill(json(summary(api))));
  await page.route('**/gateway-api/v1/parcels/*/audit', (r) =>
    r.request().url().includes('/parcels/1/') ? r.fulfill(json(AUDIT)) : r.fallback());
  await page.route('**/gateway-api/v1/users', (r) => r.fulfill(json(USERS)));
  await page.route('**/gateway-api/v1/clients/stats/top-senders', (r) =>
    r.fulfill(json([{ clientName: 'Kovács Béla', parcelCount: 14 }, { clientName: 'Szabó Csilla', parcelCount: 11 }, { clientName: 'Nagy Anna', parcelCount: 9 }])));
  await page.route('**/gateway-api/v1/clients/stats/inactive-last-month', (r) => r.fulfill(json(['eszter.horvath@example.hu'])));
  await page.route(/\/gateway-api\/v1\/notifications(\/me|\?clientId=\d+)$/, (r) => r.fulfill(json(NOTIFICATIONS)));
}

/** Rögzített óra + demóadatokkal feltöltött álszerver a megadott oldalra. */
export async function setupDemo(page: Page): Promise<MockApi> {
  await page.clock.setFixedTime(new Date(BASE));
  const api = new MockApi();
  setMockNow(BASE);
  seed(api);
  await api.install(page);
  await extraRoutes(page, api);
  return api;
}
