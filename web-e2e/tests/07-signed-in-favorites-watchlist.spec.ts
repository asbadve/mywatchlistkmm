// maestro/07-signed-in-favorites-watchlist.yaml - "Inception" must be in neither list beforehand.
import { test } from '@playwright/test';
import { favoriteWatchlistRoundTrip } from './favorite-watchlist';

test('favorite + watchlist a movie, see it in My Fav, undo @signed-in', async ({ page, browser, baseURL }) => {
  await favoriteWatchlistRoundTrip(page, browser, baseURL, 'Inception', 'Movie');
});
