// maestro/subflows/favorite-watchlist-roundtrip.yaml: favorite + watchlist [title] from its detail
// screen, find it in My Fav's Favorites and Watchlist under [chip], then undo both and check it is
// gone. Writes to the real TMDB account - [title] must be in neither list beforehand; a failed run
// undoes what it set.
import { type Browser, expect, type Page } from '@playwright/test';
import { dismissNotificationPrompt, expectNotInList, goBack, launch, navTab, openAccountList, openDetailAndAwaitState, openSearchResult, scrollUntilAttached, tap, tapAndAwaitTmdb, TMDB_WRITE, signedInState } from './app';

const LISTS = ['Favorites', 'Watchlist'];
const CHECKBOXES = ['Favorite', 'Watchlist'];

function checkbox(page: Page, name: string) {
  return page.getByRole('checkbox', { name, exact: true });
}

/** On a detail page: sets Favorite and Watchlist to [on], waiting for TMDB to take each. */
async function setBothHere(page: Page, on: boolean): Promise<void> {
  for (const name of CHECKBOXES) {
    const box = checkbox(page, name);
    await expect(box).toBeAttached();
    if ((await box.isChecked()) !== on) {
      await tapAndAwaitTmdb(page, box, TMDB_WRITE.favoriteOrWatchlist);
      await dismissNotificationPrompt(page);
    }
    if (on) await expect(box).toBeChecked();
    else await expect(box).not.toBeChecked();
  }
}

/** Opens [title] from search and sets Favorite and Watchlist to [on]. */
async function setBoth(page: Page, title: string, on: boolean): Promise<void> {
  await launch(page);
  await openDetailAndAwaitState(page, () => openSearchResult(page, title));
  await setBothHere(page, on);
}

/** A fresh browser context, so a failure that left the page in a bad state can't stop the cleanup. */
async function withFreshPage<T>(browser: Browser, baseURL: string | undefined, body: (page: Page) => Promise<T>): Promise<T> {
  const context = await browser.newContext({ baseURL, storageState: signedInState(baseURL) });
  try {
    return await body(await context.newPage());
  } finally {
    await context.close();
  }
}

export async function favoriteWatchlistRoundTrip(page: Page, browser: Browser, baseURL: string | undefined, title: string, chip: 'Movie' | 'TV'): Promise<void> {
  try {
    await roundTrip(page, title, chip);
  } catch (error) {
    await withFreshPage(browser, baseURL, (fresh) => setBoth(fresh, title, false)).catch((cleanupError) =>
      console.error(`Could not undo "${title}" - check its Favorite/Watchlist by hand:`, cleanupError),
    );
    throw error;
  }
}

async function roundTrip(page: Page, title: string, chip: 'Movie' | 'TV'): Promise<void> {
  await launch(page);
  await openDetailAndAwaitState(page, () => openSearchResult(page, title));
  for (const name of CHECKBOXES) {
    await expect(checkbox(page, name), `"${title}" must not be in ${name} before the test`).not.toBeChecked();
  }
  await setBothHere(page, true);
  await goBack(page);
  await goBack(page);

  // No reload: My Fav must already show the change (it used to need one on web - see
  // NetworkPagingInvalidator).
  const item = page.getByRole('button', { name: title, exact: true });
  await tap(navTab(page, 'My Fav'));
  await openAccountList(page, 'Favorites', chip);
  await scrollUntilAttached(page, item);
  await openAccountList(page, 'Watchlist', chip);
  await scrollUntilAttached(page, item);

  await openDetailAndAwaitState(page, () => tap(item));
  await setBothHere(page, false);
  await goBack(page);
  await expectNotInList(page, item);
  await openAccountList(page, 'Favorites', chip);
  await expectNotInList(page, item);
}
