import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { authGuard, guestGuard, roleGuard } from './auth.guards';
import { AuthService } from './auth.service';
import { UserRole } from './models';

describe('útvonal-védelem', () => {
  let role: UserRole | null;

  beforeEach(() => {
    role = null;
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: {
            isAuthenticated: () => role !== null,
            hasAnyRole: (roles: UserRole[]) => role !== null && roles.includes(role),
            homeUrl: () => (role === 'CLIENT' ? '/parcels' : '/dashboard'),
          },
        },
      ],
    });
  });

  const run = (guard: typeof authGuard, data: Record<string, unknown> = {}, url = '/parcels') =>
    TestBed.runInInjectionContext(() =>
      guard({ data } as unknown as ActivatedRouteSnapshot, { url } as RouterStateSnapshot),
    );
  const serialize = (result: unknown) => TestBed.inject(Router).serializeUrl(result as UrlTree);

  it('authGuard: kijelentkezve a bejelentkezésre visz, visszatérési címmel', () => {
    expect(serialize(run(authGuard, {}, '/parcels?select=5'))).toBe('/login?returnUrl=%2Fparcels%3Fselect%3D5');
  });

  it('authGuard: bejelentkezve átenged', () => {
    role = 'OPERATOR';
    expect(run(authGuard)).toBe(true);
  });

  it('guestGuard: bejelentkezett felhasználót a kezdőoldalára visz', () => {
    role = 'CLIENT';
    expect(serialize(run(guestGuard))).toBe('/parcels');
    role = null;
    expect(run(guestGuard)).toBe(true);
  });

  it('roleGuard: nem megfelelő szerepkörnél a kezdőoldalra irányít', () => {
    role = 'CLIENT';
    expect(serialize(run(roleGuard, { roles: ['ADMIN', 'OPERATOR'] }))).toBe('/parcels');
    role = 'OPERATOR';
    expect(run(roleGuard, { roles: ['ADMIN', 'OPERATOR'] })).toBe(true);
    expect(serialize(run(roleGuard, { roles: ['ADMIN'] }))).toBe('/dashboard');
  });
});
