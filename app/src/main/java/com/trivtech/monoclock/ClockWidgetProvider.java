package com.trivtech.monoclock;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Build;
import android.provider.AlarmClock;
import android.text.format.DateFormat;
import android.widget.RemoteViews;

import java.util.Calendar;
import java.util.Locale;

/**
 * 2x2 seven-segment clock. Android widgets cannot host custom views, so the
 * face is drawn into a bitmap and redrawn by an alarm at every minute boundary.
 */
public final class ClockWidgetProvider extends AppWidgetProvider {
    private static final String ACTION_TICK = "com.trivtech.monoclock.TICK";
    private static final String SAMSUNG_CLOCK = "com.sec.android.app.clockpackage";

    // Transparent widget (no card or border): white time, soft grey date, per-weekday colour pill
    private static final int TIME_COLOR = 0xFFFFFFFF;
    private static final int DATE_TEXT = 0xFFE4E5E8;
    // Weekday pill colours, one per day, indexed by Calendar.DAY_OF_WEEK - 1 (Sunday first).
    // Each pair is a dark tinted background with a bright text of the same hue.
    private static final int[] PILL_BG = {
            0xFF4A1E22, // Sun  red
            0xFF4A2C18, // Mon  orange
            0xFF4A3B1E, // Tue  amber
            0xFF1E3F26, // Wed  green
            0xFF163D44, // Thu  teal
            0xFF1E2E4F, // Fri  blue
            0xFF35224C, // Sat  purple
    };
    private static final int[] PILL_TEXT = {
            0xFFFF7A80, // Sun
            0xFFFFA25C, // Mon
            0xFFFFBE55, // Tue
            0xFF7EE08F, // Wed
            0xFF6FD6E8, // Thu
            0xFF8AB4FF, // Fri
            0xFFC59BFF, // Sat
    };

    // Time font: Samsung's clock number font (fixed-width digits), from /system/fonts
    private static final String TIME_FONT = "SECNumFixed-VF.ttf";
    private static final int TIME_WEIGHT = 400;

