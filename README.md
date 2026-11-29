# AgenticExpenseTracker

An Android expense tracker accompanying **AppFunctions: Why Clean Architecture Matters More Than Ever**. This version supports adding, editing, deleting, and filtering expenses, with a current-month total and local Room persistence. Amounts are stored as integer minor units in UAH; the monthly total includes all categories regardless of the active list filter. Months use the device's local time zone.

## Architecture (v0.1)

Compose UI → `ExpenseViewModel` → `ExpenseRepository` → Room database

The ViewModel owns validation, filtering, and monthly aggregation. Hilt supplies the repository and database, and Room exposes changes as a Flow that the ViewModel presents as StateFlow. There is intentionally no domain layer or use case layer at this stage: this conventional MVVM implementation provides the baseline for a later refactoring and lets readers compare where business rules live before adding another entry point.

The planned stages are v0.1 (UI-dependent MVVM), v0.2 (Clean Architecture), and v1.0 (AppFunctions integration). AppFunctions are not integrated yet.

## Build and test

Install JDK 17 or newer and Android SDK Platform 37, then run:

```sh
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

The minimum supported Android version is API 36. Android Studio can configure the SDK location locally; do not commit `local.properties`.
