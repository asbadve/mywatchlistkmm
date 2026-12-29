// Web-only defect (KNOWN_BUGS.md history, 2026-12-29): with no local database, a title's page showed
// Favorite/Watchlist unchecked until TMDB's account_states answered, and a tap in that moment set
// the wrong state. Holds that answer back and checks no box is offered until it arrives.
// Read-only: writes nothing to the account.
import { expect, test } from '@playwright/test';
import { launch, openSearchResult } from './app';

const TITLE = 'Inception';
const HOLD_MS = 3000;
const ACCOUNT_STATES = /\/account_states\?/;
const MOVIE_DETAILS = /\/movie\/\d+\?/;

test('a title page offers no Favorite/Watchlist box until TMDB says which is on @signed-in', async ({ page }) => {
  let held = 0;
  await page.route(ACCOUNT_STATES, async (route) => {
    held++;
    await new Promise((resolve) => setTimeout(resolve, HOLD_MS));
    await route.continue();
  });
  await launch(page);
  const details = page.waitForResponse((response) => MOVIE_DETAILS.test(response.url()));
  await openSearchResult(page, TITLE);
  await details;
  const favorite = page.getByRole('checkbox', { name: 'Favorite', exact: true });
  const watchlist = page.getByRole('checkbox', { name: 'Watchlist', exact: true });

  // While account_states is held: the detail page has loaded, but there is no box to tap.
  await expect.poll(() => held, { message: 'account_states was never requested' }).toBeGreaterThan(0);
  await page.waitForTimeout(HOLD_MS / 3);
  await expect(favorite).not.toBeAttached();
  await expect(watchlist).not.toBeAttached();

  // Once it answers, both boxes appear.
  await expect(favorite).toBeAttached({ timeout: HOLD_MS * 3 });
  await expect(watchlist).toBeAttached();
});
