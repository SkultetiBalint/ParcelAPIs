import { LoginResponse, ParcelResponse, UserRole } from '../app/models';

/** Tesztekhez: bejelentkezési válasz a megadott szerepkörrel, 1 óra múlva lejáró tokennel. */
export function loginResponse(role: UserRole, clientId: number | null = null): LoginResponse {
  return {
    token: `token-${role.toLowerCase()}`,
    tokenType: 'Bearer',
    expiresAt: new Date(Date.now() + 3_600_000).toISOString(),
    username: role.toLowerCase(),
    role,
    clientId,
  };
}

/** Tesztekhez: csomag a megadott állapotban. */
export function parcel(overrides: Partial<ParcelResponse> = {}): ParcelResponse {
  return {
    id: 1,
    parcelNumber: 'PCL-TEST01',
    senderId: 10,
    senderEmail: 'sender@example.hu',
    senderName: 'Feladó Ferenc',
    receiverId: 20,
    receiverEmail: 'receiver@example.hu',
    receiverName: 'Címzett Cecília',
    targetApmId: 5,
    targetApmCode: 'APM-T5',
    targetApmName: 'Teszt automata',
    currentStatus: 'REGISTERED',
    weight: 1.5,
    sizeCategory: 'SMALL',
    pickupDeadline: null,
    deliveredToApmAt: null,
    pickedUpAt: null,
    createdAt: '2026-03-02T10:00:00.000Z',
    updatedAt: '2026-03-02T10:00:00.000Z',
    ...overrides,
  };
}

/** Megvárja a függő promise-láncokat (zoneless teszteléshez), majd a fixture stabil állapotát. */
export async function settle(fixture: { whenStable(): Promise<unknown> }): Promise<void> {
  await new Promise((resolve) => setTimeout(resolve, 0));
  await fixture.whenStable();
  await new Promise((resolve) => setTimeout(resolve, 0));
}

/** Az AuthService egyszerű helyettesítője a megadott szerepkörrel. */
export function authStub(role: UserRole, clientId: number | null = null) {
  return {
    role: () => role,
    username: () => role.toLowerCase(),
    clientId: () => clientId,
    isAuthenticated: () => true,
    isAdmin: () => role === 'ADMIN',
    isStaff: () => role !== 'CLIENT',
    isClient: () => role === 'CLIENT',
    token: () => 'token',
    logout: () => undefined,
  };
}
