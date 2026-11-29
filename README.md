# AgenticExpenseTracker

An Android expense tracker accompanying **AppFunctions: Why Clean Architecture Matters More Than Ever**. Add, edit, delete, and filter expenses stored locally with Room. Amounts are stored in UAH minor units; the current-month total includes all categories and uses the device's local time zone.

## Architecture

The v0.1 baseline used **Compose UI → ExpenseViewModel → ExpenseRepository → Room**. Validation, parsing, filtering, and monthly aggregation lived in the ViewModel. This made the rules depend on a UI lifecycle, while direct repository access could bypass validation. The shared expense model was also a Room entity.

The v0.2 refactoring keeps a single app module but separates responsibilities:

- **Presentation:** Compose and `ExpenseViewModel` manage screen state, lifecycle, formatting, and messages.
- **Domain:** independent expense models, repository contract, structured validation, and save, delete, monthly-total, and filter operations. These classes use no Android, Room, Compose, or lifecycle APIs.
- **Data:** Room entities and DAO, entity mapping, and `RoomExpenseRepository`, which implements the domain contract. The existing database table and version are retained.

Dependencies point toward the domain. Hilt assembles the components outside it. Domain operations can run without a ViewModel, so a future AppFunctions adapter can call the same validation and operations as the UI. AppFunctions are not integrated yet.

This separation adds files and mapping code to a small application. It improves independent reuse and testing, but is a trade-off rather than a requirement for every app. Filtering and aggregation still work on the observed in-memory list; a larger dataset may justify repository queries. The current summary includes all categories regardless of the active list filter.

The planned stages are v0.1 (UI-dependent MVVM), v0.2 (Clean Architecture), and v1.0 (AppFunctions integration).

## Build and test

Install JDK 17 or newer and Android SDK Platform 37, then run:

```sh
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

The minimum supported Android version is API 36. Android Studio can configure the SDK location locally; do not commit `local.properties`.
