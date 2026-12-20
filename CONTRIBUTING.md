# Contributing to DAVY

Thanks for your interest in contributing to DAVY.

## Project Overview

DAVY is an Android anime app built with Kotlin, Jetpack Compose, Hilt, and ExoPlayer. The app
currently focuses on browsing anime from the current season, opening anime details, and playing
episodes.

## Before You Start

- Make sure you have Android Studio or the Android SDK installed.
- Install JDK 21 or newer.
- Ensure you have Git configured locally.
- If you plan to work on player parsers, note that parser implementations live in the separate
  repository:
    - https://github.com/AsfhtgkDavid/davy-parsers

## Development Setup

1. Clone the repository:
    ```bash
    git clone https://github.com/AsfhtgkDavid/davy.git
    cd davy
    ```

2. Sync Gradle dependencies:
    ```bash
    ./gradlew :app:dependencies
    ```

3. Build the debug app:
    ```bash
    ./gradlew assembleDebug
    ```

4. Run unit tests:
    ```bash
    ./gradlew test
    ```

   To run tests for a specific module:
    ```bash
    ./gradlew :feature:player:test
    ```

5. Run linters (Detekt + Android Lint):
    ```bash
    ./gradlew detekt lintDebug
    ```

   To auto-format code with Detekt formatting rules:
    ```bash
    ./gradlew detekt --auto-correct
    ```

6. Run the app from Android Studio or with:
    ```bash
    ./gradlew installDebug
    ```

## Recommended Workflow

1. Fork the repository.
2. Create a new branch for your change:
   ```bash
   git checkout -b feature/your-change
   ```

3. Make your changes.
4. Run unit tests, linters, and verify the debug build:
   ```bash
   ./gradlew test detekt lintDebug assembleDebug
   ```

5. Commit your work with a clear message.
6. Open a pull request with a summary of the change.

## Architecture & Module Boundaries

DAVY follows a multi-module Clean Architecture structure split into `:app`, `:core`, and `:feature`
modules. Keep logic in the right layer so modules stay decoupled and testable.

### Module Responsibilities

- **`:app`** (`di`, `navigation`, `notification`)
    - Application entry point, top-level navigation graph, Hilt wiring, and Android-level
      notification setup.
    - Should only glue modules together — avoid placing business logic or screen UI here.

- **`:core:common`** (`util`)
    - Shared, lightweight utilities and extensions used across multiple modules.
    - Keep it free of UI, data-source, and feature-specific logic.

- **`:core:domain`** (`model`, `repository`, `usecase`, `tracker`, `notification`)
    - Pure business logic: domain models, repository interfaces, use cases, and domain abstractions.
    - Must not depend on `:core:data`, `:core:ui`, or feature modules.

- **`:core:data`** (`api`, `local`, `model`, `parser`, `preference`, `repository`, `notification`,
  `di`)
    - Concrete implementations of `:core:domain` interfaces, network/API clients, local storage,
      preferences, parser integration, and DTOs/mappers.
    - Map raw API/local models to `:core:domain` models before exposing them outside this module.

- **`:core:ui`** (`component`, `theme`, `util`, shared `res`)
    - Reusable Jetpack Compose components, theme definitions, UI helpers, and shared
      resources/localizations (`values`, `values-ru`, `values-uk`).
    - Only place UI components here if they are reused across multiple features.

- **`:feature:*`** (`details`, `history`, `home`, `mode-selection`, `player`, `search`, `settings`)
    - Self-contained screens, ViewModels, UI state, and feature-specific helpers (e.g.
      `player/state`, `player/network`).
    - Split platform-specific layouts into `ui/mobile` and `ui/tv`, keeping shared state and
      ViewModel logic outside platform-specific packages.

### Dependency Rules

- **Features must not depend on each other.** Cross-feature navigation is coordinated in `:app`.
- **Features should depend on `:core:domain`, `:core:ui`, and `:core:common`** — avoid importing
  `:core:data` directly in feature modules; access data through domain repositories or use cases.
- **Data depends on Domain, never the reverse.** `:core:data` implements interfaces defined in
  `:core:domain`.
- **Mirror tests per module.** Place unit tests in the corresponding module's `src/test` directory
  following the same package structure.

## Coding Guidelines

- Follow the existing Kotlin style in the project (enforced by Detekt with `detekt-formatting`,
  Android Lint, and Compose Lint Checks in CI).
- Keep changes focused and avoid unrelated refactors.
- Prefer small, well-tested changes.
- If you add new UI, keep it consistent with the current Compose-based design.
- If you change behavior that affects playback, verify it manually if possible.

## Adding New Player Parsers

If you want to add support for new player sources or episode parsers, please work in the parser
repository:

- https://github.com/AsfhtgkDavid/davy-parsers

This project consumes parser implementations from that repository, so parser-related changes should
be made there unless the integration layer in DAVY itself must also be updated.

## Pull Request Guidelines

Please include:

- A short description of the problem you solved
- The motivation behind the change
- Screenshots or screen recordings when the UI changes
- Notes about any manual testing you performed

## Questions

If you are unsure where to start, open an issue or contact the maintainers before starting
significant work.
