// maestro/09-signed-in-lists.yaml: create "Maestro test list", add "Inception" from its detail
// screen, see it in the list, remove it and delete the list. Writes to the real TMDB account and
// undoes its own changes - there must be no list with that name beforehand.
import { type Browser, expect, type Locator, type Page, test } from '@playwright/test';
import { expectNotInList, goBack, launch, navTab, openAccountList, openSearchResult, scrollUntilAttached, tap, tapAndAwaitTmdb, TMDB_WRITE, typeInto, signedInState } from './app';

const LIST_NAME = 'Maestro test list';
const MOVIE = 'Inception';

const CLEANUP_ATTEMPTS = 3;

/** Deletes the test list if a failed run left it behind (a leftover blocks the next run), and
 *  checks it is gone. Each attempt uses a fresh browser context, so a failure that left the page
 *  in a bad state can't stop the cleanup. */
async function deleteLeftoverList(browser: Browser): Promise<void> {
  for (let attempt = 1; attempt <= CLEANUP_ATTEMPTS; attempt++) {
    const context = await browser.newContext({ baseURL: test.info().project.use.baseURL, storageState: signedInState(test.info().project.use.baseURL) });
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
      await tapAndAwaitTmdb(page, page.getByRole('button', { name: 'Delete', exact: true }), TMDB_WRITE.deleteList);
      await expect(page.getByText('Delete this list?')).toHaveCount(0);
    } finally {
      await context.close();
    }
  }
  throw new Error(`"${LIST_NAME}" may still be on the account - check My Fav > Lists`);
}

const DIALOG_SCROLL_STEP_PX = 150;
const DIALOG_SCROLL_STEPS = 30;
const ROW_ALIGN_TOLERANCE_PX = 30;

/** In the Add to list dialog, scrolls its list to the test list and taps that row's own
 *  "Add to list" button. Only the rows on screen are in the page, and a row is its name next to
 *  its button (no list item to scope to), so the button is the one level with the name. */
async function tapAddOnDialogRow(page: Page, dialog: Locator): Promise<void> {
  const list = dialog.getByRole('list');
  await expect(list, 'the Add to list dialog should list the account\'s lists').toBeAttached();
  const name = dialog.getByText(LIST_NAME, { exact: true });
  const box = await list.boundingBox();
  if (!box) throw new Error('the dialog\'s list has no position');
  await page.mouse.move(box.x + box.width / 2, box.y + box.height / 2);
  for (let step = 0; step < DIALOG_SCROLL_STEPS && !(await name.count()); step++) {
    await page.mouse.wheel(0, DIALOG_SCROLL_STEP_PX);
    await page.waitForTimeout(150);
  }
  await expect(name, 'the new list should be offered in the Add to list dialog').toBeAttached();
  await page.waitForTimeout(300); // let the scroll settle before reading positions
  const nameBox = await name.boundingBox();
  if (!nameBox) throw new Error('the list name has no position');
  const nameCentre = nameBox.y + nameBox.height / 2;
  for (const button of await list.getByRole('button', { name: 'Add to list' }).all()) {
    const b = await button.boundingBox();
    if (b && Math.abs(b.y + b.height / 2 - nameCentre) < ROW_ALIGN_TOLERANCE_PX) {
      await tapAndAwaitTmdb(page, button, TMDB_WRITE.addToList);
      return;
    }
  }
  throw new Error(`no "Add to list" button on the "${LIST_NAME}" row`);
}

test('create a list, add and remove a movie, delete the list @signed-in', async ({ page, browser }) => {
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
  await tapAndAwaitTmdb(page, page.getByRole('button', { name: 'Create', exact: true }), TMDB_WRITE.createList);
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
  await tapAddOnDialogRow(page, dialog);
  await tap(dialog.getByRole('button', { name: 'Cancel', exact: true }));

  await launch(page); // see the reload note above
  await tap(navTab(page, 'My Fav'));
  await openAccountList(page, 'Lists');
  await scrollUntilAttached(page, listRow);
  await tap(listRow);
  await expect(page.getByRole('button', { name: MOVIE, exact: true }).first()).toBeAttached();
  await tapAndAwaitTmdb(page, page.getByRole('button', { name: 'Remove from list' }), TMDB_WRITE.removeFromList);
  await expect(page.getByRole('button', { name: MOVIE, exact: true })).toHaveCount(0);
  await tap(page.getByRole('button', { name: 'Delete list' }));
  await expect(page.getByText('Delete this list?')).toBeAttached();
  await tapAndAwaitTmdb(page, page.getByRole('button', { name: 'Delete', exact: true }), TMDB_WRITE.deleteList);
  await expect(page.getByText('Delete this list?')).toHaveCount(0);
  await launch(page); // see the reload note above
  await tap(navTab(page, 'My Fav'));
  await openAccountList(page, 'Lists');
  await expectNotInList(page, listRow);
}
