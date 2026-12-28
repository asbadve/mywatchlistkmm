// maestro/05-my-fav-tabs.yaml: signed out, My Fav shows the sign-in card; signed in, its five tabs
// can each be selected.
import { expect, test } from '@playwright/test';
import { launch, navTab, tap } from './app';

const MY_FAV_TABS = ['Upcoming', 'Favorites', 'Watchlist', 'Lists', 'Collections'];

test('signed out: My Fav asks to sign in', async ({ page }) => {
  await launch(page);
  await tap(navTab(page, 'My Fav'));
  await expect(page.getByText('Sign in to TMDB').first()).toBeAttached();
  await expect(page.getByRole('button', { name: 'Log in with TMDB' })).toBeAttached();
});

test('signed in: each My Fav tab can be selected @signed-in', async ({ page }) => {
  await launch(page);
  await tap(navTab(page, 'My Fav'));
  for (const tab of MY_FAV_TABS) {
    const locator = page.getByRole('tab', { name: tab, exact: true });
    await expect(locator).toBeAttached();
    await tap(locator);
    await expect(page.getByRole('tab', { name: tab, exact: true, selected: true })).toHaveCount(1);
  }
});
