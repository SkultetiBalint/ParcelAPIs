import { Page, Route } from '@playwright/test';

type Role = 'ADMIN' | 'OPERATOR' | 'CLIENT';
interface Account {
  username: string;
  password: string;
  role: Role;
  clientId: number | null;
}
interface Parcel {
  id: number;
  parcelNumber: string;
  senderId: number;
  senderEmail: string;
  senderName: string;
  receiverId: number;
  receiverEmail: string;
  receiverName: string;
  targetApmId: number;
  targetApmCode: string;
  targetApmName: string;
  currentStatus: string;
  weight: number;
  sizeCategory: string;
  pickupCode: string | null;
  pickupDeadline: string | null;
  deliveredToApmAt: string | null;
  pickedUpAt: string | null;
  createdAt: string;
  updatedAt: string;
}

const ACCOUNTS: Account[] = [
  { username: 'admin', password: 'Admin123!', role: 'ADMIN', clientId: null },
  { username: 'operator', password: 'Operator123!', role: 'OPERATOR', clientId: null },
  { username: 'anna', password: 'Client123!', role: 'CLIENT', clientId: 1 },
];

/** Az álszerver órája: alapból a valós idő; a dokumentációs képekhez rögzíthető (setMockNow). */
let fixedNow: number | null = null;
export function setMockNow(time: number | null): void {
  fixedNow = time;
}
const nowMs = () => fixedNow ?? Date.now();
const now = () => new Date(nowMs()).toISOString();

/**
 * Állapottartó álszerver a ParcelAPI /api/v1 szerződése szerint (a gateway útvonalán).
 * Csak az E2E forgatókönyvekhez szükséges végpontokat valósítja meg; a jogosultság-
 * szabályokat leegyszerűsítve, de a backenddel azonos módon (401/403/404) követi.
 */
export class MockApi {
  clients = [
    { id: 1, clientName: 'Nagy Anna', email: 'anna.nagy@example.hu' },
    { id: 2, clientName: 'Kovács Béla', email: 'bela.kovacs@example.hu' },
  ].map((c) => ({ ...c, address: 'Fő utca 1.', zipcode: '1011', city: 'Budapest', phone: '+36301234567', status: 'ACTIVE', createdAt: now(), updatedAt: now() }));

  apms = [
    { id: 1, apmCode: 'APM-BP01', name: 'Budapest Astoria', address: 'Rákóczi út 1.', zipcode: '1088', city: 'Budapest', capacity: 30, currentLoad: 1, active: true },
    { id: 2, apmCode: 'APM-BP02', name: 'Budapest Nyugati', address: 'Teréz krt. 55.', zipcode: '1062', city: 'Budapest', capacity: 1, currentLoad: 1, active: true },
  ];

  parcels: Parcel[] = [this.parcel(1, 'PCL-DEMO01', 2, 1, 'READY_FOR_PICKUP', 'K7M2Q9XA')];
  trackings: Record<number, { id: number; eventType: string; eventDescription: string; createdBy: string; eventDate: string }[]> = {
    1: [{ id: 1, eventType: 'PARCEL_CREATED', eventDescription: 'Csomag rögzítve', createdBy: 'operator', eventDate: now() }],
  };
  /** Ha true, minden hitelesített kérés 401-et kap (lejárt/visszavont token szimulálása). */
  revokeTokens = false;
  private nextId = 100;
  private audits: Record<number, Record<string, unknown>[]> = {};

  constructor() {
    // Minden teszt valós idővel indul; a demóadatos beállítás (setupDemo) rögzítheti az órát.
    setMockNow(null);
  }

  async install(page: Page): Promise<void> {
    await page.route('**/gateway-api/v1/**', (route) => this.handle(route));
  }

  private parcel(id: number, number: string, senderId: number, receiverId: number, status: string, code: string | null): Parcel {
    const sender = this.clients.find((c) => c.id === senderId)!;
    const receiver = this.clients.find((c) => c.id === receiverId)!;
    const apm = this.apms[0];
    return {
      id, parcelNumber: number, senderId, senderEmail: sender.email, senderName: sender.clientName, receiverId,
      receiverEmail: receiver.email, receiverName: receiver.clientName, targetApmId: apm.id, targetApmCode: apm.apmCode,
      targetApmName: apm.name, currentStatus: status, weight: 1.4, sizeCategory: 'SMALL', pickupCode: code,
      pickupDeadline: code ? new Date(nowMs() + 3 * 86_400_000).toISOString() : null,
      deliveredToApmAt: code ? now() : null, pickedUpAt: null, createdAt: now(), updatedAt: now(),
    };
  }

