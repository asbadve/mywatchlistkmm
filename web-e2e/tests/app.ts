// Shared steps for the web flows - the counterpart of maestro/subflows/.
//
// How the web app is driven: Compose draws the page on one <canvas>, and mirrors its semantics
// tree into hidden DOM nodes (roles and names from contentDescription/text). Locate by role and
// name, like Maestro's tapOn by text. Clicks need { force: true }: the canvas sits on top and
// "intercepts pointer events", so Playwright's actionability check fails; forced, the click lands
// on the canvas at the node's centre, which is what Compose handles.
import { expect, type Locator, type Page } from '@playwright/test';
import { readFileSync } from 'node:fs';
import path from 'node:path';

/** Where `npm run sign-in` saves the TMDB session (gitignored). */
export const AUTH_FILE = path.join(__dirname, '..', '.auth', 'tmdb.json');

/** Set it to your TMDB username for the signed-in flows, as for maestro/ (never written to disk). */
export const TMDB_USERNAME = process.env.TMDB_USERNAME ?? '';

const PRIVACY_CHECKBOX = 'I have read and accept the Privacy Policy';
const ACCEPT_BUTTON = 'Accept & Continue';
export const TRENDING_HEADING = 'Trending Movies';

const POSITION_POLL_MS = 150;

/** Clicks [locator] once its position has settled. A forced click lands at the mirrored node's
 *  centre, and that node's position can trail a scroll for a moment - clicking then hits whatever
 *  is at the old position. */
export async function tap(locator: Locator): Promise<void> {
  const target = locator.first();
  let previous = '';
  await expect
    .poll(async () => {
      const box = await target.boundingBox();
      const current = box && box.width > 0 ? `${box.x},${box.y},${box.width},${box.height}` : '';
      const settled = current !== '' && current === previous;
      previous = current;
      return settled;
    }, { intervals: [POSITION_POLL_MS] })
    .toBe(true);
  // Click the middle of the part that is on screen: a card half below the window's edge has its
  // centre off screen, and a click there lands on nothing.
  const box = await target.boundingBox();
  const viewport = target.page().viewportSize();
  if (box && viewport) {
    const top = Math.max(box.y, 0);
    const bottom = Math.min(box.y + box.height, viewport.height);
    const left = Math.max(box.x, 0);
    const right = Math.min(box.x + box.width, viewport.width);
    if (bottom > top && right > left) {
      await target.click({ force: true, position: { x: (left + right) / 2 - box.x, y: (top + bottom) / 2 - box.y } });
      return;
    }
  }
  await target.click({ force: true });
}

/** Fresh load on the Trending tab, accepting the privacy-policy consent if it is shown. */
export async function launch(page: Page): Promise<void> {
  await page.goto('/');
  const accept = page.getByRole('button', { name: ACCEPT_BUTTON });
  const trending = page.getByText(TRENDING_HEADING);
  await expect(accept.or(trending).first()).toBeAttached({ timeout: 60_000 });
  if (await accept.count()) {
    await tap(page.getByRole('checkbox', { name: PRIVACY_CHECKBOX }));
    await tap(accept);
  }
  await expect(trending.first()).toBeAttached();
}

/** A top-level destination in the rail/bar. */
export function navTab(page: Page, name: string): Locator {
  return page.getByRole('tab', { name, exact: true });
}

export async function expectSelectedTab(page: Page, name: string): Promise<void> {
  await expect(page.getByRole('tab', { name, exact: true, selected: true })).toHaveCount(1);
}

const TYPING_DELAY_MS = 40;
const FIELD_SETTLE_MS = 300;
const TYPING_ATTEMPTS = 3;

/** Types [text] into the text field labelled [label] and checks the field then holds exactly
 *  [text], retyping if not. Keys sent the moment the field is tapped can be dropped or land out of
 *  order on web ("aestro test list", "Mest liststro tea" - KNOWN_BUGS.md), so it waits for the
 *  field to settle first, and never acts on a garbled value. */
export async function typeInto(page: Page, label: string, text: string): Promise<void> {
  const field = page.getByRole('textbox', { name: label });
  await expect(field).toBeAttached();
  await tap(field);
  // Once filled, the field's text is its content (the label no longer names it).
  const typed = page.getByRole('textbox').filter({ hasText: text });
  for (let attempt = 1; attempt <= TYPING_ATTEMPTS; attempt++) {
    await page.waitForTimeout(FIELD_SETTLE_MS);
    await page.keyboard.type(text, { delay: TYPING_DELAY_MS });
    await page.waitForTimeout(FIELD_SETTLE_MS);
    if ((await typed.count()) === 1) return;
    console.log(`typeInto: "${label}" did not hold "${text}" (attempt ${attempt}) - retyping`);
    await page.keyboard.press('ControlOrMeta+A');
    await page.keyboard.press('Backspace');
  }
  await expect(typed, `"${label}" should hold "${text}"`).toHaveCount(1);
}

/** The saved sign-in (AUTH_FILE), pointed at [baseURL]. The session lives in the page's
 *  localStorage, which browsers keep per address - and the dev server's port moves (8080, or 8081
 *  when 8080 is taken) - so a session saved on one port would leave the tests signed out on another. */
