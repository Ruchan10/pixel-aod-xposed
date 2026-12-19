package dev.codex.pixelaod;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/**
 * Pure policy and crisp vector icon for the Pixel Smartspace active flashlight reminder.
 *
 * <p>On the interactive lockscreen, surfaces a two-line card ("Flashlight on" / "Tap to turn off")
 * so users can extinguish the torch directly from Smartspace without unlocking. On AOD, stays
 * compact on one line to match Pixel ambient density.</p>
 */
final class PixelFlashlightSmartspacePolicy {
    static final String IDENTITY = "module:flashlight-active";
    static final String DEFAULT_TITLE = "Flashlight on";
    static final String DEFAULT_SUBTITLE = "Tap to turn off";
    static final int AOD_TEXT_SIZE_DP = 22;
    static final int AOD_ICON_SIZE_DP = 24;
    static final int AOD_ICON_END_MARGIN_DP = 8;
    static final int LOCKSCREEN_ICON_SIZE_DP = 20;
    static final int LOCKSCREEN_ICON_END_MARGIN_DP = 7;
    static final int AOD_INFO_WEIGHT = 500;
    static final int COMPACT_CLOCK_GAP_DP = 22;
    static final int COMPACT_INFO_GAP_DP = 18;
    static final int LARGE_INFO_GAP_DP = 14;

    private PixelFlashlightSmartspacePolicy() {
    }

    static int textSizeDp(boolean hasSubtitle, int defaultSizeDp) {
        return hasSubtitle ? defaultSizeDp : AOD_TEXT_SIZE_DP;
    }

    static int iconSizeDp(boolean hasSubtitle) {
        return hasSubtitle ? LOCKSCREEN_ICON_SIZE_DP : AOD_ICON_SIZE_DP;
    }

    static int iconEndMarginDp(boolean hasSubtitle) {
        return hasSubtitle ? LOCKSCREEN_ICON_END_MARGIN_DP : AOD_ICON_END_MARGIN_DP;
    }

    static ContextualAtAGlanceCard buildCard(boolean torchActive, boolean enabled, boolean dozing,
            String titleText, String tapToTurnOffSubtitle) {
        if (!torchActive || !enabled) {
            return ContextualAtAGlanceCard.none();
        }
        String title = titleText != null && !titleText.trim().isEmpty()
                ? titleText.trim() : DEFAULT_TITLE;
        String subtitle = tapToTurnOffSubtitle != null
                && !tapToTurnOffSubtitle.trim().isEmpty()
                ? tapToTurnOffSubtitle.trim() : DEFAULT_SUBTITLE;
        return ContextualAtAGlanceCard.flashlight(title, subtitle, 1f);
    }

    static Drawable createDrawable(int color) {
        return new FlashlightVectorDrawable(color);
    }

    private static final class FlashlightVectorDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path headPath = new Path();
        private final Path bodyPath = new Path();

        FlashlightVectorDrawable(int color) {
            paint.setColor(color);
            paint.setStyle(Paint.Style.FILL);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect bounds = getBounds();
            if (bounds.isEmpty()) {
                return;
            }
            float w = bounds.width();
            float h = bounds.height();
            float s = Math.min(w, h);
            float ox = bounds.left + (w - s) * 0.5f;
            float oy = bounds.top + (h - s) * 0.5f;
            // 24x24 Material flashlight_on geometry.
            float u = s / 24f;
            canvas.save();
            canvas.translate(ox, oy);
            canvas.scale(u, u);

            // Top emitter cap
            canvas.drawRoundRect(6f, 2f, 18f, 5.2f, 1f, 1f, paint);

            // Tapered head
            headPath.reset();
            headPath.moveTo(6f, 6.6f);
            headPath.lineTo(18f, 6.6f);
            headPath.lineTo(16f, 10.6f);
            headPath.lineTo(8f, 10.6f);
            headPath.close();
            canvas.drawPath(headPath, paint);

            // Handle with power button cutout simulated via rounded silhouette
            bodyPath.reset();
            bodyPath.addRoundRect(8f, 10.2f, 16f, 22f, 1.5f, 1.5f, Path.Direction.CW);
            bodyPath.addCircle(12f, 15.2f, 1.45f, Path.Direction.CCW);
            bodyPath.setFillType(Path.FillType.EVEN_ODD);
            canvas.drawPath(bodyPath, paint);

            canvas.restore();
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
