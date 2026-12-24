<div align="center">

# SubMan

### Your subscriptions, renewals, and spending — all in one place.

An offline-first Android app to keep recurring services organized, plan renewals, and see what’s coming up.

<p>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0 and up" />
  <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.0.21" />
  <img src="https://img.shields.io/badge/UI-Jetpack_Compose-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Storage-Offline--first-149E8E" alt="Offline-first storage" />
  <img src="https://img.shields.io/badge/Version-1.0-orange" alt="Version 1.0 live-testing build" />
</p>

</div>

## At a glance

| Plan | Track | Prepare |
| --- | --- | --- |
| Compare renewal options and model what-if changes | Keep services, plans, prices, and trial dates together | Forecast upcoming costs and set a monthly spending limit |

## Screenshots

<table>
  <tr>
    <td align="center"><img src="demo-images/dashboard.png" width="220" alt="SubMan overview dashboard showing spending summary and subscription counts" /></td>
    <td align="center"><img src="demo-images/calendar.png" width="220" alt="SubMan calendar showing monthly renewal dates" /></td>
    <td align="center"><img src="demo-images/advanced.png" width="220" alt="SubMan advanced screen for scenarios and household members" /></td>
  </tr>
  <tr>
    <td align="center"><strong>Overview</strong><br />A quick financial snapshot</td>
    <td align="center"><strong>Renewal calendar</strong><br />Day, week, month, and year views</td>
    <td align="center"><strong>Advanced planning</strong><br />Scenarios and shared costs</td>
  </tr>
</table>

## What you can do

### Organize subscriptions
- Add custom services and plans, then track price, status, billing cycle, and renewal dates.
- Search, sort, filter, and archive your subscriptions.
- Keep price history and optional trial end dates.

### Plan ahead
- Browse renewals in day, week, month, and year calendar views.
- Repeat a plan, switch plans, set a custom renewal, decide later, or skip.
- Configure reminders, snooze notifications, and add a next-renewal home-screen widget.

### Understand spending
- Review monthly and annual estimates, recorded payments, category totals, and future renewal costs.
- Set a monthly spending limit and see warnings when projected costs exceed it.
- Build what-if scenarios and track household contributions.

### Take your data with you
- Create and restore a full backup.
- Import or export subscriptions as CSV.
- Export renewal dates as an iCalendar file.

> **Privacy by design:** subscription data is stored locally on the device. Currency totals remain separate; SubMan does not convert exchange rates.

## Install

Download the APK from the project’s [GitHub Releases](https://github.com/trishitkb/SubMan/releases) page and install it on a device running Android 8.0 (API 26) or later.

**Live-testing build:** version 1.0, version code 1. The current test APK is debug-signed; it is not a production-signed or Play Store-ready release.

## Build from source

### Requirements
- Android Studio with the Android SDK
- JDK 17 or later

Run these commands from the repository root:

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:assembleDebug
```

The debug APK is created at `app/build/outputs/apk/debug/app-debug.apk`.

To build the release variant:

```powershell
.\gradlew.bat :app:assembleRelease
```

The release APK is created under `app/build/outputs/apk/release/`. Configure a private production signing key before distributing a production build. **Never commit signing credentials or keystores.**

