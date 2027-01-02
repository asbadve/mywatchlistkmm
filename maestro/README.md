# Maestro flows - default on-device UI checks (Android and iOS)

Deterministic versions of the XML journeys in `journeys/`: no AI, no tokens, they fail loudly when
an element is missing. Use these by default; run the XML journeys only when asked.

| Flow | Journey | Notes |
|---|---|---|
| `01-tab-navigation.yaml` | 01 | |
| `02-detail-and-back.yaml` | 02 | Opens details via search ("Inception", "Breaking Bad"), not a Trending card - Trending changes daily and autoscrolls |
| `03-account-dialog.yaml` | 03 | Signed out only (signed in, the avatar is labelled with the username) |
| `04-search.yaml` | 04 | Taps the box, not its magnifier icon (the icon has no label) |
| `05-my-fav-tabs.yaml` | 05 | Signed out: the sign-in card. Signed in: all five tabs (Upcoming, Favorites, Watchlist, Lists, Collections) |
| `06-background-restore.yaml` | 06 | Home, then `launchApp` without stopping - brings the task back like Recents |
| `07-signed-in-favorites-watchlist.yaml` | 07 | Signed in: favorite + watchlist "Inception", check My Fav (Movie chip), undo both |
| `08-signed-in-tv-favorites-watchlist.yaml` | - | Signed in: the same for "Breaking Bad" (TV chip) |
| `09-signed-in-lists.yaml` | - | Signed in: create "Maestro test list", add "Inception" from its detail screen, remove it, delete the list |
| `10-signed-in-account.yaml` | - | Signed in: avatar shows the username, Account dialog shows "Log out" (not tapped) |
| `11-dynamic-color.yaml` | - | Signed in or out. Android 12+: "Use wallpaper colours" is off by default, toggles on and back off. iOS: the row is absent |
| `12-release-reminder-hero.yaml` | - | Signed in. GitHub #36: "Remind me" on an unreleased title ("The Batman: Part II", due 2028), then the caption and Favorite / Watchlist / Add to list are all on screen; removes the reminder |

03 is tagged `signed-out` (it taps the "Account" label, which becomes the username once signed
in); 07-10 and 12 are tagged `signed-in`. 07-10 write to the real TMDB
account and undo their own changes - use a test account in which "Inception" and "Breaking Bad"
are in neither Favorites nor Watchlist and there is no list named "Maestro test list". A failed
run can leave something behind; check those three before re-running.

`subflows/` holds shared steps (fresh launch + privacy consent, open a search result, the
favorite/watchlist round trip). `dismiss-notification-prompt.yaml` answers "Not now" to the
notification opt-in dialog that favoriting a TV show (or person/collection) shows until it has
been answered once on that install - call it after any step that can trigger it.

## Adding a flow

Every user-visible feature adds a flow here, or extends the one that already covers its screen,
and so does every defect fix - a flow that repeats the steps that triggered the bug and asserts
it is gone (see `.claude/skills/testing-conventions/SKILL.md`, items 3 and 4). Flows are kept in the repo, never only in a
scratch folder.
- Name it `NN-<feature>.yaml` with the next free number, add it to `config.yaml`'s `flowsOrder`
  and to the table above.
- Start with `runFlow: subflows/launch-fresh.yaml`; use `appId: ${APP_ID}`, never a hard-coded id.
- Tag `signed-in` if it needs a TMDB account, `signed-out` if it only works without one. A flow
  that writes to the account must undo its own changes.
- Select by visible text or content description; nothing that changes daily (Trending, dates).
- If the layout differs between phone and tablet, branch on `${WINDOW}` (see "Phone vs tablet");
  if a step differs on iOS, use the platform subflows (`go-back`, `hide-keyboard`).
- Run it on Android and iOS before calling the feature done.

## Run

