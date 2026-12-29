# Known bugs

Reproducible defects with a known symptom, tracked here so they survive across sessions.
Engineering/ops work-in-progress lives in the (untracked) `TASKS.md`; product ideas live in
`future_features_checklist.md`, and features that already shipped are archived in
`shipped_features.md`.

Defects to fix first, before any other work, live in `IMMEDIATE_DEFECTS.md`.

Each entry: what you see, where it is, what has been ruled out, and the next concrete step.

---

## Keyboard reopens when going back from a detail screen to search results (Android)
**What you see:** search for a title, open a result, press system back: the search results come
back with the search field focused and the on-screen keyboard open again. The next back only
closes the keyboard, so leaving search takes three backs instead of two. Most apps keep the
keyboard closed when you return to results you were already browsing.
Found 2026-12-08 by the Maestro flows, on the Android emulator (unfolded foldable, expanded
width); the flows work around it with `hideKeyboard` (see `maestro/README.md`).
**Not yet checked:** iOS, desktop and web, and whether it happens on compact width too.
**Next step:** find where the search screen requests focus for its field (likely a
`FocusRequester` in a `LaunchedEffect` that re-runs when the screen re-enters composition) and
request it only on first entry. Then remove the `hideKeyboard` workaround from flows 02, 04, 06
and the favorite/watchlist subflow, and add a UI test that returning to the results doesn't
refocus the field.

## Favorites grid blank for ~10s after returning from an offline toggle (emulator only so far)
**What you see:** offline, favorite a title on its detail page, then go back to My Fav >
Favorites: the grid was blank with a spinner for about 10 seconds before the saved titles came back.
Seen once, 2026-11-12, on the Android emulator (Pixel 10 Pro Fold AVD).
**Not reproduced on hardware:** on a physical Android device, the same steps - a favorite and a
watchlist toggle, each followed by going back - brought the grid back in ~30ms both times (temporary
`loadState` logging: source Loading -> NotLoading with 31 items). The emulator was badly loaded at the
time (17s on the splash screen right after), so this is most likely emulator slowness.
**Fixed alongside:** the logging showed the combined `refresh` reads NotLoading for a frame while the
local read is still running, which could flash "No favorites yet"; `accountMediaGridContent` now
waits for both the source and mediator refresh.
**Next step:** close this if it doesn't reappear on a real device; if it does, log
`loadState.source`/`loadState.mediator` again around the return to the grid.

## Android tests — 4 region-picker UI tests are skipped (Compose test-framework race)
**What you see:** on an Android device/emulator, 4 of the 5 `RegionPickerDialogUiTest` tests report
"skipped": the three that type into the dialog, plus the tap-a-region test, which hit the same race
on the slower CI emulator (2026-10-25, PR #23). They still run on desktop and iOS.
**Where:** interacting with a dialog intermittently crashes the test process with
`IllegalArgumentException: performMeasureAndLayout called during measure layout` - the test
thread measures while the main thread lays out the dialog window. Not app code:
https://issuetracker.google.com/issues/325299275. Skipped with `skipOnAndroid(...)`.
**Next step:** when androidx Compose UI ships a fix (or this project's version moves past it),
remove the `skipOnAndroid` calls and rerun `connectedDebugAndroidTest` a few times.

## Web: My Fav > Upcoming is always empty
**What you see:** on web, My Fav > Upcoming says nothing is upcoming, whatever is in Favorites
and Watchlist.
**Cause:** the web tracked-media repository (`NetworkOnlyTrackedMediaRepositoryImpl`, no local
table) returned empty lists from `observeUpcoming`/`observeTrackedTvShows` and did nothing in
`refreshAll`.
**Next step:** a fix is on branch `fix/myfav-upcoming-web` (an in-memory network copy,
`NetworkTrackedMediaMirror`, with unit + UI tests) - check it in a browser, then add a
`web-e2e/` test for it with the PR.

## Web: Add to list dialog never shows the account's lists
**What you see:** on web, a movie's detail page > Add to list says "You have no custom lists
yet." even when My Fav > Lists shows several - so nothing can be added to a list from a detail
page. Found 2026-12-28 by `web-e2e/tests/09-signed-in-lists.spec.ts` (marked expected-to-fail).
**Cause:** `AddToListDialog` reads `observeLists()` from its own `CustomListRepositoryImpl()`,
while the sync that fills it (`ListsScreenModel.ensureAllListsAreSynced`) runs on the screen
model's own instance. On SQLite platforms both read one database; on web
(`NetworkOnlyCustomListRepositoryImpl`) each instance keeps its own in-memory lists, so the
dialog's copy is never filled.
**Next step:** share one web repository instance (or one in-memory store) between them; then
remove `test.fail` from test 09.

## Web: My Fav lists don't update after a change until the page reloads
**What you see:** on web, after removing a title from Favorites/Watchlist, creating a list or
deleting one, My Fav still shows the old contents; a page reload shows the change. (Phones and
desktop update at once.) Found 2026-12-28 by `web-e2e` tests 07-09, which reload where Maestro
checks straight away.
**Cause (likely):** the web lists are network-only `Pager`s (`NetworkPagingSource`) that nothing
invalidates after a change - `markPendingDelete`/`upsertListLocally` etc. are no-ops or update an
in-memory copy the pager doesn't read. Within one browser session even a reload sometimes still
showed a deleted list while a fresh browser didn't, so the browser's HTTP cache of TMDB
responses may also be involved.
**Next step:** invalidate the web paging source after each change (and check the response
cache headers); then remove the reloads from `web-e2e/tests/favorite-watchlist.ts` and 09.

## Web: "This node does not have an owner" when clicking right after switching My Fav tabs
**What you see:** on web, scroll My Fav > Favorites, switch to Watchlist and click a card
straight away: the app throws `IllegalStateException: This node does not have an owner`
(compose-ui `requireOwner`, from a DOM event handler) - the dev build shows an error overlay.
Waiting until the new list has loaded avoids it. Found 2026-12-28 by `web-e2e` test 07: until
the new tab loads, the old tab's items are still in the page, and the click hit one of them.
**Not yet checked:** whether a person clicking (rather than Playwright) can trigger it, and
what a release build does with the exception.
**Next step:** reproduce by hand in the browser; if it reproduces, check whether it's a Compose
Multiplatform bug (a click on a node being disposed) and report it upstream.
`web-e2e`'s `openAccountList` waits for the list to load to stay clear of it.

## Web: fast typing can scramble text in the New list name field
**What you see:** typing "Maestro test list" at full speed (Playwright, no delay between keys)
into My Fav > Lists > New list > Name once produced "Mest liststro tea" - characters landed out
of order. Seen once in several runs on 2026-12-28; typing at 40 ms per key has been fine.
**Next step:** try fast typing and pasting by hand; if it reproduces, look at how the dialog's
text field state is updated on web. `web-e2e`'s `typeInto` types slower and checks the result.

## Web: un-favoriting from a detail page once didn't reach TMDB
**What you see:** in one `web-e2e` run (2026-12-28, test 08), Breaking Bad's Favorite checkbox
showed unchecked after a tap, but TMDB still had it favorited (a fresh browser listed it, and
its detail page showed Favorite on). The detail page had been opened from My Fav > Watchlist.
Not seen in the next five runs, which un-favorite from a page opened through search.
**Next step:** check whether a failed favorite/watchlist request on web reverts the checkbox
or reports the error; try un-favoriting by hand from a title opened in My Fav.
