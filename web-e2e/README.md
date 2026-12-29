# Web flows (Playwright) - the web counterpart of `maestro/`

Maestro can't drive the web (JS) build, so the web app gets the same flows here, written with
[Playwright](https://playwright.dev). Same rules as `maestro/` (see its README, "Adding a flow"):
deterministic, no AI, they fail loudly when an element is missing.

Every Maestro flow has a web counterpart here; where a flow can't apply literally on web, the
test checks the web version of the same thing.

| Test | Maestro flow | Notes |
|---|---|---|
| `01-tab-navigation.spec.ts` | 01 | Each top-level tab can be selected (`role=tab`, `selected`) |
| `02-detail-and-back.spec.ts` | 02 | "Inception" and "Breaking Bad" from search, back to Trending with the app's Back button |
| `03-account-dialog.spec.ts` | 03 | Signed out. Desktop width, so Account is a dialog closed with "Close" |
| `04-search.spec.ts` | 04 | Back from a result keeps the query and the results |
| `05-my-fav-tabs.spec.ts` | 05 | Signed out: the sign-in card. Signed in (`@signed-in`): all five tabs |
| `06-background-restore.spec.ts` | 06 | The tab is frozen and resumed (Chrome's background-tab lifecycle) with a detail screen open |
| `07-signed-in-favorites-watchlist.spec.ts` | 07 | `@signed-in`, writes and undoes: "Inception" (Movie). Favorite/Watchlist are checkboxes, so their state is asserted directly |
| `08-signed-in-tv-favorites-watchlist.spec.ts` | 08 | `@signed-in`, writes and undoes: "Breaking Bad" (TV) |
| `09-signed-in-lists.spec.ts` | 09 | `@signed-in`, writes and undoes: create a list, add "Inception" from Add to list, remove it, delete the list. Deletes its list if it fails |
| `10-signed-in-account.spec.ts` | 10 | `@signed-in`: the avatar is labelled with `TMDB_USERNAME`; Account shows "Log out" |
| `11-dynamic-color.spec.ts` | 11 | Wallpaper colours are Android 12+ only: on web, as on iOS, the row is absent |
| `12-release-reminder-hero.spec.ts` | 12 | `@signed-in`: an unreleased title's hero has Favorite, Watchlist, Add to list. Reminders are mobile only, so no "Remind me" on web |
| `13-signed-in-upcoming.spec.ts` | none (web only) | `@signed-in`, writes and undoes: watchlists "The Batman: Part II" (unreleased) and finds it under My Fav > Upcoming, which was always empty on web |
| `14-signed-in-detail-state-loading.spec.ts` | none (web only) | `@signed-in`, read-only: holds TMDB's `account_states` answer back and checks a title page offers no Favorite/Watchlist box until it arrives (they used to show unchecked meanwhile) |
| `mouse-drag-rows.spec.ts` | `mouse-drag-rows.sh` | GitHub #33: a mouse drag moves the cast row without opening the person, and Shift + wheel moves it too (adb can't send that) |

07-09 and 13 write to the real TMDB account like the Maestro flows: "Inception" and "Breaking Bad"
must be in neither Favorites nor Watchlist, "The Batman: Part II" not on the Watchlist, and there
must be no list named "Maestro test list". Like the Maestro flows, they check My Fav straight
after each change, without reloading the page.
If one fails - or times out - an `afterEach` undoes what it wrote: Playwright runs `afterEach`
(with its own time) even after a timeout, when the test's own `catch`/`finally` never runs.

## Setup (once)

```bash
cd web-e2e
npm install
npx playwright install chromium
```

## Run

```bash
cd web-e2e
npm test                                   # signed out; starts the dev server if none is running
WEB_URL=http://localhost:8081 npm test     # against a server already running on another port
npm run report                             # the HTML report of the last run
```

`webServer` in `playwright.config.ts` runs `./gradlew :composeApp:jsBrowserDevelopmentRun` when
nothing answers at `WEB_URL` (default `http://localhost:8080`) and stops it afterwards; a server
you started yourself is reused and left running. Webpack moves to the next free port when 8080 is
taken - use the port it prints.

### Signed in

Playwright can't do TMDB's login for you, so sign in once by hand and let it save the session:

```bash
npm run sign-in                               # opens a browser: My Fav -> Log in with TMDB -> approve
TMDB_USERNAME=<username> npm test             # now also runs the @signed-in tests
```

The session is saved to `.auth/tmdb.json` (gitignored - it is a live TMDB session; never commit
it). The session lives in the page's per-address storage, so the tests move it to whatever
`WEB_URL` you test on (`signedInState()` in `tests/app.ts`) - it works on 8080 and 8081 alike.
Re-run `npm run sign-in` when it expires. Without the file the signed-in tests are not run.

## How the web app is driven

Compose draws the page on one `<canvas>` but mirrors its semantics tree into hidden DOM nodes, so
elements are found by role and accessible name (`contentDescription` or text), like Maestro's
`tapOn` by text. Since Compose Multiplatform 1.13 the roles are real: `tab` (with `selected`),
`radio` (with `checked`), `checkbox`, `textbox`, `button`, `list`. Helpers in `tests/app.ts`:

- Clicks need `{ force: true }` (`tap()` does it): the canvas sits on top and intercepts pointer
  events, so Playwright's actionability check fails; forced, the click lands on the canvas at the
  node's centre, which is what Compose handles.
- Wait with `toBeAttached()`, not `toBeVisible()`: the mirrored nodes aren't "visible" to
  Playwright. Off-screen nodes are 0x0 at (0,0) - scroll with `page.mouse.wheel` over a visible
  node first.
- Type with `typeInto()`: it types at 40 ms per key and checks the field then holds exactly the
  text (full-speed typing once scrambled a field on web - KNOWN_BUGS.md). A filled field's text
  is its content, not its label.
- A tap that writes to TMDB goes through `tapAndAwaitTmdb()`, which waits for TMDB's answer. A
  reload or page close straight after a plain `tap()` cancels the request, and the change never
  reaches TMDB - it looks like an app bug but isn't.
- `tap()` waits for the node's position to settle first: after a scroll the mirrored node can
  trail for a moment, and a click then hits whatever is at the old position.
- Open a title's page with `openDetailAndAwaitState()` before reading or tapping its Favorite /
  Watchlist boxes: on web they appear only once TMDB's `account_states` answers (test 14).
- `tap()` clicks the middle of the part of a node that is on screen - a card half below the
  window's edge has its centre off screen.
- After switching My Fav tabs use `openAccountList()`: the old tab's items stay in the page until
  the new one loads, and clicking one of them throws on web (KNOWN_BUGS.md).
- Lazy rows and lists expose only the items on screen.

## Adding a test

Name it `NN-<feature>.spec.ts` after the Maestro flow it mirrors (or the next free number), add it
to the table above, and tag signed-in tests `@signed-in` in the title. A user-visible feature or a
defect fix that shows on web adds or extends a test here, the same way it does a Maestro flow.
