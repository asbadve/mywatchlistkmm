// maestro/04-search.yaml: back from a search result keeps the query and its results.
import { expect, test } from '@playwright/test';
import { goBack, launch, openSearchResult } from './app';

test('back from a result returns to the results', async ({ page }) => {
  await launch(page);
  await openSearchResult(page, 'Inception');
  await expect(page.getByText('Overview', { exact: true })).toBeAttached();
  await goBack(page);
  await expect(page.getByText('Overview', { exact: true })).toHaveCount(0);
  await expect(page.getByRole('radio', { name: 'People' })).toBeAttached();
  await expect(page.getByRole('button', { name: 'Inception', exact: true }).first()).toBeAttached();
});
