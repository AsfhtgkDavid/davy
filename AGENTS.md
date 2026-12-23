# AGENTS.md

Guide for AI coding agents working in the **DAVY** repository — an Android anime app (phones,
tablets, Android TV / Google TV) built with Kotlin, Jetpack Compose, Hilt, Room 3, and
Media3/ExoPlayer.

## Tech Stack & Environment

- **Language / JDK:** Kotlin 2.4, JDK 21
- **Android:** AGP 9.5, `minSdk 26`, `targetSdk 36`, `compileSdk 37`
- **UI:** Jetpack Compose (Material 3 for mobile, `androidx.tv:tv-material` for Android TV),
  Navigation Compose with `@Serializable` destinations, Coil 3
- **DI / Codegen:** Hilt + KSP
- **Data / Async:** Room 3 (`androidx.room3`), Retrofit + OkHttp + `kotlinx.serialization`, Paging
  3, WorkManager, Coroutines & `Flow`
- **Player / Parsers:** Media3 ExoPlayer. Video source/episode parsers live in a separate repository
  (`https://github.com/AsfhtgkDavid/davy-parsers`, consumed via `dev.daika:davy-parsers`) — only
  touch integration code here.
- **Testing:** JUnit 4, MockK, `kotlinx-coroutines-test`, Kover coverage

## Project Structure

Multi-module Clean Architecture split into `:app`, `:core:*`, and `:feature:*`:

```text
DAVY/
├── app/                     # App entry point, top-level navigation (navigation/), Hilt wiring (di/), Android notifications
├── core/
│   ├── common/              # Pure shared utilities (util/) — no UI, data-source, or feature logic
│   ├── domain/              # Pure business logic: model/, repository/, usecase/, tracker/, notification/
│   ├── data/                # Implementations of :core:domain: api/, local/ (Room), model/ (DTOs), parser/, preference/, repository/, notification/, di/
│   │   └── schemas/         # Exported Room schema JSONs for DavyDatabase AutoMigrations
│   └── ui/                  # Shared Compose components (component/), theme (theme/), UI helpers (util/), and shared resources (res/)
└── feature/
    ├── bookmarks/           # Bookmarks & user-created categories (ui/mobile, ui/tv, ui/util)
    ├── details/             # Anime details screen (ui/component, ui/mobile, ui/tv)
    ├── history/             # Watch history screen (ui/mobile)
    ├── home/                # Home / seasonal lineup screen (ui/mobile, ui/tv)
    ├── mode-selection/      # Mobile vs TV mode picker (ui/)
    ├── player/              # Video playback, mirror failover & state (network/, state/, ui/component, ui/mobile, ui/tv)
    ├── search/              # Catalog search & filters (ui/mobile, ui/tv)
    └── settings/            # App settings & about screen (ui/mobile, ui/tv, ui/util)
```

Root configuration files:

- `settings.gradle.kts` — module registry
- `build.gradle.kts` — Detekt setup across all subprojects and Kover coverage aggregation
- `gradle/libs.versions.toml` — version catalog
- `detekt.yml` & `.editorconfig` — static analysis and formatting rules
- `CONTRIBUTING.md` — architecture, workflow, and PR guidelines

## Architecture & Module Boundaries

- **No cross-feature dependencies.** Feature modules (`:feature:*`) must never depend on each other;
  coordinate cross-feature navigation in `:app` (`navigation/AppNavigation.kt`).
- **Strict layer direction:**
    - `:feature:*` → `:core:domain`, `:core:ui`, `:core:common` (never import `:core:data` directly
      in feature modules).
    - `:core:data` → `:core:domain` (never the reverse). Map DTOs and Room entities to domain models
      before exposing them outside `:core:data`.
    - `:core:domain` → pure business logic only; must not depend on `:core:data`, `:core:ui`, or any
      `:feature:*`.
- **Keep screen-specific DI bundles in their feature module.** Do not put ViewModel-shaped use-case
  wrapper classes (e.g., `DetailsBookmarkUseCases`, `BookmarksScreenUseCases`) in `:core:domain` —
  define them in the consuming `:feature:*` module.
- **`:app` is glue only.** Avoid placing business logic or screen UI in `:app`.
- **`:core:ui` is for cross-feature reuse only.**
    - Place a component or helper in `:core:ui` only if it is reused across multiple features (or by
      `:core:ui` itself).
    - Put reusable `@Composable` widgets in `core.ui.component`, and pure display/formatting helpers
      (e.g., enum-to-string extensions) in `core.ui.util`.
    - Keep single-feature UI helpers inside that feature's `ui/util/` or `ui/component/`.
- **Platform separation inside `:feature:*`:**
    - Keep ViewModels, UI state, and `@Serializable` destinations at the feature root package.
    - Split layouts into `ui/mobile` and `ui/tv`.
    - Never import from `ui/mobile` inside `ui/tv` or vice versa — extract shared UI
      helpers/components into `ui/util` or `ui/component`.
- **Organize Hilt modules by concern in `:core:data/di/`.** Keep Room database & DAO providers in
  `DatabaseModule`, and group feature/domain bindings in dedicated modules (e.g., `BookmarkModule`,
  `NotificationModule`, `OnboardingModule`, `NetworkModule`, `ParserModule`).

## Implementation Guidelines

