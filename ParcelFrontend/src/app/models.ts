// =====================================================================
//  API válaszmodellek — backend ParcelAPI / Gateway szerződéssel egyezik.
// =====================================================================

export interface ClientResponse {
  id: number;
  clientName: string;
  address: string;
  zipcode: string;
  city: string;
  phone: string;
  email: string;
  status: string;
  role: string;
  createdAt: string;
  updatedAt: string;
}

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

export interface ParcelResponse {
  id: number;
  parcelNumber: string;
  senderEmail: string;
  receiverEmail: string;
  targetApmId: number | null;
  targetApmCode: string | null;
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

export interface TrackingResponse {
  id: number;
  parcelId: number;
  apmId: number | null;
  eventName: string | null;
  eventType: string;
  eventDescription: string;
  createdBy: string;
  eventDate: string;
  createdAt: string;
  updatedAt: string;
}

export interface NotificationResponse {
  id: number;
  clientId: number;
  parcelId: number | null;
  channel: string;
  type: string;
  title: string;
  message: string;
  read: boolean;
  sentAt: string | null;
  createdAt: string;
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

// =====================================================================
//  Request DTO-k
// =====================================================================

export interface ParcelCreateRequest {
  parcelNumber: string;
  senderEmail: string;
  receiverEmail: string;
  targetApmId: number | null;
  weight: number | null;
  sizeCategory: string;
}

export interface ParcelDeliverRequest {
  apmId: number | null;
  performedBy: string;
}

export interface ParcelPickupRequest {
  pickupCode: string;
  performedBy: string;
}

export interface LoginRequest {
  username: string;
  password: string;
}

export interface LoginResponse {
  token: string;
  username: string;
  role: string;
}

export interface ApmCreateRequest {
  apmCode: string;
  name: string;
  address: string;
  zipcode: string;
  city: string;
  capacity: number | null;
}

export interface ClientCreateRequest {
  clientName: string;
  address: string;
  zipcode: string;
  city: string;
  phone: string;
  email: string;
  role?: string | null;
}

export interface ClientUpdateRequest {
  id: number;
  clientName?: string | null;
  address?: string | null;
  zipcode?: string | null;
  city?: string | null;
  phone?: string | null;
  role?: string | null;
}

// =====================================================================
//  Dashboard
// =====================================================================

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
  currentStatus: string;
  sizeCategory: string;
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

// =====================================================================
//  Hibaválasz
// =====================================================================

export interface FieldError {
  field: string;
  rejectedValue: unknown;
  message: string;
}

export interface ApiErrorResponse {
  httpStatusCode: number;
  ownStatusCode: number;
  message: string;
  timestamp?: string;
  path?: string;
  fieldErrors?: FieldError[];
}

// =====================================================================
//  UI segéd típusok
// =====================================================================

export type ParcelStatus =
  | 'REGISTERED'
  | 'IN_TRANSIT'
  | 'AT_DEPOT'
  | 'DELIVERED_TO_APM'
  | 'READY_FOR_PICKUP'
  | 'PICKED_UP'
  | 'EXPIRED'
  | 'RETURNED';

export type ParcelSize = 'SMALL' | 'MEDIUM' | 'LARGE';

/** Csomagstátusz → magyar címke + szín. */
export const PARCEL_STATUS_LABEL: Record<string, string> = {
  REGISTERED: 'Regisztrálva',
  IN_TRANSIT: 'Úton',
  AT_DEPOT: 'Telephelyen',
  DELIVERED_TO_APM: 'Automatában',
  READY_FOR_PICKUP: 'Átvehető',
  PICKED_UP: 'Átvéve',
  EXPIRED: 'Lejárt',
  RETURNED: 'Visszaküldve',
};

export const PARCEL_STATUS_TONE: Record<string, 'neutral' | 'info' | 'success' | 'warning' | 'danger' | 'accent'> = {
  REGISTERED: 'neutral',
  IN_TRANSIT: 'info',
  AT_DEPOT: 'info',
  DELIVERED_TO_APM: 'accent',
  READY_FOR_PICKUP: 'success',
  PICKED_UP: 'success',
  EXPIRED: 'danger',
  RETURNED: 'warning',
};

export const PARCEL_SIZE_LABEL: Record<string, string> = {
  SMALL: 'Kicsi',
  MEDIUM: 'Közepes',
  LARGE: 'Nagy',
};

export const ROLE_LABEL: Record<string, string> = {
  ADMIN: 'Adminisztrátor',
  OPERATOR: 'Operátor',
  CLIENT: 'Ügyfél',
};
