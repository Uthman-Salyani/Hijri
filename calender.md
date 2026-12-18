# Prompt: Build a Standalone Islamic (Hijri) Calendar App (Kotlin Multiplatform)

> **Purpose of this document:** Use this file as a complete product and engineering prompt to build a **standalone cross-platform (Android + iOS) application** dedicated exclusively to the **Hijri Calendar module** originally designed in **DeenFlow**, using **Kotlin Multiplatform (KMP)** and **Compose Multiplatform**. It documents every existing feature, architectural decision, and UI/widget/notification behavior from the source module, followed by concrete bug fixes, UX refinements, KMP adaptations, and feature improvements to include in the standalone app.

---

## 1. Role & Project Goal

Act as a senior Kotlin Multiplatform engineer and UI/UX designer. Build a standalone, offline-first **Islamic (Hijri) Calendar** app targeting **Android and iOS** using **Kotlin Multiplatform (KMP)**, **Compose Multiplatform (Material 3)**, **`kotlinx-datetime`**, and native platform bridges for **alarms/notifications** (`AlarmManager` on Android, `UNUserNotificationCenter` on iOS) and **home-screen widgets** (`AppWidgetProvider` on Android, **WidgetKit** on iOS).

Unlike algorithmic-only Islamic calendars that drift from local moon-sighting declarations, this app is built around **sunset-boundary progression** and **manual 29th-day moon-sighting confirmation**—so the Hijri date advances at Maghrib (sunset), pauses on the 29th for moon sighting confirmation, and stays accurate across reboots, timezone usage, and home-screen widgets without requiring a continuously running background service.

Drop all unrelated modules from the original multi-feature app (Quran, Hadith, Tasbih, Room database, and navigation back-stack to a parent Home screen) and make the **Calendar** experience the primary launch screen of the app.

---

## 2. Core Features & Architecture (Baseline Specification)

Implement the following baseline capabilities preserved from the existing module:

### 2.1 Anchor-Based Hijri Date Engine (`data/calendar/`)
Instead of running a background timer or relying purely on rigid tabular rules, persist an **anchor** (the last confirmed `HijriDate` and the real-world epoch timestamp `anchorTimestamp` when it was confirmed) and recalculate the current date on demand:

- **Data Model (`HijriDate`)**: `day: Int` (1–30), `month: Int` (1–12), `year: Int` (A.H.).
- **Month Metadata (`HijriMonths`)**:
  - English transliterated names: *Muharram, Safar, Rabi' al-Awwal, Rabi' al-Thani, Jumada al-Awwal, Jumada al-Thani, Rajab, Sha'ban, Ramadan, Shawwal, Dhu al-Qi'dah, Dhu al-Hijjah*.
  - Arabic names: *محرم, صفر, ربيع الأول, ربيع الآخر, جمادى الأولى, جمادى الآخرة, رجب, شعبان, رمضان, شوال, ذو القعدة, ذو الحجة*.
  - Helper to convert integers into **Arabic-Indic numerals** (`٠`–`٩`) for the Arabic day display.
- **Sunset-Boundary Calculator (`HijriCalendarCalculator`)**:
  - Pure, deterministic function `calculateCurrentDate(anchor, anchorTimestamp, sunsetHour, sunsetMinute, now)` returning `CalendarResult(date, needsConfirmation)` (refactored from `java.util.Calendar` to **`kotlinx-datetime`** `Instant`/`TimeZone`/`LocalDateTime` so it runs identically in `commonMain`).
  - Walks forward sunset boundary by sunset boundary (`nextSunsetBoundaryAfter`) from `anchorTimestamp` up to `now`:
    - **Days 1–28**: Automatically increments `day` by `1` at each sunset boundary.
    - **Day 29 (Moon-Sighting Gate)**: Stops auto-advancing when a sunset boundary is crossed while on day 29, returning `day = 29` with `needsConfirmation = true`. No lunar month auto-advances past the 29th without user confirmation.
    - **Day 30**: On the next sunset boundary, automatically rolls over to `day = 1` of `month + 1` (incrementing `year` when rolling from month 12 to month 1).