Always through `run.sh`. It picks the platform from `--device` (an iOS simulator UDID means iOS,
anything else Android), passes the matching `APP_ID`, and reads the app window's current width to
pass `WINDOW=compact|medium|expanded` (the app's own breakpoints, `core/WindowSize.kt`). Flows
that need `WINDOW` fail fast without it.

Desktop and web are not Maestro targets - Maestro can't drive the desktop (JVM) window or the
JS build. Web has its own copy of these flows in `web-e2e/` (Playwright); see the run-app skill
for Appium (desktop).

```bash
export PATH="$PATH":"$HOME/.maestro/bin"
./gradlew :composeApp:installDebug
maestro/run.sh --exclude-tags signed-in maestro/        # signed out: 01-06
maestro/run.sh --exclude-tags signed-out -e TMDB_USERNAME=<username> maestro/   # signed in: all but 03
maestro/run.sh --device emulator-5556 maestro/01-tab-navigation.yaml   # one flow, one device

# iOS: build and install on a booted simulator first (run-app skill, "iOS Simulator")
maestro/run.sh --device <simulator UDID> --exclude-tags signed-in maestro/
```

## Mouse input (adb, Android only)

Maestro has no mouse commands, so `mouse-drag-rows.sh` checks GitHub issue #33 (a mouse couldn't
scroll horizontal rows) with a real mouse drag sent through `adb shell input mouse`. It uses
Maestro only to reach each screen (`mouse/*.yaml`) and to read where things are:
- Inception's cast row moves when dragged, and the drag doesn't open the person's page.
- Trending's Latest Trailers choice buttons move when dragged (skipped when they all fit).

It can't check Shift + wheel (adb can't hold Shift during a wheel turn) or run on iOS (simulators
take no mouse input); `MouseHorizontalScrollUiTest` and `MousePageFlipUiTest` cover those. Not part
of `maestro test maestro/`: run it on its own, signed in or out.

```bash
maestro/mouse-drag-rows.sh --device emulator-5554
```

## Backup and restore (adb, Android only)

Maestro can't run an OS backup or reinstall the app, so `backup-restore.sh` checks checklist item
15's 3a and 3b with `bmgr`'s device-to-device test mode and reads the app's files with `run-as` (debug
build, signed in to TMDB):
- After a launch, the session is in its own `watchlist_auth.xml`, not `watchlist_settings.xml`, and
  was backed up into a Restore Credentials key.
- After a backup, uninstall and restoring reinstall, settings and the database are back and
  `watchlist_auth.xml` is not.
- The next launch signs in from the restore key. On a single device this is reported as a warning:
  `bmgr` doesn't carry Play services' restore keys, so check that part with Android Studio's Backup
  App Data / Restore App Data instead.

It uninstalls the app, so it asks for `--yes` (sign-in survives only through the restore key):

```bash
maestro/backup-restore.sh --yes --device emulator-5554
```

## QR scan (camera, Android emulator only)

`camera/transfer-qr-scan.yaml` opens Settings > Backup & restore > Receive from another device and
expects the camera to read `camera/not-a-transfer-code.png` - the app then says it "isn't a
MyWatchList transfer code", which proves the scan path works (checklist item 30). It needs the
emulator's back camera to show that image, so it isn't part of `maestro test maestro/`:

```bash
emulator -avd Small_Phone -camera-back "imagefile:$PWD/maestro/camera/not-a-transfer-code.png"
maestro test -e APP_ID=com.ajinkyabadve.kmmmywatchlist.androidApp \
  -e TMDB_USERNAME=<username> maestro/camera/transfer-qr-scan.yaml
```

Run it on an R8 release build (`assembleRelease`) when the scanner or ML Kit changes: R8 problems
in ML Kit only show there. A `MlKitException: Internal error` in logcat during the scan is
QRKit's, not the app's - it shows with both the bundled and the Play services model (2027-01-02).

## Screenshots in light and dark

`screenshots.sh` runs `tours/theme-tour.yaml` (Trending, Movies, My Fav, a movie page and past its
hero, a person page, Search, a TV page, Settings) once in the light theme and once in dark, then restores the device's own theme. It is a
review aid for visual changes, not a test, so it sits outside the top level and `maestro test
maestro/` skips it. Screenshots go to `build/maestro-screenshots/<platform>/`, named
`<theme>-NN-<screen>.png`.

