import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { AuthService, Session } from './auth.service';
import { loginResponse } from '../testing/test-data';

const SESSION_KEY = 'parcelapi.session';

describe('AuthService', () => {
  let http: HttpTestingController;
  let router: Router;

  function create(): AuthService {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    http = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    vi.spyOn(router, 'navigate').mockResolvedValue(true);
    return TestBed.inject(AuthService);
  }

  beforeEach(() => sessionStorage.clear());
  afterEach(() => http?.verify());

  it('login: elmenti a munkamenetet és szerepkör szerinti kezdőoldalt ad', async () => {
    const auth = create();
    const pending = auth.login({ username: 'anna', password: 'Client123!' });
    http.expectOne('/gateway-api/v1/auth/login').flush(loginResponse('CLIENT', 7));
    await pending;

    expect(auth.isAuthenticated()).toBe(true);
    expect(auth.isClient()).toBe(true);
    expect(auth.clientId()).toBe(7);
    expect(auth.token()).toBe('token-client');
    expect(auth.homeUrl()).toBe('/parcels');
    expect(JSON.parse(sessionStorage.getItem(SESSION_KEY)!).role).toBe('CLIENT');
  });

  it('munkatárs kezdőoldala a dashboard', async () => {
    const auth = create();
    const pending = auth.login({ username: 'operator', password: 'x' });
    http.expectOne('/gateway-api/v1/auth/login').flush(loginResponse('OPERATOR'));
    await pending;

    expect(auth.isStaff()).toBe(true);
    expect(auth.homeUrl()).toBe('/dashboard');
  });

  it('érvényes tárolt munkamenetet visszatölt, lejártat nem', () => {
    const valid: Session = { ...loginResponse('ADMIN'), clientId: null };
    sessionStorage.setItem(SESSION_KEY, JSON.stringify(valid));
    expect(create().isAdmin()).toBe(true);

    TestBed.resetTestingModule();
    const expired: Session = { ...valid, expiresAt: new Date(Date.now() - 1000).toISOString() };
    sessionStorage.setItem(SESSION_KEY, JSON.stringify(expired));
    expect(create().isAuthenticated()).toBe(false);
    expect(sessionStorage.getItem(SESSION_KEY)).toBeNull();
  });

  it('sérült tárolt adatot eldob', () => {
    sessionStorage.setItem(SESSION_KEY, '{nem json');
    expect(create().isAuthenticated()).toBe(false);
  });

  it('logout: törli a munkamenetet és a bejelentkezésre visz', () => {
    sessionStorage.setItem(SESSION_KEY, JSON.stringify(loginResponse('ADMIN')));
    const auth = create();

    auth.logout();

    expect(auth.isAuthenticated()).toBe(false);
    expect(sessionStorage.getItem(SESSION_KEY)).toBeNull();
    expect(router.navigate).toHaveBeenCalledWith(['/login']);
  });

  it('sessionExpired: kiléptet, és megjegyzi a visszatérési címet', () => {
    sessionStorage.setItem(SESSION_KEY, JSON.stringify(loginResponse('OPERATOR')));
    const auth = create();
    vi.spyOn(router, 'url', 'get').mockReturnValue('/parcels?select=3');

    auth.sessionExpired();

    expect(auth.isAuthenticated()).toBe(false);
    expect(router.navigate).toHaveBeenCalledWith(['/login'], {
      queryParams: { reason: 'expired', returnUrl: '/parcels?select=3' },
    });
  });

  it('a token lejártakor automatikusan kiléptet', () => {
    vi.useFakeTimers();
    try {
      sessionStorage.setItem(
        SESSION_KEY,
        JSON.stringify({ ...loginResponse('ADMIN'), expiresAt: new Date(Date.now() + 5000).toISOString() }),
      );
      const auth = create();
      expect(auth.isAuthenticated()).toBe(true);

      vi.advanceTimersByTime(5001);

      expect(auth.isAuthenticated()).toBe(false);
    } finally {
      vi.useRealTimers();
    }
  });
});
