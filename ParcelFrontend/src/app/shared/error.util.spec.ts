import { HttpErrorResponse } from '@angular/common/http';
import { extractApiErrorMessage, extractFieldErrors, extractRequestId, statusFallback } from './error.util';

const apiError = (status: number, body: unknown) => new HttpErrorResponse({ status, error: body });

describe('error.util', () => {
  it('az egységes hibaválasz üzenetét adja vissza', () => {
    const err = apiError(400, { httpStatusCode: 400, ownStatusCode: 2004, message: 'Hibás átvételi kód.', requestId: 'r-1' });
    expect(extractApiErrorMessage(err)).toBe('Hibás átvételi kód.');
    expect(extractRequestId(err)).toBe('r-1');
    // szerveroldali hibánál a kérésazonosító eleje is megjelenik (hibabejelentéshez)
    const serverErr = apiError(502, { message: 'A szolgáltatás átmenetileg nem érhető el.', requestId: '7c1f0b7e-4f0a-4c51' });
    expect(extractApiErrorMessage(serverErr)).toBe('A szolgáltatás átmenetileg nem érhető el. Hibaazonosító: 7c1f0b7e');
    expect(extractApiErrorMessage(apiError(500, { message: 'Váratlan hiba.' }))).toBe('Váratlan hiba.');
  });

  it('nem egységes válasznál a státusz szerinti magyar szöveget adja', () => {
    expect(extractApiErrorMessage(apiError(0, null))).toContain('Nem sikerült elérni a szervert');
    expect(extractApiErrorMessage(apiError(504, '<html>'))).toBe(statusFallback(504));
    expect(extractApiErrorMessage(new Error('x'), 'tartalék')).toBe('tartalék');
  });

  it('mezőhibákat mezőnév szerint gyűjti (mezőnként az első üzenet)', () => {
    const err = apiError(400, {
      message: 'Érvénytelen adatok.',
      fieldErrors: [
        { field: 'weight', message: 'Túl nehéz' },
        { field: 'weight', message: 'Második' },
        { field: 'parcelNumber', message: 'Formátum' },
      ],
    });
    expect(extractFieldErrors(err)).toEqual({ weight: 'Túl nehéz', parcelNumber: 'Formátum' });
    expect(extractFieldErrors(new Error('x'))).toEqual({});
  });

  it('minden fontos státuszra van szöveg', () => {
    for (const status of [400, 401, 403, 404, 409, 413, 429, 500, 502, 503, 504, 418]) {
      expect(statusFallback(status).length).toBeGreaterThan(5);
    }
  });
});
