import AxeBuilder from '@axe-core/playwright';
import { expect, Page, test } from '@playwright/test';
import { setupDemo } from './demo-data';
import { MockApi } from './mock-api';

/** Súlyos/kritikus axe-hibák tömören: szabály + érintett elemek. */
function serious(violations: { id: string; impact?: string | null; nodes: { target: unknown }[] }[]) {
  return violations
    .filter((v) => v.impact === 'serious' || v.impact === 'critical')
    .map((v) => `${v.id}: ${v.nodes.map((n) => JSON.stringify(n.target)).join(', ')}`);
}

async function login(page: Page, username: string, password: string) {
  await page.goto('/login');
  await page.getByLabel('Felhasználónév').fill(username);
  await page.getByLabel('Jelszó', { exact: true }).fill(password);
  await page.getByRole('button', { name: 'Belépés' }).click();
}

test.describe('ParcelAPI felület', () => {
  let api: MockApi;

  test.beforeEach(async ({ page }) => {
    api = new MockApi();
    await api.install(page);
  });

  test('hibás jelszónál érthető hibaüzenet, sikeres belépés után a dashboard', async ({ page }) => {
    await login(page, 'operator', 'rossz');
    await expect(page.getByTestId('login-error')).toHaveText(/Hibás felhasználónév vagy jelszó/);

    await page.getByLabel('Jelszó', { exact: true }).fill('Operator123!');
    await page.getByRole('button', { name: 'Belépés' }).click();
    await expect(page).toHaveURL(/\/dashboard$/);
    await expect(page.getByRole('heading', { level: 1 })).toContainText('operator');
    await expect(page.getByRole('navigation', { name: 'Fő navigáció' }).getByRole('link')).toHaveText([
      'Áttekintés', 'Csomagok', 'Automaták', 'Ügyfelek', 'Értesítések',
    ]);
  });

  test('operátor: csomag rögzítése, szállítás, kiszállítás automatába és átvétel', async ({ page }) => {
    await login(page, 'operator', 'Operator123!');
    await page.getByRole('navigation', { name: 'Fő navigáció' }).getByRole('link', { name: 'Csomagok' }).click();

    await page.getByTestId('new-parcel').click();
    const dialog = page.getByRole('dialog', { name: 'Új csomag rögzítése' });
    await dialog.getByLabel('Csomagszám').fill('pcl-e2e001');
    await dialog.getByLabel('Feladó').selectOption({ label: 'Kovács Béla (bela.kovacs@example.hu)' });
    await dialog.getByLabel('Címzett').selectOption({ label: 'Nagy Anna (anna.nagy@example.hu)' });
    await dialog.getByLabel('Cél automata').selectOption({ label: 'APM-BP01 – Budapest Astoria, Budapest' });
    await dialog.getByLabel('Súly (kg)').fill('2.5');
    await dialog.getByRole('button', { name: 'Rögzítés' }).click();

    const details = page.getByTestId('parcel-details');
    await expect(details.getByRole('heading', { name: 'PCL-E2E001' })).toBeVisible();
    await expect(details).toContainText('Rögzítve');

    await details.getByRole('button', { name: 'Úton van' }).click();
    await expect(details).toContainText('Úton');

    await details.getByRole('button', { name: 'Kiszállítás automatába' }).click();
    const deliver = page.getByRole('dialog');
    await expect(deliver.getByRole('option', { name: /APM-BP02.*tele/ })).toBeDisabled();
    await deliver.getByRole('button', { name: 'Kiszállítás' }).click();
    await expect(details).toContainText('Átvehető');

    await details.getByRole('button', { name: 'Átvétel rögzítése' }).click();
    await page.getByLabel('Átvételi kód').fill('rossz123');
    await page.getByRole('button', { name: 'Átvétel megerősítése' }).click();
    await expect(page.getByRole('alert').filter({ hasText: 'Hibás átvételi kód.' })).toBeVisible();

    await page.getByLabel('Átvételi kód').fill('e2ecode1');
    await page.getByRole('button', { name: 'Átvétel megerősítése' }).click();
    await expect(details).toContainText('Átvéve');
    await expect(details).toContainText('életciklusa lezárult');
    await expect(page.getByTestId('tracking-list').getByRole('listitem')).toHaveCount(4);
  });

  test('ügyfél: csak saját csomagok, átvételi kód lekérése, munkatársi oldal nem érhető el', async ({ page }) => {
    await login(page, 'anna', 'Client123!');
    await expect(page).toHaveURL(/\/parcels/);
    await expect(page.getByRole('heading', { level: 1 })).toHaveText('Csomagjaim');
    await expect(page.getByTestId('parcel-actions')).toHaveCount(0);

    await page.getByTestId('show-pickup-code').click();
    await expect(page.getByTestId('pickup-code')).toHaveText('K7M2Q9XA');

    await page.goto('/dashboard');
    await expect(page).toHaveURL(/\/parcels/);
  });

  test('lejárt vagy visszavont munkamenet: visszairányít a bejelentkezéshez', async ({ page }) => {
    await login(page, 'operator', 'Operator123!');
    await expect(page).toHaveURL(/\/dashboard$/);

    api.revokeTokens = true;
    await page.getByRole('navigation', { name: 'Fő navigáció' }).getByRole('link', { name: 'Automaták' }).click();

    await expect(page).toHaveURL(/\/login\?reason=expired/);
    await expect(page.getByRole('status')).toContainText('A munkamenet lejárt');
  });

  test('akadálymentesség: nincs súlyos axe-hiba a bejelentkezési és a csomag oldalon', async ({ page }) => {
    await page.goto('/login');
    const loginScan = await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa']).analyze();
    expect(serious(loginScan.violations)).toEqual([]);

    await login(page, 'operator', 'Operator123!');
    await page.goto('/parcels');
    await expect(page.getByTestId('parcel-details')).toBeVisible();
    const parcelScan = await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa']).analyze();
    expect(serious(parcelScan.violations)).toEqual([]);
  });
});

