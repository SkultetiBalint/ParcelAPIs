import { HttpErrorResponse } from '@angular/common/http';
import { ApiErrorResponse } from '../models';

/** HTTP státuszhoz tartozó magyar üzenet, ha a válasz nem az egységes hibaszerkezet. */
export function statusFallback(status: number): string {
  switch (status) {
    case 0:
      return 'Nem sikerült elérni a szervert. Ellenőrizd a kapcsolatot.';
    case 400:
      return 'Hibás kérés.';
    case 401:
      return 'Lejárt a munkamenet. Jelentkezz be újra.';
    case 403:
      return 'Nincs jogosultságod ehhez a művelethez.';
    case 404:
      return 'A keresett adat nem található.';
    case 409:
      return 'A művelet ütközik a meglévő adatokkal.';
    case 413:
      return 'A kérés túl nagy.';
    case 429:
      return 'Túl sok kérés rövid időn belül. Próbáld újra később.';
    case 502:
    case 503:
      return 'A szolgáltatás átmenetileg nem érhető el.';
    case 504:
      return 'A szolgáltatás nem válaszolt időben.';
    default:
      return status >= 500 ? 'Váratlan szerverhiba történt.' : `Hibás kérés (${status}).`;
  }
}

function errorBody(err: unknown): ApiErrorResponse | null {
  if (err instanceof HttpErrorResponse && err.error && typeof err.error === 'object') {
    const body = err.error as Partial<ApiErrorResponse>;
    return typeof body.message === 'string' ? (body as ApiErrorResponse) : null;
  }
  return null;
}

/**
 * Felhasználónak szóló üzenet egy API-hibából. Az egységes hibaszerkezet
 * (ParcelAPI, gateway) üzenetét adja vissza, egyébként a státusz szerinti szöveget.
 * Szerveroldali (5xx) hibánál a kérésazonosító első 8 karakterét is hozzáfűzi, hogy a
 * felhasználó bejelentése alapján a hiba a naplóban visszakereshető legyen.
 */
export function extractApiErrorMessage(err: unknown, fallback = 'Váratlan hiba történt.'): string {
  const body = errorBody(err);
  if (body) {
    const requestId = extractRequestId(err);
    const serverError = err instanceof HttpErrorResponse && err.status >= 500;
    return serverError && requestId ? `${body.message} Hibaazonosító: ${requestId.slice(0, 8)}` : body.message;
  }
  if (err instanceof HttpErrorResponse) {
    return statusFallback(err.status);
  }
  return fallback;
}

/** A hibához tartozó kérésazonosító (ha van), hibabejelentéshez. */
export function extractRequestId(err: unknown): string | null {
  return errorBody(err)?.requestId ?? null;
}

/** Mezőszintű validációs hibák: mezőnév → üzenet. */
export function extractFieldErrors(err: unknown): Record<string, string> {
  const result: Record<string, string> = {};
  for (const fieldError of errorBody(err)?.fieldErrors ?? []) {
    result[fieldError.field] ??= fieldError.message;
  }
  return result;
}
