package dev.codex.pixelaod;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.provider.Settings;

/**
 * Pure policy and vector drawable for Android 17 Smartspace's leading inline Do Not Disturb icon.
 */
final class PixelDndIconPolicy {
    static final String ZEN_MODE_SETTING = "zen_mode";
    static final String ACTION_INTERRUPTION_FILTER_CHANGED =
            "android.app.action.INTERRUPTION_FILTER_CHANGED";
    static final int ZEN_MODE_OFF = 0;
    static final float ICON_SIZE_DP = 17f;
    static final float ICON_END_GAP_DP = 6f;

    private PixelDndIconPolicy() {
    }

    static boolean isDndActive(int zenMode) {
        return zenMode != ZEN_MODE_OFF;
    }

    static boolean queryDndActive(Context context) {
        if (context == null) {
            return false;
        }
        try {
            int zenMode = Settings.Global.getInt(
                    context.getContentResolver(), ZEN_MODE_SETTING, ZEN_MODE_OFF);
            return isDndActive(zenMode);
        } catch (Throwable ignored) {
            return false;
        }
    }

    static Drawable createDrawable(int color) {
        return new CircleMinusDrawable(color);
    }

    /**
     * Renders the native AOSP monochrome Do Not Disturb glyph: a solid circle with a transparent
     * horizontal capsule cutout in the center so OLED black or lockscreen wallpaper shows through.
     */
    static final class CircleMinusDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path circlePath = new Path();
        private final Path barPath = new Path();
        private final RectF barRect = new RectF();

        CircleMinusDrawable(int color) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect bounds = getBounds();
            if (bounds == null || bounds.isEmpty()) {
                return;
            }
            float cx = bounds.exactCenterX();
            float cy = bounds.exactCenterY();
            float size = Math.min(bounds.width(), bounds.height());
            float radius = size * 0.43f;
            float barHalfWidth = radius * 0.56f;
            float barHalfHeight = Math.max(1f, radius * 0.145f);

            circlePath.reset();
            circlePath.addCircle(cx, cy, radius, Path.Direction.CW);

            barPath.reset();
            barRect.set(cx - barHalfWidth, cy - barHalfHeight,
                    cx + barHalfWidth, cy + barHalfHeight);
            barPath.addRoundRect(barRect, barHalfHeight, barHalfHeight, Path.Direction.CW);

            circlePath.op(barPath, Path.Op.DIFFERENCE);
            canvas.drawPath(circlePath, paint);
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
