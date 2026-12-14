import { expect, Page, test } from '@playwright/test';
import { copyFileSync, mkdirSync } from 'node:fs';
import { join, resolve } from 'node:path';
import { apiError, json, NOTIFICATIONS, setupDemo as setup, USERS } from './demo-data';

/**
 * A dokumentáció képernyőképei és a fő útvonal videója (docs/ux). Nem regressziós teszt:
 * a `npm run ux:screenshots` futtatja külön konfigurációval (playwright.ux.config.ts).
 *
 * A felület a valódi Angular alkalmazás; az adatokat az E2E álszerver (mock-api.ts) adja,
 * bővebb, rögzített időpontú demóadatokkal, így a képek bármikor ugyanúgy újragenerálhatók.
 * A hibaállapotokat a megfelelő API-válasz, a betöltést a válasz késleltetése idézi elő.
 *
 * Elnevezés (a GUI/UX-bekérés szerint):
 *   S<NN>_<név>_desktop.png, S<NN>_<név>_mobil.png – fő állapot, asztali (1440 × 900) és mobil (390 × 844) nézet
 *   S<NN>_<név>__loading|empty|error|success.png    – további állapotok, asztali nézetben
 *   ../journey1.mp4 (a webm-ből ffmpeg-gel)           – az F1 útvonal felvétele
 */

const OUT = resolve(process.env['UX_OUT'] ?? join(process.cwd(), '..', 'docs', 'ux', 'screenshots'));
mkdirSync(OUT, { recursive: true });

const DESKTOP = { width: 1440, height: 900 };
const MOBILE = { width: 390, height: 844 };
type User = [string, string];
const ADMIN: User = ['admin', 'Admin123!'];
const OPERATOR: User = ['operator', 'Operator123!'];
const ANNA: User = ['anna', 'Client123!'];

async function login(page: Page, [username, password]: User): Promise<void> {
  await page.goto('/login');
  await page.getByLabel('Felhasználónév').fill(username);
  await page.getByLabel('Jelszó', { exact: true }).fill(password);
  await page.getByRole('button', { name: 'Belépés' }).click();
  await expect(page).not.toHaveURL(/\/login/);
}

async function shot(page: Page, name: string, settle = true): Promise<void> {
  if (settle) {
    await page.waitForLoadState('networkidle');
  }
  // Az animációk (modal, toast) végét a teszt kivárja, a kurzor villogása ne kerüljön a képre.
  await page.waitForTimeout(400);
  await page.screenshot({ path: join(OUT, `${name}.png`), caret: 'hide', animations: 'disabled' });
}

/** Egy képernyő fő állapota: ki lép be, hová navigál, mire vár, és mit csinál a kép előtt. */
interface Screen {
  id: string;
  user?: User;
  path: string;
  ready: (page: Page) => Promise<void>;
  /** Asztali nézetben a kép előtti lépés (pl. modális ablak megnyitása). */
  action?: (page: Page) => Promise<void>;
  /** Mobilnézetben a kép előtti lépés, ha eltér az asztalitól. */
  mobileAction?: (page: Page) => Promise<void>;
}

const openDeliver = async (page: Page) => {
  await page.getByTestId('parcel-actions').getByRole('button', { name: 'Kiszállítás automatába' }).click();
  const dialog = page.getByRole('dialog', { name: 'Kiszállítás automatába: PCL-DEMO02' });
  await dialog.getByLabel('Automata').selectOption({ index: 1 });
};
const showCode = async (page: Page) => {
  await page.getByTestId('show-pickup-code').click();
  await expect(page.getByTestId('pickup-code')).toHaveText('K7M2Q9XA');
};

const SCREENS: Screen[] = [
  { id: 'S01_bejelentkezes', path: '/login', ready: (p) => expect(p.getByTestId('active-apm-count')).toHaveText('4') },
  {
    id: 'S02_alkalmazaskeret', user: ADMIN, path: '/dashboard',
    ready: (p) => expect(p.getByRole('heading', { level: 1 })).toBeVisible(),
    mobileAction: async (p) => {
      await p.getByRole('button', { name: 'Menü megnyitása' }).click();
      await expect(p.getByRole('navigation', { name: 'Fő navigáció' })).toBeVisible();
    },
  },
  { id: 'S03_attekintes', user: OPERATOR, path: '/dashboard', ready: (p) => expect(p.getByText('Az elmúlt 14 nap forgalma')).toBeVisible() },
  {
    id: 'S04_csomagok', user: OPERATOR, path: '/parcels?select=1',
    ready: async (p) => {
      await expect(p.getByTestId('parcel-details').getByRole('heading', { name: 'PCL-DEMO01' })).toBeVisible();
      await expect(p.getByTestId('tracking-list').getByRole('listitem')).toHaveCount(4);
    },
  },
  { id: 'S05_kiszallitas_modal', user: OPERATOR, path: '/parcels?select=2', ready: (p) => expect(p.getByTestId('parcel-details')).toBeVisible(), action: openDeliver },
  { id: 'S06_ugyfel_atveteli_kod', user: ANNA, path: '/parcels?select=1', ready: (p) => expect(p.getByTestId('parcel-details')).toBeVisible(), action: showCode },
  { id: 'S07_automatak', user: ADMIN, path: '/apms', ready: (p) => expect(p.getByTestId('apm-list').getByRole('listitem')).toHaveCount(5) },
  { id: 'S08_ugyfelek', user: ADMIN, path: '/clients', ready: (p) => expect(p.getByTestId('client-list').getByRole('listitem').first()).toBeVisible() },
  { id: 'S09_ertesitesek', user: ANNA, path: '/notifications', ready: (p) => expect(p.getByTestId('notification-list').getByRole('listitem')).toHaveCount(NOTIFICATIONS.length) },
  { id: 'S10_felhasznalok', user: ADMIN, path: '/users', ready: (p) => expect(p.getByTestId('user-table').getByRole('row')).toHaveCount(USERS.length + 1) },
];

