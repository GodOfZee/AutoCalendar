# AGENTS.md

## What this repo is

- Single-module Android app (`:app`): Kotlin + Jetpack Compose/Material 3, `minSdk 28`, `compileSdk`/`targetSdk 36`.
- `MainActivity` only hosts `AutoCalendarApp()`; screens, components, and navigation live under `com.example.autocalendar.ui`.
- This is an in-memory interactive prototype: `data/SampleData.kt` feeds `AutoCalendarViewModel`. There is no Room, network, DI, or DataStore. `docs/LR2.md` describes the target architecture and API contracts — do not assume those classes already exist.

## Architecture contracts

- Navigation is intentionally a sealed `AppDestination` plus `destination` state in `ui/AutoCalendarViewModel.kt` (`ui/AppDestination.kt`, `ui/AutoCalendarApp.kt`); there is no Navigation Compose dependency. Keep the `when` routing and `back()` behavior in sync when adding screens.
- Domain logic (intervals, urgency, progress, formatting) lives in `model/Models.kt`; screens should call it instead of duplicating calculations. `Fluid.history` is the replacement-history source.
- All user-facing text is Russian and mostly hardcoded in Compose; `res/values/strings.xml` contains only `app_name`. Keep Russian labels unless localization is requested.
- The theme uses a fixed brand palette in `ui/theme/` with dynamic color disabled.

## Commands

- Build: `.\gradlew.bat :app:assembleDebug` (PowerShell; `./gradlew` also exists).
- Unit tests: `.\gradlew.bat :app:testDebugUnitTest`.
- Single test: `.\gradlew.bat :app:testDebugUnitTest --tests "com.example.autocalendar.FluidCalculationTest.cityModeShortensEffectiveInterval"`.
- Install: `& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r app\build\outputs\apk\debug\app-debug.apk` — `adb` is not on `PATH`.
- Requires JDK 17+ and Android SDK 36; `local.properties` holds `sdk.dir` and is gitignored. The first build needs network — offline builds fail when the Gradle cache lacks Kotlin build-tools artifacts.

## Gotchas

- Demo dates in `SampleData.kt` are relative to `LocalDate.now()`, so statuses and amounts change with the current date. Tests must pin dates (e.g. `FluidCalculationTest` uses `2026-12-11`) to stay deterministic.
- Urgency: `OVERDUE` when remaining km <= 0 or days <= 0; `SOON` when km <= 1_000 or days <= 30. Driving modes adjust the km interval: CITY 1.15, HIGHWAY 0.90, MIXED 1.00.
- Replacement validation: date `dd.MM.yyyy`, not in the future, not before the previous replacement; mileage >= previous; cost >= 0. New car: year 1950..today+1, VIN 17 chars or empty.
- Money is `Int` rubles; use `formatRubles()`, `formatKm()`, and `formatNumber()` from `Models.kt`.

## Docs and git

- `docs/LR1.md` is the FR/NFR/user-story source; `docs/LR2.md` is the architecture, UML, ADR, and prototype report. Keep FR/NFR references consistent when behavior changes.
- `docs/local/` (including the lab PDF) is gitignored; do not commit it.
- Diagrams use Mermaid. The use-case diagram uses `usecase-beta` (Mermaid 12.0+) with real `actor` declarations and `..> : include` / `..> : extend`; do not replace it with PlantUML or flowchart `person` shapes unless asked.
- No CI or formatter is configured; verify changes with `assembleDebug` and `testDebugUnitTest`. AGP's standard `lint` task exists but is not wired into a pipeline.