- **Persistence (`CalendarRepository`)**:
  - Originally stored via Android `SharedPreferences`; in KMP, back it with **`multiplatform-settings`** (wrapping `SharedPreferences` on Android and `NSUserDefaults`—ideally an App Group suite so the iOS widget can read it—on iOS) or DataStore Multiplatform to store `hijri_anchor_day`, `hijri_anchor_month`, `hijri_anchor_year`, `hijri_anchor_timestamp`, `sunset_hour`, and `sunset_minute`.
  - **Anchor Re-Checkpointing Rule**: Every time the current date is recalculated during a refresh or alarm trigger, re-save the computed date alongside `now` as the new anchor. This prevents retroactively reinterpreting past elapsed days if the user later edits the sunset time.

### 2.2 Reactive ViewModel (`ui/calendar/CalendarViewModel`)
- Expose `StateFlow` state for `currentDate: HijriDate?`, `needsConfirmation: Boolean`, and `sunsetTime: Pair<Int, Int>?`.
- Support actions:
  - `setManualDate(day, month, year)`: Saves the new anchor at `System.currentTimeMillis()` and refreshes state + widgets.
  - `setSunsetTime(hour24, minute)`: Saves sunset time, schedules the next daily sunset alarm, and refreshes state + widgets.
  - `confirmDay30()`: Sets the current month's date to day `30` and refreshes.
  - `confirmNewMonth()`: Sets the date to day `1` of the next Hijri month (wrapping month `12` → `1` and incrementing `year`) and refreshes.

### 2.3 Main Calendar Screen UI (`ui/calendar/`)
Build a clean, single-screen primary experience styled with a warm, eye-friendly Islamic palette (`WarmCreamBg = #FAF6EE`, `WarmCardBg = #FFFFFDF8`, `WarmCardBorder = #E8E0CE`, `PrimaryGreen = #153C2D`, `DeepText = #1B2B23`, `MutedText = #6B7F75`, `GoldAccent = #C59F4E`):

1. **Header**:
   - Standalone app title (`Calendar` / app name) and subtitle (*"Track Islamic dates and moon phases."* / *"Stay connected to important Islamic dates."*), with a subtle decorative divider and top-right settings/info trigger (replacing the old "Back to Home" button).
2. **Hero Date Card**:
   - Displays a crescent moon visual on the top-left, and the Arabic month name + Arabic-Indic day numeral on the top-right.
   - Centered `"Today's Date is:"` label.
   - Three-column summary row separated by vertical dividers:
     - Current **Gregorian date** (e.g., `MMM dd, yyyy`)
     - **Hijri month & day** (e.g., `Rajab 15`)
     - **Hijri year** (e.g., `1447 A.H`)
   - Empty state when no date is configured (`"No date set yet"`).
   - Hint prompt when a date is set but sunset time is not yet configured (`"Set a sunset time below to enable daily auto-update"`).
   - **Inline 29th-Day Confirmation Banner**: When `needsConfirmation == true`, display `"It's the 29th — please observe the moon and confirm:"` with two clear action buttons: **"Confirm 30th"** and **"New Month"**.
3. **Manual Date Card (`Set Hijri Date`)**:
   - Numeric inputs for `DD` (1–30), `MM` (1–12), and `YYYY`, with a pill-shaped **Submit** button.
4. **Daily Update Time Card (`Daily Update Time (Sunset)`)**:
   - Displays the currently configured sunset time in 12-hour format (`Currently: h:mm AM/PM`).
   - 12-hour `HH : MM` input with an **AM / PM** selector dropdown, converting to 24-hour time on submit.
5. **Astronomical Note Footer**:
   - Subtle informational card at the bottom noting that Islamic dates depend on moon sighting and local sunset time.

### 2.4 Daily Sunset Alarms & Moon-Sighting Notifications (Platform Bridges)
- **Android (`androidMain`)**:
  - **Channel & Notification (`NotificationHelper`)**: Creates a high-importance notification channel (`Calendar Reminders`) on Android 8.0+ (`API 26+`), requests runtime `POST_NOTIFICATIONS` permission on Android 13+ (`API 33+`), and posts a high-priority notification when the 29th sunset transition is reached (`needsConfirmation == true`):
    - Title: `"It's the 29th"`
    - Body: `"Please observe the moon and confirm the new date."`
  - **Daily Scheduling (`AlarmScheduler` & `SunsetAlarmReceiver`)**: Uses `AlarmManager` (not `WorkManager`, which defers work and misses exact sunset timing) to schedule the next sunset trigger. When `SunsetAlarmReceiver` fires, it recalculates the date, checkpoints the anchor, updates all home-screen widgets, fires the moon-sighting notification if day 29 was reached, and schedules the next day's sunset alarm.
  - **Reboot Persistence (`BootReceiver`)**: Listens for `Intent.ACTION_BOOT_COMPLETED` and reschedules the daily sunset alarm if a sunset time is stored.
