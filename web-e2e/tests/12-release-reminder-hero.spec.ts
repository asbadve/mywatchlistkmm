// maestro/12-release-reminder-hero.yaml (GitHub #36): an unreleased title's hero keeps Favorite,
// Watchlist and Add to list. Release reminders are mobile only, so on web there is no "Remind me"
// at all - the check is that the buttons are there and the reminder is not.
import { expect, test } from '@playwright/test';
import { launch, openSearchResult } from './app';

// Due in 2028 (as of 2026-12) - swap in another far-off title once it comes out.
const TITLE = 'The Batman: Part II';

test('unreleased title: hero actions, no reminder on web @signed-in', async ({ page }) => {
  await launch(page);
  await openSearchResult(page, TITLE);
  await expect(page.getByRole('checkbox', { name: 'Favorite', exact: true })).toBeAttached();
  await expect(page.getByRole('checkbox', { name: 'Watchlist', exact: true })).toBeAttached();
  await expect(page.getByRole('button', { name: 'Add to list', exact: true })).toBeAttached();
  await expect(page.getByText('Remind me')).toHaveCount(0);
});
