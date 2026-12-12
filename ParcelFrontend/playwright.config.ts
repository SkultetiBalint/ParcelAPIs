import { defineConfig, devices } from '@playwright/test';

/**
 * Végponttól végpontig (E2E) tesztek. A böngésző a valódi Angular alkalmazást
 * futtatja, a /gateway-api hívásokat pedig az e2e/mock-api.ts állapottartó
 * álszervere szolgálja ki – így a tesztek backend nélkül, determinisztikusan futnak.
 * A teljes rendszeren futó füstteszt: scripts/smoke.sh (docker compose).
 */
export default defineConfig({
  testDir: './e2e',
  // A dokumentáció képernyőképei külön futnak: npm run ux:screenshots (playwright.ux.config.ts)
  testIgnore: '**/ux-screenshots.spec.ts',
  fullyParallel: true,
  forbidOnly: !!process.env['CI'],
  retries: process.env['CI'] ? 1 : 0,
  reporter: process.env['CI'] ? [['list'], ['html', { open: 'never' }]] : 'list',
  use: {
    baseURL: 'http://localhost:4300',
    locale: 'hu-HU',
    timezoneId: 'Europe/Budapest',
    trace: 'retain-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
  webServer: {
    command: 'npx ng serve --port 4300',
    url: 'http://localhost:4300',
    reuseExistingServer: !process.env['CI'],
    timeout: 180_000,
  },
});