- **iOS (`iosMain`)**:
  - Uses `UNUserNotificationCenter` (`UNAuthorizationOptionAlert`, `Sound`, `Badge`) for permission and scheduling.
  - Because iOS does **not** allow a local notification to wake the app silently in the background to recalculate state, compute the **exact upcoming day-29 sunset timestamp** from the current anchor + sunset time whenever the anchor or sunset time changes, and schedule a `UNCalendarNotificationTrigger` (plus optional backup reminders) directly for that 29th-day sunset.

### 2.5 Home Screen Widgets (Platform-Specific)
- **Android (`AppWidgetProvider` + `RemoteViews`)**:
  - Configured with `minWidth="250dp"`, `minHeight="120dp"`, `resizeMode="horizontal|vertical"`, `updatePeriodMillis="1800000"`.
  - Warm cream rounded container (`#FDF6E3`) with a soft gold border (`#E3D3A0`), subtle mosque skyline vector watermark (`#D4AF37` at ~`0.14` alpha), app icon on top-left, Arabic month (`#B8860B`) and bold Arabic-Indic day (`#3B2F1E`) on top-right, centered `"Today's Date is:"`, and a 3-column bottom bar (single-line Gregorian date with `maxLines="1"` + `ellipsize="end"`, Hijri month + day, Hijri year `YYYY A.H`).
  - Empty state fallback (`"Set a date in the app"`) when no anchor is stored; refreshes on date/sunset edits and `SunsetAlarmReceiver`.
- **iOS (`WidgetKit` Extension in SwiftUI)**:
  - Mirrors the same cream/gold visual design in SwiftUI (`small` / `medium` widget families).
  - Reads the shared anchor and sunset settings from an **App Group `UserDefaults` suite** and calls the shared KMP `HijriCalendarCalculator` (exported via the KMP XCFramework) to compute the live Hijri date across sunset timeline entries (`TimelineProvider` scheduled at midnight and daily sunset).

---

## 3. Known Gaps & Improvements to Implement

Address every limitation found in the original module when building the standalone app:

### A. Reliability & System Integration Fixes
1. **Fix Android 14+ Exact-Alarm Silent Failures & OEM Battery Restrictions**:
   - In the original module (`targetSdk = 36`, declaring `SCHEDULE_EXACT_ALARM`), Android 14 (`API 34+`) **denies `SCHEDULE_EXACT_ALARM` by default** on install (unlike older apps targeting lower API levels). `AlarmScheduler` checks `if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) { return }`, which **silently aborts without scheduling any alarm** or alerting the user.
   - **Improvement**:
     - Detect `!canScheduleExactAlarms()` and surface an actionable banner/prompt in the UI linking to `Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM` (and fall back to `setAndAllowWhileIdle()` if exact permission is denied, so an alarm still fires rather than doing nothing).
     - Evaluate declaring `USE_EXACT_ALARM` if Play Store policy permits for a dedicated calendar/alarm app, or guide the user clearly during onboarding.
     - Offer an optional **"High-Reliability Alarm Mode"** toggle using `AlarmManager.setAlarmClock()` (exempt from Doze and aggressive OEM battery killers such as OriginOS/Vivo, MIUI, and ColorOS, while explaining the minor status-bar alarm icon trade-off) plus a link to battery optimization exemption settings.
2. **Cross-Platform Notification Tap Action & Quick Confirmation Actions**:
   - The original `NotificationHelper.showMoonSightingNotification()` has no `contentIntent` (tapping the notification does nothing) and lacks a `POST_NOTIFICATIONS` permission check before `notify()`.
   - **Improvement**:
     - **Android**: Attach a `PendingIntent` to launch `MainActivity`, guard `NotificationManagerCompat.notify()` with an explicit `POST_NOTIFICATIONS` check on Android 13+, and add **notification action buttons** (`"Confirm 30th"` and `"New Month"`) handled by a `BroadcastReceiver` so users can resolve the 29th-day sighting from the notification shade and immediately refresh the widget.
     - **iOS**: Register a `UNNotificationCategory` with `"Confirm 30th"` and `"New Month"` `UNNotificationAction`s, handle them in `UNUserNotificationCenterDelegate` to update the shared `CalendarRepository` + reload `WidgetCenter.shared.reloadAllTimelines()`, and keep the pre-scheduled notification in sync whenever the anchor or sunset changes.
