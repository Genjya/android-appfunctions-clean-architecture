# AgenticExpenseTracker

An Android expense tracker accompanying **AppFunctions: Why Clean Architecture Matters More Than Ever**. Add, edit, delete, and filter expenses stored locally with Room. Amounts are stored in UAH minor units; the current-month total includes all categories and uses the device's local time zone.

## Architecture

The v0.1 baseline used **Compose UI → ExpenseViewModel → ExpenseRepository → Room**. Validation, parsing, filtering, and monthly aggregation lived in the ViewModel. This made the rules depend on a UI lifecycle, while direct repository access could bypass validation. The shared expense model was also a Room entity.

The v0.2 refactoring keeps a single app module but separates responsibilities:

- **Presentation:** Compose and `ExpenseViewModel` manage screen state, lifecycle, formatting, and messages.
- **Domain:** independent expense models, repository contract, structured validation, and save, delete, monthly-total, and filter operations. These classes use no Android, Room, Compose, or lifecycle APIs.
- **Data:** Room entities and DAO, entity mapping, and `RoomExpenseRepository`, which implements the domain contract. The existing database table and version are retained.

Dependencies point toward the domain. Hilt assembles the components outside it. Domain operations can run without a ViewModel. In v1.0, Compose and the Android AppFunctions service both call `SaveExpenseUseCase` and write to the same Room database.

This separation adds files and mapping code to a small application. It improves independent reuse and testing, but is a trade-off rather than a requirement for every app. Filtering and aggregation still work on the observed in-memory list; a larger dataset may justify repository queries. The current summary includes all categories regardless of the active list filter.

The project shows three stages: v0.1 (UI-dependent MVVM), v0.2 (Clean Architecture), and v1.0 (AppFunctions integration).

## Build and test

Install JDK 17 or newer and Android SDK Platform 37, then run:

```sh
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

The minimum supported Android version is API 36. Android Studio can configure the SDK location locally; do not commit `local.properties`.

## Try the AppFunction

The demo exposes one operation, `addExpense`. It accepts a UAH amount as decimal text, a description, and a category. The service validates and saves the expense through the same use case as the Compose screen.

On a device or emulator that supports Android AppFunctions, install the debug APK and inspect the registered function:

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell cmd app_function list-app-functions --package com.genjya.expensetracker
```

After the function appears in the list, invoke it:

```sh
adb shell "cmd app_function execute-app-function \
  --package com.genjya.expensetracker \
  --function 'com.genjya.expensetracker.appfunctions.BaseExpenseAppFunctionService#addExpense' \
  --parameters '{\"params\":{\"amount\":\"120,50\",\"description\":\"Lunch\",\"category\":\"Food\"}}'"
```

Open the app and check that **Lunch** appears in the expense list for **120.50 UAH**. Repeat with `120,505` to check that the function reports invalid input and creates no additional expense. Each successful invocation adds a new entry.

With a compatible agent that has access to the function, try “Record 120.50 UAH for lunch in the Food category.” See the [official Android testing guide](https://developer.android.com/ai/appfunctions/add-appfunctions#verify-appfunction-integration) for agent setup.