export function signedInState(baseURL: string | undefined) {
  const state = JSON.parse(readFileSync(AUTH_FILE, 'utf8'));
  if (!baseURL) return state;
  const origin = new URL(baseURL).origin;
  // Only the app's own entry moves - the file also holds themoviedb.org's, from signing in there.
  const isApp = (o: { origin: string }) => o.origin.includes('localhost') || o.origin.includes('127.0.0.1');
  return { ...state, origins: state.origins.map((o: { origin: string }) => (isApp(o) ? { ...o, origin } : o)) };
}

/** Runs [open] - a tap that opens a title's detail page - and waits until the page knows whether
 *  the title is in Favorites/Watchlist. Until TMDB's account_states answers, web shows both
 *  checkboxes unchecked (phones read their database first), so reading or tapping them sooner
 *  acts on the wrong state. */
export async function openDetailAndAwaitState(page: Page, open: () => Promise<void>): Promise<void> {
  const states = page.waitForResponse((r) => /\/account_states\?/.test(r.url()));
  await open();
  await states;
  await page.waitForTimeout(STATE_SETTLE_MS);
}

/** TMDB write requests the tests wait on - see [tapAndAwaitTmdb]. */
export const TMDB_WRITE = {
  createList: { method: 'POST', url: /\/3\/list\?/ },
  addToList: { method: 'POST', url: /\/3\/list\/\d+\/add_item\?/ },
  removeFromList: { method: 'POST', url: /\/3\/list\/\d+\/remove_item\?/ },
  deleteList: { method: 'DELETE', url: /\/3\/list\/\d+\?/ },
  favoriteOrWatchlist: { method: 'POST', url: /\/3\/account\/\d+\/(favorite|watchlist)\?/ },
} as const;

/** Taps [target] and waits for TMDB's answer to the write it sends. A test that reloads or closes
 *  the page right after a tap would otherwise cancel the request mid-flight - the change then
 *  never reaches TMDB, which looks like an app bug but isn't. */
export async function tapAndAwaitTmdb(page: Page, target: Locator, write: { method: string; url: RegExp }): Promise<void> {
  const response = page.waitForResponse((r) => r.request().method() === write.method && write.url.test(r.url()));
  await tap(target);
  expect((await response).ok(), `TMDB should accept ${write.method} ${write.url}`).toBe(true);
}

/** Opens search from Trending, searches [query] and opens the first exact-title result. */
export async function openSearchResult(page: Page, query: string): Promise<void> {
  await tap(page.getByRole('button', { name: 'Search movies & TV' }));
  await typeInto(page, 'Search movies, TV shows, people', query);
  const result = page.getByRole('button', { name: query, exact: true });
  await expect(result.first()).toBeAttached();
  await tap(result);
}

/** The app's own Back button (web has no system back). */
export async function goBack(page: Page): Promise<void> {
  await tap(page.getByRole('button', { name: 'Back', exact: true }));
}

const MAX_SCROLLS = 15;
const SCROLL_STEP_PX = 500;
const SCROLL_SETTLE_MS = 400;
const STATE_SETTLE_MS = 300;

/** Mouse-wheel over the middle of the page - the content area on every layout. */
async function wheel(page: Page, deltaY: number): Promise<void> {
  const size = page.viewportSize() ?? { width: 1280, height: 720 };
  await page.mouse.move(size.width / 2, size.height / 2);
  await page.mouse.wheel(0, deltaY);
  await page.waitForTimeout(SCROLL_SETTLE_MS);
}

/** From the top of the list, scrolls down until [locator] is in the tree (lazy lists only expose
 *  what is on screen) - like Maestro's scrollUntilVisible. */
export async function scrollUntilAttached(page: Page, locator: Locator): Promise<void> {
  if (await locator.count()) return;
  await wheel(page, -SCROLL_STEP_PX * MAX_SCROLLS);
  for (let i = 0; i < MAX_SCROLLS; i++) {
    if (await locator.count()) return;
    await wheel(page, SCROLL_STEP_PX);
  }
  await expect(locator.first()).toBeAttached();
}

/** Asserts [locator] is nowhere in the current long list: from the top, screen by screen - the
 *  counterpart of maestro/subflows/assert-not-in-list.yaml. */
export async function expectNotInList(page: Page, locator: Locator): Promise<void> {
  await wheel(page, -SCROLL_STEP_PX * MAX_SCROLLS);
  for (let i = 0; i < MAX_SCROLLS; i++) {
    await expect(locator).toHaveCount(0);
    await wheel(page, SCROLL_STEP_PX);
  }
}

/** Answers "Not now" to the notification opt-in dialog if it is up (maestro/subflows/
 *  dismiss-notification-prompt.yaml) - favoriting a TV show shows it until answered once. */
export async function dismissNotificationPrompt(page: Page): Promise<void> {
  const notNow = page.getByRole('button', { name: 'Not now', exact: true });
  await page.waitForTimeout(SCROLL_SETTLE_MS);
  if (await notNow.count()) await tap(notNow);
}

const LIST_SETTLE_MS = 1_500;

/** Opens one of My Fav's lists (and a Movie/TV chip) and waits for it to load. Switching tabs
 *  keeps the previous list's items in the page until the new one arrives, and clicking one of
 *  those leftover items throws on web (KNOWN_BUGS.md) - so wait for the requests to finish
 *  before looking for, or clicking, an item. */
export async function openAccountList(page: Page, tab: string, chip?: string): Promise<void> {
  await tap(page.getByRole('tab', { name: tab, exact: true }));
  if (chip) await tap(page.getByRole('radio', { name: chip, exact: true }));
  await page.waitForLoadState('networkidle');
  await page.waitForTimeout(LIST_SETTLE_MS);
}
