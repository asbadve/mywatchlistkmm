// maestro/08-signed-in-tv-favorites-watchlist.yaml - "Breaking Bad" must be in neither list beforehand.
import { test } from '@playwright/test';
import { favoriteWatchlistRoundTrip } from './favorite-watchlist';

test('favorite + watchlist a TV show, see it in My Fav, undo @signed-in', async ({ page, browser, baseURL }) => {
  await favoriteWatchlistRoundTrip(page, browser, baseURL, 'Breaking Bad', 'TV');
});
