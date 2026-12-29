// maestro/09-signed-in-lists.yaml: create "Maestro test list", add "Inception" from its detail
// screen, see it in the list, remove it and delete the list. Writes to the real TMDB account and
// undoes its own changes - there must be no list with that name beforehand.
import { type Browser, expect, type Page, test } from '@playwright/test';
import { AUTH_FILE, expectNotInList, goBack, launch, navTab, openAccountList, openSearchResult, scrollUntilAttached, tap, typeInto } from './app';

const LIST_NAME = 'Maestro test list';
const MOVIE = 'Inception';

const CLEANUP_ATTEMPTS = 3;

/** Deletes the test list if a failed run left it behind (a leftover blocks the next run), and
 *  checks it is gone. Each attempt uses a fresh browser context: within one context a reload can
 *  still show the deleted list (KNOWN_BUGS.md), which would make a successful delete look failed. */
async function deleteLeftoverList(browser: Browser): Promise<void> {
  for (let attempt = 1; attempt <= CLEANUP_ATTEMPTS; attempt++) {
    const context = await browser.newContext({ baseURL: test.info().project.use.baseURL, storageState: AUTH_FILE });
    try {
      const page = await context.newPage();
      await launch(page);
      await tap(navTab(page, 'My Fav'));
      await openAccountList(page, 'Lists');
      const leftover = page.getByRole('button', { name: new RegExp(`^${LIST_NAME}\\b`) });
      if (!(await leftover.count())) return;
      console.log(`Deleting the leftover "${LIST_NAME}" (attempt ${attempt})`);
      await tap(leftover);
      await tap(page.getByRole('button', { name: 'Delete list' }));
      await tap(page.getByRole('button', { name: 'Delete', exact: true }));
      await expect(page.getByText('Delete this list?')).toHaveCount(0);
    } finally {
      await context.close();
    }
  }
  throw new Error(`"${LIST_NAME}" may still be on the account - check My Fav > Lists`);
}

test('create a list, add and remove a movie, delete the list @signed-in', async ({ page, browser }) => {
  // Known web defect (KNOWN_BUGS.md): the Add to list dialog never shows the account's lists, so
  // the add step fails. Expected to fail until that is fixed - Playwright then reports this test
  // as unexpectedly passing: remove this line.
  test.fail(true, 'Add to list dialog shows no lists on web - KNOWN_BUGS.md');
  try {
    await createAddRemoveDelete(page);
  } catch (error) {
    await deleteLeftoverList(browser).catch((cleanupError) => console.error('Could not delete the test list:', cleanupError));
    throw error;
  }
});

async function createAddRemoveDelete(page: Page): Promise<void> {
  await launch(page);
  await tap(navTab(page, 'My Fav'));
  await openAccountList(page, 'Lists');
  await tap(page.getByRole('button', { name: 'New list', exact: true }));
  await typeInto(page, 'Name', LIST_NAME);
  await tap(page.getByRole('button', { name: 'Create', exact: true }));
  await expect(page.getByRole('button', { name: 'Delete list' })).toBeAttached();
  await goBack(page);
  const listRow = page.getByRole('button', { name: new RegExp(`^${LIST_NAME}\\b`) });
  // On web My Fav's lists don't update after a change until the page reloads (KNOWN_BUGS.md) -
  // reload where Maestro checks straight away. Drop these reloads once that is fixed.
  await launch(page);
  await tap(navTab(page, 'My Fav'));
  await openAccountList(page, 'Lists');
  await scrollUntilAttached(page, listRow);

  await tap(navTab(page, 'Trending'));
  await openSearchResult(page, MOVIE);
  await tap(page.getByRole('button', { name: 'Add to list', exact: true }));
  const dialog = page.getByRole('dialog');
  // The row's own "Add to list" button: the one in the row that names the list.
  const row = dialog.getByRole('listitem').filter({ hasText: LIST_NAME }).or(dialog.getByRole('button', { name: new RegExp(LIST_NAME) }));
  await expect(row.first(), 'the new list should be offered in the Add to list dialog').toBeAttached();
  await tap(row.first().getByRole('button', { name: 'Add to list' }).or(row.first()));
  await page.waitForTimeout(1_000);
  await tap(dialog.getByRole('button', { name: 'Cancel', exact: true }));

  await launch(page); // see the reload note above
  await tap(navTab(page, 'My Fav'));
  await openAccountList(page, 'Lists');
  await scrollUntilAttached(page, listRow);
  await tap(listRow);
  await expect(page.getByRole('button', { name: MOVIE, exact: true }).first()).toBeAttached();
  await tap(page.getByRole('button', { name: 'Remove from list' }));
  await expect(page.getByRole('button', { name: MOVIE, exact: true })).toHaveCount(0);
  await tap(page.getByRole('button', { name: 'Delete list' }));
  await expect(page.getByText('Delete this list?')).toBeAttached();
  await tap(page.getByRole('button', { name: 'Delete', exact: true }));
  await expect(page.getByText('Delete this list?')).toHaveCount(0);
  await launch(page); // see the reload note above
  await tap(navTab(page, 'My Fav'));
  await openAccountList(page, 'Lists');
  await expectNotInList(page, listRow);
}
