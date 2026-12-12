import { expect, Page, test } from '@playwright/test';
import { mkdirSync } from 'node:fs';
import { join, resolve } from 'node:path';
import { apiError, json, NOTIFICATIONS, setupDemo as setup, USERS } from './demo-data';

/**
 * A dokumentáció képernyőképei (docs/ux/screenshots). Nem regressziós teszt: a
 * `npm run ux:screenshots` futtatja külön konfigurációval (playwright.ux.config.ts).
 *
 * A felület a valódi Angular alkalmazás; az adatokat az E2E álszerver (mock-api.ts)
 * adja, bővebb, rögzített időpontú demóadatokkal, így a képek bármikor
 * ugyanúgy újragenerálhatók. A hibaállapotokat a megfelelő API-válasz szimulálja.
 */

const OUT = resolve(process.env['UX_OUT'] ?? join(process.cwd(), '..', 'docs', 'ux', 'screenshots'));
mkdirSync(OUT, { recursive: true });

async function login(page: Page, username: string, password: string): Promise<void> {
  await page.goto('/login');
  await page.getByLabel('Felhasználónév').fill(username);
  await page.getByLabel('Jelszó', { exact: true }).fill(password);
  await page.getByRole('button', { name: 'Belépés' }).click();
  await expect(page).not.toHaveURL(/\/login/);
}

async function shot(page: Page, name: string): Promise<void> {
  await page.waitForLoadState('networkidle');
  // Az animációk (modal, toast) végét kivárjuk, a kurzor villogása ne kerüljön a képre.
  await page.waitForTimeout(400);
  await page.screenshot({ path: join(OUT, `${name}.png`), caret: 'hide', animations: 'disabled' });
}

test.describe('UX képernyőképek', () => {
  test.use({ viewport: { width: 1440, height: 900 }, deviceScaleFactor: 1 });

  test('S01 bejelentkezés és hibás jelszó', async ({ page }) => {
    await setup(page);
    await page.goto('/login');
    await expect(page.getByTestId('active-apm-count')).toHaveText('4');
    await shot(page, 'S01_bejelentkezes');

    await page.getByLabel('Felhasználónév').fill('operator');
    await page.getByLabel('Jelszó', { exact: true }).fill('rossz-jelszo');
    await page.getByRole('button', { name: 'Belépés' }).click();
    await expect(page.getByTestId('login-error')).toBeVisible();
    await shot(page, 'S01_bejelentkezes__error');
  });

  test('S03 áttekintés és hibaállapot', async ({ page }) => {
    await setup(page);
    await login(page, 'operator', 'Operator123!');
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
    await shot(page, 'S03_attekintes');

    await page.route('**/gateway-api/v1/dashboard/summary', (r) =>
      r.fulfill(apiError(502, 9001, 'A szolgáltatás átmenetileg nem érhető el. Próbáld újra később.')));
    await page.reload();
    await expect(page.getByRole('alert').first()).toBeVisible();
    await shot(page, 'S03_attekintes__error');
  });

  test('S04 csomagok, új csomag validáció, hibás átvételi kód, üres lista', async ({ page }) => {
    const api = await setup(page);
    await login(page, 'operator', 'Operator123!');
    await page.goto('/parcels?select=1');
    await expect(page.getByTestId('parcel-details').getByRole('heading', { name: 'PCL-DEMO01' })).toBeVisible();
    await expect(page.getByTestId('tracking-list').getByRole('listitem')).toHaveCount(4);
    await shot(page, 'S04_csomagok');

    // Új csomag: hibás csomagszám és súly, beküldés → mezőszintű hibák
    await page.getByTestId('new-parcel').click();
    const create = page.getByRole('dialog', { name: 'Új csomag rögzítése' });
    await create.getByLabel('Csomagszám').fill('ABC 12');
    await create.getByLabel('Súly (kg)').fill('0');
    await create.getByRole('button', { name: 'Rögzítés' }).click();
    await expect(create.locator('.form-error').first()).toBeVisible();
    await shot(page, 'S04_uj_csomag__error');
    await create.getByRole('button', { name: 'Mégse' }).click();

    // Átvétel hibás kóddal → a backend 400-as válasza
    await page.getByTestId('parcel-actions').getByRole('button', { name: 'Átvétel rögzítése' }).click();
    const pickup = page.getByRole('dialog', { name: 'Átvétel: PCL-DEMO01' });
    await pickup.getByLabel('Átvételi kód').fill('WRONG999');
    await pickup.getByRole('button', { name: 'Átvétel megerősítése' }).click();
    await expect(page.getByText('Hibás átvételi kód.').first()).toBeVisible();
    await shot(page, 'S04_atvetel__error');

    // Üres állapot: nincs még csomag a rendszerben
    api.parcels = [];
    await page.goto('/parcels');
    await expect(page.getByTestId('parcel-list')).toContainText('Még nincs csomag.');
    await shot(page, 'S04_csomagok__empty');
  });

  test('S05 kiszállítás automatába és megtelt automata', async ({ page }) => {
    await setup(page);
    await login(page, 'operator', 'Operator123!');
    await page.goto('/parcels?select=2');
    await page.getByTestId('parcel-actions').getByRole('button', { name: 'Kiszállítás automatába' }).click();
    const dialog = page.getByRole('dialog', { name: 'Kiszállítás automatába: PCL-DEMO02' });
    await dialog.getByLabel('Automata').selectOption({ index: 1 });
    await shot(page, 'S05_kiszallitas_modal');

    // Egyidejű foglalás: a lista betöltése óta az automata megtelt → 400 / 2003
    await page.route('**/gateway-api/v1/parcels/2/deliver-to-apm', (r) =>
      r.fulfill(apiError(400, 2003, 'Az automata megtelt: APM-BP01. Válassz másik automatát.')));
    await dialog.getByRole('button', { name: 'Kiszállítás' }).click();
    await expect(page.getByText('Az automata megtelt: APM-BP01. Válassz másik automatát.').first()).toBeVisible();
    await shot(page, 'S05_kiszallitas_modal__error');
  });

  test('S06 ügyfél: saját csomag átvételi kóddal', async ({ page }) => {
    await setup(page);
    await login(page, 'anna', 'Client123!');
    await page.goto('/parcels?select=1');
    await page.getByTestId('show-pickup-code').click();
    await expect(page.getByTestId('pickup-code')).toHaveText('K7M2Q9XA');
    await shot(page, 'S06_ugyfel_atveteli_kod');
  });

  test('S07 automaták, S08 ügyfelek, S10 felhasználók', async ({ page }) => {
    await setup(page);
    await login(page, 'admin', 'Admin123!');
    await page.goto('/apms');
    await expect(page.getByTestId('apm-list').getByRole('listitem')).toHaveCount(5);
    await shot(page, 'S07_automatak');

    await page.goto('/clients');
    await expect(page.getByTestId('client-list').getByRole('listitem').first()).toBeVisible();
    await shot(page, 'S08_ugyfelek');

    await page.goto('/users');
    await expect(page.getByTestId('user-table').getByRole('row')).toHaveCount(USERS.length + 1);
    await shot(page, 'S10_felhasznalok');
  });

  test('S09 értesítések és üres állapot', async ({ page }) => {
    await setup(page);
    await login(page, 'anna', 'Client123!');
    await page.goto('/notifications');
    await expect(page.getByTestId('notification-list').getByRole('listitem')).toHaveCount(NOTIFICATIONS.length);
    await shot(page, 'S09_ertesitesek');

    await page.route(/\/gateway-api\/v1\/notifications\/me$/, (r) => r.fulfill(json([])));
    await page.reload();
    await expect(page.getByText('Nincs értesítés')).toBeVisible();
    await shot(page, 'S09_ertesitesek__empty');
  });
});

