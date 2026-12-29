// maestro/11-dynamic-color.yaml: "Use wallpaper colours" is Android 12+ only. On web, as on iOS,
// the row must be absent from Settings.
import { expect, test } from '@playwright/test';
import { launch, tap, TRENDING_HEADING } from './app';

test('no wallpaper-colours row on web', async ({ page }) => {
  await launch(page);
  await tap(page.getByRole('button', { name: 'Account', exact: true }));
  await expect(page.getByText(/Autoscroll trending carousels/).first()).toBeAttached();
  await expect(page.getByText('Use wallpaper colours')).toHaveCount(0);
  await tap(page.getByRole('button', { name: 'Close', exact: true }));
  await expect(page.getByText(TRENDING_HEADING).first()).toBeAttached();
});