test.describe('akadálymentesség minden oldalon (demóadatokkal)', () => {
  const pages: { user: [string, string]; path: string; ready: (page: Page) => Promise<void> }[] = [
    { user: ['operator', 'Operator123!'], path: '/dashboard', ready: (p) => expect(p.getByText('Az elmúlt 14 nap forgalma')).toBeVisible() },
    { user: ['operator', 'Operator123!'], path: '/parcels?select=1', ready: (p) => expect(p.getByTestId('tracking-list')).toBeVisible() },
    { user: ['operator', 'Operator123!'], path: '/apms', ready: (p) => expect(p.getByTestId('apm-list')).toBeVisible() },
    { user: ['operator', 'Operator123!'], path: '/clients', ready: (p) => expect(p.getByTestId('client-list')).toBeVisible() },
    { user: ['operator', 'Operator123!'], path: '/notifications', ready: (p) => expect(p.getByTestId('notification-list').getByRole('listitem').first()).toBeVisible() },
    { user: ['admin', 'Admin123!'], path: '/users', ready: (p) => expect(p.getByTestId('user-table')).toBeVisible() },
    { user: ['anna', 'Client123!'], path: '/parcels?select=1', ready: (p) => expect(p.getByTestId('show-pickup-code')).toBeVisible() },
    { user: ['anna', 'Client123!'], path: '/notifications', ready: (p) => expect(p.getByTestId('notification-list').getByRole('listitem').first()).toBeVisible() },
  ];

  for (const { user, path, ready } of pages) {
    test(`${user[0]}: ${path}`, async ({ page }) => {
      await setupDemo(page);
      await login(page, ...user);
      await expect(page).not.toHaveURL(/\/login/);
      await page.goto(path);
      await ready(page);
      const scan = await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa']).analyze();
      expect(serious(scan.violations)).toEqual([]);
    });
  }

  test('modális ablak: kiszállítás automatába', async ({ page }) => {
    await setupDemo(page);
    await login(page, 'operator', 'Operator123!');
    await page.goto('/parcels?select=2');
    await page.getByTestId('parcel-actions').getByRole('button', { name: 'Kiszállítás automatába' }).click();
    await expect(page.getByRole('dialog')).toBeVisible();
    const scan = await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa']).analyze();
    expect(serious(scan.violations)).toEqual([]);
  });
});
