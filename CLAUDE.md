# MyWatchList - Compose Multiplatform (Android / iOS / desktop / js)

## Start of every dev session
1. If `IMMEDIATE_DEFECTS.md` has any entries, tell the user and offer to fix them before starting
   other work. Delete an entry (here or in `KNOWN_BUGS.md`) only once its fix is verified - by an
   automated test that covers the symptom, or a manual/Maestro check on the affected platform.
2. Summarise the open entries in `KNOWN_BUGS.md` (one line each, with rough size and anything
   blocked) and recommend what to pick up first.
3. Check for Android skill updates. Installed skills live in `~/.claude/skills/` (adaptive,
   android-cli, edge-to-edge, navigation-3, r8-analyzer), plus a project copy of android-cli in
   `.agents/skills/`. Compare the local catalogue's date (`~/.android/cli/skills/version`, file
   mtime) against https://github.com/android/skills/releases and list which installed skills
   changed, plus any new skills relevant to this app. Only report this - apply updates
   (`android update`, then `android skills update --all`) after the user says so. Note:
   `android skills list/update` hangs in Android Studio's shell tool; if it times out, read the
   files directly or ask the user to run it in a terminal.

## Mandatory conventions
Before writing or modifying Kotlin code, follow `.claude/skills/code-conventions/SKILL.md`:
- Catch/throw specific exception types only - never bare `Exception`.
- No magic strings: internal strings become `private const val`s; user-facing text goes in
  `composeApp/src/commonMain/composeResources/values/strings.xml` via `Res.string.*`.
- No wildcard imports - import every symbol explicitly.
- One data class per file, named after it - new ones from the start, and move them out of any
  existing file you touch. Models go in `features/<feature>/model/`, UI state stays next to its
  screen (§13).
- ViewModels (`*ScreenModel`) live in `features/<feature>/viewmodel/` - new ones from the start,
  existing ones moved when their file is touched (§14).
- Check the platform first: before building a mechanism, find out whether Compose/Material3/Kotlin
  already provides it, and read the parameters of APIs already being called - the thing you need is
  often an argument that was there all along. Look the API up online against the versions in
  `gradle/libs.versions.toml` rather than trusting recalled knowledge, which is usually older than
  the versions here. Custom code is allowed but must say in its KDoc what the platform equivalent
  was and why it did not fit.
- No deprecated APIs: check an API isn't deprecated in the versions here before using it, and grep
  the compile warnings for files you touched - a deprecation in your change is a defect (§12).

Before implementing any new feature, follow `.claude/skills/testing-conventions/SKILL.md`:
every new feature needs both a unit test (ScreenModel/repository logic) and a Compose UI JUnit
test (the composable's rendering and click-driven actions) - same tier as ktlint-clean, not
optional.

## Other project skills
- `.claude/skills/tmdb-api/SKILL.md` - how to look up TMDB endpoint schemas (OpenAPI) and
  ground-truth against the live API before adding/extending API models.
- `.claude/skills/run-app/SKILL.md` - how to run/screenshot each platform. Note: after code
  changes run tests + compile checks only; the user launches and verifies apps themselves.
- `.claude/skills/pr-screenshots/SKILL.md` - before/after screenshots for a visual PR, and how to
  host them without adding permanent weight to git. Read it *before* capturing: the order of
  operations is not recoverable if you rewrite history first.
- `.claude/skills/detail-screen-scroll-jank/SKILL.md` - Movie/TV detail screen scroll jank
  investigation, mostly resolved (root cause: measure in release, not debug - debug-build jank was
  a measurement artifact). Read before touching their scroll performance, or before trusting any
  on-device jank number in this repo - has the release-build benchmark setup and two documented
  dead ends so they aren't retried.
- `.claude/skills/release-process/SKILL.md` - how to cut a release: auto-versioning from git tags,
  Android keystore signing, real DB migrations, ProGuard/R8, and the Play Store listing (copy,
  privacy policy, required TMDB attribution). Read before tagging a release or touching signing/
  versioning in `composeApp/build.gradle.kts`.

## Verify
`./gradlew :composeApp:desktopTest` (tests; also `:composeApp:iosSimulatorArm64Test` on macOS - the
same tests on the iOS simulator, and `:composeApp:connectedDebugAndroidTest` with an emulator running -
the same tests on Android; see testing-conventions), `:composeApp:compileKotlinDesktop` +
`:composeApp:assembleDebug` (compile checks), and `:composeApp:ktlintCheck` (lint - must be
zero violations before finalizing; `ktlintFormat` auto-fixes most).

## Journey tests
Default on-device check is the **Maestro** flows in `maestro/`, run via `maestro/run.sh` (see
`maestro/README.md`). The AI-interpreted XML journeys in `journeys/*.xml` (see
`journeys/README.md`) cost tokens - run them **only when the user asks**.
Every user-visible feature adds or extends a flow in `maestro/` and commits it with the feature
(testing-conventions, item 3; `maestro/README.md` "Adding a flow"). So does every defect fix: a
flow reproducing the defect's steps, or an `adb` script in `maestro/` where Maestro can't produce
the input, e.g. a mouse (testing-conventions, item 4). Web isn't a Maestro target: its flows are
Playwright tests in `web-e2e/` (see `web-e2e/README.md`), added or extended under the same rules
when the feature or defect shows on web.
- **Save progress after every journey**: Write/update the result file for each journey
  (`journeys/results/<yyyy-mm-dd>/<platform>/<journey>.md` + screenshots, and update
  `<platform>/results.md` summary status) immediately as soon as that journey finishes — never batch
  all result writes until the end of the run. This lets the next model/session see exactly which
  journeys passed, failed, or remain and resume from the next incomplete journey without repeating work.

