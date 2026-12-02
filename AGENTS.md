# AGENTS.md

Guidance for AI coding agents (and humans) working on this repository.

## What this is

Mono Clock is a single-widget Android app: a 2×2 home-screen clock with no launcher activity.
It's plain Java with no AndroidX or third-party dependencies, and one source file.

- Package / applicationId: `com.trivtech.monoclock`
- `minSdk 26`, `compileSdk 35`, `targetSdk 35`, AGP 8.7.3, Gradle 8.14 (wrapper)
- Primary test device: Samsung Galaxy A55 (SM-A556E), One UI 9 / Android 17 (API 37),
  density 420 (1 dp = 2.625 px), 5-column home grid (cell ≈ 72 × 97 dp)

## Commands

```bash
./gradlew assembleDebug                                    # build
adb install -r app/build/outputs/apk/debug/app-debug.apk   # install on a connected phone
adb shell screencap -p /sdcard/shot.png && adb pull /sdcard/shot.png   # look at the result
adb logcat -d | grep -E "START u0|Permission Denial|AndroidRuntime"    # debug taps / crashes
adb shell dumpsys alarm | grep monoclock                   # confirm the next-minute alarm
```

There are no unit tests. Verify every change on a real device: build, install, take a
screenshot and inspect it. On Windows PowerShell, don't use `adb exec-out screencap -p > file`,
because the redirect corrupts the PNG. Use `screencap` to `/sdcard` and then `adb pull`.

## Architecture

Everything lives in `app/src/main/java/com/trivtech/monoclock/ClockWidgetProvider.java`.

1. **Rendering.** `RemoteViews` can't host custom views, and a custom-font `TextClock` isn't
   reliable across launchers, so the whole face is drawn into a **480×480 transparent ARGB
   `Bitmap`** (`drawFace`) and pushed with `setImageViewBitmap`. The layout is a single
   `ImageView` with `scaleType="fitCenter"`, so the face stays square whatever span the
   launcher assigns.
   - Time: four digits, each centred in a `DW × DH` cell (2 rows × 2 columns). Text size is
     computed so the glyph height of "0" equals `DH`.
   - Date column: drawn on a canvas rotated −90° about `(DATE_CX, SIZE/2)`, so it reads bottom to top.
     The day number is bold (Roboto `wght` 800), then ", MON" light (`wght` 300), then a gap,
     then the weekday pill. The date shrinks if long month names would overflow.
2. **Scheduling.** `scheduleNextTick` sets a non-wakeup `AlarmManager.RTC` exact alarm for the
   next minute boundary (`setExact`, or `setWindow` if exact alarms aren't allowed). The alarm
   broadcasts `com.trivtech.monoclock.TICK` back to the provider, which redraws and reschedules.
   The alarm is cancelled in `onDisabled`.
3. **Redraw triggers.** `APPWIDGET_UPDATE`, `TICK`, `TIME_SET`, `TIMEZONE_CHANGED`,
   `DATE_CHANGED`, `LOCALE_CHANGED`, `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`.
4. **Tap.** Opens Samsung Clock via `getLaunchIntentForPackage("com.sec.android.app.clockpackage")`,
   falling back to `AlarmClock.ACTION_SHOW_ALARMS`.

## Gotchas (learned the hard way)

- **Samsung's system font ignores weight requests.** `sans-serif-light` and
  `Typeface.create(tf, weight, italic)` render at the same weight. To get real weights, load
  variable fonts directly from `/system/fonts` with
  `new Typeface.Builder(file).setFontVariationSettings("'wght' N")`, and always provide a
  fallback (`systemFont()` returns `null` if the file is missing).
  - `SECNumFixed-VF.ttf` is Samsung's clock digits (tabular). `Roboto-Regular.ttf` is a variable font.
- **Samsung Clock rejects `ACTION_SHOW_ALARMS`** unless the caller holds
  `com.android.alarm.permission.SET_ALARM`. Launching by package needs a `<queries>` entry
  (package visibility, API 30+).
- **Placed widgets keep their span** after an app update; spans only apply on a fresh placement.
- **Home cells are taller than wide** on One UI, so a 2×2 span is portrait. Keep
  `minWidth`/`minHeight` ≤ about 110 dp so the launcher offers 2×2.
- Keep the bitmap small (480×480 ARGB ≈ 0.9 MB). RemoteViews bitmaps have a size cap.
- Don't introduce a foreground service or `ACTION_TIME_TICK`. `TIME_TICK` can't be declared
  in the manifest, and the alarm approach is cheaper on battery.

## Conventions

- Visual tuning goes in the constants at the top of the provider. Don't scatter magic numbers.
- Keep the app dependency-free and in Java unless there's a clear reason to change.
- Respect `DateFormat.is24HourFormat(context)` and `Locale.getDefault()`. Never hard-code English strings in the face.
- The widget must stay transparent and readable on dark wallpapers. If you add a background,
  make it optional.
- Commits: short imperative subject (e.g. "Make month text light weight").
