# Future Features Checklist (Based on TMDB OpenAPI Spec)

This document contains a checklist of high-priority features that can be implemented next, based on the endpoints defined in the TMDB OpenAPI Specification.

---

## Already shipped

The items below shipped and moved to [`shipped_features.md`](shipped_features.md) - kept in full, because the *why*
behind them (poller design, region resolution, the splash-icon and scroll-jank dead ends) is
what stops the same ground being re-covered. This file holds only what is still open.

| Feature | Status |
|---|---|
| [2. Local SQLite Database for Favorites/Watchlist (Local Notification Data Source)](shipped_features.md#2-local-sqlite-database-for-favoriteswatchlist-local-notification-data-source--done) | DONE |
| [3. Local Notifications (Returning Series, Favorite Actors, Favorite Collections)](shipped_features.md#3-local-notifications-returning-series-favorite-actors-favorite-collections) | DONE |
| [4. Adopt Material 3 Expressive](shipped_features.md#4-adopt-material-3-expressive--on-hold-waiting-on-compose-multiplatform-researched-2026-08-18) | ON HOLD |
| [5. Integrated Search Feature](shipped_features.md#5-integrated-search-feature--done-2026-08-04) | DONE |
| [6. Account Favorites & Watchlist (Replacing "My Fav" Placeholder)](shipped_features.md#6-account-favorites--watchlist-replacing-my-fav-placeholder--done-2026-08-16) | DONE |
| [7. Media Detailed Views (Movies & TV Shows)](shipped_features.md#7-media-detailed-views-movies--tv-shows--done-2026-08-16) | DONE |
| [8. Genre-based Discovery Screen](shipped_features.md#8-genre-based-discovery-screen--done-2026-08-18) | DONE |
| [9. TMDB User Authentication / Login](shipped_features.md#9-tmdb-user-authentication--login--done-2026-08-15) | DONE |
| [10. Restricted Mode Setting (Adult Content Toggle)](shipped_features.md#10-restricted-mode-setting-adult-content-toggle--done-2026-08-17) | DONE |
| [11. Region Selector Driving OTT Availability](shipped_features.md#11-region-selector-driving-ott-availability--done-2026-08-17) | DONE |
| [12. Animated Splash Screen](shipped_features.md#12-animated-splash-screen--done-2026-08-27) | DONE |
| [13. Small Increments (Quick Wins)](shipped_features.md#13-small-increments-quick-wins) | DONE |
| [14. Autoscroll the Trending Media Carousels](shipped_features.md#14-autoscroll-the-trending-media-carousels--done-2026-09-27) | DONE |
| [15. Upcoming Releases List for Favorites & Watchlist](shipped_features.md#15-upcoming-releases-list-for-favorites--watchlist-movies--episodes-date-sorted--done-2026-09-28) | DONE |
| [16. Release-Date Reminders for Unreleased Titles](shipped_features.md#16-release-date-reminders-for-unreleased-titles-remind-me-cta--day-before--release-day-alerts--done-2026-10-04) | DONE |
| [17. Remove Existing Deprecated API Usages](shipped_features.md#17-remove-existing-deprecated-api-usages--done-2026-10-17) | DONE |
| [18. Settings Toggle to Turn Off Trending Carousel Autoscroll](shipped_features.md#18-settings-toggle-to-turn-off-trending-carousel-autoscroll--done-2026-11-11) | DONE |
| [19. Offline-first Favorites/Watchlist with "not synced" markers](shipped_features.md#19-offline-first-favoriteswatchlist-with-not-synced-markers--done-2026-11-12) | DONE |

**Still open inside those shipped items** - the only unchecked boxes left in the archive, listed
here so they are not lost behind the "DONE" markers above:

- [ ] Desktop notification banners do not deep-link ([item 3a](shipped_features.md#3a-returning-series---newupcoming-episode--done-2026-08-26)) -
  an AWT `TrayIcon` limitation, not this app's bug.
- [ ] Replace `java.awt.TrayIcon` with ComposeNativeTray ([item 3a](shipped_features.md#3a-returning-series---newupcoming-episode--done-2026-08-26)) -
  would fix the above *and* unlock desktop notification poster images.
- [ ] Optional cross-device sync for favorited people ([item 3b](shipped_features.md#3b-favorite-actorperson---new-credit-announced--done-2026-08-26)) -
  needs this app's own backend; deferred as a separate pass.

---

## 1. Secure the TMDB API Key via a Server-Side Proxy
**Goal**: Stop shipping the real TMDB API key inside the client at all. GitHub Actions Secrets
only keep it out of *CI logs* - it's still a plain string constant embedded in every shipped
binary (Android/desktop/iOS/JS), trivially extractable regardless of ProGuard obfuscation
(obfuscation renames code, it doesn't hide string constants). For an actual secret, the only real
fix is to keep the key server-side and proxy the call. With Firebase specifically:
- **Cloud Functions for Firebase** (or Cloud Run) — write a callable/HTTPS function that holds the
  real key as an environment variable/secret (Google Secret Manager), and the app calls that
  function instead of the third-party API directly. The function does the actual TMDB API call
  server-side.
- **App Check** — pair this with Cloud Functions to verify requests are genuinely coming from
  this app (not a scraped/tampered client or a bot hitting the proxy endpoint directly), closing
  the gap that Cloud Functions alone would leave open.

### Gateway options (pick one — the client-side work is identical either way)
The app only needs a base URL swap plus dropping the `api_key` parameter, so the hosting choice is
reversible. Compared on what actually differs for this app: cold-start latency on a
poster-grid-heavy UI, whether the platform can attest the caller, and cost at hobby volume.

| Option | Secret storage | Caller attestation | Notes |
|---|---|---|---|
| **Firebase Cloud Functions + App Check** | Google Secret Manager | Play Integrity (Android), DeviceCheck/App Attest (iOS), reCAPTCHA (web) | Best attestation story of the lot and the only one with first-party App Check. Cold starts are the worst here; needs the Blaze plan. |
| **Cloudflare Workers** | Worker secrets (`wrangler secret put`) | None built in — needs a self-issued token or Turnstile | Effectively no cold start and a generous free tier; also gives edge caching of TMDB responses, which this app would benefit from. No first-party mobile attestation. |
| **Supabase Edge Functions** | Supabase secrets / Vault | Supabase Auth JWT (needs a user or anon session) | Worth it only if TMDB user login (item 9) lands and its auth is wanted anyway; otherwise it's a lot of platform for one proxy. |
| **AWS API Gateway + Lambda** | Secrets Manager / Parameter Store | API Gateway usage plans, WAF, Cognito | The most configurable and the most YAML. Sensible only if there's already AWS in the picture. |
| **Self-hosted reverse proxy** (Caddy/nginx/Ktor) | Env file on the host | Whatever is built by hand | Cheapest at scale, but now there's a server to patch, monitor and keep online. |

Regardless of gateway, the proxy should also **rate-limit per caller and cache TMDB responses** —
otherwise the key stops leaking but the endpoint itself becomes the abusable resource, and TMDB's
rate limit applies to the proxy's key for every user at once. Note that no gateway makes the
endpoint fully private: without attestation anyone who extracts the proxy URL can call it, so the
threat model shifts from "key stolen forever" to "endpoint abusable, revocable, rate-limited".

### Implementation Checklist:
- [ ] **Server-side**:
  - Set up a Firebase project (or reuse an existing one) and enable Cloud Functions.
  - Write a callable/HTTPS function per TMDB endpoint family (or one generic pass-through
    function) that reads the real key from Google Secret Manager and forwards the request to
    TMDB, returning the response as-is.
  - Store the real TMDB key only in Secret Manager / the function's environment - never in the
    repo, never in the client.
- [ ] **App Check**:
  - Enable Firebase App Check for the project and configure the appropriate attestation provider
    per platform (Play Integrity for Android, DeviceCheck/App Attest for iOS, reCAPTCHA for web).
  - Require a valid App Check token on every call to the proxy function; reject requests without
    one.
- [ ] **Client**:
  - Replace direct TMDB network calls in the repositories with calls to the new proxy function
    (same request/response shapes where possible, to minimize changes elsewhere).
  - Remove `TMDB_API_KEY`/`MY_WATCH_LIST_TMDB_API_KEY` from the client build entirely once the
    proxy is live end-to-end (build.gradle.kts `buildConfigField`, GitHub Actions secret, local
    `~/.gradle/gradle.properties`).

---

## 14. AI-Powered "For You" Recommendations (Taste Profile from Favorites / Watchlist / Lists)
**Goal**: Generate personalized recommendations from what the user has *already curated in this
app* (their TMDB favorites, their watchlist, their favorited people, and the custom lists they
have built), instead of the per-title "more like this" TMDB already returns. TMDB's
`/3/movie/{id}/recommendations` and `/similar` are item-to-item: they answer "what is like *this
one* title" (already shipped, see movies' `RecommendationsSection.kt` and TV's
`TvRecommendationsSection.kt` on the detail screens). Nothing in the app currently answers "given
*everything* this user tracks, what should they watch next, and why" - which is the
recommendation users actually want on the home screen, and the one that can explain itself
("because you favorited three Denis Villeneuve films and have two slow sci-fi shows on your
watchlist").

### What this can build on (already in the app - no new data collection needed)
- `TrackedMediaRepository` (`features/account/repository/`) - the local SQLite `trackedMedia` table
  mirroring TMDB favorites *and* watchlist for the signed-in account, with `category`
  (`favorite`/`watchlist`) and media type already separated. This is the primary taste signal and
  it is readable offline, without re-hitting `/3/account/{account_id}/favorite/*` per request.
- `FavoritePersonRepository` (`features/person/repository/`) - the local-only `favoritePerson`
  table (TMDB has no account-level favorite API for people). Directors/actors the user follows are
  a strong, cheap taste signal.
- `CustomListRepository` / `ListsRepository` (`features/account/repository/`) - the user's TMDB
  custom lists (`customList`/`customListItem` tables). A hand-curated list is a *stronger* signal
  than a favorite, because the user chose both the members and the theme; the list *name*
  ("Comfort rewatches", "Heist movies") is itself usable as prompt context.
- `movieDetailCache` / `tvDetailCache` (`MyDatabase.sq`) - genres, keywords, cast/crew and
  overviews for titles the user has already opened, so building a taste profile does not require a
  fresh detail fetch per tracked item.
- The favorited-collection concept sketched in
  [item 3c](shipped_features.md#3c-new-movie-added-to-a-favorited-collection--done) - if that ships, followed franchises
  become another input (and a useful negative signal: don't recommend a franchise entry the user
  already tracks).

### Relevant OAS endpoints (for grounding + hydration, not for the ranking itself)
- `GET /3/search/movie`, `GET /3/search/tv` - resolve a model-proposed title (+ year) back to a
  real TMDB id. **Required**: an LLM must never be the source of a title that then gets rendered
  as if it came from TMDB.
- `GET /3/movie/{movie_id}` / `GET /3/tv/{series_id}` - hydrate a resolved id into the same
  `Movie`/`Tv` model the existing cards render, so recommendations reuse `MovieCard`/`MediaListRow`
  with no new UI model.
- `GET /3/discover/movie` / `GET /3/discover/tv` (already called by the genre-discovery screen,
  [item 8](shipped_features.md#8-genre-based-discovery-screen--done-2026-08-18)) - `with_genres`,
  `with_keywords`, `with_cast`, `with_crew`, `without_watch_providers`,
  `primary_release_date.gte`. The non-AI baseline *and* the candidate generator for the
  retrieval-then-rerank shape below.
- `GET /3/movie/{movie_id}/recommendations` & `/similar` (and the TV equivalents) - the other
  candidate source: seeds taken from the user's own favorites, pooled and de-duplicated.

### Architecture decision to make first: where does the model call happen?
Calling a hosted LLM from the client has exactly the API-key problem
[item 1](#1-secure-the-tmdb-api-key-via-a-server-side-proxy) already documents for the TMDB key -
except worse, because an LLM key is metered and directly billable to whoever extracts it from the
binary. **This feature should not ship before item 1's gateway exists**; the recommendation call
becomes a second route on that same Cloud Function / PocketBase / Cloud Run instance, and the app
ships no LLM credential at all.

Two shapes, in increasing cost/complexity - **start at the first**:
- [ ] **A. Retrieval, then LLM rerank + explain (recommended)**. The client (or the gateway)
  builds a candidate pool of ~50-100 titles from `/discover` + per-favorite `/recommendations`,
  filters out anything already in `trackedMedia`, and sends the model only a compact taste profile
  plus the candidate list (id + title + year + genres + a one-line overview). The model returns a
  ranked subset with a one-sentence reason each. Every returned id is validated against the
  candidate pool it was given, so a hallucinated title is structurally impossible and no extra
  TMDB lookup is needed. Cheap, fast, and degrades to "just show the candidate pool unranked" when
  the model call fails.
- [ ] **B. Free-form generation, then resolve**. The model proposes titles from its own knowledge;
  each is resolved via `/3/search/*`. More adventurous suggestions (it can reach titles TMDB's
  graph won't surface), but every result needs a search round-trip, unresolvable titles have to be
  dropped silently, and the model's training cutoff makes it weak exactly where users care most -
  new releases. Only worth attempting once A works and its recommendations feel too safe.

### Model / provider choice
- Provider: any hosted LLM behind the gateway; Anthropic's Claude API is the obvious fit given
  this repo's tooling. Cost as of 2026-09 runs roughly $1/$5 per million input/output tokens at
  the Haiku tier, $2/$10 at the Sonnet tier and $5/$25 at the Opus tier - verify against the
  provider's current pricing page before wiring billing, and look the request shape up against
  live API docs at implementation time rather than trusting recalled shapes (the same rule this
  repo already applies to TMDB and to Compose APIs - LLM API surfaces churn faster than either).
- Shape A's prompt is small (a taste profile plus ~100 one-line candidates, well under 10k input
  tokens), so the **cheapest tier is the right starting point** - reranking a supplied list is not
  a reasoning-heavy task. Measure quality before paying for a larger model.
- [ ] Use **structured outputs** (a schema of `{tmdbId, mediaType, reason}` objects) rather than
  parsing prose - the response goes straight into a `kotlinx.serialization` model, and a
  schema-invalid response becomes a typed failure instead of a regex.
- [ ] Prompt-cache the stable prefix (system prompt + instructions); keep the volatile part (taste
  profile + candidates) last, so repeat calls for the same user are cheap.

### Taste profile: what actually gets sent
Send an aggregated *profile*, not a raw dump of every tracked title - it is smaller, cheaper, and
sends far less about the user off-device:
- [ ] Top genres by frequency across favorites + lists, top favorited people (with their
  department, so "director" outranks "supporting actor"), most common keywords from the cached
  detail rows, decade distribution, and the user's average runtime.
- [ ] Weight favorites and custom-list members above watchlist items - a watchlist entry is an
  intention, a favorite is a verdict.
- [ ] Include custom-list *names* as themes, capped in count and length.
- [ ] Send the excluded-id set (everything in `trackedMedia`) as ids only, so the model never
  re-suggests something the user already tracks.
- [ ] Explicitly **not** sent: account id, session id, email, region, or anything from
  `AccountRepository` beyond the aggregate above.

### Implementation Checklist
- [ ] **Gateway route** (blocked on item 1): `POST /recommendations` holding the LLM key
  server-side, with the same App Check / attestation posture as the TMDB proxy route. Rate-limit
  per account - this is the one route in the app where a loop costs real money.
- [ ] **Data Layer**: `RecommendationRepository` /`RecommendationRepositoryImpl`
  (`features/recommendations/repository/`) - builds the taste profile from the repositories listed
  above, assembles the candidate pool, calls the gateway through the existing `TmdbClient`-style
  Ktor setup (its own client instance; different base URL and no `api_key` parameter), hydrates
  results, and caches the ranked output in a new `recommendationCache` table
  (`MyDatabase.sq`) keyed by account with a generated-at timestamp.
- [ ] **Refresh policy**: regenerate at most once a day, and on an explicit pull-to-refresh; also
  invalidate when the tracked set changes materially (a favorite added/removed), since a
  recommendation row that ignores a title the user just favorited reads as broken. Never call on
  every screen open.
- [ ] **Business Logic**: `RecommendationsScreenModel` - loading/success/empty/error states; an
  explicit **cold-start** state for a user with too few tracked items (say, under five) that
  shows trending instead of an empty shelf, and an explicit **signed-out** state (this feature
  needs an account, like
  [item 6](shipped_features.md#6-account-favorites--watchlist-replacing-my-fav-placeholder--done-2026-08-16)).
- [ ] **Failure handling**: a failed or slow model call must degrade to the unranked candidate pool,
  not to an error screen - the row still has real TMDB titles in it either way. Specific exception
  types only (per `.claude/skills/code-conventions/SKILL.md`) - no bare `Exception` around the
  gateway call.
- [ ] **UI Presentation**: a "For You" row on the home screen (reusing `MediaListRow`/`MovieCard`),
  each card carrying the model's one-line reason underneath, plus a "why this?" affordance showing
  the profile that produced it. A dedicated full-screen list behind "See all". All user-facing
  strings via `Res.string.*` in `composeResources/values/strings.xml`.
- [ ] **Transparency**: label the row as AI-generated, and keep a settings toggle
  (`AccountScreen`, alongside "Region" and restricted mode) that turns the feature off entirely -
  off means no profile is ever built or sent.
- [ ] **Tests** (both tiers required, per `.claude/skills/testing-conventions/SKILL.md`):
  - Unit: taste-profile aggregation (weighting, exclusion set, cold-start threshold), candidate
    filtering, the id-validation step that drops any model-returned id not in the candidate
    pool, and the degrade-to-unranked path on a gateway failure. The model call itself is
    stubbed - the tests must never hit a paid API.
  - Compose UI: the "For You" row renders titles + reasons, the cold-start and signed-out states
    render their fallbacks, and a card click navigates to the detail screen.
- [ ] **Verify**: `./gradlew :composeApp:desktopTest`, `:composeApp:compileKotlinDesktop`,
  `:composeApp:assembleDebug`, `:composeApp:ktlintCheck`.

### Deliberately out of scope here
- On-device / offline models. Nothing in the KMM ecosystem gives one runtime across Android, iOS,
  desktop *and* JS today, and the quality gap at phone-sized model scale isn't worth four
  platform-specific integrations for a "what should I watch" row.
- Training or fine-tuning anything on user data. The profile is assembled per request and thrown
  away; there is no model to train.
- Cross-device sync of the generated recommendations - same conclusion as item 3b's sync note: it
  would need this app's own backend, and regenerating locally is cheaper than syncing.
- Ratings as a signal. TMDB has `/3/account/{account_id}/rated/*`, but the app doesn't surface
  rating yet; add it as a profile input if/when rating ships.

### 14.1. Expose MyWatchList to on-device agents via Android AppFunctions
**Goal**: Turn the app into an on-device tool provider - the *inverse* of the rest of item 14.
Where 14 has this app call a model, AppFunctions
([developer.android.com/ai/appfunctions](https://developer.android.com/ai/appfunctions)) has the
system's agent call *this app*: annotated Kotlin functions are indexed by Android 16 and invoked by
an authorized assistant (Gemini, in Google's private preview) so "add Dune Part Two to my
watchlist", "what's on my watchlist that I can stream tonight", or "when's the next Reacher
episode" execute against this app's real data, with no chat UI built here and **no LLM key, no
gateway, and no per-request cost** - the model is the caller's, not ours. Google frames it as an
on-device MCP server: same tools-for-agents idea, but OS-level and local, so there is no network
round-trip and nothing to host.

**Status check before starting (as of 2026-09)**: experimental preview - `androidx.appfunctions`
is at `1.0.0-alpha11` (released 2026-08-26), execution requires **Android 16 (API 36)**, and the
Gemini integration is a private preview limited to trusted testers behind an Early Access Program
form. So this is prototype-grade: worth building to be first in line and to shake out the shape of
our own domain API, not something to put on a release's critical path. Expect breaking changes on
every alpha bump.

**Why this app is a good fit**
The app's verbs are already small, well-typed, and headless-callable - the hard part of adopting
AppFunctions is usually "our features only exist inside a ViewModel", and that is not the case
here. [Item 3](shipped_features.md#3-local-notifications-returning-series-favorite-actors-favorite-collections)
already proved the pattern: `EpisodeNotificationWorker` runs the pollers from a background worker
with no Activity, no Compose, and no DI container (repositories are constructed directly, and even
`Res.string.*` resolves via `getString` off the main thread). An `AppFunctionService` is the same
shape of caller. Most of the tracked data is also in local SQLite already
([item 2](shipped_features.md#2-local-sqlite-database-for-favoriteswatchlist-local-notification-data-source--done)), so
read functions answer offline and in milliseconds - exactly what an agent needs.

**Candidate functions to expose (start with reads)**

| Function | Backed by | Notes |
|---|---|---|
| `searchTitles(query, mediaType?)` | `SearchRepository` | The safest first function - read-only, no auth, already paginated. |
| `getWatchlist()` / `getFavorites()` | `TrackedMediaRepository` | Local SQLite, offline, no TMDB round-trip. |
| `getUpcomingEpisodes()` | `TrackedMediaRepository.trackedTvForPolling` + `TvRepository` | Reuses item 3a's existing poll state. |
| `whereToWatch(title)` | `MovieRepository`/`TvRepository` + `resolveRegion()` | Reuses the region resolution from [item 11](shipped_features.md#11-region-selector-driving-ott-availability--done-2026-08-17). |
| `addToWatchlist(title)` / `markFavorite(title)` | `AccountMediaRepository` | **Writes** - needs a signed-in TMDB session; see below. |
| `addToList(title, listName)` | `ListsRepository` | Write; resolve the list by name, don't create silently. |
| `recommendForMe(mood?)` | item 14's `RecommendationRepository` | The interesting bridge: hand the agent the *candidate pool + taste profile* and let **its** model do the ranking - shape A without paying for shape A. |

- [ ] Pick 2-3 read functions for the first cut. Resist exposing everything: each function is a
  permanent, agent-facing API contract, and a large surface makes the agent's tool selection worse,
  not better.

**Implementation checklist**
- [ ] **Build setup** (the real cost - none of this exists yet):
  - Add KSP to the build. Nothing in this project uses it today (SQLDelight has its own Gradle
    plugin), and in a KMP module the processor must be attached to the Android target only -
    `add("kspAndroid", libs.androidx.appfunctions.compiler)`, not a bare `ksp(...)`, or the other
    targets fail to configure.
  - `implementation(libs.androidx.appfunctions)` in `androidMain` only; `appfunctions-testing` in
    the Android test source set.
  - `compileSdk` is already 37 ✔. `targetSdk` is **34** and needs to reach 36 for the OS to index
    the functions - that is an app-wide change with its own behaviour-change review, not a
    one-liner, so scope it as a separate step.
  - `minSdk` stays 24: every AppFunctions entry point is `@RequiresApi(36)`, and the service
    declaration must be inert (never crash, never advertise) on older devices.
- [ ] **Service entry point** (`androidMain`, e.g. `core/appfunctions/`): an
  `@AppFunctionServiceEntryPoint`-annotated `AppFunctionService` subclass. The generated XML
  schema and the `EXECUTE_APP_FUNCTIONS`-gated service registration go in
  `composeApp/src/androidMain/AndroidManifest.xml`.
- [ ] **Function layer**: thin `@AppFunction suspend` wrappers that construct the same repositories
  `EpisodeNotificationWorker` does and delegate straight into `commonMain`. No business logic in
  `androidMain` - if a wrapper needs logic (title→id resolution, ranking, filtering), that logic
  belongs in a common-code function both the wrapper and the UI can call.
- [ ] **Agent-facing DTOs**: new `@AppFunctionSerializable` data classes in `androidMain` - do
  **not** annotate the existing `Movie`/`Tv`/`SearchResultItem` models. Those are TMDB wire shapes
  in `commonMain` (`kotlinx.serialization`, wrong module, wrong stability guarantee); the agent
  contract should be a deliberately small projection (id, title, year, mediaType, posterUrl).
- [ ] **KDoc is the API**: `@AppFunction(isDescribedByKDoc = true)` means the KDoc *is* what the
  agent reads to choose and fill the function - parameter meaning, units, what "title" accepts, and
  what the function will refuse. This is the one place in the repo where vague KDoc is a functional
  bug, not a style issue. Google ships an
  [AppFunctions agent skill](https://github.com/android/skills/tree/main/device-ai/appfunctions)
  for refining these, and a [sample app](https://github.com/android/appfunctions).
- [ ] **Auth and writes**: every write function checks the TMDB session first and throws a specific
  typed failure (`AppFunctionInvalidArgumentException` / a signed-out equivalent) rather than
  silently no-op'ing - an agent reporting "added it" when nothing was added is the worst possible
  outcome. Ambiguous title matches must fail loudly too: never guess between two results, return
  the candidates and let the agent disambiguate. Specific exception types only, per
  `.claude/skills/code-conventions/SKILL.md`.
- [ ] **User control**: a settings toggle on `AccountScreen` (next to "Region" and restricted mode)
  that disables the functions - reads and writes separately if the framework allows advertising
  them independently. Restricted mode must be honoured inside `searchTitles`, not just in the UI:
  an agent-driven search is still this app's search.
- [ ] **Tests**: unit-test the wrapper layer (title resolution, the signed-out and ambiguous-match
  failures, DTO projection) with repositories faked - these are Android-source-set tests, so they
  run under `:composeApp:testDebugUnitTest`, not `desktopTest`. The Compose UI test that
  `.claude/skills/testing-conventions/SKILL.md` mandates applies to the settings toggle (the only
  UI this adds); the functions themselves have no composable to test. Manual verification is
  `adb shell cmd app_function list-app-functions` against an API 36 emulator, per the docs.
- [ ] **Verify**: `./gradlew :composeApp:desktopTest`, `:composeApp:testDebugUnitTest`,
  `:composeApp:compileKotlinDesktop`, `:composeApp:assembleDebug`, `:composeApp:ktlintCheck` -
  and confirm the desktop/iOS/JS targets still configure after KSP lands, since that is the most
  likely thing this breaks.

**Risks / open questions**
- **Alpha churn.** `1.0.0-alpha11` in an experimental preview; assume each bump costs a small
  migration. Keep the surface small so those migrations stay cheap.
- **Gemini access is gated.** Without EAP admission the functions are only reachable via `adb`, so
  the honest deliverable of a first pass is "verified callable on-device", not "works in the
  assistant".
- **New attack surface.** A system-invocable service that can mutate the user's TMDB account is a
  bigger deal than anything the app ships today. Writes stay behind the session check *and* the
  settings toggle, and no function should ever expose the session id, account id, or API key.
- **Android-only, in a multiplatform app.** iOS's equivalent is App Intents - written up as its
  own sibling item in [14.2](#142-expose-mywatchlist-to-siri--apple-intelligence-via-ios-app-intents),
  since the two frameworks differ enough that neither is a port of the other.

### 14.2. Expose MyWatchList to Siri / Apple Intelligence via iOS App Intents
**Goal**: The iOS half of
[14.1](#141-expose-mywatchlist-to-on-device-agents-via-android-appfunctions) - same idea (the
system's assistant calls this app, so there is no LLM key and no per-request cost), different
framework. Apple's is
[App Intents](https://developer.apple.com/documentation/appintents): actions declared in Swift that
Siri, Apple Intelligence, Spotlight and the Shortcuts app can invoke - "add Dune Part Two to my
watchlist", "search MyWatchList for Villeneuve", or a Shortcut the user wires up themselves.

**This is not a port of 14.1.** The two frameworks are shaped differently enough that the design
has to be redone rather than translated:

| | Android AppFunctions | iOS App Intents |
|---|---|---|
| What you may expose | any function you annotate; KDoc is the contract | a **fixed catalogue of system schemas**, plus custom intents outside it |
| Maturity | `1.0.0-alpha11`, experimental preview | framework GA since iOS 16; Apple-Intelligence schemas newer (see below) |
| Caller | Gemini, gated behind an EAP | Siri, Apple Intelligence, Spotlight, Shortcuts - Shortcuts needs no special access |
| Language / location | Kotlin, `composeApp/src/androidMain` | **Swift, `iosApp/`** - intents cannot be written in Kotlin |
| Build cost here | KSP is new to the build; `targetSdk` 34 → 36 | none: deployment target is already 16.2, and App Intents is iOS 16+ |

**The catalogue problem (read this before scoping anything)**
Apple's schema domains are a closed list - audio, calendar, camera, clock, files, mail, maps,
messages, notes, phone, photos, reminders, and system-and-in-app-search as the primary ones, plus
Shortcuts-only domains (books, browser, journaling, reader, presentation, spreadsheet, whiteboard,
word processor) and two single-purpose ones (assistant, visual intelligence). **There is no media,
video, or watchlist domain**, so "add this film to my watchlist" has no schema to conform to. What
this app can actually claim from the catalogue is the search/open pair:
- `@AppIntent(schema: .system.searchInApp)` - conforms to `ShowInAppSearchResultsIntent`, with
  `searchScopes` and a `criteria: StringSearchCriteria`, and navigates the app to its search
  results. Note the version churn: `.system.search` arrived in iOS 18 and is **deprecated as of
  iOS 27** in favour of `.system.searchInApp`, which is itself iOS 27 and still in beta - so this
  one needs an availability-gated pair, not a single call site.
- `@AppIntent(schema: .system.open)` (iOS 27, beta) - opens a given `AppEntity`, i.e. deep-link
  into a movie/show detail screen.

Everything else this app would want to offer (mark favorite, add to watchlist, add to a list,
"what's airing this week") has no schema and stays a **plain custom `AppIntent`**. That is not a
failure mode - custom intents still power Shortcuts, the Action button, and Spotlight - it just
means Siri won't freely paraphrase them the way it does schema-backed actions.

**Staged plan - each stage ships value on its own**
- [ ] **Stage 1: custom intents + `AppShortcutsProvider`** (works on today's deployment target,
  every device, no Apple Intelligence). `SearchWatchlistIntent`, `AddToWatchlistIntent`,
  `MarkFavoriteIntent`, `UpcomingEpisodesIntent`, each with `AppShortcutPhrases` so they appear in
  Shortcuts and Spotlight. This is the honest first deliverable.
- [ ] **Stage 2: `AppEntity` + `IndexedEntity`** (iOS 18+, GA) for tracked movies/shows, so the
  user's own watchlist lands in the Spotlight index and becomes referenceable content rather than
  just a set of verbs.
- [ ] **Stage 3: schema conformance** (`.system.searchInApp` / `.system.open`, iOS 27, beta) behind
  `@available`, for the Apple Intelligence path. Gate this on the betas settling.

**Implementation checklist**
- [ ] **Where the code lives**: Swift files in `iosApp/iosApp/` added to the existing app target -
  no App Intents extension. An extension would need its own link against the `ComposeApp`
  framework, which is built `isStatic = true` (`composeApp/build.gradle.kts`), and duplicating a
  static framework across two targets is exactly the kind of build problem not worth taking on for
  a first pass. Adding files means editing the checked-in `project.pbxproj` by hand or via Xcode.
- [ ] **Bridging to shared code**: intents call `commonMain` repositories through the generated
  `ComposeApp` Objective-C interface. Kotlin `suspend` functions surface as completion-handler
  methods that Swift can `await`, so an intent's `async perform()` maps cleanly. Only `public`
  Kotlin declarations are exported - some repository methods may need widening, and top-level
  functions arrive as `<File>Kt` members.
- [ ] **Headless-launch safety**: an intent can run with no UI ever created, which is the same
  situation `NotificationScheduler`'s `BGTaskScheduler` handler already runs in - and that one
  needed `ensureRegisteredAtLaunch()` precisely because a Kotlin `object`'s lazy `init` fired at
  the wrong moment. Assume the same class of bug here: anything an intent touches
  (`AppDatabaseProvider`, the Ktor client, settings) must be safe to initialize outside
  `MainViewController()`, and that needs proving on device, not reasoning about.
- [ ] **Result shapes**: return `IntentResult` with a dialog **and** a snippet view for anything a
  user would want to see (the upcoming-episodes list, search results). A Siri response that is
  text-only for a poster-driven app is a missed opportunity, and snippet views are plain SwiftUI.
- [ ] **Auth and writes**: same rules as 14.1 - check the TMDB session before any write, throw a
  specific error rather than silently no-op'ing, and never disambiguate a title by guessing. Swift
  side, that means `throw` with a localized failure so Siri can speak it, and
  `requestDisambiguation` / `needsValueError` where the framework can ask the user instead.
- [ ] **Localization**: intent titles, parameter prompts and phrases live in Apple's own
  `AppShortcuts.strings`/string catalogs, **not** in `composeResources/values/strings.xml`. This is
  the one deliberate exception to the repo's "all user-facing strings via `Res.string.*`" rule, and
  it should be called out in the code's KDoc/comments so it doesn't read as an oversight.
- [ ] **User control**: honour the same settings toggle 14.1 adds (shared preference in
  `commonMain`, read by both platforms), and honour restricted mode inside the search intent.
- [ ] **Tests**: the intents themselves are Swift and outside the Gradle test tiers - unit-test the
  shared logic they call (title resolution, session checks) in `commonTest` so it is covered once
  for both platforms, and verify the intents by hand in the Shortcuts app plus Siri on a device.
  Note in the PR that `.claude/skills/testing-conventions/SKILL.md`'s Compose UI test requirement
  is satisfied by the settings toggle, since App Intents add no composable.
- [ ] **Verify**: `./gradlew :composeApp:desktopTest`, `:composeApp:compileKotlinDesktop`,
  `:composeApp:ktlintCheck`, plus an Xcode build of `iosApp` (the Gradle tasks alone will not catch
  a Swift or pbxproj mistake).

**Risks / open questions**
- **iOS 27 is beta.** Both schemas this app can use are beta at the time of writing, and
  `.system.search` was deprecated one version after arriving - so stage 3 carries real churn risk
  while stages 1 and 2 do not.
- **Apple Intelligence is device-gated** (supported hardware only) and region/language-gated;
  Shortcuts and Spotlight are not. Framing this feature as "Siri support" would overpromise for
  most of the install base - "Shortcuts and Spotlight, with Siri where available" is accurate.
- **No schema for what this app mostly does.** Worth periodically re-checking the domain list: if
  Apple ever ships a media/watchlist domain, the custom intents from stage 1 should be re-shaped to
  conform to it, and that would be a breaking change to any Shortcut users have built.
- **`project.pbxproj` churn.** The Xcode project is checked in; adding a Swift file touches a
  generated-looking file that merges badly. Keep the intent files in one group, added in one commit.

---

## 15. Backup & Restore for Device-Only Data (the data TMDB does not hold)
**Goal**: Give the user a file they own for everything this app keeps *only on their device*.
Favorites, watchlist and custom lists all come back by themselves on the next sign-in - they're
mirrors of TMDB account state ([item 2](shipped_features.md#2-local-sqlite-database-for-favoriteswatchlist-local-notification-data-source--done),
[item 6](shipped_features.md#6-account-favorites--watchlist-replacing-my-fav-placeholder--done-2026-08-16)) - but the
local-only concepts have no server behind them at all. Followed people
([item 3b](shipped_features.md#3b-favorite-actorperson---new-credit-announced--done-2026-08-26)) and followed
collections ([item 3c](shipped_features.md#3c-new-movie-added-to-a-favorited-collection--done)) exist *because* TMDB
has no account API for them, and the settings that shape the whole app (region, restricted mode,
notification opt-in, Discover filters) live in `multiplatform-settings`. Reinstall the app, move to
a new phone, or hit "Clear data" and every one of those is gone with nothing to sync back from.

**No TMDB endpoints are involved - that is the entire point of this item.** Unlike every other
entry in this file, there is no OAS section here: the data being backed up is precisely the data
TMDB will never return.

### Decisions (2026-10-04, after platform research)
- **Stage 1 (file export/restore) shipped 2026-10-04** - `features/backup/`; verified on an Android emulator (export through the system save dialog, restore through the picker).
- **Two stages, file first.** Stage 1 is the file export/restore below. Stage 2 is a QR-code
  transfer that sends the *same* backup envelope device-to-device (see "Stage 2" below), so the
  format, allow-list and merge rules are written once.
- **QR scanning uses QRKit** (`Chaintech-Network/QRKitComposeMultiplatform`), not hand-rolled camera
  code per platform.
- **Hidden on the web target.** Its database is in-memory per page load, so there is almost nothing
  to back up; the row is gated off on JS (resolves the open question under "Risks"). Web support
  waits for [item 18](#18-own-backend-server-cross-device-sync-and-backup-incl-web)'s backend.
- **Platform backup research (2026-10-04)**, recorded so it isn't redone:
  - *Android Auto Backup is already on*: the manifest sets no `allowBackup`, so the default (on)
    copies `watchlist_settings` SharedPreferences - including `auth_session_id` - and the whole
    SQLite file (caches too) to Google Drive daily and in device-to-device transfers. Exclusions are
    per file (`data_extraction_rules.xml`: `<cloud-backup>`, `<device-transfer>`, and since Android
    16 QPR2 `<cross-platform-transfer platform="ios">`), never per table. Decide this deliberately
    rather than inheriting the default.
  - *Google Play Restore Credentials*: from April 2027, apps with sign-in must restore the session
    automatically on a new Android device via the Restore Credentials API. This app has TMDB
    sign-in, so that is a separate, dated requirement - not part of this item's file/QR work.
  - *iOS*: iCloud backup / Quick Start already copy the app container (`NSUserDefaults` + the
    database; only Caches/tmp skipped), so iPhone-to-iPhone already carries everything.
  - *Android <-> iPhone*: Apple's AppMigrationKit (iOS 26.1+, **beta**, runs only during new-device
    setup) pairs with Android's `<cross-platform-transfer>`. Too new for this app's iOS 16.2 /
    minSdk 24 floor to rely on; worth adding later as an extra path, not instead of this item.
  - The gap this item fills: cross-platform moves on today's OS versions, moves after the new phone
    is already set up, and desktop.

### Exact scope: what goes in the file
Decided by "would this come back on its own after a reinstall?" - if yes, it stays out.

| Data | Where it lives now | Comes back on its own? | In the backup |
|---|---|---|---|
| Followed people | `favoritePerson` table, `FavoritePersonRepository` | **No** - TMDB has no favorite/follow API for people (confirmed 2026-08-26, see the table's kdoc) | ✅ |
| Followed collections | `favoriteCollection` table, `FavoriteCollectionRepository` | **No** - same finding for collections | ✅ |
| Selected + fallback region | `region_selected_code` / `region_fallback_code` (`RegionConstant`) | No | ✅ |
| Restricted mode | `restricted_mode_enabled` (`RestrictedModeConstant`) | No | ✅ |
| Episode-notification opt-in | `episode_notifications_enabled`, `episode_alert_opt_in_prompt_seen` (`NotificationSettingsConstant`) | No | ✅ |
| Saved Discover filters | `discover_movie_filters_json` / `discover_tv_filters_json` (`DiscoverFilterRepository`) | No | ✅ |
| Release reminders + reminder time | `releaseReminder` and `reminderPreference` tables (`ReleaseReminderRepository`) - shipped item 16 | No - local-only, nothing on TMDB to sync to | ✅ - after restoring, call `ReleaseReminderCoordinator.rescheduleAll()` so the OS-scheduled notifications come back too |
| Favorites / watchlist / custom lists | `trackedMedia`, `customList`, `customListItem` | **Yes** - re-synced from TMDB on sign-in | ❌ |
| Detail caches, `remoteKeys` | `movieDetailCache` / `tvDetailCache` / `tvSeasonDetailCache` / `personDetailCache` / `remoteKeys` | Yes - pure read-through caches | ❌ |
| Poll state + notification ledger | `trackedMedia.lastKnown*`, `favoritePerson.lastKnownCreditIds`, `favoriteCollection.lastKnownPartIds`, `notificationLedger` | n/a - see below | ❌ (deliberate) |
| TMDB session | `auth_session_id`, `auth_account_id`, `auth_username`, `auth_name`, `auth_avatar_url` (`AuthRepository`) | Yes - the user signs in again | ❌ **never** |
| Privacy-policy acceptance | `privacy_policy_accepted_v1` (`PrivacyConsentRepository`) | n/a - re-shown per install | ❌ (deliberate) |

[Shipped item 16](shipped_features.md#16-release-date-reminders-for-unreleased-titles-remind-me-cta--day-before--release-day-alerts--done-2026-10-04)'s
reminder rows carry no poll cursor of their own (the poller just re-resolves `releaseDate` and
`lastCheckedAt` is informational), so the whole row is backed up as-is.

Three exclusions are decisions, not oversights, and each should be stated in the exporter's KDoc so
nobody "fixes" them later:
- **The auth session must never be written to the file.** `auth_session_id` is a bearer credential
  for the user's real TMDB account; a backup file gets copied into cloud drives, chat apps and
  email. Export works by an explicit allow-list of keys, never by dumping the whole `Settings`
  store - that way a future settings key can't silently join the export.
- **Poll state stays out, and that is what makes restore quiet.** `lastKnownCreditIds` /
  `lastKnownPartIds` being `NULL` already means "never polled yet", and
  `PersonCreditNotificationPoller` / `CollectionNotificationPoller` treat that first poll as
  baselining only (see both tables' kdocs). Restoring 40 followed people with no poll state
  therefore fires **zero** notifications on the next poll, instead of one per past credit. Restore
  gets the right behaviour by writing *less*, not more.
- **The privacy-consent flag stays out.** Restoring an "already accepted" boolean from a
  user-editable file would let a fresh install skip its consent gate.

### Format: one versioned JSON file, not a copy of the database
- [x] A single `.json` file, `kotlinx.serialization` (the app's only serializer already), named
  `mywatchlist-backup-YYYY-MM-DD.json`. The payload is at most a few hundred short rows, so a
  human-readable, diff-able text file costs nothing.
- [x] Envelope: `{ "format": 1, "exportedAt": <epochMillis>, "people": [...], "collections": [...],
  "settings": { ... } }`. `format` is the **backup contract's** own integer and is deliberately
  *not* `LocalSchemaVersion.CURRENT` - a `MyDatabase.sq` migration that doesn't change what's
  exported must not invalidate old backups, and a change to the exported shape must bump something
  even when the schema is untouched. Say exactly this in its KDoc, since the two look
  interchangeable at a glance.
- [x] Decode with `Json { ignoreUnknownKeys = true }` (the same setting every other decode in this
  app uses), so a file written by a newer build restores its known parts on an older one instead of
  failing outright. A `format` *greater* than the build knows is still refused explicitly, with a
  typed result - silently half-restoring a future format is worse than declining.
- **Not** the SQLite file itself: copying it would drag in the TMDB-derived caches this item just
  excluded, tie every backup to the SQLDelight schema version and its migration chain, and hand the
  user an opaque blob instead of something they can read.

### Restore semantics (decide these before writing code)
- [x] **Merge by default, never wipe-and-replace.** A restore adds the people/collections that
  aren't already followed and leaves existing ones alone. Both repositories' `setFavorite` is
  already backed by `INSERT OR REPLACE`, so merge is the cheap path; a destructive "replace
  everything" mode is the one that would need extra code, and it isn't worth shipping in the first
  cut.
- [x] **Preserve `addedAt` from the file.** `selectAllFavoritePeople` / `selectAllFavoriteCollections`
  order by `addedAt DESC` ("most-recently-followed first"), so restoring with `now()` would scramble
  the user's ordering into "whatever order the JSON array happened to be in". Today's
  `setFavorite(...)` signature takes no `addedAt`, so this needs a new repository method (e.g.
  `restoreFavoritePeople(List<BackupPerson>)`) rather than the backup layer reaching past the
  repositories into SQLDelight directly.
- [x] **Settings restore is per-key and only for keys present in the file** - a backup written
  before a setting existed must not reset that setting to a default.
- [x] Restore never touches `trackedMedia` / `customList` / `customListItem` / the caches.

### The real cost: this app has no file picker on any platform
Checked before designing anything, per `.claude/skills/code-conventions/SKILL.md`'s "check the
platform first": **Compose Multiplatform 1.11.1 (`gradle/libs.versions.toml`) ships no common file
dialog** - confirmed 2026-09, it has never had one. The closest thing already in the repo is
`util/ImageSaver.kt`, an `expect class` with four actuals, and it does not fit: it *writes* only, to
a fixed location per platform (Android MediaStore/Pictures, iOS Photos album, desktop `~/Downloads`,
a JS anchor-click download), with no user-chosen destination and no read counterpart at all. Restore
needs a *read* from a user-picked file, which is genuinely new on all four targets.

Two ways to get it - **option A chosen (2026-10-04)**: `core/file/BackupFileLauncher.kt`, `rememberBackupFileLauncher()` with Android/iOS/desktop actuals and a JS stub:
- **A. Hand-rolled `expect`/`actual`, no new dependency (recommended).** Android:
  `ActivityResultContracts.CreateDocument` / `OpenDocument` (SAF - no storage permission needed).
  iOS: `UIDocumentPickerViewController`. Desktop: `java.awt.FileDialog` via `AwtWindow`. JS: the
  existing Blob-download trick for export plus a hidden `<input type="file">` for import. Android
  and iOS need a live Activity/`UIViewController`, which is exactly the problem
  `rememberWebAuthLauncher()` (`core/auth/WebAuthLauncher.kt`) and
  `rememberNotificationPermissionRequester()` already solved in this repo as a
  `@Composable expect fun remember…()` returning an interface - copy that shape rather than
  inventing a third one. Cost: four small platform files, no dependency, full control.
- **B. FileKit (`io.github.vinceglb:filekit`).** One common API covering Android/iOS/JVM/JS
  (`FileKit.openFilePicker()` / `saveFile()`), backed by the same native pickers option A would call
  by hand. **Check compatibility first**: 0.16.0 (released ~Sept 2026) is built against Compose
  Multiplatform **1.12**, while this repo is on **1.11.1**, so this is a dependency bump decision,
  not a drop-in. It would also be this app's first third-party dependency for platform IO.
- Whichever wins, the custom code's KDoc must record what the platform equivalent was and why it
  didn't fit (the convention's requirement) - here: "CMP has no common file dialog as of 1.11.1".

### Implementation Checklist
- [x] **Models** (`features/settings/model/Backup.kt`): `@Serializable` `BackupEnvelope`,
  `BackupPerson(id, name, profilePath, addedAt)`, `BackupCollection(id, name, posterPath, addedAt)`,
  `BackupSettings(...)` - one nullable field per allow-listed key, so "absent" and "set to false"
  stay distinguishable.
- [x] **Repository** (`features/settings/repository/BackupRepository.kt` + `Impl`):
  `suspend fun exportToJson(): String` and `suspend fun restoreFromJson(json: String): RestoreResult`.
  It composes the existing repositories (`FavoritePersonRepository`, `FavoriteCollectionRepository`,
  `Settings`) - no raw SQLDelight access, same layering every other repository here follows.
- [x] **Typed outcomes, no bare `Exception`** (per `.claude/skills/code-conventions/SKILL.md`): a
  `sealed interface RestoreResult` with `Restored(peopleCount, collectionsCount, settingsCount)`,
  `UnsupportedFormat(found, supported)` and `Malformed`. Catch `SerializationException` and
  `IllegalArgumentException` specifically - the exact pair `DiscoverFilterRepositoryImpl` already
  catches around its own JSON decode.
- [x] **Platform IO**: the picker/writer chosen above, plus an in-memory fake for tests.
- [x] **Business logic**: `BackupScreenModel` - idle / exporting / restoring / result states, and an
  explicit confirm step before a restore runs.
- [x] **UI**: a "Backup & restore" row on `AccountScreen`
  (`features/auth/screen/AccountScreen.kt`), alongside the existing Region / Restricted mode /
  Privacy policy rows, opening a small screen or dialog with "Export backup" and "Restore from
  file". Result reporting goes in a dialog or inline text, **not** a snackbar - this app has no
  snackbar host anywhere (established in [item 13.2](shipped_features.md#132-imdb-link-on-every-detail-screen--long-press-to-copy-on-detail-titles--done)),
  and adding one app-wide is out of scope here.
- [x] **Strings**: every user-facing string via `Res.string.*` in
  `composeApp/src/commonMain/composeResources/values/strings.xml` (`settings_backup_label`,
  `backup_export_action`, `backup_restore_action`, `backup_restore_confirm_message`,
  `backup_restore_result_message`, `backup_error_unsupported_format`, …). No magic strings; the
  settings keys the exporter allow-lists are `private const val`s referencing the existing
  `*Constant` objects, not re-typed literals.
- [x] **Tests** (both tiers required, per `.claude/skills/testing-conventions/SKILL.md`):
  - Unit: export→restore round-trip preserves people, collections and their `addedAt` ordering;
    merge keeps pre-existing follows; a `format` from the future returns `UnsupportedFormat`;
    malformed JSON returns `Malformed` and writes nothing; unknown extra fields decode fine; and -
    the one that matters most - **the exported JSON contains no `auth_` key and no session id**, as
    a standing regression test for the leak this design exists to prevent.
  - Compose UI: the Account row renders and opens the screen, the restore confirm dialog appears and
    its confirm action calls through, and the error result renders its message.
- [x] **Verify**: `./gradlew :composeApp:desktopTest`, `:composeApp:compileKotlinDesktop`,
  `:composeApp:assembleDebug`, `:composeApp:ktlintCheck`.

### Stage 2: QR-code transfer between devices (after stage 1 ships)
**Built 2026-10-04** (`nonWebMain/.../features/backup/transfer/` + `.../backup/screen/DeviceTransfer*`),
with these deviations from the plan below, each for a reason found while building it:
- **No `ktor-server-cio` / ktor-network.** This app's Ktor is 2.3.x, whose iOS ktor-network klib
  fails to link with Kotlin 2.3 (`Failed to build cache ... Expected a type operator call`). Plain
  TCP instead: `java.net` in a new `jvmSharedMain` (Android + desktop), POSIX sockets in `iosMain`,
  behind `TransferSockets`.
- **QRKit only scans, and only on Android/iOS.** Its desktop build targets Java 21 (app runs on
  17), its manifest declares its own Application class (overridden with `tools:replace`, `AppContext`
  set in `AndroidApp`), and it declares `image-loader` 1.9.0 - unused by its code - which pulls
  Ktor 3.0.0-rc-1 and breaks the app's Ktor 2.3 client at runtime; that group is excluded, as are
  its `ui-test-junit4`/`ui-tooling` runtime deps. The sender's QR code is drawn with **qrose 1.1.1**
  (pure Kotlin + compose-ui; 1.2+ needs Compose 1.12 / Kotlin 2.4).
- **No 4-digit confirmation code.** Both ends would derive it from the same key in the QR code, so
  it proves nothing a successful scan doesn't. Instead: the receiver's first message must decrypt
  with the key (anything else is dropped silently), the sender asks "Send your backup to
  <device name>?", and the receiver still gets stage 1's "Restore this backup?" confirmation.
- **Typed short code (added 2026-10-04)** so a device that can't scan - desktop - can receive: the
  sender shows `XXXX-XXXX-XXXX-XXXX-XXXX` (Crockford Base32: last two IPv4 octets, port, 64-bit
  secret) under the QR code; the receiver fills the first two octets from its own address. The QR
  code carries the same 64-bit secret and the AES key is derived from it (SHA-256 over a label +
  secret), so both paths are identical. Consequence: the short code assumes both devices share the
  first two IPv4 octets, true on a normal Wi-Fi but not across an emulator's NAT (10.0.2.x).
- **Desktop receives by typing the code**; phones scan or type.
- Crypto: cryptography-kotlin 0.6.0, AES-256-GCM, direction-bound associated data. Auth failures are
  mapped per platform (`GeneralSecurityException` on the JVM, `IllegalStateException` from CryptoKit).
- Verified: loopback end-to-end tests (approve, decline, wrong-key intruder, expiry, unreachable,
  closing a waiting offer), screen-model and Compose UI tests; and a real cross-platform transfer
  **iOS simulator -> Android emulator** (2026-10-04): the iOS QR code was decoded from a screenshot
  with ZXing, pasted into the receiver through a **debug-build-only "paste a transfer code" field**
  (simulators can't scan another screen), and the backup arrived and restored. The reverse direction
  can't run on emulators (an emulator advertises its NAT address 10.0.2.x). **Confirmed by the user
  on two physical Android phones on one Wi-Fi (2026-10-04)** - real camera scan, send, restore.

#### Original plan
WhatsApp/Signal model: the QR code is a short-lived pairing ticket, and the data moves over the
local network, encrypted. Putting the data itself in the QR code was rejected: a typical backup
(~40 people, ~20 collections, ~30 reminders, settings) is ~8-12 KB of JSON / ~3 KB gzipped, over a
single QR code's ~2.9 KB ceiling and unscannable at that density.
- [ ] **Sender** (old device): starts a temporary Ktor server (`ktor-server-cio` - the only engine
  Kotlin/Native supports, and it does support iOS) on a random port, and shows a QR code (rendered
  with QRKit) encoding `{ip, port, one-time 256-bit key, expiry ~5 min}`. One transfer per code;
  the server stops after it or on expiry.
- [ ] **Receiver** (new device): scans with QRKit, fetches the envelope, decrypts it (AES-GCM, key
  from the QR code - e.g. `cryptography-kotlin`), then runs stage 1's exact restore path, merge
  semantics and validation included.
- [ ] **Authentication**: possession of a fresh QR code is the credential (no TMDB login needed);
  both screens show a 4-digit confirmation code derived from the key, and the sender asks
  "Send to this device?" before anything leaves it.
- [ ] **Platform costs**: iOS `NSLocalNetworkUsageDescription` in Info.plist (one-time local-network
  prompt) and `NSCameraUsageDescription`; Android `CAMERA` permission. Both devices must be on the
  same Wi-Fi - guest networks with client isolation will fail, and the error copy should say so.
- [ ] **Targets**: Android/iOS/desktop as sender and receiver (desktop can show a code and, with a
  webcam, scan one). Hidden on JS, like stage 1.
- [ ] **Tests**: unit-test the ticket encode/decode, expiry, one-time use, wrong-key decrypt failure
  and the confirmation-code derivation; Compose UI test the show-code / scan / confirm screens with a
  fake transport.

### Stage 3: follow-ups from the platform research (queued 2026-10-04)
Not one feature - four independent items the stage-1/2 research surfaced. Each can be picked up on
its own; the first is the natural next step.

- [x] **3a. Decide Android Auto Backup deliberately** (small) - **built 2026-12-29, checked on an
  emulator 2026-12-31** (Studio device-to-device restore and a real cloud backup, see 3b). The manifest now sets `allowBackup`, `dataExtractionRules`
  (`res/xml/data_extraction_rules.xml`) and the legacy `fullBackupContent` (`backup_rules.xml`).
  Both include only `watchlist_settings.xml` and `mywatchlist.db`; cloud backup only when it is
  end-to-end encrypted (`disableIfNoEncryptionCapabilities`). Decisions:
  - *The session stays out of the OS backup.* Android keeps it in its own prefs file,
    `watchlist_auth` (`createAuthSettings()`, with a one-time move from `watchlist_settings` in
    `moveAuthKeys`), which neither rule file includes - it travels through 3b instead, as Android's
    backup guide asks for sign-in tokens.
  - *The database goes whole, caches included.* Rules are per file, and splitting the caches into
    their own database isn't worth it at this size. Restored release reminders come back as alarms
    through the app-start `rescheduleAll()` (mobile only).
  - *Privacy-policy acceptance travels too* (it is in `watchlist_settings`). That was already true
    under the default, and unlike the stage-1 file it is the same user's own device setup.
  Check: `maestro/backup-restore.sh --yes` (D2D test mode, uninstall, restoring reinstall).
- [x] **3b. Google Play Restore Credentials** (deadline **April 2027**) - **built 2026-12-29, seen
  restoring on an emulator 2026-12-31.** Serverless, as Google's implementation guide describes
  for an app without a WebAuthn server: `RestoreCredentialStore` (androidMain) creates a restore key
  from JSON built on the device (rp.id = package name) and keeps the session - `UserSessionBackupCodec`
  JSON, well under 16 KiB - in its `largeBlob`. `AuthRepository` writes it after sign-in, clears it on
  sign-out and expiry, and `syncSessionBackup()` (run at app start by `SessionBackupScreenModel`)
  reads it on a signed-out start, checks it with TMDB's `/account` (a 401 drops it), and backs up a
  session signed in before this shipped. Other platforms: `NoSessionBackup`.
  - The WebAuthn JSON is typed `@Serializable` models (`features/auth/model/RestoreKey*`,
    `LargeBlob*`) built by `RestoreKeyJson` in common code. Google's sample builds it by hand with
    `org.json`, and `androidx.credentials` has no typed classes - it only takes JSON strings.
  - Google's guide warns that a session token in `largeBlob` is a bearer token, and advises against
    it for apps planning passkeys. This app has neither passkeys nor a server, and the TMDB session is
    revocable (deleted on sign-out, rejected with a 401 when revoked - which drops the backup).
  - Tests: `AuthRepositorySessionBackupTest`, `UserSessionBackupCodecTest`,
    `AuthSettingsMigrationTest`, `RestoreKeyJsonTest`, `SessionBackupScreenModelTest`,
    `SessionRestoreUiTest`.
  - Seen working on an API 37 emulator: key created (device-to-device only - no screen lock, so no
    E2EE cloud), data written and read back.
  - **Seen restoring, 2026-12-31** (API 37 emulator, Studio 2026.2): *Backup App Data* (Device to
    Device) -> `adb uninstall` -> `adb install` (not opened) -> *Restore App Data* -> open. Settings
    and the database came back without `watchlist_auth.xml`; Play services restored the key
    ("Written 409 out of 409 bytes to Blockstore"); the app logged `Restore key read, data present:
    true`, TMDB `/account` answered 200, and it opened signed in with no prompt (~8 s after launch).
    `bmgr`'s single-device D2D test does *not* carry restore keys ("No block data associated with
    key") - only Studio's flow (or a real transfer) does. The Backup App Data action is grayed out
    unless the app was started from Studio's Run.
  - Cloud path, 2026-12-31 - half seen. With a screen lock *and* Google backup on (backup off is
    what made Play services say "e2ee is not available"), the key was created cloud-backed, and a
    real Google backup carried `mywatchlist.db` and `watchlist_settings.xml` but not
    `watchlist_auth.xml`. The restore key can't reach a second emulator, though (tried 2026-12-31 /
    2027-01-01 on a wiped API 37 Play image, with every route found online):
    - No setup wizard and no Restore anytime on the image ("Missing handler").
    - Google's restore app can be started directly (`com.google.android.apps.restore/
      com.google.android.apps.pixelmigrate.cloudrestore.component.CloudRestoreFlowActivity`): it
      asks for the old phone's screen lock, which unlocks decryption - `bmgr restore <set> <pkg>`
      then brings the app's files back (before it: "Could not retrieve key ... KEY_NOT_FOUND").
    - But the restore itself is refused ("No package in [com.google.android.apps.restore] is
      authorized to call setup APIs" - only allowed during setup), so no restore key arrives and
      the app correctly stays signed out ("No restore key on this device").
    - Studio's *Cloud* backup type simulates this on one device (restore key included, no account or
      lock check on restore) - **passed 2027-01-01** with the cloud-backed key: files back without
      `watchlist_auth.xml`, key written to Play services ("Written 410 out of 410 bytes"), then
      `Restore key read, data present: true`, `/account` 200, signed in. Studio's restore first
      failed with `TRANSPORT_NOT_SELECTED` ("Timed out when setting transport") - it had switched to
      the D2D transport anyway; retrying went through. Reset the transport to
      `com.google.android.gms/.backup.BackupTransportService` afterwards.
    - Google's automated `CLOUD_ENCRYPTED` suite needs AGP 9.5+.
    Seeing Google's cloud handover needs a real phone set up from a backup.
  - Known gap: a key created without a screen lock stays device-to-device only - adding a lock later
    doesn't upgrade it, since the session already counts as backed up. Minor (real phones nearly
    always have a lock); fix would be to recreate the key once when a lock appears.
  - Privacy policy: add a sentence that the session is kept in an encrypted Android restore key for
    moving to a new phone (asked before publishing to `gh-pages`).
- [ ] **3c. Platform cross-OS migration** (later, when mature). Apple's AppMigrationKit
  (iOS 26.1+, beta at research time; runs only during new-device setup) plus Android's
  `<cross-platform-transfer platform="ios">` rule (Android 16 QPR2+): export/import the stage-1
  backup envelope through them so a phone switch carries the device-only data with no user action.
  Too new for this app's iOS 16.2 / minSdk 24 floor to rely on - an extra path, never instead of
  stages 1-2.
- [ ] **3d. Cloud sync, incl. web** - tracked as
  [item 18](#18-own-backend-server-cross-device-sync-and-backup-incl-web) (needs item 1's gateway).

### Deliberately out of scope
- **Cloud sync / cross-device backup.** Now tracked as its own item,
  [item 18](#18-own-backend-server-cross-device-sync-and-backup-incl-web). Same conclusion as
  [item 3b](shipped_features.md#3b-favorite-actorperson---new-credit-announced--done-2026-08-26)'s sync note and
  [item 14](#14-ai-powered-for-you-recommendations-taste-profile-from-favorites--watchlist--lists)'s:
  it needs this app's own backend. A file the user moves themselves needs none.
- **Android Auto Backup / iCloud key-value store.** Platform-specific, invisible to the user, and
  neither helps someone moving between Android and iOS - which is the case a KMM app should handle
  best, not worst.
- **Encryption / password-protecting the file.** Nothing in it is a credential, by construction. If
  that ever stops being true the answer is encryption, not a comment - so the allow-list is the
  thing to defend in review.
- **Scheduled or automatic backups.** Export is a user action. A background writer would need a
  destination it can write unattended, which is the one thing SAF/`UIDocumentPicker` deliberately
  don't give.

### Risks / open questions
- **JS barely has anything to back up.** *Resolved 2026-10-04: hidden on JS until item 18.* Its SQLDelight driver is in-memory per page load
  (`jsMain/db/DatabaseDriverFactory.kt` - never persisted to IndexedDB/OPFS), so on web an export
  captures only the current session's follows plus the `Settings`-backed preferences. Either ship it
  there as-is with that caveat, or hide the row on JS - decide, don't leave it accidental.
- **File-size ceiling is not a concern, file *trust* is.** The JSON is user-editable by design, so
  the restore path validates every field (ids positive, names non-blank, region codes matching the
  existing region list) rather than trusting the file - a hand-edited backup should fail cleanly,
  never write junk rows.
- **The picker decision drives the effort estimate.** Option A is four small platform files;
  option B is a Compose Multiplatform version bump. Settle that first - everything else in this item
  is small.

---

## 16. Colorblind-Friendly Theme
**Goal**: A third selectable color scheme, alongside the existing Light/Dark (`theme/Theme.kt`'s
`LightColorScheme`/`DarkColorScheme`, both `md_theme_*` constants in `theme/Color.kt`), for
deuteranopia/protanopia (red-green) and tritanopia (blue-yellow) users. This app's primary accent
is a mint green (`#5BFFA1` per the logo/design system - see [[design-artefact-links]]), and red is
almost certainly used somewhere for errors/ratings/destructive actions - green-vs-red is exactly
the pair red-green colorblindness (the most common form, ~8% of men) cannot reliably distinguish,
so this isn't a hypothetical concern for this specific palette.

### Relevant OAS endpoints
None - purely a presentation-layer/settings addition, no TMDB data involved.

### Implementation Checklist:
- [ ] **Audit current color usage for meaning-carrying-color, not just the two schemes' hex
  values**: grep every `MaterialTheme.colorScheme.` call site (43 files per item 4's research above)
  and every raw `Color(...)` literal for places where color is the *only* signal - not just "is this
  ugly for a colorblind user" but "does this lose information entirely" (e.g. a rating badge that's
  only ever tinted green=good/red=bad with no icon or number backing it up, a chip that changes only
  color to show selected state). Fix those with a secondary non-color cue (icon, underline, bold
  weight) regardless of which theme is active - that's a general accessibility fix, not specific to
  this new theme, and should land first/separately since every future theme benefits from it.
- [ ] **Palette research**: don't hand-pick "colorblind-safe-looking" colors by eye - run candidate
  palettes through a simulator (Chrome DevTools' vision-deficiency emulation, or a tool like Coblis/
  Viz-Palette) for all three common types (deuteranopia, protanopia, tritanopia), and check contrast
  ratios still meet WCAG AA once shifted. Consider whether this should be one extra scheme or two
  (red-green vs. blue-yellow needs different fixes) - decide from what the simulator actually shows
  for this app's specific palette, not a generic assumption.
- [ ] **Scheme plumbing**: mirror `LightColorScheme`/`DarkColorScheme`'s exact shape - a third
  `ColorScheme` (or a light+dark pair of them, matching how the existing two schemes already handle
  light/dark independently) built from new `md_theme_colorblind_*`-style constants in `Color.kt`.
  `AppTheme`'s `useDarkTheme: Boolean` param isn't enough once there's a third scheme choice - needs
  widening to a proper enum/sealed type (`AppColorScheme.Light`/`Dark`/`Colorblind...`) threaded
  through the same place `useDarkTheme` is today.
- [ ] **Settings persistence + UI**: a new `ThemeRepository`-style setting (same
  `multiplatform-settings` store as `RestrictedModeRepository`/region/auth), exposed as a row on
  `AccountScreen`'s settings list (same place Restricted Mode/Region live) - likely a small picker
  (radio group or dropdown) rather than a `Switch`, since it's a 3+-way choice, not binary.
- [ ] **`LocalIsDarkTheme` follow-through**: anything reading this composition local for a
  hand-picked color the `ColorScheme` doesn't name (the hero scrim, artwork foregrounds - see its
  own kdoc) needs re-checked once a colorblind variant exists, since those call sites currently
  assume only two possible answers.
- [ ] **Tests**: a Compose UI test (or a simpler unit test on the scheme-selection logic) asserting
  the right `ColorScheme` is applied for each of the three settings values, same tier as this
  project's other new-feature tests per `.claude/skills/testing-conventions/SKILL.md`. Visual
  correctness itself (does it actually read well) is a manual/simulator check, not something a unit
  test can verify.
- [ ] **Verify**: `./gradlew :composeApp:desktopTest`, `:composeApp:compileKotlinDesktop`,
  `:composeApp:assembleDebug`, `:composeApp:ktlintCheck` - then manually confirm on-device with a
  vision-deficiency simulator/emulation tool per the palette-research step above, across both light
  and dark surfaces per [[feedback-check-both-themes]].

---

## 17. Date-Grouped Headings for "Now Playing"-style Tabs (Today / Tomorrow / ...)
**Goal**: Group items in Movies' "Now Playing" tab (`MoviesConstant.NOW_PLAYING_MOVIES`, endpoint
`now_playing`) - and the same concept applies to TV's "Airing Today"/"On The Air" tabs
(`TvShowsConstant.AIRING_TODAY_TV`/`ON_THE_AIR_TV`) - under date section headings ("Today",
"Tomorrow", then a plain date for anything further out), instead of today's single undifferentiated
grid. The data is already there: `Movie.releaseDate` (a TMDB `release_date` string) already backs
`Movie.isUpcoming(today)` (`features/movies/model/Movie.kt`), so this is a grouping/presentation
change on top of an existing field, not a new API call.

### Relevant OAS endpoints
None new - `GET /3/movie/now_playing`, `GET /3/tv/airing_today`, `GET /3/tv/on_the_air` are all
already called; TMDB's `now_playing`/`on_the_air` responses also carry a top-level
`dates.minimum`/`dates.maximum` window worth threading through if useful for bounding the grouped
range, currently discarded by `MoviePageResult` (only `page`/`list`/`totalResults`/`totalPages` are
modeled).

### Implementation Checklist:
- [ ] **Grouping logic**: a small pure function (`commonMain`, easy to unit test) that buckets a
  `List<Movie>` (or the TV equivalent) into `Today` / `Tomorrow` / a per-date bucket beyond that,
  using `kotlinx.datetime.LocalDate.parse(releaseDate)` against "today" the same way
  `Movie.isUpcoming(today)` already does - reuse that comparison pattern rather than re-deriving it.
  Decide the cutoff for "just show the date" (this week? this month?) and how far-future/blank/
  unparsable dates are bucketed (mirror `isUpcoming`'s fail-safe: an unparsable date shouldn't crash
  or silently vanish from the grid).
- [ ] **Grid restructuring**: `CommonMovieListScreenContent.kt`'s `screenContent` renders a flat
  `LazyVerticalGrid { items(movies) { ... } }` today, shared across *all* movie tabs (Now Playing,
  Upcoming, Popular, Top Rated) - grouping only makes sense for the date-driven ones. Needs either a
  parallel grouped variant used only for Now Playing/Airing Today/On The Air, or a mode flag on the
  existing one, using `LazyVerticalGrid`'s `item(span = { GridItemSpan(maxLineSpan) })` for the
  section-heading rows interleaved with each date bucket's `items(...)` poster grid - not a second
  nested `LazyVerticalGrid` per section (grids-inside-a-grid breaks scroll performance).
- [ ] **Pagination interaction**: today's `shouldStartPaginate`/infinite-scroll logic keys off the
  flat item list's last visible index - verify it still triggers correctly once heading rows are
  interleaved (their presence shifts index math), and that a newly-paginated-in page's items land in
  the correct existing date bucket rather than starting a duplicate "Tomorrow" section further down
  the list.
- [ ] **TV reuse**: check whether `TvShowsConstant`'s "Airing Today"/"On The Air" tabs share
  `CommonMovieListScreenContent`'s grid or have their own equivalent - if the two `Movie`/TV list
  models differ enough that the grouping function can't be shared as-is, keep the bucketing logic
  itself common (it only needs a date string) even if the two screens wire it in separately.
- [ ] **Strings**: "Today"/"Tomorrow" heading labels go through `Res.string.*`
  (`composeResources/values/strings.xml`) per this repo's no-magic-strings convention, not inlined -
  and the plain-date fallback format needs to be locale-aware (`kotlinx.datetime`/platform date
  formatting), not a hardcoded pattern.
- [ ] **Tests**: a unit test on the grouping function (today/tomorrow/later/blank/unparsable cases,
  mirroring how `Movie.isUpcoming` is likely already tested) plus a Compose UI test asserting the
  heading rows render in the right order with the right items under each, per
  `.claude/skills/testing-conventions/SKILL.md`.
- [ ] **Verify**: `./gradlew :composeApp:desktopTest`, `:composeApp:compileKotlinDesktop`,
  `:composeApp:assembleDebug`, `:composeApp:ktlintCheck`, then confirm on-device that pagination and
  scroll performance still feel right with headings interleaved (per the `run-app` skill) - the
  grid's item count/shape changes more than a typical UI tweak here.

---

## 18. Own Backend Server (cross-device sync and backup, incl. web)
**Goal**: A server of our own that holds a user's device-only data - followed people and
collections, release reminders and reminder time, settings - so it syncs across every device they
use and survives losing all of them. This is what finally brings the **web target** in: today its
database is in-memory per page load, so [item 15](#15-backup--restore-for-device-only-data-the-data-tmdb-does-not-hold)'s
file and QR backup are hidden there, and only a server can give it a durable copy.

### Why it is its own item
Every "cross-device" note in this file ends at the same blocker - [item 3b](shipped_features.md#3b-favorite-actorperson---new-credit-announced--done-2026-08-26)'s
sync for followed people, item 15's "out of scope: cloud sync", and
[item 14](#14-ai-powered-for-you-recommendations-taste-profile-from-favorites--watchlist--lists)'s
server-side model call. TMDB has no API for any of this data, by construction.

### Builds on
- [Item 1](#1-secure-the-tmdb-api-key-via-a-server-side-proxy)'s gateway: the same deployment, App
  Check and request-signing story. Do item 1 first; this item adds routes and storage to it rather
  than standing up a second server.
- Item 15's backup envelope: the sync payload is that same versioned JSON (`format` field, allow-
  listed settings, no auth session), so the server stores what the file already proves safe.

### Decisions to make first
- [ ] **Identity**: key the user's data to their TMDB account id (verified server-side by
  calling TMDB's `GET /3/account` with their session - never trust a client-sent id), or a separate
  account system (Sign in with Apple / Google). TMDB-id is zero extra sign-in, but signed-out users
  get no sync.
- [ ] **Sync model**: whole-envelope last-write-wins (simple, fine for a few KB) vs per-record merge
  with tombstones (needed if two devices edit offline and both edits must survive). Start with
  envelope + `updatedAt`, and record the upgrade path.
- [ ] **Hosting / storage**: serverless + managed DB (Firebase/Firestore, Cloudflare Workers + D1,
  Supabase) vs a Ktor server (shares Kotlin models with `commonMain`). Weigh cost at zero users.
- [ ] **Privacy**: this is the first time the app stores user data on its own infrastructure - the
  privacy policy, Play data-safety form and App Store privacy labels all need updating, plus an
  in-app "delete my synced data" control.

### Implementation Checklist
- [ ] **Server**: `GET/PUT /sync` for the envelope (authenticated, size-capped, validated with the
  same rules as item 15's restore), `DELETE /sync` for account data deletion.
- [ ] **Client**: `SyncRepository` behind an interface - push after local changes (debounced),
  pull on start and sign-in, merge with item 15's merge semantics; works offline and catches up.
- [ ] **Web target**: give JS a persisted local store (IndexedDB/OPFS driver) or treat the server
  as its source of truth; then un-hide item 15's rows there.
- [ ] **Settings UI**: a "Sync across devices" toggle on `AccountScreen` with last-synced time.
- [ ] **Tests**: server route tests; client unit tests for push/pull/merge/conflict and offline
  catch-up with a fake transport; Compose UI test for the toggle and status row.
- [ ] **Verify**: `./gradlew :composeApp:desktopTest`, `:composeApp:compileKotlinDesktop`,
  `:composeApp:assembleDebug`, `:composeApp:compileKotlinJs`, `:composeApp:ktlintCheck`.

---

## 19. Overview Text on Upcoming Timeline Cards (Medium/Expanded Widths)
**Goal**: On medium and expanded windows the Upcoming tab's timeline cards have spare width beside
the title (`UpcomingLayoutSizes` already gives them bigger posters and a side-by-side pill). Use it
for a short overview - the episode's title and synopsis for episode rows, the movie's synopsis for
movie rows - clamped to 2-3 lines. Phones (compact) stay exactly as they are. Parked 2026-10-04
from a user observation; small.

### Data: what already exists (checked 2026-10-04)
- **Episodes - no network, no schema change.** `Episode.name` / `Episode.overview` are in the cached
  `TvSeasonDetail` (`tvSeasonDetailCache`), which the Upcoming tab now refreshes on every open
  (`TvDetailCacheRepository.refreshLatestSeasons`). Only `UpcomingMediaItem` and
  `buildUpcomingEpisodeItems` need to carry them through.
- **Movies - needs a column.** TMDB's favorites/watchlist response already includes `overview`
  (`SearchResultItem.overview`), but `trackedMedia` doesn't store it. Add a nullable `overview`
  column via `2.sqm` (schema v3, `LocalSchemaVersion.CURRENT = 3`, `verifyMigrations` will check
  it against a regenerated `2.db`), written by both `TrackedMediaRemoteMediator` and
  `TrackedMediaRepository.refreshAll`, selected by `selectUpcomingTrackedMedia`. Rows synced before
  the migration have it null until the next refresh - render nothing rather than a placeholder.

### Implementation Checklist
- [ ] `UpcomingMediaItem`: add `overview: String?` and `episodeTitle: String?`.
- [ ] Movie column + migration as above; episode fields from the season cache.
- [ ] `UpcomingMediaRow`: when `!sizes.stackedRows`, show episode title (titleSmall) and overview
  (bodySmall, `maxLines` 2-3, ellipsis) in the text column; row height must still derive from the
  poster (`TimelineEntryCard` needs a definite height for the rail) - clamp lines, don't grow.
- [ ] Blank/null overview renders nothing (TMDB often has no synopsis for future episodes).
- [ ] Tests: unit - episode builder carries name/overview, migration test for the new column;
  Compose UI - overview shown at MEDIUM/EXPANDED, absent at COMPACT, absent when blank.
- [ ] Verify the usual Gradle tasks, then check at 700dp and 900dp in both themes.

---

## 21. Native Debug Symbols for Play - CLOSED 2027-01-02: nothing to extract (won't fix)
**Goal was**: clear Play Console's v1.2.0 warning *"This App Bundle contains native code, and you've
not uploaded debug symbols"*, so native crashes in Android vitals have readable stack traces.

**Why it can't be cleared**: the app has no C/C++ of its own. Every `.so` in the AAB is a prebuilt
one from a dependency, and each publisher already stripped it (only `.dynsym` left - no `.symtab`,
no DWARF). `ndk { debugSymbolLevel = ... }` only extracts symbols from unstripped libraries, so it
has nothing to work with. Checked 2027-01-02 two ways:
- AGP's own log (`bundleRelease --info`): all 16 libraries report *"Unable to extract native debug
  metadata from ... because the native debug metadata has already been stripped"*, and the AAB has
  no `BUNDLE-METADATA/com.android.tools.build.debugsymbols/` entry (same result as the 2026-09-13
  `FULL` attempt noted in `composeApp/build.gradle.kts`).
- `llvm-readelf -S` on each arm64 library.

| Library | From | arm64 size |
|---|---|---|
| `libbarhopper_v3.so` | ML Kit bundled barcode scanning 17.3.0, via QRKit (QR transfer) | 4.8 MB |
| `libimage_processing_util_jni.so` | CameraX `camera-core` 1.4.2, via QRKit | 28 KB |
| `libsurface_util_jni.so` | CameraX `camera-core` 1.4.2, via QRKit | 5 KB |
| `libandroidx.graphics.path.so` | `androidx.graphics:graphics-path` 1.1.0, via Compose UI | 10 KB |

**What it costs**: only crashes *inside* these Google libraries show as raw addresses (plus Build
ID) in vitals. Kotlin/Java crashes are unaffected - AGP already puts R8's `mapping.txt` in the AAB.
The warning did not block v1.2.0. Google's advice for third-party libraries is to get symbol files
from the provider; none are known to be published for these (not checked with Google).

**Deliberately not done**: setting `debugSymbolLevel` anyway as future-proofing - it would do
nothing and read as if it did. Revisit only if the app gains native code of its own (NDK/CMake, or
a Kotlin/Native Android target); then `SYMBOL_TABLE` on the release build type is the fix.

Shrinking the native code (not the warning) is item 30.

---

## 22. Move `com.android.application` Out of the KMP Module (queued 2026-10-17)
**Goal**: Clear the Gradle warning "The 'org.jetbrains.kotlin.multiplatform' plugin is not compatible
with 'com.android.application' starting with Android Gradle Plugin 9.0.0". Not a code deprecation -
a build-structure migration, which is why item 20 (deprecated APIs, now shipped item 17) didn't do it.

- [ ] New `:androidApp` module applying `com.android.application`, depending on `:composeApp`; move
  `AndroidManifest.xml`, the Activity/Application classes, resources the app needs, signing and
  versioning (`release-process` skill) there.
- [ ] `:composeApp` switches to the Android KMP *library* plugin (`com.android.kotlin.multiplatform.library`).
- [ ] Update `ci.yml`/`release.yml` task paths (`:composeApp:assembleRelease` etc.) and
  `docs/ci-yml-explained.md` in the same change.
- [ ] Check JetBrains' guide first: https://kotl.in/kmp-project-structure-migration
- [ ] Then drop the AGP 9 compatibility switches in `gradle.properties` - `android.builtInKotlin=false`
  and `android.newDsl=false` - which AGP already reports as deprecated (seen 2026-10-17).

---

## 23. UI Automation on Every Platform (planned 2026-10-20)
**Goal**: The UI tests that exist today (251 Compose UI cases in 53 files under `commonTest`) run
only on desktop JVM in CI. Run the same tests on every target the app ships to, and add a few
full-flow tests, so a UI regression on any platform fails a build instead of being found by hand.

**Requirements (from the user)**: flows persist on disk and cost almost no tokens to run; cover
every target platform; easy to configure and run.

**Decision: Compose Multiplatform UI tests (`runComposeUiTest`)**, extended to every target. They
are Kotlin files in git and Gradle reports pass/fail, so no screenshots or AI reading is needed.
Options considered and rejected as the main tool:
- **Maestro** - YAML flows, cheap to run, but Android/iOS only; can't drive the Compose desktop
  window or the web canvas (tried 2026-10-17). Kept as an optional release-build smoke layer.
- **Appium (+ Mac2Driver for desktop)** - covers Android/iOS/desktop but not web; heavy setup
  (server, drivers, macOS automation-mode permission). Kept as a manual tool only.
- **Android CLI journeys** - an AI evaluates every step, so token-heavy; Android only.

**Platform support** (JetBrains docs, checked 2026-10-20 against Compose Multiplatform 1.11.1):
desktop `desktopTest`; iOS `iosSimulatorArm64Test`; Android only as instrumented tests
(`connectedAndroidTest`, `androidDeviceTest` source set - common tests can't run as local Android
unit tests); web **Wasm only** (`wasmJsTest`) - the plain `js` target this project uses is not
supported, and it renders blank today anyway (`KNOWN_BUGS.md`).

**Limits to keep in mind**: these render real screens in-process with fakes for the network. They
don't test the packaged/minified app or OS features (camera permission, notification delivery).

### Implementation Checklist
- [x] **Step 1 - iOS simulator** (done 2026-10-20): all 767 `commonTest` tests pass with
  `:composeApp:iosSimulatorArm64Test`; new `ios-tests` CI job on `macos-latest` (PR-only into
  `master`/`release/*` since 2026-10-25). The first run
  found tests reaching app-bundle-only APIs (abort the test binary) and JVM-only assumptions -
  fixed with seams: `LocalNotificationPermissionRequester`, a `Notifier` interface for the pollers,
  `MediaActionButtonsSection(scheduleNotificationJob)`, `PrivacyConsentGate(policyContent)`;
  plus `.toList()` on state-list assertions and an explicit `showReminderControls`. Rules added to
  the testing-conventions skill.
- [x] **Step 2 - Android emulator** (done 2026-10-25, CI green on PR #23): all 767
  `commonTest` tests run with `:composeApp:connectedDebugAndroidTest` (763 pass, 4 skipped on
  Android for a Compose framework bug - see `KNOWN_BUGS.md`). Needed: Espresso 3.7.0 (3.5.0 breaks
  on recent Android), no `Dispatchers.setMain` in UI tests (hung every ViewModel screen), and
  screen-size-independent tests. Found and fixed a real bug on the way: every list tab fetched
  page 1 twice. CI: `android-device-tests` job (API 35 emulator, Linux + KVM) runs only on pull
  requests into `master` or `release/*`. Its first three CI runs found failures the local foldable
  emulator didn't (animations-off setting, a dialog race, phone screen size, timing); the lessons are
  in the testing-conventions skill. Original plan: add the device-test source set
  (`androidDeviceTest` / `testInstrumentationRunner`), make it depend on the shared UI tests, run
  `:composeApp:connectedAndroidTest` locally; add an emulator CI job
  (`reactivecircus/android-emulator-runner`). Coordinate with item 22 - the module split changes
  where this configuration lives, so do whichever lands first carefully.
- [ ] **Step 3 - full-flow tests** in `commonTest`, through `App()`-level navigation with fakes:
  favorite -> appears in Upcoming; Settings region picker; Discover filters (Year / Sort by);
  long-press copy on a detail title. These are the flows checked by hand on 2026-10-17.
- [ ] **Step 4 - web**: add a `wasmJs` target (JetBrains' recommended Compose web target) next to
  or replacing `js`, then `:composeApp:wasmJsTest` in CI. Its own decision - check library
  support (Ktor, SQLDelight web driver, Coil, Napier) for wasmJs first.
- [ ] **Optional - Maestro smoke suite** (`.maestro/` in the repo): 3-5 flows on the release build
  for Android and iOS, run before tagging a release.
- [ ] Every `ci.yml` change updates `docs/ci-yml-explained.md` in the same change.
- [ ] Update `.claude/skills/testing-conventions/SKILL.md` and CLAUDE.md "Verify" with the new
  per-platform tasks.

---

## 24. Dedicated `:uiTests` Module (planned 2026-10-20, after items 22 and 23)
**Goal**: Keep all UI automation in one clearly separate place, away from app code and unit
tests, with its own Gradle tasks - without losing what makes the Compose UI tests fast and cheap
(in-process rendering, fakes, test tags).

**Why a module and not a separate repo** (decided 2026-10-20): a separate repo can only test the
built apps from outside (Maestro/Appium/Playwright). That works on Android/iOS, barely on desktop
(Appium Mac2Driver: macOS only, automation-mode permission, fragile), and not at all on web -
Compose draws the page onto one canvas, so browser tools find no elements. (Since corrected: web
mirrors its semantics into the DOM, and `web-e2e/` drives it with Playwright - 2026-12-28.) It would also mean
building/installing every app per run, testing against the live TMDB API, and keeping two repos
in step. A module in this repo keeps every platform covered.

**Depends on**: item 22 (`:composeApp` as a KMP library makes a separate Android device-test
module straightforward) and item 23 (tests already run on every platform before they move).

### Implementation Checklist
- [ ] **Step 1 - create the module**: `:uiTests` as a KMP module with the same targets as
  `:composeApp` (desktop, iOS simulator, Android, wasmJs once item 23 step 4 lands), depending on
  `:composeApp` and the Compose UI test libraries; add it to `settings.gradle.kts`.
- [ ] **Step 2 - expose what the tests need**: the composables, screen models and repository
  interfaces tests use are `internal` today - either make the needed ones `public` or add a small
  test-fixtures surface (fake repositories, `createTestDatabase()`, `TestConstant` objects) in
  `:composeApp` that `:uiTests` depends on. Prefer the narrowest surface; no `@VisibleForTesting`
  leaks into production APIs.
- [ ] **Step 3 - move the UI tests**: move every `*UiTest.kt` (and their shared helpers/fakes)
  from `composeApp/src/commonTest` to `uiTests/src/commonTest`, keeping packages; unit tests stay
  in `:composeApp`. Do it in one commit with a before/after test count (251 cases on 2026-10-20).
- [ ] **Step 4 - per-platform tasks**: `:uiTests:desktopTest`, `:uiTests:iosSimulatorArm64Test`,
  `:uiTests:connectedAndroidTest`, `:uiTests:wasmJsTest`; optionally one aggregate task
  (`./gradlew :uiTests:allUiTests`) that runs whichever targets the host machine supports.
- [ ] **Step 5 - CI**: point the UI-test jobs from item 23 at `:uiTests`; keep `:composeApp`
  unit tests in the existing verify job. Update `docs/ci-yml-explained.md` in the same change.
- [ ] **Step 6 - conventions**: update `.claude/skills/testing-conventions/SKILL.md` (new UI
  tests go in `:uiTests`) and CLAUDE.md "Verify".
- [ ] **Optional - black-box release smoke suite**: a `.maestro/` folder in this repo with 3-5
  YAML flows (launch, browse, open detail, favorite, settings) run against the release build on
  Android and iOS before tagging - the one case where outside-in testing earns its cost.
- [ ] Verify: both modules' tests pass on every platform with the same case count as before.

---

## 26. TV Targets: Android TV and Apple TV (tvOS) (researched 2026-10-28)
**Goal**: Ship MyWatchList on the living-room screen - Android TV / Google TV and Apple TV - so
users can browse what's trending, check their watchlist and see where a title streams from the
sofa. A 10-foot UI is driven by a D-pad / Siri Remote **focus** model, not touch, so this is a new
UI layer over the existing shared logic (repositories, ScreenModels, TMDB client, SQLDelight DB),
not a port of the phone screens.

The two halves are **very different in cost and risk**, so they are separate stages.

### Research findings (2026-10-28)

**Android TV - officially supported, low risk**
- Jetpack **Compose for TV** is stable: `androidx.tv:tv-material` **1.1.0** (2026-05-06) and
  `androidx.tv:tv-foundation` **1.0.0** ([release notes](https://developer.android.com/jetpack/androidx/releases/tv)).
  It is the recommended toolkit; Leanback is the legacy View-based path - don't use it.
- `tv-material` is **androidx-only**: no Compose Multiplatform artifact, so TV composables live in
  `androidMain` (or a TV module), not `commonMain`.
- The Android TV guide says mixing Compose Material with Compose Material from Compose for TV can
  cause unexpected behavior ([guide](https://developer.android.com/training/tv/playback/compose)).
  The TV screens need their own `tv-material` theme instead of reusing the phone `MaterialTheme`
  composables wholesale. Note: the guide's Gradle snippet still shows 1.0.0; use the release page.
- Can ship as the **same APK/AAB** as phone (one Play listing, TV form factor enabled in Play
  Console) or as a separate TV module. Same-APK requirements (from the manifest as it is today):
  - `<uses-feature android:name="android.software.leanback" android:required="false"/>` and
    `<uses-feature android:name="android.hardware.touchscreen" android:required="false"/>`.
  - A launcher entry with `android.intent.category.LEANBACK_LAUNCHER` and an `android:banner`
    (320x180 dp).
  - `android.hardware.camera` is already `required="false"` (QR scanner, item 15) - good, otherwise
    Play would filter the app out of TV devices. The QR **scan** side must be hidden on TV; the
    QR **show** side (item 15 stage 2) is actually a great TV feature (scan the TV from a phone).
  - `POST_NOTIFICATIONS` / WorkManager pollers (item 3) work on TV but notification UX is
    minimal on Google TV - decide whether the pollers even run there.
  - Play's TV app quality guidelines review is mandatory before TV distribution.
- Overlaps with [item 22](#22-move-comandroidapplication-out-of-the-kmp-module-queued-2026-10-17):
  the new `:androidApp` module is the natural home for the TV launcher activity/banner. Do 22 first.

**Apple TV (tvOS) - not officially supported by Compose Multiplatform, high risk**
- Kotlin/Native itself supports `tvosArm64` + `tvosSimulatorArm64` (the `tvos` hierarchy shortcut
  does **not** include `tvosSimulatorArm64` - add it explicitly).
- **Compose Multiplatform has no official tvOS target.** Maven Central (checked 2026-10-28):
  `org.jetbrains.compose.runtime:runtime-tvosarm64` exists (1.13.0-beta01), but
  `org.jetbrains.compose.ui:ui-tvosarm64` is **404** - no UI layer. Official support is tracked
  as JetBrains feature request **CMP-5686**; a community PR adding tvOS detection to the Compose
  Gradle plugin ([#5512](https://github.com/JetBrains/compose-multiplatform/pull/5512), Jan 2026)
  shows no sign of being merged.
- **Community fork** [`sajidalidev/compose-multiplatform-core`](https://github.com/sajidalidev/compose-multiplatform-core)
  (entry point `github.com/sajidalidev/compose-tvos`) publishes Compose UI, material3 and even
  `androidx.tv` tv-material for tvOS as `dev.sajidali.*`: `ui-tvosarm64` **1.12.0**,
  `material3-tvosarm64` **1.12.0-alpha03**. Needs Kotlin >= 2.3.20 (we're on 2.3.21). The README says
  it's unofficial, with no support commitment and no release schedule. An open issue
  ([#22](https://github.com/sajidalidev/compose-multiplatform-core/issues/22), 2026-09-21) reports
  material3 / navigation dependency-resolution failures on tvOS. Write-ups:
  [ProAndroidDev](https://proandroiddev.com/build-setup-targets-source-sets-and-buildsrc-for-tvos-in-a-compose-multiplatform-fork-4d9caafa30a8),
  [daily.dev](https://daily.dev/posts/my-journey-making-compose-multiplatform-work-on-tvos-and-what-i-learned-9moontaqg).
  Too risky to put a shipped app's whole UI on: it's one maintainer, it's a version behind upstream
  (we're on CMP 1.11.1, the fork tracks 1.12), and it's unclear whether resources, navigation3,
  adaptive and lifecycle are covered.
- **Our dependencies on tvOS** (Maven Central `-tvosarm64` artifacts, 2026-10-28):

  | Dependency | tvOS artifact | Note |
  |---|---|---|
  | kotlinx-coroutines | yes | |
  | kotlinx-serialization-json | yes (1.12.0) | |
  | kotlinx-datetime | yes | |
  | SQLDelight native-driver | yes (2.4.1) | we're on 2.3.2 |
  | multiplatform-settings | yes (1.3.0) | we're on 1.0.0 - bump needed |
  | Koin core | yes (4.2.2) | we're on 3.4.3 - **major** bump (3 -> 4) needed |
  | cryptography-kotlin | yes (0.6.0) | |
  | Napier | yes | |
  | Ktor client (darwin engine) | unverified (Maven Central rate-limited the check) | Ktor's docs list tvOS presets |
  | Coil 3 | **no** (`coil-core-tvosarm64` 404) | image loading needs a replacement on tvOS |
  | androidx paging-common | **no** (404) | the paged grids need a tvOS fallback |
  | Compose UI / material3 / resources | **no** (upstream) | only via the fork |

### Recommendation
1. **Stage 1 - Android TV** (do first). Officially supported, reuses everything below the UI,
   one Play listing. A small set of TV screens built with `tv-material`: Home (Trending /
   Popular rows as `LazyRow`s of focusable cards), Detail (backdrop, overview, where-to-stream,
   add to watchlist/favorites), Watchlist/Favorites, Search (on-screen keyboard / voice). Sign-in
   via TMDB's web approval flow (already used) with the URL shown as a **QR code** for the phone
   (QRose is already a dependency).
2. **Stage 2 - Apple TV, native SwiftUI over a shared Kotlin framework** (recommended path).
   Add `tvosArm64` + `tvosSimulatorArm64` to a *logic-only* shared framework (repositories,
   TMDB client, DB, ScreenModel-like state holders exposed to Swift - SKIE or KMP-NativeCoroutines
   for Flows) and write the tvOS UI in SwiftUI, which gets the tvOS focus engine, parallax posters
   and top-shelf for free. This means splitting the shared code so the logic doesn't pull in
   Compose/Coil/paging - a real refactor (overlaps with [item 24](#24-dedicated-uitests-module-planned-2026-10-20-after-items-22-and-23)'s
   module split).
3. **Alternative for stage 2 - Compose on tvOS via the fork** - only if CMP-5686 lands upstream,
   or the fork shows months of steady releases matching our CMP version. Re-check before stage 2.

### Implementation Checklist
**Stage 1 - Android TV**
- [ ] Do [item 22](#22-move-comandroidapplication-out-of-the-kmp-module-queued-2026-10-17) first
  (`:androidApp` module).
- [ ] Add `androidx.tv:tv-material` (1.1.0) / `tv-foundation` (1.0.0) to `libs.versions.toml`;
  check neither API used is deprecated (code-conventions §12).
- [ ] Manifest: leanback + touchscreen `uses-feature required="false"`, `LEANBACK_LAUNCHER`
  activity entry, `android:banner` (320x180) + TV launcher icon.
- [ ] Platform detection: `isTvPlatform()` (`UiModeManager.currentModeType ==
  UI_MODE_TYPE_TELEVISION`) next to `isMobilePlatform()` in `PlatformUtil.kt`; hide the QR
  **scanner** and other touch-only features on TV.
- [ ] TV theme (`tv-material` `MaterialTheme` with the app's color tokens) - don't mix with the
  phone's Material3 components on the same screen.
- [ ] TV screens: Home rows, Detail, Watchlist/Favorites, Search, Account/sign-in (QR to the
  approval URL). Reuse the existing ScreenModels unchanged.
- [ ] Focus: initial focus on each screen, focus restoration on back, `Modifier.focusRestorer`
  on rows; D-pad back exits detail.
- [ ] Decide whether the notification pollers (item 3) and reminders (item 16) run on TV.
- [ ] Tests: unit tests for any TV-specific state; Compose UI tests driving D-pad key events
  (`performKeyInput`) for focus movement and click on cards (testing-conventions).
- [ ] Android TV emulator profile in the `run-app` skill; Play Console TV form factor + TV
  screenshots/banner in the `release-process` skill's listing section; pass Play's TV quality
  review.

**Stage 2 - Apple TV**
- [ ] Re-check CMP-5686 / the fork's status and the Coil/paging/Ktor tvOS rows above.
- [ ] Bump the dependencies that need it to their tvOS-capable versions (Koin 4, multiplatform-settings
  1.3, SQLDelight 2.4) - each its own PR, tested on existing targets first.
- [ ] Split a Compose-free shared module (logic only) that compiles for `tvosArm64` +
  `tvosSimulatorArm64`; replace paging and Coil usages there with platform-neutral abstractions.
- [ ] Expose Flows to Swift (SKIE or KMP-NativeCoroutines - pick after checking which supports
  Kotlin 2.3.21).
- [ ] `tvApp` Xcode target (SwiftUI): Home, Detail, Watchlist/Favorites, Search, sign-in via QR.
- [ ] Top Shelf extension (trending / watchlist) - optional, later.
- [ ] Tests: Kotlin unit tests run on `tvosSimulatorArm64Test`; XCUITest smoke flow for the
  SwiftUI layer.

### Deliberately out of scope
- Video playback (trailers keep opening externally / YouTube app - same as on phone).
- Web/JS on smart-TV browsers (Tizen, webOS).
- Fire TV-specific work beyond what the Android TV build gives for free (Fire OS runs the same
  APK if it doesn't rely on Google Play services).

### Risks / open questions
- Is a TV app worth it for a *tracking* app whose main actions are browse/add? The strongest TV
  case is "what's on my watchlist that I can stream right now" plus deep links into the streaming
  apps - check that TMDB's watch-provider links open the provider's TV app.
- Typing on TV is painful: search should lean on voice input and the existing trending/discover rows.
- The tvOS fork's maintenance is the single biggest unknown - don't commit to it without a
  re-check.

---

## 27. Libraries Held Back by Kotlin 2.4 and CMP 1.13 (queued 2026-11-29)
**Goal**: Adopt what the android/skills v1.0.24 update (navigation-3, adaptive) recommends once it
works on *every* target. Checked 2026-11-29 against the published artifacts, not just the POMs:
the deciding fact for iOS/JS is the Kotlin version a library's klibs were compiled with
(`compiler_version` in the klib manifest) - a klib built by Kotlin 2.4 fails to load on Kotlin 2.3
("incompatible ABI version 2.4.0") while desktop/Android still compile, so a JVM-only build check
misses it.

### Stage 1 - Kotlin 2.4 upgrade - DONE 2026-12-08 (branch `chore/kotlin-2.4`)
Kotlin 2.3.21 -> 2.4.21 (the compose-compiler and serialization plugins follow `kotlin` in the
version catalog). CMP 1.11.1, SQLDelight 2.3.2 and the ktlint plugin needed no change.

| Library | Was | Now |
|---|---|---|
| JetBrains `navigation3-ui` + Google `navigation3-runtime` | 1.1.2 + 1.1.7 | 1.2.0 + 1.2.2 |
| JetBrains `material3.adaptive` (all four modules) | 1.3.0-rc01 | 1.3.0 |

- [x] Bump Kotlin. One new compile error: `DialogWindowUtil.kt` checked `ctx is Dialog` on a
  `ContextWrapper` - a Dialog is not a Context, so it could never match (dead since it was
  written); Kotlin 2.4 rejects it as "always false". Removed that step.
- [x] Navigation 3 1.2: no app changes - no custom `Scene`s, no `contentKey` overrides, every key
  has a unique simple name. New optional APIs still worth a look: the Result API
  (`ResultEventBus`), KMP deep links (`DeepLinkMatcher`), `NavigationBackHandler`.
- [x] Adaptive 1.3.0; "held back" comments removed from `gradle/libs.versions.toml`.
- [x] Verified with `compileKotlinIosSimulatorArm64` + `compileKotlinJs`, `assembleDebug`,
  `desktopTest` (946 passing) and `ktlintCheck`.
- Kotlin 2.5.0 and CMP 1.13.0 are out (seen 2026-12-08) - the next step, see Stage 2.

### Stage 2 - Compose Multiplatform 1.11.1 -> 1.13.0, then FlexBox / Grid (queued 2026-12-08)
**Feasibility, checked 2026-12-08 against the published artifacts: feasible on Kotlin 2.4.21, no
Kotlin 2.5 needed.**
- Klibs: CMP 1.13.0's iOS klibs (`ui`, `runtime`, `foundation`, `material3`,
  `material3-window-size-class`, `material3-adaptive-navigation-suite`) are all
  `compiler_version=2.4.20` - readable by this project's Kotlin 2.4.21. The release notes' minimum
  Kotlin is 2.4.0 for native and 2.4.20 for JS.
- Aligned libraries (release notes table): Navigation3 1.2.0 and Lifecycle 2.11.0 - what Stage 1
  already moved to. Material3 1.13.0 (= Jetpack Material3 1.5.0). Adaptive's aligned version is
  1.4.0-alpha01; stay on stable 1.3.0 (built with Kotlin 2.4.20, needs Compose >= 1.10).
- Material3 add-ons have 1.13.0 releases: `material3-window-size-class` (now 1.7.3 here) and
  `material3-adaptive-navigation-suite` (now 1.8.0 here) - move both to 1.13.0.
- Breaking changes vs this project:
  - **Android `compileSdk` 37.1 is required** (project: 37). AGP 9 DSL:
    `compileSdk { version = release(37) { minorApiLevel = 1 } }`; the 37.1 platform is installed
    locally - CI's Android SDK setup needs it too. minSdk 24 required: already 24.
  - Not used here, no action: Skottie unbundled, `compose.web.targets(...)` deleted, desktop
    `AlignedToScreen`/`CenteredOnScreen` renamed, `DragAndDropTransferAction` binary change,
    `PointerIcon.fromKeyword` deprecated.
  - Desktop distributable now strips JRE fonts by default (`stripJreFonts`) - check a packaged
    desktop build still renders text correctly; set `stripJreFonts = false` only if not.
- APIs: **`FlexBox` and `Grid` are stable in 1.13.0** (no experimental marker in the
  foundation-layout sources). `mediaQuery` / `UiMediaScope` are still `@ExperimentalMediaQueryApi`.

Steps:
- [x] Bump `compose` to 1.13.0 and the two Material3 add-ons to 1.13.0; compileSdk 37.1 (and in
  CI's SDK setup - update docs/ci-yml-explained.md with any ci.yml change). Done 2026-12-20 on
  `chore/cmp-1.13`: also `componentsResources` 1.8.0 -> 1.13.0 and `androidx-compose-ui-test`
  1.11.2 -> 1.13.0 (what Android now resolves). No ci.yml change: CI's SDK setup installs only
  platform-tools and Gradle fetches the 37.1 platform itself. Code fallout:
  - Material3 1.5 moved `ExposedDropdownMenu` out of `ExposedDropdownMenuBoxScope` into a
    top-level extension (old member HIDDEN) - `DiscoverFilterDialog` needed the import.
  - `ListItem(headlineContent = ...)` deprecated - `SettingsRow` now uses the `onClick` overload;
    `SettingsSwitchRow` the content overload (the `checked` overload announces a Checkbox).
  - `Locale.current` deprecated outside composition - new `expect fun deviceRegionCode()`, injected
    into `RegionRepositoryImpl`.
  - `Clipboard.nativeClipboard` deprecated with a default - test fake's override removed.
- [x] Verify: ktlint, assembleDebug, desktopTest, `compileKotlinIosSimulatorArm64`,
  `compileKotlinJs`, compile warnings for new deprecations, then the Maestro flows on Android and
  iOS (`maestro/run.sh`), and a packaged desktop build for the JRE-fonts change.
  2026-12-20: all compile/lint clean, no new deprecations; desktopTest 948/948, iOS simulator
  820/820; Android emulator 816/822 - the 6 failures also fail on master on the local small-phone
  AVD (pass on CI's pixel_6), so not from this upgrade. Maestro signed-out 6/6 on Android and iOS;
  packaged desktop app renders text fine (no `stripJreFonts` change needed). Signed in, all 9
  flows pass on Android and iOS, after 08 learned to dismiss the notification opt-in dialog
  (`subflows/dismiss-notification-prompt.yaml`).
- [ ] Then consider `FlexBox` where `FlowRow` is used today (detail meta/hero sections,
  `DirectedByLine`, `DiscoverFilterDialog`, `UpcomingReleasesTab`). `Grid` is a non-lazy layout,
  so it does *not* replace the app's paged `LazyVerticalGrid(GridCells.Adaptive)` lists - only
  small fixed grids, of which there are none today.
- [x] Unrelated cleanup found on the way: `WindowSizeClass.getGridColumn()` and
  `getHorizontalPadding()` in `core/WindowSize.kt` have no callers - deleted.
- [ ] When `mediaQuery` loses its experimental marker: consider it for `core/WindowSize.kt`
  (custom COMPACT/MEDIUM/EXPANDED enum over `material3-window-size-class`, which is still
  published - 1.13.0 - and not deprecated).

### Stage 3 - Kotlin 2.5 (not needed for Stage 2)
Kotlin 2.5.0 is out (seen 2026-12-08). Nothing in Stages 1-2 requires it; take it on its own once
CMP and the other libraries list it as supported, and re-run the klib check above for whatever
moves with it.

---

## 28. Search In Place From the Home Bar (queued 2026-12-26)
**Goal**: Type straight into the home screen's search bar and see results expand over the home
screen - Material 3 Expressive's full search pattern - instead of tapping a field that navigates to
the separate Search screen.

Today (M3 Expressive phase 6): the home bar is `AppBarWithSearch`, but its field is `SearchBox`, a
non-editable tap target that pushes `SearchKey`. That kept the Search screen, its back behaviour and
the Maestro flows unchanged; this item is the follow-on the user asked to keep on the list.

### Implementation Checklist
- [ ] Field: `SearchBarDefaults.InputField` bound to the `AppBarWithSearch`'s `SearchBarState`.
- [ ] Results: `ExpandedFullScreenSearchBar` on phones; `ExpandedDockedSearchBar` on medium/expanded
  windows, where full screen would hide the side-by-side detail layout.
- [ ] Move the query, filters (`ConnectedChoiceGroup`) and paged results out of the Search screen
  into composables both can host - or retire `SearchKey` once the in-place version covers it.
- [ ] Back: collapsing the expanded bar must come before leaving the tab; check Android predictive
  back and the iOS back gesture.
- [ ] Keep the search state across a result's detail screen and back (today the Search screen's
  back stack entry does this for free).
- [ ] Unit + Compose UI tests; update Maestro flows 02 and 04, which open details via the Search
  screen (`subflows/open-search-result.yaml`).

### Risks / open questions
- `AppBarWithSearch`/`ExpandedFullScreenSearchBar` are `@ExperimentalMaterial3Api`.
- Tablets: the Search screen currently gets the list-detail split; the expanded search bar is an
  overlay, so results-plus-detail side by side needs its own design.

---

## 29. TMDB Logo and Attribution Per TMDB's Logo Guidelines (queued 2026-12-29) - DONE 2026-12-29 (PR #50), except the Play Console paste at the next release
**Goal**: attribute TMDB the way https://www.themoviedb.org/about/logos-attribution and the API
Terms of Use (https://www.themoviedb.org/api-terms-of-use, Paragraph 3 - updated 2023-10-20) ask:
the official TMDB logo plus the current notice, shown prominently in the app. Attribution is a
condition of the API licence (Terms, Paragraph 1.B), not a nice-to-have.

### What the app has today
- Text only: `Res.string.tmdb_attribution_notice` - "This product uses the TMDB API but is not
  endorsed or certified by TMDB." - at the end of `AccountScreen`'s settings list and in
  `PrivacyPolicySummaryContent` (release-process skill: "Done 2026-09-12").
- **No TMDB logo anywhere**, though the Terms say "You must use the TMDB logo to identify Your use
  of TMDB".
- The notice wording is older than the current Terms.

### What TMDB requires (read 2026-12-29)
- **Notice**, placed "prominently in or on Your Application": "This [website, program, service,
  application, product] uses TMDB and the TMDB APIs but is not endorsed, certified, or otherwise
  approved by TMDB." (pick one of the bracketed words - "application" or "product").
- **Logo**: one of the five official SVGs on the logos page (primary full / short / long, alt
  long / short - all blue). It "must be less prominent than the logos or marks that primarily
  describe or identify Your Application", and must not imply endorsement.
- **Brand colours** (if anything around the logo is styled to match): primary dark blue `#0d253f`,
  secondary light blue `#01b4e4`, tertiary light green `#90cea1`.
- The pages give no size or placement rules beyond "prominently" and "less prominent than your
  own branding".

### Relevant OAS endpoints
None - presentation only.

### Implementation Checklist
- [x] Official logo: TMDB's "Alt short" SVG converted path-for-path to
  `composeResources/drawable/tmdb_logo_short.xml` (same path data, gradient stops and coordinates -
  Compose resources can't load SVG on Android; CMP 1.13's vector parser handles `aapt:attr`
  gradients). Renders on Android, iOS, web and desktop.
- [x] Variant and themes: the short logo, 16dp high (TMDB requires it less prominent than the app's
  own branding); its gradient reads on both themes, so no backing surface or recolour was needed
  (checked dark and light on Android).
- [x] `tmdb_attribution_notice` updated to the current Terms wording ("This application uses TMDB
  and the TMDB APIs but is not endorsed, certified, or otherwise approved by TMDB.").
- [x] Placement: `core/ui/attribution/TmdbAttribution` (logo + notice) ends `SettingsList` - shown
  signed in and signed out. The privacy-policy summary picks up the new wording from the same
  string. (JustWatch's credit stays on the detail screens, where its data shows.)
- [x] Logo content description in `strings.xml` (`tmdb_logo_content_description`).
- [x] `docs/play-store-listing.md` (local) and the release-process skill updated.
- [x] Hosted `privacy-policy.html` (`gh-pages` branch) updated to the new sentence (2026-12-29,
  wording only - effective date unchanged).
- [ ] Paste the updated listing description into Play Console with the next release.
- [x] Tests: `TmdbAttributionUiTest` (logo + exact notice; logo keeps TMDB's proportions) and
  `AccountScreenUiTest.testLoggedOutSettingsEndWithTheTmdbAttribution`; Maestro flows 03 and 10
  and their web-e2e mirrors assert the logo and notice.

### Open questions
- Is the logo required on every screen showing TMDB data, or is one prominent placement enough?
  The pages don't say - one clear placement plus the notice is the usual reading; check TMDB's
  forum/FAQ before shipping if unsure.

---

## 30. Drop the Bundled ML Kit Barcode Model From the Android App (queued 2027-01-02) - built and device-checked 2027-01-02
**Goal**: a smaller Android app. QRKit (the QR transfer scanner, item 15 stage 2) pulls in **both**
ML Kit barcode scanners:
- `com.google.mlkit:barcode-scanning` 17.3.0 - the **bundled** model, shipping
  `libbarhopper_v3.so`: 4.8 MB on arm64 (what a Play user downloads), about 19 MB across the four
  ABIs of the universal GitHub APK;
- `com.google.android.gms:play-services-mlkit-barcode-scanning` 18.3.1 - the **unbundled** one,
  whose model lives in Google Play services, not in the app.

Keeping only the unbundled one could save ~5 MB per Play install and ~19 MB of the GitHub APK.
It does **not** clear Play's debug-symbols warning (item 21): CameraX's and `graphics-path`'s `.so`
files stay.

- [x] Check which one QRKit 3.1.3 actually calls (2027-01-02, `javap` on its classes): only the
  public API (`BarcodeScanning`, `BarcodeScanner`, `InputImage`), which lives in the Play services
  artifact - the bundled one adds just the local model (`mlkit_vision_barcode_bundled`, barhopper,
  `libbarhopper_v3.so`). Its camera analyzer (`QRCodeAnalyzer`) also runs **ZXing** on every frame
  after ML Kit, so a code still scans while ML Kit has no model.
- [x] Exclude `com.google.mlkit:barcode-scanning` from QRKit (Android block only - iOS has no ML
  Kit), and declare `play-services-mlkit-barcode-scanning` 18.3.1 directly: it had only arrived
  through the bundled artifact, and the exclude took it out too.
- [x] `proguard-rules.pro`: dropped the `mlkit_vision_barcode_bundled` and `barhopper` keeps; the
  `com.google.mlkit` / `mlkit_common` / `mlkit_vision_common` / `mlkit_vision_barcode` keeps stay
  (the 2026-10-05 reflection NPE is in the shared API path). `bundleRelease`/`assembleRelease` build.
- [x] First scan: `com.google.mlkit.vision.DEPENDENCIES` = `barcode` in the manifest (model at
  install time, Play Store installs only). Google's page: before the download finishes, requests
  "produce no results" - no error, and ZXing covers it - so no "model not ready" UI state.
- [x] **Device check, R8 release build, 2027-01-02** (emulator, Play services 26.49.65; camera fed
  a still image with `-camera-back imagefile:`): "Receive from another device" read a QR code and
  showed "isn't a MyWatchList transfer code" - `maestro/camera/transfer-qr-scan.yaml`. To prove
  ML Kit itself decodes (not only ZXing), an **Aztec** code: QRKit asks ML Kit for all formats
  but ZXing for QR only, and both master's build and this one read it. The one
  `MlKitException: Internal error` (InputImage.getPlanes) logged per scan shows on master's build
  too - QRKit's, not new.
- [ ] Not checked: a device **without** Play services (ML Kit can't run there; ZXing should still
  read QR codes - by QRKit's code, unverified), and a real transfer between two devices (this
  change doesn't touch it).
- [x] Tests: no Kotlin changed, so no new unit/UI test; ktlint clean, `desktopTest` 1040/1040.
  New Maestro flow `maestro/camera/transfer-qr-scan.yaml` (outside the default run - it needs the
  emulator camera fed `maestro/camera/not-a-transfer-code.png`; see maestro/README.md).
- [x] Sizes (2027-01-02, release builds): native code in the AAB 19.5 MB -> 0.2 MB (16 -> 12
  `.so` files); AAB 19.7 MB -> 10.1 MB; universal release APK (what GitHub ships, ~24 MB before)
  -> 4.3 MB. Per-device Play download not measured (no runnable bundletool here); the arm64 split
  loses `libbarhopper_v3.so`, 4.8 MB.

## 31. Theme Selection in Settings: System Default / Light / Dark (queued 2027-01-02)

Today the app always follows the system theme (`AppTheme(useDarkTheme = isSystemInDarkTheme())`).
Add a setting so a user can pin Light or Dark, or keep the system default. Also makes checking
both themes (a standing rule for every visual change) a tap in the app rather than
`adb shell cmd uimode night …` / `simctl ui appearance …` / changing the Mac's appearance.

Model it on the "Use wallpaper colours" switch: `DynamicColorRepository` stores it, the Account
screen's settings section shows it, `App.kt` passes it into `AppTheme`.

- [ ] Model: an enum (`SYSTEM`, `LIGHT`, `DARK`) in `features/settings/model/`, default `SYSTEM`.
- [ ] Repository: `ThemeModeRepository` on multiplatform-settings, exposing a `StateFlow`, like
  `DynamicColorRepository`. Unknown stored values fall back to `SYSTEM`.
- [ ] `App.kt`: resolve the mode to `useDarkTheme` (`SYSTEM` -> `isSystemInDarkTheme()`) and pass it to
  `AppTheme`. `LocalIsDarkTheme` then follows it everywhere, the hero colours included.
- [ ] Settings UI: a three-option picker (radio rows or a segmented button) near "Use wallpaper
  colours", strings in `strings.xml`. Check Material3 for a ready component first.
- [ ] Android system bars: `enableEdgeToEdge()` picks status/navigation bar icon colours from the
  *system* night mode, so a pinned theme that differs from the system needs
  `enableEdgeToEdge(SystemBarStyle…)` driven by the setting, or the bar icons turn invisible.
  Keep `StatusBarOverDarkBackdrop` (hero) working on top of it.
- [ ] iOS: status bar text already follows the content behind it (iOS 17+); check the keyboard
  appearance and system sheets follow the pinned theme, or set `overrideUserInterfaceStyle` on the
  host view controller.
- [ ] Desktop and web: the setting just drives `AppTheme`; check web's `prefers-color-scheme` no
  longer wins once a mode is pinned.
- [ ] Splash: Android's splash follows the system theme before Compose starts - decide whether that
  mismatch for a pinned theme is acceptable.
- [ ] Tests: unit (repository default, round-trip, unknown value; the mode -> dark resolution),
  Compose UI (picker renders the three options, selection persists and flips `LocalIsDarkTheme`),
  a Maestro flow switching Light -> Dark -> System in Settings, and a `web-e2e/` Playwright spec
  reading the stored key from `localStorage`.
- [ ] Once it ships, let `maestro/screenshots.sh` switch the theme through the app instead of the
  device where that is simpler.