```bash
maestro/screenshots.sh --device emulator-5554 -e TMDB_USERNAME=<username>   # Android
maestro/screenshots.sh --device <simulator UDID> -e TMDB_USERNAME=<username>  # iOS
```

Leave out `TMDB_USERNAME` when signed out. Add a screen by adding a step and a `takeScreenshot` to
the tour.

## Android vs iOS

- **Back**: `subflows/go-back.yaml` - system back on Android; on iOS, which has none, the app's
  own "Back" button, scrolling up first because detail screens collapse their top bar on scroll.
- **Android-only steps**, skipped on iOS: system back returning to the previous tab (01) and
  closing the Account screen with system back (03).
- **Keyboard**: `subflows/hide-keyboard.yaml` closes it on Android only. Maestro can't dismiss a
  Compose text field's keyboard on iOS ("no standard dismiss action"); the flows don't need to.

## Phone vs tablet

One set of flows for every screen size; they branch on `WINDOW` only where the app's layout
really differs. Everything else matches by text, so it works at any size, and scrolls
(`scrollUntilVisible`) rather than assuming something is on screen.

| Difference (App.kt) | compact (phone, < 600dp) | medium (600-839dp) | expanded (>= 840dp) | Checked in |
|---|---|---|---|---|
| Top-level navigation | short bottom bar | side rail; short bar with side-by-side items if the window is short or tabletop - not checked | side rail | `subflows/assert-navigation-layout.yaml` (01) |
| Account screen | full screen, "Back" arrow | dialog, "Close" | dialog, "Close" | `subflows/assert-account-presentation.yaml`, `close-account-screen.yaml` (03, 10) |
| Detail screens | one column | 50/50 split inside the screen | 50/50 split | not asserted; flows scroll to "Overview", which is below the fold on wide layouts |

To add a layout-specific check: put it in a subflow that starts with `require-window.yaml` and
branches with `runFlow: when: true: ${WINDOW == '...'}`. Use `below` to tell stacked from
side-by-side - `rightOf` is loose (it matches anything whose left edge is further right).
`run.sh` reads the width once: re-run it after folding/unfolding or rotating.

Flows keep app data (`clearState: false`), so the login state on the device decides which
branch 05 takes. Flow 03 expects to be signed out, flow 07 signed in with a test account in which
"Inception" is in neither Favorites nor Watchlist. Android only for now: on iOS the same flows
need `--udid` and an iOS `appId`, and `back` has no iOS equivalent.

## Pitfalls (from the first run, 2026-12-08)

- A tab's `selected` state is on the rail/bar item two levels above its label: match
  `selected: true` + `containsDescendants: [text: ...]`, not `text` + `selected`.
- On wide layouts the detail screen's "Overview" is below the fold - `scrollUntilVisible` it
  rather than `extendedWaitUntil`, and don't assert the title afterwards (it has scrolled off).
- A real account's Favorites/Watchlist/Lists are long and new items don't land on the first
  screen: check presence with `scrollUntilVisible`, absence with `subflows/assert-not-in-list.yaml`
  (checks every screen while scrolling down) - a plain `assertNotVisible` only sees one screen.
- Add-to-list dialog: tap the row's button with `rightOf: <list name>` (the nearest match wins).
  `below:` can hit the next row's button, and no selector can assert "this row's button is gone".
- Debug builds put a long block of debug rows above "Log out" - give that scroll a long timeout.

Last runs, 2026-12-08 (Kotlin 2.4.21 build):
- Android, phone-size emulator (360dp, compact), signed in: 9/9 (all but 03).
- iOS, iPhone 15 Pro Max simulator, iOS 17.2 (430pt, compact), signed out: 01-06, including
  03's compact branch (Account full screen, closed with "Back").
- Earlier the same day on Kotlin 2.3: Android foldable emulator unfolded (852dp, expanded),
  signed out: 01-06.

Not yet run: medium width; iOS expanded (an iPad simulator); the signed-in flows on iOS.
