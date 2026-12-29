// `npm run sign-in`: opens the app in a visible browser, waits for you to sign in to TMDB by hand,
// and saves the session (localStorage) to .auth/tmdb.json for the signed-in flows. Run it again
// when the session expires or you sign out. Uses the same WEB_URL as the tests - the session is
// stored per address, so sign in on the port you will test on.
import { expect, test } from '@playwright/test';
import { AUTH_FILE, launch, navTab, tap } from './app';

const SESSION_KEY = 'auth_session_id';

test('sign in to TMDB and save the session', async ({ page }) => {
  await launch(page);
  await tap(navTab(page, 'My Fav'));
  await tap(page.getByRole('button', { name: 'Log in with TMDB' }));
  // TMDB's own page: approve the request there; it sends you back to the app.
  await expect
    .poll(() => page.evaluate((key) => localStorage.getItem(key) ?? '', SESSION_KEY), {
      message: 'Waiting for you to sign in to TMDB in the browser window',
      timeout: 9 * 60_000,
      intervals: [2_000],
    })
    .not.toBe('');
  await page.context().storageState({ path: AUTH_FILE });
});