test.describe('UX képernyőképek – mobil', () => {
  test.use({ viewport: { width: 390, height: 844 }, deviceScaleFactor: 2, isMobile: true, hasTouch: true });

  test('S02 mobil nézet és navigáció', async ({ page, browser }) => {
    await setup(page);
    await login(page, 'operator', 'Operator123!');
    await page.goto('/parcels?select=1');
    await expect(page.getByTestId('parcel-details')).toBeVisible();
    await page.waitForLoadState('networkidle');
    const list = await page.screenshot({ caret: 'hide', animations: 'disabled' });
    await page.getByRole('button', { name: 'Menü megnyitása' }).click();
    await expect(page.getByRole('navigation', { name: 'Fő navigáció' })).toBeVisible();
    await page.waitForTimeout(400);
    const menu = await page.screenshot({ caret: 'hide', animations: 'disabled' });

    // A két mobilnézet egy képen, egymás mellett (így a kép is legalább 1200 px széles).
    const sheet = await browser.newPage({ viewport: { width: 860, height: 900 }, deviceScaleFactor: 2 });
    const img = (b: Buffer, caption: string) =>
      `<figure><img src="data:image/png;base64,${b.toString('base64')}" alt=""><figcaption>${caption}</figcaption></figure>`;
    await sheet.setContent(`<style>
        body{margin:0;font:14px system-ui,sans-serif;color:#334155}
        #sheet{display:inline-flex;gap:24px;padding:24px;background:#eef2f7}
        figure{margin:0} img{display:block;width:390px;border-radius:24px;box-shadow:0 8px 24px rgba(15,23,42,.18)}
        figcaption{text-align:center;margin-top:10px}
      </style><div id="sheet">${img(list, 'Csomagok (390 × 844)')}${img(menu, 'Megnyitott navigáció')}</div>`);
    await sheet.locator('#sheet').screenshot({ path: join(OUT, 'S02_mobil_nezet.png') });
    await sheet.close();
  });
});
