import { defineConfig, devices } from '@playwright/test';
import { existsSync } from 'node:fs';
import { AUTH_FILE, signedInState } from './tests/app';

// The web app's address. The default matches `jsBrowserDevelopmentRun`; webpack moves to the next
// free port when 8080 is taken, so pass the one it printed: WEB_URL=http://localhost:8081 npm test
const WEB_URL = process.env.WEB_URL ?? 'http://localhost:8080';
const SIGNED_IN = existsSync(AUTH_FILE);
// Set by `npm run sign-in` only, so a normal run never stops to wait for a manual login.
const SIGN_IN = process.env.SIGN_IN === '1';

export default defineConfig({
  testDir: './tests',
  // One app, one browser profile per project: flows run one after another, like maestro/.
  workers: 1,
  fullyParallel: false,
  timeout: 90_000,
  expect: { timeout: 20_000 },
  retries: 0,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: {
    baseURL: WEB_URL,
    // Desktop width: the app's expanded layout (side rail, Account as a dialog).
    ...devices['Desktop Chrome'],
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  // Starts the dev server when nothing answers at WEB_URL; reuses one that is already running.
  webServer: {
    command: './gradlew :composeApp:jsBrowserDevelopmentRun',
    cwd: '..',
    url: WEB_URL,
    reuseExistingServer: true,
    timeout: 10 * 60_000,
  },
  projects: [
    { name: 'signed-out', testMatch: /\.spec\.ts$/, grepInvert: /@signed-in/ },
    // Only when a sign-in has been saved (npm run sign-in); otherwise the signed-in tests are skipped.
    ...(SIGNED_IN ? [{ name: 'signed-in', testMatch: /\.spec\.ts$/, grep: /@signed-in/, use: { storageState: signedInState(WEB_URL) } }] : []),
    ...(SIGN_IN ? [{ name: 'sign-in', testMatch: /sign-in\.setup\.ts/, timeout: 10 * 60_000 }] : []),
  ],
});