  private view(parcel: Parcel) {
    // Az átvételi kód a listában és a részletekben nem szerepel (csak a /pickup-code adja ki).
    const rest: Partial<Parcel> = { ...parcel };
    delete rest.pickupCode;
    return rest;
  }

  private account(route: Route): Account | null {
    const header = route.request().headers()['authorization'] ?? '';
    return ACCOUNTS.find((a) => header === `Bearer token-${a.username}`) ?? null;
  }

  private json(route: Route, status: number, body: unknown) {
    return route.fulfill({ status, contentType: 'application/json', body: body === undefined ? '' : JSON.stringify(body) });
  }

  private error(route: Route, status: number, ownStatusCode: number, message: string) {
    return this.json(route, status, { httpStatusCode: status, ownStatusCode, message, timestamp: now(), requestId: 'e2e' });
  }

  private track(parcel: Parcel, eventType: string, description: string, user: string) {
    (this.trackings[parcel.id] ??= []).push({ id: this.nextId++, eventType, eventDescription: description, createdBy: user, eventDate: now() });
    parcel.updatedAt = now();
    // Az auditnapló a backendhez hasonlóan minden módosító műveletet rögzít (újabb elöl).
    const action: Record<string, [string, string]> = {
      PARCEL_CREATED: ['CREATE', `Csomag rögzítve, cél automata: ${parcel.targetApmCode}`],
      READY_FOR_PICKUP: ['DELIVER_TO_APM', `Kiszállítva: ${parcel.targetApmCode}`],
      PICKED_UP: ['PICKUP', 'Átvéve'],
    };
    const [auditAction, details] = action[eventType] ?? ['STATUS_CHANGE', `Új állapot: ${eventType}`];
    (this.audits[parcel.id] ??= []).unshift({
      id: this.nextId++, entityType: 'PARCEL', entityId: parcel.id, action: auditAction, performedBy: user, details, createdAt: now(),
    });
  }