for (const [suffix, viewport, mobile] of [['desktop', DESKTOP, false], ['mobil', MOBILE, true]] as const) {
  test.describe(`UX képernyőképek – fő állapotok, ${suffix}`, () => {
    test.use({ viewport, deviceScaleFactor: 1, isMobile: mobile, hasTouch: mobile });

    for (const screen of SCREENS) {
      test(screen.id, async ({ page }) => {
        await setup(page);
        if (screen.user) {
          await login(page, screen.user);
        }
        await page.goto(screen.path);
        await screen.ready(page);
        const action = mobile ? (screen.mobileAction ?? screen.action) : screen.action;
        if (action) {
          await action(page);
        }
        await shot(page, `${screen.id}_${suffix}`);
      });
    }
  });
}

test.describe('UX képernyőképek – további állapotok (asztali)', () => {
  test.use({ viewport: DESKTOP, deviceScaleFactor: 1 });

  test('S01 hibás jelszó', async ({ page }) => {
    await setup(page);
    await page.goto('/login');
    await page.getByLabel('Felhasználónév').fill('operator');
    await page.getByLabel('Jelszó', { exact: true }).fill('rossz-jelszo');
    await page.getByRole('button', { name: 'Belépés' }).click();
    await expect(page.getByTestId('login-error')).toBeVisible();
    await shot(page, 'S01_bejelentkezes__error');
  });

  test('S03 betöltés és hibaállapot', async ({ page }) => {
    await setup(page);
    await login(page, OPERATOR);
    // Betöltés: a válasz 5 másodpercet késik, közben a helykitöltők látszanak.
    await page.route('**/gateway-api/v1/dashboard/summary', async (route) => {
      await new Promise((r) => setTimeout(r, 5000));
      await route.fallback();
    });
    await page.goto('/dashboard');
    await expect(page.locator('[aria-busy="true"]').first()).toBeVisible();
    await shot(page, 'S03_attekintes__loading', false);
    await page.unroute('**/gateway-api/v1/dashboard/summary');

    await page.route('**/gateway-api/v1/dashboard/summary', (r) =>
      r.fulfill(apiError(502, 9001, 'A szolgáltatás átmenetileg nem érhető el. Próbáld újra később.')));
    await page.reload();
    await expect(page.getByRole('alert').first()).toBeVisible();
    await shot(page, 'S03_attekintes__error');
  });

  test('S04 új csomag: validáció és sikeres rögzítés; hibás átvételi kód; üres lista', async ({ page }) => {
    const api = await setup(page);
    await login(page, OPERATOR);
    await page.goto('/parcels?select=1');
    await expect(page.getByTestId('parcel-details').getByRole('heading', { name: 'PCL-DEMO01' })).toBeVisible();

    // Új csomag: hibás csomagszám és súly, beküldés → mezőszintű hibák
    await page.getByTestId('new-parcel').click();
    const create = page.getByRole('dialog', { name: 'Új csomag rögzítése' });
    await create.getByLabel('Csomagszám').fill('ABC 12');
    await create.getByLabel('Súly (kg)').fill('0');
    await create.getByRole('button', { name: 'Rögzítés' }).click();
    await expect(create.locator('.form-error').first()).toBeVisible();
    await shot(page, 'S04_uj_csomag__error');

    // Javítás és rögzítés → zöld visszajelzés, a csomag kiválasztva
    await create.getByLabel('Csomagszám').fill('PCL-UX001');
    await create.getByLabel('Feladó').selectOption({ label: 'Kovács Béla (bela.kovacs@example.hu)' });
    await create.getByLabel('Címzett').selectOption({ label: 'Nagy Anna (anna.nagy@example.hu)' });
    await create.getByLabel('Cél automata').selectOption({ label: 'APM-BP01 – Budapest Astoria, Budapest' });
    await create.getByLabel('Súly (kg)').fill('2.5');
    await create.getByRole('button', { name: 'Rögzítés' }).click();
    await expect(page.getByTestId('parcel-details').getByRole('heading', { name: 'PCL-UX001' })).toBeVisible();
    await expect(page.getByText('Csomag rögzítve').first()).toBeVisible();
    await shot(page, 'S04_csomagok__success', false);

    // Átvétel hibás kóddal → a backend 400-as válasza
    await page.goto('/parcels?select=1');
    await expect(page.getByTestId('parcel-details').getByRole('heading', { name: 'PCL-DEMO01' })).toBeVisible();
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

  test('S05 megtelt automata', async ({ page }) => {
    await setup(page);
    await login(page, OPERATOR);
    await page.goto('/parcels?select=2');
    await openDeliver(page);
    // Egyidejű foglalás: a lista betöltése óta az automata megtelt → 400 / 2003
    await page.route('**/gateway-api/v1/parcels/2/deliver-to-apm', (r) =>
      r.fulfill(apiError(400, 2003, 'Az automata megtelt: APM-BP01. Válassz másik automatát.')));
    await page.getByRole('dialog').getByRole('button', { name: 'Kiszállítás' }).click();
    await expect(page.getByText('Az automata megtelt: APM-BP01. Válassz másik automatát.').first()).toBeVisible();
    await shot(page, 'S05_kiszallitas_modal__error');
  });

  test('S09 üres értesítéslista', async ({ page }) => {
    await setup(page);
    await login(page, ANNA);
    await page.route(/\/gateway-api\/v1\/notifications\/me$/, (r) => r.fulfill(json([])));
    await page.goto('/notifications');
    await expect(page.getByText('Nincs értesítés')).toBeVisible();
    await shot(page, 'S09_ertesitesek__empty');
  });
});

test.describe('UX – az F1 útvonal videója', () => {
  test('F1: csomag rögzítése és kiszállítása automatába', async ({ browser }) => {
    test.setTimeout(120_000);
    const videoDir = join(process.cwd(), 'test-results', 'ux-video');
    const context = await browser.newContext({
      viewport: { width: 1280, height: 800 },
      recordVideo: { dir: videoDir, size: { width: 1280, height: 800 } },
      locale: 'hu-HU',
      timezoneId: 'Europe/Budapest',
    });
    const page = await context.newPage();
    await setup(page);
    const pause = (ms = 900) => page.waitForTimeout(ms * 1.8);
    const type = async (label: string, text: string, scope = page.getByRole('dialog')) => {
      await scope.getByLabel(label).fill('');
      await scope.getByLabel(label).pressSequentially(text, { delay: 110 });
    };

    await page.goto('/login');
    await pause();
    await page.getByLabel('Felhasználónév').pressSequentially('operator', { delay: 110 });
    await page.getByLabel('Jelszó', { exact: true }).pressSequentially('Operator123!', { delay: 80 });
    await pause(500);
    await page.getByRole('button', { name: 'Belépés' }).click();
    await expect(page).toHaveURL(/\/dashboard$/);
    await pause(1500);

    await page.getByRole('navigation', { name: 'Fő navigáció' }).getByRole('link', { name: 'Csomagok' }).click();
    await pause(1200);
    await page.getByTestId('new-parcel').click();
    const dialog = page.getByRole('dialog', { name: 'Új csomag rögzítése' });
    await pause(600);
    await type('Csomagszám', 'PCL-VIDEO1', dialog);
    await dialog.getByLabel('Feladó').selectOption({ label: 'Kovács Béla (bela.kovacs@example.hu)' });
    await pause(500);
    await dialog.getByLabel('Címzett').selectOption({ label: 'Nagy Anna (anna.nagy@example.hu)' });
    await pause(500);
    await dialog.getByLabel('Cél automata').selectOption({ label: 'APM-BP01 – Budapest Astoria, Budapest' });
    await pause(500);
    await type('Súly (kg)', '2.5', dialog);
    await pause(700);
    await dialog.getByRole('button', { name: 'Rögzítés' }).click();

    const details = page.getByTestId('parcel-details');
    await expect(details.getByRole('heading', { name: 'PCL-VIDEO1' })).toBeVisible();
    await pause(1800);
    await details.getByRole('button', { name: 'Úton van' }).click();
    await expect(details).toContainText('Úton');
    await pause(1500);
    await details.getByRole('button', { name: 'Kiszállítás automatába' }).click();
    await pause(1500);
    await page.getByRole('dialog').getByRole('button', { name: 'Kiszállítás' }).click();
    await expect(details).toContainText('Átvehető');
    await pause(3000);

    const video = page.video();
    await context.close();
    if (video) {
      copyFileSync(await video.path(), join(OUT, '..', 'journey1.webm'));
    }
  });
});
