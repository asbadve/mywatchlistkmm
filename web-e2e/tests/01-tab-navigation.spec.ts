// maestro/01-tab-navigation.yaml: every top-level destination can be selected, and Trending again.
import { expect, test } from '@playwright/test';
import { expectSelectedTab, launch, navTab, tap, TRENDING_HEADING } from './app';

test('each tab can be selected, then back to Trending', async ({ page }) => {
  await launch(page);
  await expectSelectedTab(page, 'Trending');
  for (const tab of ['Movies', 'Tv shows', 'Person', 'My Fav']) {
    await tap(navTab(page, tab));
    await expectSelectedTab(page, tab);
  }
  await tap(navTab(page, 'Trending'));
  await expectSelectedTab(page, 'Trending');
  await expect(page.getByText(TRENDING_HEADING).first()).toBeAttached();
});
