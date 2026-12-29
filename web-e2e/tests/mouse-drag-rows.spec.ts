// maestro/mouse-drag-rows.sh (GitHub #33): a mouse moves horizontal rows. Web is mouse-first, so
// this also checks Shift + wheel, which adb can't send.
import { expect, type Locator, type Page, test } from '@playwright/test';
import { launch, openSearchResult, scrollUntilAttached } from './app';

const FIRST_CAST = 'Leonardo DiCaprio';
const MIN_MOVE_PX = 40;

async function openCastRow(page: Page): Promise<Locator> {
  await launch(page);
  await openSearchResult(page, 'Inception');
  const first = page.getByRole('button', { name: FIRST_CAST, exact: true });
  await scrollUntilAttached(page, first);
  await expect.poll(async () => (await first.boundingBox())?.width ?? 0).toBeGreaterThan(0);
  return first;
}

/** Left edge of [item], or -Infinity once it has scrolled out of the row. */
async function leftOf(item: Locator): Promise<number> {
  if (!(await item.count())) return Number.NEGATIVE_INFINITY;
  const box = await item.boundingBox();
  return box && box.width > 0 ? box.x : Number.NEGATIVE_INFINITY;
}

test('a mouse drag scrolls the cast row and does not open the person', async ({ page }) => {
  const first = await openCastRow(page);
  const box = (await first.boundingBox())!;
  const width = page.viewportSize()!.width;
  const y = box.y + box.height / 2;
  await page.mouse.move(Math.min(box.x + box.width + 300, width - 10), y);
  await page.mouse.down();
  await page.mouse.move(box.x - 100, y, { steps: 15 });
  await page.mouse.up();

  await expect.poll(() => leftOf(first)).toBeLessThan(box.x - MIN_MOVE_PX);
  await expect(page.getByText('Overview', { exact: true })).toBeAttached();
});

test('Shift + wheel scrolls the cast row sideways', async ({ page }) => {
  const first = await openCastRow(page);
  const box = (await first.boundingBox())!;
  await page.mouse.move(box.x + box.width / 2, box.y + box.height / 2);
  await page.keyboard.down('Shift');
  await page.mouse.wheel(0, 300);
  await page.keyboard.up('Shift');

  await expect.poll(() => leftOf(first)).toBeLessThan(box.x - MIN_MOVE_PX);
});