  private async handle(route: Route): Promise<void> {
    const request = route.request();
    const url = new URL(request.url());
    const path = url.pathname.replace('/gateway-api/v1', '');
    const method = request.method();
    const body = request.postDataJSON?.() as Record<string, unknown> | null;

    if (method === 'POST' && path === '/auth/login') {
      const account = ACCOUNTS.find((a) => a.username === body?.['username'] && a.password === body?.['password']);
      if (!account) {
        return this.error(route, 401, 3003, 'Hibás felhasználónév vagy jelszó');
      }
      return this.json(route, 200, {
        token: `token-${account.username}`, tokenType: 'Bearer', expiresAt: new Date(Date.now() + 3_600_000).toISOString(),
        username: account.username, role: account.role, clientId: account.clientId,
      });
    }
    if (path === '/public/stats/active-apm-count') {
      return this.json(route, 200, { count: this.apms.filter((a) => a.active).length });
    }

    const user = this.account(route);
    if (!user || this.revokeTokens) {
      return this.error(route, 401, 3001, 'Hitelesítés szükséges. Jelentkezz be újra.');
    }
    const staff = user.role !== 'CLIENT';
    const forbidden = () => this.error(route, 403, 3002, 'Nincs jogosultságod ehhez a művelethez.');
    const notFound = () => this.error(route, 404, 1003, 'A csomag nem található.');

    if (path === '/dashboard/summary') {
      if (!staff) return forbidden();
      return this.json(route, 200, {
        totalParcels: this.parcels.length, parcelsCreatedToday: 1, activeParcels: this.parcels.length, readyForPickup: 1,
        expiredParcels: 0, activeApms: 2, fullApms: 1, activeClients: 2, unreadNotifications: 0,
        parcelsByStatus: { READY_FOR_PICKUP: 1 }, parcelsBySize: { SMALL: 1 }, parcelsLast14Days: [],
        topApmsByUtilization: [], recentParcels: [],
      });
    }
    if (path === '/apms' && method === 'GET') return this.json(route, 200, this.apms);
    if (path === '/clients' && method === 'GET') return staff ? this.json(route, 200, this.clients) : forbidden();
    if (path === '/notifications/me') return this.json(route, 200, []);

    if (path === '/parcels' && method === 'GET') {
      const visible = staff ? this.parcels : this.parcels.filter((p) => p.senderId === user.clientId || p.receiverId === user.clientId);
      return this.json(route, 200, visible.map((p) => this.view(p)));
    }
    if (path === '/parcels' && method === 'POST') {
      if (!staff) return forbidden();
      const sender = this.clients.find((c) => c.email === body?.['senderEmail'])!;
      const receiver = this.clients.find((c) => c.email === body?.['receiverEmail'])!;
      const created = this.parcel(this.nextId++, String(body?.['parcelNumber']), sender.id, receiver.id, 'REGISTERED', null);
      const target = this.apms.find((a) => a.id === body?.['targetApmId']);
      Object.assign(created, {
        weight: Number(body?.['weight'] ?? created.weight),
        sizeCategory: String(body?.['sizeCategory'] ?? created.sizeCategory),
        ...(target ? { targetApmId: target.id, targetApmCode: target.apmCode, targetApmName: target.name } : {}),
      });
      this.parcels.unshift(created);
      this.track(created, 'PARCEL_CREATED', 'Csomag rögzítve', user.username);
      return this.json(route, 201, this.view(created));
    }

    const match = path.match(/^\/parcels\/(\d+)(\/[a-z-]+)?$/);
    if (match) {
      const parcel = this.parcels.find((p) => p.id === Number(match[1]));
      const action = match[2] ?? '';
      if (!parcel || (!staff && parcel.senderId !== user.clientId && parcel.receiverId !== user.clientId)) return notFound();
      switch (`${method} ${action}`) {
        case 'GET /trackings':
          return this.json(route, 200, [...(this.trackings[parcel.id] ?? [])].reverse());
        case 'GET /audit':
          return staff ? this.json(route, 200, this.audits[parcel.id] ?? []) : forbidden();
        case 'GET /pickup-code':
          if (parcel.receiverId !== user.clientId) return notFound();
          return this.json(route, 200, {
            parcelId: parcel.id, parcelNumber: parcel.parcelNumber, pickupCode: parcel.pickupCode,
            pickupDeadline: parcel.pickupDeadline, apmCode: parcel.targetApmCode, apmName: parcel.targetApmName,
            apmAddress: 'Rákóczi út 1., Budapest',
          });
        case 'PATCH /status':
          if (!staff) return forbidden();
          parcel.currentStatus = String(body?.['status']);
          this.track(parcel, parcel.currentStatus, 'Állapotváltás', user.username);
          return this.json(route, 200, this.view(parcel));
        case 'PATCH /deliver-to-apm': {
          if (!staff) return forbidden();
          const apm = this.apms.find((a) => a.id === body?.['apmId'])!;
          if (apm.currentLoad >= apm.capacity) return this.error(route, 400, 2003, `Az automata megtelt: ${apm.apmCode}.`);
          apm.currentLoad++;
          Object.assign(parcel, {
            currentStatus: 'READY_FOR_PICKUP', pickupCode: 'E2ECODE1', targetApmId: apm.id, targetApmCode: apm.apmCode,
            targetApmName: apm.name, deliveredToApmAt: now(), pickupDeadline: new Date(nowMs() + 3 * 86_400_000).toISOString(),
          });
          this.track(parcel, 'READY_FOR_PICKUP', 'Automatába került', user.username);
          return this.json(route, 200, this.view(parcel));
        }
        case 'PATCH /pickup':
          if (String(body?.['pickupCode']).toUpperCase() !== parcel.pickupCode) return this.error(route, 400, 2004, 'Hibás átvételi kód.');
          parcel.currentStatus = 'PICKED_UP';
          parcel.pickedUpAt = now();
          this.track(parcel, 'PICKED_UP', 'A címzett átvette a csomagot', user.username);
          return this.json(route, 200, this.view(parcel));
      }
    }
    return this.error(route, 404, 1000, 'A kért útvonal nem létezik.');
  }
}