### ViewModels & Coroutines

- Expose screen state as `StateFlow` using
  `.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), initialValue)`.
- Run repository/database writes on `viewModelScope` (not solely in a composable's
  `rememberCoroutineScope`) so dismissing a sheet/dialog or rotating the device cannot cancel an
  in-flight write.
- Always rethrow `CancellationException` when catching generic exceptions in coroutines.

### Room Database (`:core:data/local`)

- DAVY uses **Room 3** (`androidx.room3.*`) with exported schemas in
  `core/data/schemas/dev.daika.davy.core.data.local.DavyDatabase/`.
- Any schema change must increment `DavyDatabase`'s version, configure an `AutoMigration` or
  explicit `Migration`, and commit the updated schema JSON.
- Avoid duplicating complex SQL strings across DAO methods; extract shared queries into
  `private const val`.

### UI, TV Support & Localization

- Maintain visual and behavioral parity between Mobile (Material 3) and Android TV
  (`androidx.tv.material3`) where applicable.
- On Android TV, manage D-pad focus explicitly (`FocusRequester`, `focusProperties`) and apply
  `ignoreUnpairedSelectKeyUp()` on dialogs/menus opened via long-press so the key-up event does not
  accidentally trigger the focused action.
- Update all three localization files in `:core:ui` together whenever adding or changing user-facing
  strings:
    - `core/ui/src/main/res/values/strings.xml` (English, default)
    - `core/ui/src/main/res/values-ru/strings.xml` (Russian)
    - `core/ui/src/main/res/values-uk/strings.xml` (Ukrainian)

### Code Style & Static Analysis

CI enforces **Detekt** (`maxIssues: 0`, including `detekt-formatting`), **Android Lint**
(`abortOnError = true`, `checkDependencies = true`), and **Slack Compose Lint Checks**. Key rules to
keep in mind:

- `.editorconfig`: Android Studio ktlint style, 4-space indentation, 120-char max line length,
  PascalCase allowed for `@Composable` functions.
- `detekt.yml`:
    - `LongMethod` (threshold 60; ignored on `@Composable` and tests)
    - `LongParameterList` (6 for functions, 7 for constructors; default params and data classes
      ignored)
    - `TooManyFunctions` (threshold 11 per file/class/interface/object; excluded in tests)
    - `MagicNumber` (ignored on `@Composable`, `@Preview`, tests, and `.kts`)
    - `MatchingDeclarationName` (a file with a single top-level class/object/interface must match
      its name)
- Avoid unlabeled `Pair`/`Triple` in UI/domain state when a small named `data class` makes the
  intent clear.

### Testing & Coverage

- Mirror unit tests in each module's `src/test/java/...` directory matching the production package
  structure.
- Every new preference store, repository, use case, ViewModel, and non-trivial mapper should have
  unit tests.
- When adding a new `:core:*` or `:feature:*` module with business logic/ViewModels, register it in
  root `build.gradle.kts` under `dependencies { kover(project(...)) }` so CI coverage
  (`koverXmlReport`) includes it.

## Git & Commit Workflow

- **Atomic commits by layer.** Do not dump an entire feature or large refactor into a single commit.
  Split changes into logical, reviewable commits (aim for ~300–500 lines max per commit) following
  module boundaries:
    1. `:core:domain` (models, repository interfaces, use cases, unit tests)
    2. `:core:data` (Room entities/DAOs/migrations, preferences, repositories, DI, unit tests)
    3. `:core:ui` (shared components, helpers, localized strings)

    4. `:feature:*` — **one commit per feature module** (never mix multiple `:feature:*` modules in
       the
       same commit; within a large feature module, further split ViewModel/tests, `ui/mobile`, and
       `ui/tv`)
    5. `:app` (navigation & module wiring)

- **Every commit must compile.** Run fast, module-scoped checks (e.g., `./gradlew :core:data:test`)
  before each intermediate commit, and run the full verification suite once after the final commit.
- **Do not sign commits.** Always pass `--no-gpg-sign` (`git commit --no-gpg-sign ...`) and never
  add `Signed-off-by:` trailers. The human author reviews and signs the branch after inspection.
- **Conventional Commits & AI attribution.** Use Conventional Commits (`feat:`, `fix:`, `refactor:`,
  `test:`, `chore:`) and append an `Assisted-by:` trailer marked `(unreviewed)` to every commit
  message:
  ```text
  feat(bookmarks): add Room entities and category DAO

  Assisted-by: <Agent Name> (unreviewed)
  ```

  The human author is expected to remove (unreviewed) only after reviewing the changes (e.g., during
  git rebase -i -S).

- **Keep diffs focused.** Never mix unrelated refactors or formatting changes into a feature commit,
  and never use `--no-verify`.

## Verification Commands

Run these before finishing changes (CI runs `detekt`, `lintDebug`, and `koverXmlReport`):

```bash
# Run all unit tests (or target a single module, e.g. :feature:bookmarks:test)
./gradlew test

# Run Detekt (including formatting checks) and Android + Compose Lint
./gradlew detekt lintDebug

# Auto-fix Detekt formatting issues
./gradlew detekt --auto-correct

# Verify debug APK build
./gradlew assembleDebug

# Full pre-PR verification
./gradlew test detekt lintDebug assembleDebug
```
