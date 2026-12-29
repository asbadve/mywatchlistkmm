// Web only (no Maestro flow - phones were never affected): My Fav > Upcoming lists unreleased
// titles from Favorites and Watchlist. On web it was always empty: the web repository had no local
// table and returned nothing (KNOWN_BUGS.md, fixed). Watchlists an unreleased film, checks it shows
// under Upcoming, then undoes it - writes to the real TMDB account; the film must not be on the
// watchlist beforehand.
import { type Browser, expect, type Page, test } from '@playwright/test';
import { launch, navTab, openDetailAndAwaitState, openSearchResult, scrollUntilAttached, tap, tapAndAwaitTmdb, TMDB_WRITE, signedInState } from './app';

// Due in 2027 (as of 2026-12) - swap in another far-off title once it comes out.
const TITLE = 'The Batman: Part II';

function watchlistBox(page: Page) {
  return page.getByRole('checkbox', { name: 'Watchlist', exact: true });
}

/** Takes [TITLE] off the watchlist in a fresh page, so a failed run doesn't leave it there. */
async function undoWatchlist(browser: Browser): Promise<void> {
  const context = await browser.newContext({ baseURL: test.info().project.use.baseURL, storageState: signedInState(test.info().project.use.baseURL) });
  try {
    const page = await context.newPage();
    await launch(page);
    await openDetailAndAwaitState(page, () => openSearchResult(page, TITLE));
    const box = watchlistBox(page);
    await expect(box).toBeAttached();
    if (await box.isChecked()) await tapAndAwaitTmdb(page, box, TMDB_WRITE.favoriteOrWatchlist);
    await expect(box).not.toBeChecked();
  } finally {
    await context.close();
  }
}

// Always undone (the test itself leaves it on the watchlist), in afterEach rather than a finally:
// a test that times out never reaches its own finally, but afterEach still runs, with its own time.
test.afterEach(async ({ browser }) => {
  await undoWatchlist(browser);
});

test('an unreleased watchlisted film shows under Upcoming @signed-in', async ({ page }) => {
  await launch(page);
  await openDetailAndAwaitState(page, () => openSearchResult(page, TITLE));
  const box = watchlistBox(page);
  await expect(box, `"${TITLE}" must not be on the watchlist before the test`).not.toBeChecked();
  await tapAndAwaitTmdb(page, box, TMDB_WRITE.favoriteOrWatchlist);
  await expect(box).toBeChecked();

  await launch(page);
  await tap(navTab(page, 'My Fav'));
  await tap(page.getByRole('tab', { name: 'Upcoming', exact: true }));
  await scrollUntilAttached(page, page.getByText(TITLE, { exact: false }).first());
});
