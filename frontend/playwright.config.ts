import { defineConfig } from '@playwright/test';

const baseURL = 'https://localhost:4200';
export default defineConfig({
  testDir: './e2e',
  timeout: 60_000,
  expect: { timeout: 10_000 },
  forbidOnly: true,
  workers: 1,
  reporter: [['list'], ['html', { open: 'never' }]],
  webServer: {
    command: 'node node_modules/@angular/cli/bin/ng.js serve --ssl --proxy-config e2e/proxy.cjs',
    url: baseURL,
    ignoreHTTPSErrors: true,
    reuseExistingServer: false,
    timeout: 120_000,
  },
  use: { baseURL, ignoreHTTPSErrors: true, locale: 'es-CO', timezoneId: 'America/Bogota' },
  projects: [
    { name: 'desktop', use: { viewport: { width: 1280, height: 800 } } },
    {
      name: 'mobile',
      use: { viewport: { width: 360, height: 780 }, isMobile: true, hasTouch: true },
    },
  ],
});
