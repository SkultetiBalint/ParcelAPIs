import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService } from './auth.service';
import { authInterceptor, unauthorizedInterceptor } from './http.interceptors';

describe('HTTP interceptorok', () => {
  let http: HttpClient;
  let backend: HttpTestingController;
  const auth = { token: vi.fn<() => string | null>(), sessionExpired: vi.fn() };

  beforeEach(() => {
    auth.token.mockReturnValue('jwt-123');
    auth.sessionExpired.mockReset();
    TestBed.configureTestingModule({
      providers: [
        { provide: AuthService, useValue: auth },
        provideHttpClient(withInterceptors([authInterceptor, unauthorizedInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  it('a saját API-ra küldött kérésre ráteszi a Bearer tokent', () => {
    http.get('/gateway-api/v1/parcels').subscribe();
    expect(backend.expectOne('/gateway-api/v1/parcels').request.headers.get('Authorization')).toBe('Bearer jwt-123');
  });

  it('idegen címre soha nem küldi el a tokent', () => {
    http.get('https://example.com/data').subscribe();
    expect(backend.expectOne('https://example.com/data').request.headers.has('Authorization')).toBe(false);
  });

  it('token nélkül nem tesz fejlécet a kérésre', () => {
    auth.token.mockReturnValue(null);
    http.get('/gateway-api/v1/public/stats/active-apm-count').subscribe();
    expect(backend.expectOne('/gateway-api/v1/public/stats/active-apm-count').request.headers.has('Authorization')).toBe(false);
  });

  it('401-re lejártnak tekinti a munkamenetet, és továbbadja a hibát', () => {
    const error = vi.fn();
    http.get('/gateway-api/v1/parcels').subscribe({ error });
    backend.expectOne('/gateway-api/v1/parcels').flush({ message: 'x' }, { status: 401, statusText: 'Unauthorized' });

    expect(auth.sessionExpired).toHaveBeenCalledOnce();
    expect(error).toHaveBeenCalled();
  });

  it('hibás jelszó (401 a bejelentkezésre) nem léptet ki', () => {
    http.post('/gateway-api/v1/auth/login', {}).subscribe({ error: () => undefined });
    backend.expectOne('/gateway-api/v1/auth/login').flush({}, { status: 401, statusText: 'Unauthorized' });

    expect(auth.sessionExpired).not.toHaveBeenCalled();
  });

  it('403 nem léptet ki', () => {
    http.get('/gateway-api/v1/users').subscribe({ error: () => undefined });
    backend.expectOne('/gateway-api/v1/users').flush({}, { status: 403, statusText: 'Forbidden' });

    expect(auth.sessionExpired).not.toHaveBeenCalled();
  });
});