    // Canvas and digit geometry (px on a 480x480 face)
    private static final int SIZE = 480;
    private static final float DW = 106f, DH = 170f;
    private static final float DIGIT_SPACING = 20f, ROW_GAP = 34f;
    private static final float DATE_CX = SIZE - 66f; // date column centre, against the right edge
    private static final float LEFT = 62f;
    private static final float TOP = (SIZE - (DH * 2 + ROW_GAP)) / 2f;

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        render(context, manager, appWidgetIds);
        scheduleNextTick(context);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (ACTION_TICK.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
                || Intent.ACTION_DATE_CHANGED.equals(action)
                || Intent.ACTION_LOCALE_CHANGED.equals(action)
                || Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            int[] ids = manager.getAppWidgetIds(new ComponentName(context, ClockWidgetProvider.class));
            if (ids.length > 0) {
                render(context, manager, ids);
                scheduleNextTick(context);
            }
        }
    }

    @Override
    public void onDisabled(Context context) {
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        if (alarms != null) alarms.cancel(tickIntent(context));
    }

    private static void render(Context context, AppWidgetManager manager, int[] ids) {
        Bitmap face = drawFace(context, Calendar.getInstance());
        // Open the Clock app's main screen; fall back to the generic "show alarms" intent.
        Intent openClock = context.getPackageManager().getLaunchIntentForPackage(SAMSUNG_CLOCK);
        if (openClock == null) openClock = new Intent(AlarmClock.ACTION_SHOW_ALARMS);
        openClock.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent click = PendingIntent.getActivity(context, 0, openClock,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        for (int id : ids) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.clock_widget);
            views.setImageViewBitmap(R.id.clock_face, face);
            views.setOnClickPendingIntent(R.id.clock_widget_root, click);
            manager.updateAppWidget(id, views);
        }
    }

    private static void scheduleNextTick(Context context) {
        AlarmManager alarms = context.getSystemService(AlarmManager.class);
        if (alarms == null) return;
        Calendar next = Calendar.getInstance();
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        next.add(Calendar.MINUTE, 1);
        long at = next.getTimeInMillis();
        PendingIntent pi = tickIntent(context);

        // RTC (non-wakeup): fires on time while the screen is on and waits while the phone sleeps.
        boolean exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms();
        if (exact) {
            alarms.setExact(AlarmManager.RTC, at, pi);
        } else {
            alarms.setWindow(AlarmManager.RTC, at, 1000, pi);
        }
    }

    private static PendingIntent tickIntent(Context context) {
        Intent intent = new Intent(context, ClockWidgetProvider.class).setAction(ACTION_TICK);
        return PendingIntent.getBroadcast(context, 1, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    // ---- Drawing ----

    static Bitmap drawFace(Context context, Calendar now) {
        Bitmap bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        // No card or border: the bitmap stays transparent so the wallpaper shows through.

        boolean is24 = DateFormat.is24HourFormat(context);
        int hour = is24 ? now.get(Calendar.HOUR_OF_DAY) : now.get(Calendar.HOUR);
        if (!is24 && hour == 0) hour = 12;
        int minute = now.get(Calendar.MINUTE);
        int[] digits = {hour / 10, hour % 10, minute / 10, minute % 10};

        // Time digits in Samsung's clock number font; each digit centred in its cell.
        Paint timePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        timePaint.setColor(TIME_COLOR);
        timePaint.setTextAlign(Paint.Align.CENTER);
        Typeface timeFace = systemFont(TIME_FONT, TIME_WEIGHT);
        if (timeFace == null) timeFace = systemFont("Roboto-Regular.ttf", TIME_WEIGHT);
        if (timeFace != null) timePaint.setTypeface(timeFace);

        // Size the text so a digit's height fills the cell height.
        timePaint.setTextSize(100f);
        android.graphics.Rect probe = new android.graphics.Rect();
        timePaint.getTextBounds("0", 0, 1, probe);
        timePaint.setTextSize(100f * DH / probe.height());

        for (int i = 0; i < 4; i++) {
            float x = LEFT + (i % 2) * (DW + DIGIT_SPACING);
            float y = TOP + (i / 2) * (DH + ROW_GAP);
            c.drawText(String.valueOf(digits[i]), x + DW / 2f, y + DH, timePaint);
        }

        drawDate(c, now);
        return bmp;
    }

    private static Typeface systemFont(String fileName, int weight) {
        try {
            java.io.File file = new java.io.File("/system/fonts/" + fileName);
            if (!file.canRead()) return null;
            return new Typeface.Builder(file)
                    .setFontVariationSettings("'wght' " + weight)
                    .build();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static Typeface roboto(int weight) {
        return systemFont("Roboto-Regular.ttf", weight);
    }

    private static void drawDate(Canvas c, Calendar now) {
        Locale locale = Locale.getDefault();
        String weekday = String.format(locale, "%ta", now);            // "Wed"
        String day = String.valueOf(now.get(Calendar.DAY_OF_MONTH));                // bold
        String month = ", " + String.format(locale, "%tb", now).toUpperCase(locale); // light

        float cx = DATE_CX;

        // Everything in the right column reads bottom-to-top.
        // After rotate(-90) about (cx, SIZE/2): rotated (u, v) -> widget
        // x = cx + (v - SIZE/2), y = SIZE/2 - (u - cx). So +u points up the widget.
        c.save();
        c.rotate(-90f, cx, SIZE / 2f);
        float baseX = cx - SIZE / 2f + TOP;   // u at the bottom of the digit block
        float span = DH * 2 + ROW_GAP;

        Paint datePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        datePaint.setColor(DATE_TEXT);
        datePaint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        datePaint.setTextSize(58f);
        datePaint.setLetterSpacing(0.02f);
        Paint monthPaint = new Paint(datePaint);
        // Samsung's system font has no weights, so use the variable Roboto file directly.
        Typeface heavy = roboto(800), light = roboto(300);
        if (heavy != null && light != null) {
            datePaint.setTypeface(heavy);
            monthPaint.setTypeface(light);
        } else {
            monthPaint.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        }

        Paint pillText = new Paint(Paint.ANTI_ALIAS_FLAG);
        int dow = now.get(Calendar.DAY_OF_WEEK) - 1;   // 0 = Sunday
        pillText.setColor(PILL_TEXT[dow]);
        pillText.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        pillText.setTextSize(32f);
        pillText.setLetterSpacing(0.03f);

        float pillPadX = 18f, pillH = 50f, between = 26f;
        float pillW = pillText.measureText(weekday) + pillPadX * 2;
        float dateW = datePaint.measureText(day) + monthPaint.measureText(month);

        // Shrink the date if the column is too short for long month names.
        float maxDate = span - pillW - between;
        if (dateW > maxDate) {
            float size = 58f * maxDate / dateW;
            datePaint.setTextSize(size);
            monthPaint.setTextSize(size);
        }

        float centreY = SIZE / 2f; // v that maps to widget x = cx
        Paint.FontMetrics fm = datePaint.getFontMetrics();
        float dateBaseline = centreY - (fm.ascent + fm.descent) / 2f;
        c.drawText(day, baseX, dateBaseline, datePaint);
        c.drawText(month, baseX + datePaint.measureText(day), dateBaseline, monthPaint);

        // Day pill follows the date with a small gap (both read bottom-to-top).
        float pillX = baseX + datePaint.measureText(day) + monthPaint.measureText(month) + between;
        RectF pill = new RectF(pillX, centreY - pillH / 2f, pillX + pillW, centreY + pillH / 2f);
        Paint pillBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        pillBg.setColor(PILL_BG[dow]);
        c.drawRoundRect(pill, pillH / 2f, pillH / 2f, pillBg);
        Paint.FontMetrics pfm = pillText.getFontMetrics();
        c.drawText(weekday, pillX + pillPadX, centreY - (pfm.ascent + pfm.descent) / 2f, pillText);

        c.restore();
    }
}
