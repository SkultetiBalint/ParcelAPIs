// =====================================================================
//  API modellek – a ParcelAPI /api/v1 szerződésével egyeznek
//  (docs/03_design/api.md). Minden időpont ISO-8601 UTC ("...Z") szöveg.
// =====================================================================

export type UserRole = 'ADMIN' | 'OPERATOR' | 'CLIENT';

export type ParcelStatus =
  | 'REGISTERED'
  | 'IN_TRANSIT'
  | 'AT_DEPOT'
  | 'READY_FOR_PICKUP'
  | 'PICKED_UP'
  | 'EXPIRED'
  | 'RETURNED';

export type ParcelSize = 'SMALL' | 'MEDIUM' | 'LARGE';

// ---- Hitelesítés -------------------------------------------------------

export interface LoginRequest {
  username: string;
  password: string;
}

export interface LoginResponse {
  token: string;
  tokenType: string;
  expiresAt: string;
  username: string;
  role: UserRole;
  clientId: number | null;
}

export interface CurrentUser {
  username: string;
  role: UserRole;
  clientId: number | null;
  clientName: string | null;
}

// ---- Felhasználói fiókok (ADMIN) ------------------------------------------

export interface UserResponse {
  id: number;
  username: string;
  role: UserRole;
  clientId: number | null;
  clientName: string | null;
  enabled: boolean;
  createdAt: string;
}

export interface UserCreateRequest {
  username: string;
  password: string;
  role: UserRole;
  clientId: number | null;
}

// ---- Ügyfelek ---------------------------------------------------------------

export interface ClientResponse {
  id: number;
  clientName: string;
  address: string;
  zipcode: string;
  city: string;
  phone: string;
  email: string;
  status: 'ACTIVE' | 'INACTIVE';
  createdAt: string;
  updatedAt: string;
}

export interface ClientCreateRequest {
  clientName: string;
  address: string;
  zipcode: string;
  city: string;
  phone: string;
  email: string;
}

export type ClientUpdateRequest = Partial<Omit<ClientCreateRequest, 'email'>>;

export interface TopSender {
  clientName: string;
  parcelCount: number;
}

// ---- Automaták ---------------------------------------------------------------

export interface ApmResponse {
  id: number;
  apmCode: string;
  name: string;
  address: string;
  zipcode: string;
  city: string;
  capacity: number;
  currentLoad: number;
  active: boolean;
}

export interface ApmCreateRequest {
  apmCode: string;
  name: string;
  address: string;
  zipcode: string;
  city: string;
  capacity: number;
}

// ---- Csomagok -----------------------------------------------------------------

