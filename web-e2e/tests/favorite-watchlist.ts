// maestro/subflows/favorite-watchlist-roundtrip.yaml: favorite + watchlist [title] from its detail
// screen, find it in My Fav's Favorites and Watchlist under [chip], then undo both and check it is
// gone. Writes to the real TMDB account - [title] must be in neither list beforehand; a failed run
// undoes what it set.
import { type Browser, expect, type Page } from '@playwright/test';
import { AUTH_FILE, dismissNotificationPrompt, expectNotInList, launch, navTab, openAccountList, openSearchResult, scrollUntilAttached, tap } from './app';

const LISTS = ['Favorites', 'Watchlist'];
const CHECKBOXES = ['Favorite', 'Watchlist'];

function checkbox(page: Page, name: string) {
  return page.getByRole('checkbox', { name, exact: true });
}

/** Sets Favorite and Watchlist on [title]'s detail page to [on]. */
async function setBoth(page: Page, title: string, on: boolean): Promise<void> {
  await launch(page);
  await openSearchResult(page, title);
  for (const name of CHECKBOXES) {
    const box = checkbox(page, name);
    await expect(box).toBeAttached();
    if ((await box.isChecked()) !== on) {
      await tap(box);
      await dismissNotificationPrompt(page);
    }
    if (on) await expect(box).toBeChecked();
    else await expect(box).not.toBeChecked();
  }
}

/** A fresh browser context sees what TMDB really has: within one context My Fav can keep showing
 *  a change's old state even after a reload (KNOWN_BUGS.md). */
async function withFreshPage<T>(browser: Browser, baseURL: string | undefined, body: (page: Page) => Promise<T>): Promise<T> {
  const context = await browser.newContext({ baseURL, storageState: AUTH_FILE });
  try {
    return await body(await context.newPage());
  } finally {
    await context.close();
  }
}

export async function favoriteWatchlistRoundTrip(page: Page, browser: Browser, baseURL: string | undefined, title: string, chip: 'Movie' | 'TV'): Promise<void> {
  try {
    await roundTrip(page, browser, baseURL, title, chip);
  } catch (error) {
    await withFreshPage(browser, baseURL, (fresh) => setBoth(fresh, title, false)).catch((cleanupError) =>
      console.error(`Could not undo "${title}" - check its Favorite/Watchlist by hand:`, cleanupError),
    );
    throw error;
  }
}

async function roundTrip(page: Page, browser: Browser, baseURL: string | undefined, title: string, chip: 'Movie' | 'TV'): Promise<void> {
  await launch(page);
  await openSearchResult(page, title);
  for (const name of CHECKBOXES) {
    await expect(checkbox(page, name), `"${title}" must not be in ${name} before the test`).not.toBeChecked();
  }
  await setBoth(page, title, true);

  const item = page.getByRole('button', { name: title, exact: true });
  await launch(page);
  await tap(navTab(page, 'My Fav'));
  for (const list of LISTS) {
    await openAccountList(page, list, chip);
    await scrollUntilAttached(page, item);
  }

  // Undo from the title's own page. (Maestro taps the entry in Watchlist; on web a click right
  // after switching lists can land on the previous list's items - KNOWN_BUGS.md.)
  await setBoth(page, title, false);

  // Maestro checks the lists right after going back; on web My Fav doesn't show a change until
  // the page reloads, and the same browser may still show it then (KNOWN_BUGS.md). Check in a
  // fresh context - this also proves TMDB was updated.
  await withFreshPage(browser, baseURL, async (fresh) => {
    await launch(fresh);
    await tap(navTab(fresh, 'My Fav'));
    for (const list of LISTS) {
      await openAccountList(fresh, list, chip);
      await expectNotInList(fresh, fresh.getByRole('button', { name: title, exact: true }));
    }
  });
}
