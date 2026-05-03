import { HttpErrorResponse } from '@angular/common/http';
import { ApiErrorResponse } from '../models';

/**
 * HTTP státusz kódhoz tartozó, felhasználónak szóló magyar fallback üzenet.
 * Soha nem használjuk a böngésző `statusText`-jét, mert XHR-en mindig "OK"-ot ad — nem informatív.
 */
function statusFallback(status: number): string {
  switch (status) {
    case 0:   return 'Nem sikerült elérni a szervert. Ellenőrizd a kapcsolatot.';
    case 400: return 'Hibás kérés.';
    case 401: return 'Hitelesítés szükséges. Jelentkezz be újra.';
    case 403: return 'Nincs jogosultságod ehhez a művelethez.';
    case 404: return 'A keresett rekord nem található.';
    case 405: return 'A művelet nem támogatott.';
    case 408: return 'Időtúllépés a kérésnél.';
    case 409: return 'Ütközés — a rekord már létezik.';
    case 415: return 'Nem támogatott adatformátum.';
    case 422: return 'Érvénytelen adat.';
    case 429: return 'Túl sok kérés rövid időn belül. Próbáld később.';
    case 500: return 'Szerverhiba történt. Kérlek próbáld meg újra.';
    case 502: return 'A szerver hibás választ adott (gateway).';
    case 503: return 'A szolgáltatás átmenetileg nem elérhető.';
    case 504: return 'Időtúllépés a szerver oldalán.';
    default:  return status >= 500
      ? `Szerverhiba (${status}).`
      : status >= 400
        ? `Hibás kérés (${status}).`
        : `Ismeretlen hiba (${status}).`;
  }
}

/**
 * Egységesen formázza a backendtől érkező hibát egy felhasználónak szóló üzenetté.
 * A backend ErrorResponseDTO struktúráját ismeri (httpStatusCode, ownStatusCode,
 * message, fieldErrors). Ha az érkező hiba nem ezen formátumú, státusz alapú magyar
 * fallbackot ad — soha nem mutatja a böngésző "OK" statusText-jét.
 */
export function extractApiErrorMessage(err: unknown, fallback = 'Váratlan hiba történt'): string {
  if (err instanceof HttpErrorResponse) {
    const body = err.error as ApiErrorResponse | string | null;
    if (body && typeof body === 'object') {
      // mezőszintű hibák kibontása
      if (body.fieldErrors && body.fieldErrors.length > 0) {
        return body.fieldErrors.map((f) => f.message).join(' • ');
      }
      if (body.message) {
        return body.message;
      }
    }
    if (typeof body === 'string' && body.trim().length > 0) {
      return body;
    }
    return statusFallback(err.status);
  }
  if (err instanceof Error) {
    return err.message || fallback;
  }
  return fallback;
}

/**
 * Visszaadja a backend mezőszintű validációs hibáinak térképét (mező → üzenet).
 */
export function extractFieldErrors(err: unknown): Record<string, string> {
  if (!(err instanceof HttpErrorResponse)) {
    return {};
  }
  const body = err.error as ApiErrorResponse | null;
  if (!body || !body.fieldErrors) {
    return {};
  }
  const map: Record<string, string> = {};
  for (const fe of body.fieldErrors) {
    map[fe.field] = fe.message;
  }
  return map;
}
