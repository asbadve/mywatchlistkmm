// maestro/02-detail-and-back.yaml: open a movie and a TV show from search, and come back to Trending.
import { expect, test } from '@playwright/test';
import { goBack, launch, openSearchResult, TRENDING_HEADING } from './app';

for (const title of ['Inception', 'Breaking Bad']) {
  test(`${title}: detail screen, then back to Trending`, async ({ page }) => {
    await launch(page);
    await openSearchResult(page, title);
    await expect(page.getByText('Overview', { exact: true })).toBeAttached();
    await goBack(page); // to the search results
    await goBack(page); // to Trending
    await expect(page.getByText(TRENDING_HEADING).first()).toBeAttached();
  });
}
