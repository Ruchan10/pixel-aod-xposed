package dev.codex.pixelaod;

import android.app.AlarmManager;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.text.format.DateFormat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Pure policy and vector drawable for Android 17 Smartspace's inline Next Alarm chip.
 */
final class PixelNextAlarmPolicy {
    static final String ACTION_NEXT_ALARM_CLOCK_CHANGED =
            AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED;
    static final long ALARM_VISIBILITY_WINDOW_MILLIS = 12L * 60L * 60L * 1000L;
    static final float ICON_SIZE_DP = 16f;
    static final float ICON_END_GAP_DP = 4f;
    static final float GROUP_START_GAP_DP = 10f;

    private PixelNextAlarmPolicy() {
    }

    static boolean isWithinDisplayWindow(long triggerTimeMillis, long nowMillis) {
        long delta = triggerTimeMillis - nowMillis;
        return delta > 0L && delta <= ALARM_VISIBILITY_WINDOW_MILLIS;
    }

    static String formatAlarmTime(long triggerTimeMillis, boolean is24Hour,
            Locale locale, TimeZone timeZone) {
        if (triggerTimeMillis <= 0L) {
            return "";
        }
        Locale effectiveLocale = locale != null ? locale : Locale.getDefault();
        SimpleDateFormat formatter = new SimpleDateFormat(
                is24Hour ? "HH:mm" : "h:mm a", effectiveLocale);
        if (timeZone != null) {
            formatter.setTimeZone(timeZone);
        }
        return formatter.format(new Date(triggerTimeMillis));
    }

    static String queryNextAlarmLabel(Context context, long nowMillis) {
        if (context == null) {
            return "";
        }
        try {
            AlarmManager alarmManager =
                    (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (alarmManager == null) {
                return "";
            }
            AlarmManager.AlarmClockInfo nextAlarm = alarmManager.getNextAlarmClock();
            if (nextAlarm == null) {
                return "";
            }
            long triggerTime = nextAlarm.getTriggerTime();
            if (!isWithinDisplayWindow(triggerTime, nowMillis)) {
                return "";
            }
            boolean is24Hour = DateFormat.is24HourFormat(context);
            Locale locale = SystemPresentationLocalePolicy.resolveLocale(context);
            return formatAlarmTime(triggerTime, is24Hour, locale, TimeZone.getDefault());
        } catch (Throwable ignored) {
            return "";
        }
    }

    static Drawable createDrawable(int color) {
        return new AlarmIconDrawable(color);
    }

    /**
     * Renders a crisp monochrome Material/AOSP alarm clock glyph (ring, twin bell ears, and hands).
     */
    static final class AlarmIconDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        AlarmIconDrawable(int color) {
            paint.setColor(color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect bounds = getBounds();
            if (bounds == null || bounds.isEmpty()) {
                return;
            }
            float size = Math.min(bounds.width(), bounds.height());
            float cx = bounds.exactCenterX();
            float cy = bounds.exactCenterY() + size * 0.04f;
            float radius = size * 0.34f;
            float stroke = Math.max(1.25f, size * 0.095f);
            paint.setStrokeWidth(stroke);

            // Main clock face ring
            canvas.drawCircle(cx, cy, radius, paint);

            // Left and right top bell ears
            float earYTop = cy - radius * 1.18f;
            float earYBot = cy - radius * 0.84f;
            canvas.drawLine(cx - radius * 0.96f, earYBot, cx - radius * 0.56f, earYTop, paint);
            canvas.drawLine(cx + radius * 0.56f, earYTop, cx + radius * 0.96f, earYBot, paint);

            // Clock hands (12 o'clock and ~4 o'clock)
            canvas.drawLine(cx, cy - radius * 0.52f, cx, cy, paint);
            canvas.drawLine(cx, cy, cx + radius * 0.36f, cy + radius * 0.24f, paint);
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
            invalidateSelf();
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
            invalidateSelf();
        }

        @Override
        @SuppressWarnings("deprecation")
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
