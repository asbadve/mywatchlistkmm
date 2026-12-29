// maestro/06-background-restore.yaml: an open detail screen is still open after the app goes to
// the background and comes back. On web: Chrome freezes a background tab (Page Lifecycle "frozen":
// no timers, no rendering) and resumes it when it comes back - done here through the DevTools
// protocol, since a headless browser never hides a tab on its own. Chromium only.
import { expect, test } from '@playwright/test';
import { goBack, launch, openSearchResult, TRENDING_HEADING } from './app';

const FROZEN_MS = 3_000;

test('a detail screen survives the tab being frozen and resumed', async ({ page, context }) => {
  await launch(page);
  await openSearchResult(page, 'Inception');
  const overview = page.getByText('Overview', { exact: true });
  await expect(overview).toBeAttached();

  const devtools = await context.newCDPSession(page);
  await devtools.send('Page.setWebLifecycleState', { state: 'frozen' });
  await new Promise((resolve) => setTimeout(resolve, FROZEN_MS));
  await devtools.send('Page.setWebLifecycleState', { state: 'active' });

  await expect(overview).toBeAttached();
  await goBack(page);
  await goBack(page);
  await expect(page.getByText(TRENDING_HEADING).first()).toBeAttached();
});