3. **Preserve Multi-Day Delay Across Day-29 Confirmation**:
   - In the original `CalendarViewModel.refresh()`, if the phone wasn't opened for multiple days after reaching day 29, `calculateCurrentDate()` returns day 29 (`needsConfirmation = true`), and `refresh()` overwrites `anchorTimestamp = now`. This discards how many days have elapsed since the 29th.
   - **Improvement**: Do **not** overwrite `anchorTimestamp` to `now` when `needsConfirmation == true` until the user explicitly confirms day 30 or day 1 of the new month—or track `pendingSinceTimestamp` separately so the UI can tell the user *"Pending confirmation since [date]"*.
4. **Refresh on Lifecycle Resume & System Time/Update Broadcasts**:
   - Currently `CalendarViewModel` only refreshes in `init {}`. If the app stays in memory across sunset and the user switches back to it, the UI displays a stale date.
   - **Improvement**:
     - Trigger `viewModel.refresh()` on `ON_RESUME` (`LifecycleEventEffect(Lifecycle.Event.ON_RESUME)`).
     - Register receivers for `ACTION_MY_PACKAGE_REPLACED`, `ACTION_TIME_CHANGED`, and `ACTION_TIMEZONE_CHANGED` alongside `ACTION_BOOT_COMPLETED` to reschedule alarms and update widgets after app updates or travel.
5. **Remove Unused Legacy Code**:
   - The original module carried unused `CalendarDialogs.kt` (`SetDateDialog`, `SetSunsetTimeDialog`) alongside `CalendarInputCards.kt`. Either remove the dead dialogs or purposefully integrate them (e.g., tapping the Hero Card opens a clean quick-edit dialog).

### B. UI/UX & Visual Design Improvements
6. **Complete the Hero Card & Screen Theme**:
   - The original `CalendarScreen.kt` left the Hero Card and input cards in unstyled default Material 3 surface colors despite the design mockup specifying a rich emerald green (`#153C2D`) hero card with subtle mosque/mountain silhouette, gold (`#C59F4E`) accents, and white/cream typography.
   - **Improvement**: Apply the full emerald-green, warm-ivory, and gold visual hierarchy from the design system across the Hero Card, input cards, confirmation buttons, and bottom astronomical disclaimer banner.
7. **Fix Input Ergonomics, Validation & Defaults**:
   - The original `PlainNumberField` uses `BasicTextField` without numeric IME options, silently drops invalid input on submit with zero feedback, leaves `isPm` defaulted to `false` (AM) for sunset, and doesn't clear or prefill inputs.
   - **Improvement**:
     - Configure `KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next / Done)` on all numeric inputs.
     - Default the sunset AM/PM selector to **PM** (or pre-populate from `currentSunset` when stored).
     - Replace raw `MM` numeric input with (or pair it with) a **Hijri Month selector dropdown** displaying both English and Arabic names so users don't have to memorize month numbers 1–12.
     - Consider using a Material 3 **`TimePicker`** dialog/sheet (while keeping quick numeric entry if desired) for sunset selection.
     - Add inline validation messages and a `Snackbar` confirmation (e.g., *"Hijri date updated to 15 Rajab 1447"*, *"Sunset alarm set for 6:24 PM"*), and clear manual input fields after successful submission.
8. **Accessibility & Localization**:
   - Add meaningful `contentDescription` strings for icons, `semantics` labels for custom `BasicTextField`s, and a platform `expect/actual` locale-aware Gregorian date formatter instead of hardcoding `Locale.US` / `SimpleDateFormat`.
   - Support dark mode gracefully using the defined `DarkColorScheme` tokens.

