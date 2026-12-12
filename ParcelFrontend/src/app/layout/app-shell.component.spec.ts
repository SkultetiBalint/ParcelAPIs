import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../auth.service';
import { UserRole } from '../models';
import { AppShellComponent } from './app-shell.component';

describe('AppShellComponent', () => {
  async function render(role: UserRole) {
    TestBed.configureTestingModule({
      imports: [AppShellComponent],
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: { role: signal(role), username: signal('tesztelek'), logout: vi.fn() },
        },
      ],
    });
    const fixture = TestBed.createComponent(AppShellComponent);
    await fixture.whenStable();
    return fixture;
  }

  async function navLabels(role: UserRole): Promise<string[]> {
    const fixture = await render(role);
    return Array.from(fixture.nativeElement.querySelectorAll('nav a')).map((a) => (a as HTMLElement).textContent!.trim());
  }

  it('ügyfél csak a saját csomagjait és értesítéseit látja a menüben', async () => {
    expect(await navLabels('CLIENT')).toEqual(['Csomagok', 'Értesítések']);
  });

  it('operátor nem látja a felhasználókezelést', async () => {
    expect(await navLabels('OPERATOR')).toEqual(['Áttekintés', 'Csomagok', 'Automaták', 'Ügyfelek', 'Értesítések']);
  });

  it('admin mindent lát', async () => {
    expect(await navLabels('ADMIN')).toContain('Felhasználók');
  });

  it('mobilmenü: gombbal nyílik, Esc-re bezárul', async () => {
    const fixture = await render('OPERATOR');
    const toggle = fixture.nativeElement.querySelector('[aria-controls="sidebar"]') as HTMLButtonElement;
    toggle.click();
    await fixture.whenStable();
    expect(toggle.getAttribute('aria-expanded')).toBe('true');

    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
    await fixture.whenStable();
    expect(toggle.getAttribute('aria-expanded')).toBe('false');
  });
});
