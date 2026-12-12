import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { AuthService } from '../auth.service';
import { loginResponse, settle } from '../../testing/test-data';
import { LoginPageComponent } from './login-page.component';

describe('LoginPageComponent', () => {
  let fixture: ComponentFixture<LoginPageComponent>;
  let http: HttpTestingController;
  let router: Router;

  beforeEach(async () => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      imports: [LoginPageComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    http = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    vi.spyOn(router, 'navigateByUrl').mockResolvedValue(true);
    fixture = TestBed.createComponent(LoginPageComponent);
    fixture.detectChanges();
    http.expectOne('/gateway-api/v1/public/stats/active-apm-count').flush({ count: 7 });
    await settle(fixture);
  });

  afterEach(() => http.verify());

  function fill(username: string, password: string) {
    const element = fixture.nativeElement as HTMLElement;
    const user = element.querySelector('#username') as HTMLInputElement;
    const pass = element.querySelector('#password') as HTMLInputElement;
    user.value = username;
    user.dispatchEvent(new Event('input'));
    pass.value = password;
    pass.dispatchEvent(new Event('input'));
  }

  const submit = () => (fixture.nativeElement.querySelector('form') as HTMLFormElement).dispatchEvent(new Event('submit'));

  it('nem tartalmaz demó jelszavakat, és mutatja az aktív automaták számát', () => {
    const text = (fixture.nativeElement as HTMLElement).textContent!;
    expect(text).not.toMatch(/123!|adminpass|apipass/i);
    expect(fixture.nativeElement.querySelector('[data-testid="active-apm-count"]').textContent).toContain('7');
  });

  it('üres űrlapnál nem küld kérést, mezőhibát mutat', async () => {
    submit();
    await settle(fixture);

    expect(fixture.nativeElement.textContent).toContain('A felhasználónév megadása kötelező.');
    expect(fixture.nativeElement.querySelector('#username').getAttribute('aria-invalid')).toBe('true');
  });

  it('sikeres bejelentkezés után a szerepkör kezdőoldalára lép', async () => {
    fill(' operator ', 'Operator123!');
    submit();
    const request = http.expectOne('/gateway-api/v1/auth/login');
    expect(request.request.body).toEqual({ username: 'operator', password: 'Operator123!' });
    request.flush(loginResponse('OPERATOR'));
    await settle(fixture);

    expect(TestBed.inject(AuthService).isAuthenticated()).toBe(true);
    expect(router.navigateByUrl).toHaveBeenCalledWith('/dashboard');
  });

  it('hibás jelszónál a szerver üzenetét mutatja', async () => {
    fill('operator', 'rossz');
    submit();
    http.expectOne('/gateway-api/v1/auth/login').flush(
      { httpStatusCode: 401, ownStatusCode: 3003, message: 'Hibás felhasználónév vagy jelszó' },
      { status: 401, statusText: 'Unauthorized' },
    );
    await settle(fixture);

    expect(fixture.nativeElement.querySelector('[data-testid="login-error"]').textContent).toContain(
      'Hibás felhasználónév vagy jelszó',
    );
    // A jelszó törlődik, a kiürített mező nem jelez „kötelező” hibát, a fókusz rajta van.
    const password = fixture.nativeElement.querySelector('#password') as HTMLInputElement;
    expect(password.value).toBe('');
    expect(password.getAttribute('aria-invalid')).not.toBe('true');
    expect(fixture.nativeElement.textContent).not.toContain('A jelszó megadása kötelező.');
    expect(document.activeElement).toBe(password);
  });

  it('csak belső visszatérési címre irányít (nyílt átirányítás ellen)', async () => {
    fixture.componentRef.setInput('returnUrl', 'https://evil.example');
    fill('operator', 'Operator123!');
    submit();
    http.expectOne('/gateway-api/v1/auth/login').flush(loginResponse('OPERATOR'));
    await settle(fixture);
    expect(router.navigateByUrl).toHaveBeenCalledWith('/dashboard');
  });

  it('belső visszatérési címre visszavisz', async () => {
    fixture.componentRef.setInput('returnUrl', '/parcels?select=3');
    fill('operator', 'Operator123!');
    submit();
    http.expectOne('/gateway-api/v1/auth/login').flush(loginResponse('OPERATOR'));
    await settle(fixture);
    expect(router.navigateByUrl).toHaveBeenCalledWith('/parcels?select=3');
  });
});
