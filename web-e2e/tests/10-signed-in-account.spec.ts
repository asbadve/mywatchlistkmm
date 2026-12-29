// maestro/10-signed-in-account.yaml: signed in, the avatar is labelled with the username, and the
// Account dialog offers "Log out" (not tapped).
import { expect, test } from '@playwright/test';
import { launch, tap, TMDB_USERNAME, TRENDING_HEADING } from './app';

const TMDB_NOTICE =
  'This application uses TMDB and the TMDB APIs but is not endorsed, certified, or otherwise approved by TMDB.';

test('Account shows the username and Log out @signed-in', async ({ page }) => {
  test.skip(!TMDB_USERNAME, 'Set TMDB_USERNAME to the signed-in account');
  await launch(page);
  await tap(page.getByRole('button', { name: TMDB_USERNAME, exact: true }));
  await expect(page.getByRole('button', { name: 'Log in with TMDB' })).toHaveCount(0);
  await expect(page.getByText('Log out', { exact: true }).first()).toBeAttached();
  await expect(page.getByText(TMDB_NOTICE)).toBeAttached();
  await expect(page.getByRole('img', { name: 'TMDB logo', exact: true })).toBeAttached();
  await tap(page.getByRole('button', { name: 'Close', exact: true }));
  await expect(page.getByText(TRENDING_HEADING).first()).toBeAttached();
});
