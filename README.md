# Mono Clock

A minimal 2×2 Android home-screen clock widget: large stacked hours and minutes in Samsung's
clock number font, with the date and short weekday running vertically beside them, on a
fully transparent background.

<p align="center"><img src="docs/widget.png" alt="Mono Clock widget on a home screen" width="320"></p>

## Features

- **Big stacked time.** Hours above minutes, in Samsung's `SECNum` clock font (falls back to Roboto on other phones).
- **Vertical date column.** For example "**2**, DEC" (bold day, light month) followed by an amber "Wed" pill, reading bottom to top.
- **Transparent.** No card or border; it sits directly on your wallpaper. Works best on dark wallpapers.
- **On-the-minute updates.** An exact alarm redraws it at every minute boundary. There's no background service, and it waits while the screen is off.
- **Follows your phone.** Uses the 12/24-hour setting, language and time zone, and redraws when any of them change.
- **Tap to open Clock.** Opens Samsung Clock, or falls back to your default clock app's alarms.
- **Resizable, defaults to 2×2.** The face always keeps its square shape, centred in the space the launcher gives it.

Built and tested on a Samsung Galaxy A55 (One UI 9 / Android 17). Requires Android 8.0+ (API 26).

## Build

Requirements: Android Studio (Hedgehog or newer) or a JDK 17+ with the Android SDK (platform 35).

```bash
./gradlew assembleDebug            # Windows: gradlew.bat assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

If the SDK isn't found, create `local.properties` with `sdk.dir=/path/to/Android/Sdk`.

## Install

With the phone connected and USB debugging enabled:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Or copy the APK to the phone and open it (allow installs from that source when asked).

## Add it to the home screen

1. Touch and hold an empty area of the home screen.
2. Tap **Widgets**, find **Mono Clock**, and drag it onto the home screen.
3. To resize, touch and hold the widget and choose **Resize**.

Updating the app doesn't change the size of a widget that's already placed. Resize it, or remove it and add it again.

## Customising

All the look-and-feel values are constants at the top of
[`ClockWidgetProvider.java`](app/src/main/java/com/trivtech/monoclock/ClockWidgetProvider.java):

| Constant | What it controls |
|---|---|
| `TIME_COLOR`, `DATE_TEXT`, `PILL_BG`, `PILL_TEXT` | Colours (ARGB hex) |
| `TIME_FONT`, `TIME_WEIGHT` | Time font file in `/system/fonts` and its weight (100–900) |
| `DW`, `DH`, `DIGIT_SPACING`, `ROW_GAP`, `LEFT` | Digit size and spacing (pixels on the 480×480 face) |
| `DATE_CX` | Horizontal position of the date column |

See [AGENTS.md](AGENTS.md) for how the widget works internally.

## Project layout

```text
app/src/main/
├── AndroidManifest.xml                     receiver, permissions, package queries
├── java/com/trivtech/monoclock/
│   └── ClockWidgetProvider.java            drawing + minute scheduling
└── res/
    ├── layout/clock_widget.xml             single ImageView host
    ├── xml/clock_widget_info.xml           size (2×2), resize, picker metadata
    └── values/strings.xml
docs/widget.png                             screenshot
```

## Permissions

| Permission | Why |
|---|---|
| `USE_EXACT_ALARM` / `SCHEDULE_EXACT_ALARM` (≤ API 32) | Redraw exactly at each minute |
| `RECEIVE_BOOT_COMPLETED` | Resume updates after a restart |
| `SET_ALARM` | Required by Samsung Clock to accept the "show alarms" fallback |

The widget has no internet access and collects no data.