### C. Home Screen Widget Improvements
9. **Widget Tap-to-Open & Pending Indicator**:
   - Add `setOnClickPendingIntent` on the root widget layout so tapping the widget opens the app directly.
   - Display a subtle visual indicator (e.g., gold dot or *"Confirm moon"* badge) on the widget when `needsConfirmation == true` so users see on their home screen that the 29th-day sighting needs action.
10. **Gregorian Midnight Sync & Consistent Formatting**:
    - Fix the widget's Gregorian date format inconsistency (include year cleanly as `"MMM dd, yyyy"` or responsive sizing based on widget width, with `maxLines="1"` and `ellipsize="end"`).
    - Schedule/listen for Gregorian date rollover (`ACTION_DATE_CHANGED`) or a midnight update so the Gregorian half of the widget doesn't lag behind until the 30-minute `updatePeriodMillis` or sunset alarm.

### D. Standalone Calendar Feature Additions
Since this app is **exclusively** a Hijri Calendar app, elevate it from a single utility screen into a complete calendar experience while keeping the anchor + sunset core intact:

11. **Interactive Monthly Calendar Grid**:
    - Display a full 7-column month grid for any Hijri month, showing each Hijri day alongside its corresponding Gregorian day in a smaller sub-label.
    - Highlight **Today**, **Fridays (Jumu'ah)**, **Ayyam al-Bid (White Days: 13th, 14th, 15th)**, and **Ramadan / Dhul-Hijjah** special days.
    - Allow swiping or tapping arrows to browse previous/next months and tapping any day to inspect its details.
12. **Islamic Events & Observances**:
    - Highlight key Islamic dates (e.g., *1 Muharram – Islamic New Year*, *10 Muharram – Ashura*, *1 Ramadan – Start of Ramadan*, *Last 10 Nights*, *1 Shawwal – Eid al-Fitr*, *9 Dhu al-Hijjah – Day of Arafah*, *10 Dhu al-Hijjah – Eid al-Adha*) with optional advance reminder notifications (e.g., 1 day before or at sunset).
13. **Optional Location-Based Automatic Sunset (Offline Astronomical Calculation)**:
    - Provide an **Auto-Sunset** mode that calculates daily Maghrib/sunset time offline from device latitude/longitude (or user-selected city) using standard solar position equations, so the transition time adjusts naturally across seasons without manual edits—while keeping **Manual Sunset Time** as a first-class override.
14. **Moon Phase Visualization & Hijri–Gregorian Converter**:
    - Render a dynamic crescent/lunar phase icon matching the current Hijri day (1–30).
    - Include a **Date Converter** tool/tab to convert past or future Gregorian ↔ Hijri dates (clearly labeled as *astronomical/tabular estimate*, separate from the active moon-sighting anchor).
15. **Automated Test Suite**:
    - Add thorough `kotlin.test` unit tests in `commonTest` for `HijriCalendarCalculator` covering: multi-day advancement, day-29 freeze and `needsConfirmation` flag, day-30 → day-1 rollover, month-12 → year+1 rollover, anchor set before vs. after sunset on the same day, and timezone/DST transitions.
    - Add Compose UI tests for manual date validation, sunset AM/PM conversion, and 29th-day confirmation buttons.

---

## 4. Suggested KMP Project Structure & Tech Stack

- **Kotlin Multiplatform + Compose Multiplatform**:
  - **Android**: Min SDK 26 | Target / Compile SDK 36
  - **iOS**: iOS 15.0+ (Compose Multiplatform UI + SwiftUI `WidgetKit` extension)
- **Shared Dependencies (`commonMain`)**:
  - Compose Multiplatform (`runtime`, `foundation`, `material3`, `material-icons-extended`, `components.resources`)
  - `org.jetbrains.kotlinx:kotlinx-datetime` (replaces `java.util.Calendar` and `SimpleDateFormat` in core logic)
  - `org.jetbrains.kotlinx:kotlinx-coroutines-core`
  - `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose` (or shared state holder)
  - `com.russhwolf:multiplatform-settings` (or Jetpack DataStore Multiplatform; configured with Android `SharedPreferences` and iOS App Group `NSUserDefaults`)
- **Android Manifest Requirements (`androidMain`)**:
  - Permissions: `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED` (plus optional `ACCESS_COARSE_LOCATION` only if auto-sunset by GPS is enabled).
  - Receivers: `SunsetAlarmReceiver`, `MoonActionReceiver` (for notification actions), `BootReceiver` (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`, `TIMEZONE_CHANGED`), `HijriWidgetProvider` (`APPWIDGET_UPDATE`).

```text
HijriCalendarKMP/
├── composeApp/
│   └── src/
│       ├── commonMain/kotlin/com/example/hijricalendar/
│       │   ├── App.kt
│       │   ├── data/
│       │   │   ├── HijriDate.kt
│       │   │   ├── HijriMonths.kt
│       │   │   ├── HijriCalendarCalculator.kt  # Pure KMP using kotlinx-datetime
│       │   │   ├── IslamicEvents.kt            # Observances & White Days metadata
│       │   │   ├── SunsetCalculator.kt         # Optional offline solar sunset calculation
│       │   │   └── CalendarRepository.kt       # Multiplatform Settings + StateFlow
│       │   ├── platform/
│       │   │   ├── CalendarScheduler.kt        # expect/interface for alarms & notifications
│       │   │   ├── WidgetUpdater.kt            # expect/interface to reload widgets
│       │   │   ├── DateFormatter.kt            # expect/actual locale Gregorian formatting
│       │   │   └── PermissionHandler.kt        # expect/actual notification/alarm permission UI
│       │   └── ui/
│       │       ├── theme/                      # Color.kt, Theme.kt, Type.kt
│       │       ├── CalendarViewModel.kt
│       │       ├── CalendarScreen.kt
│       │       ├── CalendarInputCards.kt
│       │       ├── MonthGridView.kt
│       │       └── DateConverterSheet.kt
│       ├── commonTest/kotlin/                  # Cross-platform HijriCalendarCalculator tests
│       ├── androidMain/kotlin/com/example/hijricalendar/
│       │   ├── MainActivity.kt
│       │   ├── notifications/
│       │   │   ├── NotificationHelper.kt
│       │   │   ├── AlarmScheduler.kt
│       │   │   ├── SunsetAlarmReceiver.kt
│       │   │   ├── MoonActionReceiver.kt
│       │   │   └── BootReceiver.kt
│       │   ├── platform/                       # actual implementations
│       │   └── widget/
│       │       └── HijriWidgetProvider.kt      # AppWidgetProvider + RemoteViews
│       └── iosMain/kotlin/com/example/hijricalendar/
│           ├── MainViewController.kt
│           └── platform/                       # UNUserNotificationCenter & WidgetCenter reload
└── iosApp/
    ├── iosApp/                                 # SwiftUI host + UNUserNotificationCenterDelegate
    └── HijriWidgetExtension/                   # SwiftUI WidgetKit reading App Group + shared KMP logic
```

---

## 5. Acceptance Criteria

1. Launching the app on both Android and iOS opens directly to the Calendar screen with no dead navigation chrome.
2. All core Hijri date calculation (`HijriCalendarCalculator`, `HijriMonths`, `CalendarRepository`) compiles and passes `commonTest` unit tests without JVM/Android-only APIs (`java.util.Calendar`, `SimpleDateFormat`, `SharedPreferences`).
3. Setting a Hijri date (e.g., `28 Rajab 1447`) and a sunset time persists across app restarts and device reboots, and immediately reloads the home-screen widget (Android `AppWidgetProvider` and iOS `WidgetKit`).
4. On Android 14+, if `canScheduleExactAlarms()` is `false`, the app clearly prompts the user to grant exact-alarm access and falls back to `setAndAllowWhileIdle()` instead of silently skipping scheduling; when granted (or in `setAlarmClock()` mode), sunset transitions fire reliably and trigger moon-sighting notifications with working tap and quick-action buttons.
5. On iOS, changing the anchor or sunset time schedules the upcoming 29th-day moon-sighting notification via `UNUserNotificationCenter`, and notification action buttons update the shared App Group state and reload WidgetKit timelines.
6. Confirming **"Confirm 30th"** sets day `30` (which auto-rolls to `1` of the next month at the following sunset); confirming **"New Month"** immediately advances to `1` of the next month (wrapping `12` → `1` and incrementing year).
7. All numeric inputs validate bounds with clear user feedback, default sunset to PM / saved preference, and refresh automatically when returning to the app on resume.
8. Tapping the home-screen widget opens the app, and the widget cleanly handles empty state, single-line Gregorian dates, and 29th-day pending indicators without text clipping.