export interface ParcelResponse {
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
  currentStatus: ParcelStatus;
  weight: number;
  sizeCategory: ParcelSize;
  pickupDeadline: string | null;
  deliveredToApmAt: string | null;
  pickedUpAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface ParcelCreateRequest {
  parcelNumber: string;
  senderEmail: string;
  receiverEmail: string;
  targetApmId: number;
  weight: number;
  sizeCategory: ParcelSize;
}

export interface ParcelUpdateRequest {
  targetApmId?: number | null;
  weight?: number | null;
  sizeCategory?: ParcelSize | null;
}

export interface PickupCodeResponse {
  parcelId: number;
  parcelNumber: string;
  pickupCode: string;
  pickupDeadline: string;
  apmCode: string;
  apmName: string;
  apmAddress: string;
}

export interface TrackingResponse {
  id: number;
  parcelId: number;
  apmId: number | null;
  apmCode: string | null;
  eventType: string;
  eventDescription: string;
  createdBy: string;
  eventDate: string;
}

export interface AuditLogResponse {
  id: number;
  entityType: string;
  entityId: number;
  action: string;
  performedBy: string;
  details: string;
  createdAt: string;
}

// ---- Értesítések -------------------------------------------------------------------

export interface NotificationResponse {
  id: number;
  clientId: number;
  parcelId: number | null;
  channel: 'IN_APP' | 'EMAIL' | 'SMS';
  type: string;
  title: string;
  message: string;
  read: boolean;
  sentAt: string | null;
  createdAt: string;
}

// ---- Dashboard -------------------------------------------------------------------------

export interface DailyCount {
  date: string;
  count: number;
}

export interface ApmUtilization {
  apmId: number;
  apmCode: string;
  name: string;
  city: string;
  capacity: number;
  currentLoad: number;
  utilizationPercent: number;
}

export interface RecentParcel {
  id: number;
  parcelNumber: string;
  senderEmail: string;
  receiverEmail: string;
  targetApmCode: string | null;
  currentStatus: ParcelStatus;
  sizeCategory: ParcelSize;
  createdAt: string;
}

export interface DashboardSummary {
  totalParcels: number;
  parcelsCreatedToday: number;
  activeParcels: number;
  readyForPickup: number;
  expiredParcels: number;
  activeApms: number;
  fullApms: number;
  activeClients: number;
  unreadNotifications: number;
  parcelsByStatus: Record<string, number>;
  parcelsBySize: Record<string, number>;
  parcelsLast14Days: DailyCount[];
  topApmsByUtilization: ApmUtilization[];
  recentParcels: RecentParcel[];
}

// ---- Hibaválasz (ParcelAPI és gateway közös szerkezete) -------------------------------------

export interface FieldError {
  field: string;
  message: string;
}

export interface ApiErrorResponse {
  httpStatusCode: number;
  ownStatusCode: number;
  message: string;
  timestamp?: string;
  path?: string;
  requestId?: string;
  fieldErrors?: FieldError[];
}

// ---- Megjelenítési segédtáblák --------------------------------------------------------------

export type Tone = 'neutral' | 'info' | 'success' | 'warning' | 'danger' | 'accent';

export const PARCEL_STATUS_LABEL: Record<ParcelStatus, string> = {
  REGISTERED: 'Rögzítve',
  IN_TRANSIT: 'Úton',
  AT_DEPOT: 'Telephelyen',
  READY_FOR_PICKUP: 'Átvehető',
  PICKED_UP: 'Átvéve',
  EXPIRED: 'Lejárt',
  RETURNED: 'Visszaküldve',
};

export const PARCEL_STATUS_TONE: Record<ParcelStatus, Tone> = {
  REGISTERED: 'neutral',
  IN_TRANSIT: 'info',
  AT_DEPOT: 'accent',
  READY_FOR_PICKUP: 'success',
  PICKED_UP: 'success',
  EXPIRED: 'danger',
  RETURNED: 'warning',
};

export const PARCEL_SIZE_LABEL: Record<ParcelSize, string> = {
  SMALL: 'Kicsi',
  MEDIUM: 'Közepes',
  LARGE: 'Nagy',
};

export const ROLE_LABEL: Record<UserRole, string> = {
  ADMIN: 'Adminisztrátor',
  OPERATOR: 'Operátor',
  CLIENT: 'Ügyfél',
};

export const TRACKING_EVENT_LABEL: Record<string, string> = {
  PARCEL_CREATED: 'Rögzítve',
  PARCEL_UPDATED: 'Adatok módosítva',
  IN_TRANSIT: 'Úton',
  AT_DEPOT: 'Telephelyre érkezett',
  READY_FOR_PICKUP: 'Automatába került',
  PICKED_UP: 'Átvéve',
  EXPIRED: 'Átvételi határidő lejárt',
  RETURNED: 'Visszaküldve a feladónak',
};

export const AUDIT_ACTION_LABEL: Record<string, string> = {
  CREATE: 'Létrehozás',
  UPDATE: 'Módosítás',
  STATUS_CHANGE: 'Állapotváltás',
  DELIVER_TO_APM: 'Kiszállítás',
  PICKUP: 'Átvétel',
  EXPIRE: 'Lejárat',
  RETURN: 'Visszaküldés',
  DELETE: 'Törlés',
  ACTIVATE: 'Aktiválás',
  DEACTIVATE: 'Inaktiválás',
};

/** Az állapotgép (ParcelStatusEnum) tükre: mely állapotból hova lehet lépni. */
export const PARCEL_TRANSITIONS: Record<ParcelStatus, ParcelStatus[]> = {
  REGISTERED: ['IN_TRANSIT', 'AT_DEPOT', 'READY_FOR_PICKUP'],
  IN_TRANSIT: ['AT_DEPOT', 'READY_FOR_PICKUP'],
  AT_DEPOT: ['READY_FOR_PICKUP'],
  READY_FOR_PICKUP: ['PICKED_UP', 'EXPIRED'],
  PICKED_UP: [],
  EXPIRED: ['RETURNED'],
  RETURNED: [],
};

export function canTransition(from: ParcelStatus, to: ParcelStatus): boolean {
  return PARCEL_TRANSITIONS[from].includes(to);
}
