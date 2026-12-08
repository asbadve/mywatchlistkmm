# Journeys - on-device UI checks for the Android app

A journey is a plain-language UI test in the XML format defined by the `android-cli` skill
(`.agents/skills/android-cli/SKILL.md`, "Running journey tests"). An agent - or a person - performs
each `<action>` in order on a running app and verifies the ones that start with "Verify"/"Check".
They complement the Compose UI tests in `commonTest`: those test one composable with fakes,
journeys test the real app end to end (real navigation, real network, real back stack).

**Run them only when asked.** A journey is interpreted step by step by an AI agent, so every run
costs tokens. The default on-device check is the Maestro version of each journey in `maestro/` (no AI,
deterministic; see `maestro/README.md`). Journeys are for an explicitly requested run, typically after
Navigation 3 / lifecycle / adaptive upgrades, `App.kt` routing, back-stack or ScreenModel changes.

## Journeys

| File | Covers |
|---|---|
| `01-tab-navigation.xml` | Every bottom/rail tab opens; system back returns to the previously visited tab |
| `02-detail-and-back.xml` | Opening a movie and a TV show detail from Trending, and back to Trending |
| `03-account-dialog.xml` | The Account dialog opens from the avatar, shows its settings, and closes |
| `04-search.xml` | Search opens from the search box (incl. its icon), shows results, opens one, back |
| `05-my-fav-tabs.xml` | My Fav's tabs switch without crashing, signed in or not |
| `06-background-restore.xml` | An open detail screen survives going to the home screen and coming back |
| `07-signed-in-favorites-watchlist.xml` | Signed in: Account dialog shows the profile; favorite + watchlist a movie, see it in My Fav, undo both (writes to the TMDB account - use a test account) |

## How to run

1. Start an emulator or connect a device (`adb devices -l`; with more than one, pin it with
   `export ANDROID_SERIAL=<serial>`). A foldable/tablet-width emulator exercises the wide layouts.
2. Install the build under test and start it fresh (the journeys assume this starting point):
   ```bash
   ./gradlew :composeApp:installDebug
   adb shell am force-stop com.ajinkyabadve.kmmmywatchlist.androidApp
   adb shell am start -n com.ajinkyabadve.kmmmywatchlist.androidApp/com.ajinkyabadve.kmmmywatchlist.AppActivity
   ```
   If the privacy-policy consent screen appears, accept it first - it is not part of any journey.
   Until the carousel tap bug is fixed (a tap on a Trending card is swallowed while autoscroll is
   animating - found by the first run, 2026-11-29), turn "Autoscroll trending carousels" off in
   the Account dialog before the journeys and back on afterwards; otherwise "tap the first card"
   steps fail at random.
3. Ask the agent: "run the journeys in `journeys/`" (it follows the android-cli skill), or walk
   through the actions yourself.
4. Results go to `journeys/results/<yyyy-mm-dd>/<platform>/<journey>.md` (+ screenshots) in the
   format the android-cli skill defines, with an overall `<platform>/results.md` summary. **Save
   each `<journey>.md` and update `results.md` immediately after each journey finishes** so another
   model or session can pick up from where the run stopped. `journeys/results/` is gitignored -
   results describe one run on one device, not the project.

## Writing journeys

- One behaviour per journey; each `<action>` is a single UI interaction or a single check.
- Refer to on-screen text and content descriptions, never coordinates.
- Content changes daily (trending titles), so say "the first card in the Trending Movies row",
  not a title.
- Only UI interactions are allowed in `<action>`s (taps, typing, scrolling, system back/home,
  recents). Things like `adb shell cmd uimode night yes` or killing the process are not - put
  those checks in the run-app skill's manual steps instead.
- Don't name physical devices in journeys or results that get committed.
- A "Verify" step only inspects the current screen. If the thing to check can be below the fold
  (e.g. the Overview on a wide detail screen), add a "Scroll down until ... is visible" step first.

## Running them reliably (learned on the first run, 2026-11-29)

- `android layout --flat` returns windows, each with a `content` list - read elements from the
  `APPLICATION` window. Card titles are in `content-desc`, not `text`, so match on either.
- Skip elements with `off-screen: true` when checking what is visible - the dump also lists items
  scrolled out of view.
- On multi-display emulators (foldables) `android screen capture` (CLI 1.1.x) writes a corrupt PNG;
  use `adb shell screencap -p -d <display-id>` from the run-app skill. The unfolded inner screen
  was the first id listed by `adb shell dumpsys SurfaceFlinger --display-id`.
- Wait for the Trending rows to load before the first tap (poll the layout until the card titles
  appear), and check every computed tap coordinate is non-empty before tapping.
- Run in dark and light theme (`adb shell cmd uimode night yes|no`); a light spot check is enough
  when nothing visual changed.
