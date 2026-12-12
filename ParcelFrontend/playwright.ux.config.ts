import { defineConfig, devices } from '@playwright/test';

/**
 * A dokumentáció képernyőképeinek előállítása (docs/ux/screenshots).
 * Futtatás: npm run ux:screenshots – a képek a ../docs/ux/screenshots mappába kerülnek
 * (felülírható az UX_OUT környezeti változóval).
 */
export default defineConfig({
  testDir: './e2e',
  testMatch: '**/ux-screenshots.spec.ts',
  fullyParallel: false,
  workers: 1,
  reporter: 'list',
  use: {
    baseURL: 'http://localhost:4300',
    locale: 'hu-HU',
    timezoneId: 'Europe/Budapest',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
  webServer: {
    command: 'npx ng serve --port 4300',
    url: 'http://localhost:4300',
    reuseExistingServer: true,
    timeout: 180_000,
  },
});
