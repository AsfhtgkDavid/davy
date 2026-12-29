# Changelog

All notable changes to this project will be documented in this file.

## [1.9.0] - 2026-12-29

### Added

- Local bookmarks with custom categories on both Mobile and Android TV, supporting multi-category
  assignment, category filtering, sorting by date added or title, long-press quick actions, and
  dedicated category management (create, rename, delete).
- Support for Aksor and YummyPlayer video players along with DASH streaming playback via Media3
  ExoPlayer (`davy-parsers` 1.7.0).

### Changed

- Redesigned app icon by [Sharon](https://portfolio.avatheprophet.com) (adaptive launcher icon and
  store icon).

### Fixed

- Fixed a regression on Android TV where pressing OK on the seek bar while paused did not resume
  playback ([#71](https://github.com/AsfhtgkDavid/davy/issues/71)).

## [1.8.0] - 2026-12-17

### Added

- New episode notifications for ongoing anime on mobile, with scheduled background checks, global
  and auto-track toggles, and per-anime notification controls
  ([#64](https://github.com/AsfhtgkDavid/davy/issues/64)).
- Dedicated Settings screen on both Mobile and Android TV for managing notifications, switching
  interface mode, and accessing app info.
- Translation view statistics and popularity ranking in the dub/translation selector on Mobile and
  Android TV, displaying formatted view counts, proportional popularity bars, and automatic sorting
  by popularity ([#46](https://github.com/AsfhtgkDavid/davy/issues/46)).
- About app dialog in Settings with version info, project/contact links, license, and optional
  cryptocurrency donation wallets (copyable addresses and QR codes), along with a one-time welcome
  support dialog.

### Changed

- Added a 24-hour TTL for cached dynamic parser scripts so updated parsers are refreshed
  automatically without waiting for a playback failure.

### Fixed

- Added a ProGuard/R8 keep rule for `RoomDatabase` subclasses to prevent minification issues in
  release builds.

## [1.7.0] - 2026-12-10

### Added

- Local watch history (roadmap milestone) with automatic persistence of selected dub/translation,
  video player, and exact episode playback position
  ([#22](https://github.com/AsfhtgkDavid/davy/issues/22)).
- Episode progress tracking with automatic updates for newly available episodes.
- History item removal, including a press-and-hold context menu on Android TV.

### Fixed

- Double-press input handling in the Android TV video player.
- Playback timecode display on Android TV.

## [1.6.0] - 2026-12-05

### Added

- Dynamic parser loading inside a strict sandbox, enabling remote player fixes without requiring an
  app update.
- Skip opening/ending button in the video player
  ([#24](https://github.com/AsfhtgkDavid/davy/issues/24)).
- Seamless automatic player reload when playback errors occur mid-title.
- Ukrainian localization.

### Changed

- Improved overall application performance.
- Hardened security and eliminated potential crash points.

### Fixed

- Fixed mobile rating display where ratings below 5/10 incorrectly showed all 5 stars highlighted.
- Resolved data races.

## [1.5.0] - 2026-11-22

### Added

- Manual screen rotation toggle button in the mobile player interface.
- Screen wake-lock during active video playback to prevent automatic screen timeout.
- Internationalization (i18n) support for UI localization.
- Additional unit and integration tests for improved code coverage.

### Changed

- Refactored application architecture and modular boundaries for better maintainability.

### Fixed

- Fixed Alloha player parsing and streaming issues affecting specific anime titles (e.g., *Sword Art
  Online*; credits to Jake).

## [1.4.0] - 2026-10-24

### Added

- Mobile form-factor support with responsive smartphone layout.
- Status badges indicating release progress (e.g., ongoing, completed/released).
- Test suites covering core modules and business logic.

### Changed

- Re-architected codebase into a modular structure to improve scalability and maintainability.

## [1.3.0] - 2026-09-29

### Added

- Title and episode number display inside the player overlay
  ([#25](https://github.com/AsfhtgkDavid/davy/issues/25)).
- Loading animations and error message views on several screens
  ([#34](https://github.com/AsfhtgkDavid/davy/issues/34)).

### Changed

- Hide the episode selector grid for single-episode media
  ([#29](https://github.com/AsfhtgkDavid/davy/issues/29)).
- Blocked unsupported streaming balancers ([#30](https://github.com/AsfhtgkDavid/davy/issues/30)).

### Fixed

- Playback timestamp formatting failing to display hours for videos exceeding 60 minutes
  ([#26](https://github.com/AsfhtgkDavid/davy/issues/26)).

## [1.2.0] - 2026-09-19

### Added

- Search filtering support ([#3](https://github.com/AsfhtgkDavid/davy/issues/3)).

### Changed

- Prevented on-screen keyboard from opening on search bar focus, requiring an explicit OK action.
- Improved player seeking behavior for predictable playback scrubbing.

### Optimized

- Anime details caching mechanism.

### Fixed

- Miscellaneous minor bugs and stability issues.

## [1.1.0] - 2026-08-20

### Added

- **Subtitles**: Added support for external subtitles (specifically for Alloha).
- **Playback**: Video quality options are now automatically sorted, with the highest quality
  selected by default.

### Changed

- **Performance**: Reduced the number of API requests through improved caching mechanisms.

### Fixed

- **Player**: Resolved an issue with the back button behavior in the video player
  ([#12](https://github.com/AsfhtgkDavid/davy/issues/12)).
- **UI**: Fixed the incorrect display of quality settings
  ([#11](https://github.com/AsfhtgkDavid/davy/issues/11)).
