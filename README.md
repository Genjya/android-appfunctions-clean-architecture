# AgenticExpenseTracker

A minimal Android starter for the article **AppFunctions: Why Clean Architecture Matters More Than Ever**. The project will evolve into an expense tracker with both a Jetpack Compose UI and Android AppFunctions as entry points, demonstrating how separating business logic from the UI helps integrate AI agents.

The intended stages are:

- **v0.1:** UI-dependent architecture.
- **v0.2:** Clean Architecture refactoring.
- **v1.0:** AppFunctions integration.

This initial project only displays the app name. It does not yet implement expense tracking or AppFunctions.

## Build

Install JDK 17 or newer and Android SDK Platform 37, then run:

```sh
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

The minimum supported Android version is API 36. Android Studio can configure the SDK location locally; do not commit `local.properties`.
