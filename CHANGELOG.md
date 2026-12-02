# Changelog

## 1.0 — 2026-12-02

First public version.

- 2×2 home-screen clock widget, resizable, with a square face that keeps its shape at any span.
- Time in Samsung's `SECNum` clock font (Roboto fallback), stacked hours over minutes.
- Vertical date column: bold day number, light month, amber short-weekday pill.
- Transparent background, no border.
- Exact on-the-minute redraws via `AlarmManager`. Redraws on time, time-zone, locale and date
  changes, after boot and after app updates.
- Respects the phone's 12/24-hour setting and language.
- Tap opens Samsung Clock, with a fallback to the default clock app's alarms.
