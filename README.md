# SubMan

SubMan is an offline-first Android subscription manager for tracking recurring services, planning renewals, and seeing upcoming costs.

## Features

- Subscription catalog with custom services, plans, statuses, and renewal dates
- Day, week, month, and year renewal calendar
- Renewal planner for repeating, changing, or customizing plans, and deciding later or skipping
- Optional renewal reminders, notification actions, and a home-screen renewal widget
- Spending overview with recurring estimates, payment totals, category breakdowns, and forecasts
- Free-trial end dates and seven-day warnings
- Monthly spending limit warning
- What-if scenarios, price history, and household contribution tracking
- Full backup and restore, CSV import/export, and iCalendar export

The app stores its data locally. Currency totals are kept separate; the app does not convert exchange rates.

## Requirements

- Android 8.0 (API 26) or later
- Android Studio with the Android SDK for building

## Build and test

From the repository root, run:

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

To build the release variant:

```powershell
.\gradlew.bat :app:assembleRelease
```

The release APK is written to `app/build/outputs/apk/release/`. Configure a private production signing key before distribution; do not commit signing credentials or keystores.

## Release status

Version **1.0** (version code **1**) is the initial live-testing build. Configure a private production signing key before distribution; do not commit signing credentials or keystores. A debug-signed APK is suitable for device testing only and is not signed for Play Store publication.

