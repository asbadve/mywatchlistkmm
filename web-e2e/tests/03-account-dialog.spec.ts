// maestro/03-account-dialog.yaml (signed out): the Account screen opens as a dialog on a desktop-
// width window, shows its settings, and closes back to Trending.
import { expect, test } from '@playwright/test';
import { launch, tap, TRENDING_HEADING } from './app';

test('Account dialog opens and closes', async ({ page }) => {
  await launch(page);
  await tap(page.getByRole('button', { name: 'Account', exact: true }));
  await expect(page.getByRole('button', { name: 'Log in with TMDB' })).toBeAttached();
  await expect(page.getByText(/Autoscroll trending carousels/).first()).toBeAttached();
  // Expanded width: a dialog, closed with "Close" (compact would be full screen with "Back").
  await tap(page.getByRole('button', { name: 'Close', exact: true }));
  await expect(page.getByRole('button', { name: 'Log in with TMDB' })).toHaveCount(0);
  await expect(page.getByText(TRENDING_HEADING).first()).toBeAttached();
});
