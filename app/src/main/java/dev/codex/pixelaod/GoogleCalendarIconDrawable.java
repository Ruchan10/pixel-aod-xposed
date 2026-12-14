package dev.codex.pixelaod;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/**
 * Vector calendar glyph matching the rounded Material Symbols event icon on a 24x24 viewport.
 */
final class GoogleCalendarIconDrawable extends Drawable {
    private static final int INTRINSIC_SIZE_PX = 48;
    private static final float VIEWPORT = 24f;

    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path framePath = new Path();
    private final RectF tempRect = new RectF();
    private int baseColor;
    private int alpha = 255;
    private ColorFilter explicitColorFilter;
    private ColorStateList tintList;
    private PorterDuff.Mode tintMode = PorterDuff.Mode.SRC_IN;
    private ColorFilter tintFilter;

    GoogleCalendarIconDrawable(int color) {
        this.baseColor = color;
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        fillPaint.setStyle(Paint.Style.FILL);
        syncColors();
    }

    private void syncColors() {
        int resolvedColor = baseColor;
        if (tintList != null) {
            resolvedColor = tintList.getColorForState(getState(), baseColor);
        }
        int baseAlpha = (resolvedColor >>> 24) & 0xff;
        int combinedAlpha = (baseAlpha * alpha) / 255;
        int rgb = resolvedColor & 0x00ffffff;
        int finalColor = (combinedAlpha << 24) | rgb;
        strokePaint.setColor(finalColor);
        fillPaint.setColor(finalColor);
        ColorFilter activeFilter = explicitColorFilter != null ? explicitColorFilter : tintFilter;
        strokePaint.setColorFilter(activeFilter);
        fillPaint.setColorFilter(activeFilter);
    }

    @Override
    public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        if (bounds == null || bounds.isEmpty()) {
            return;
        }
        float size = Math.min(bounds.width(), bounds.height());
        float scale = size / VIEWPORT;
        float offsetX = bounds.left + (bounds.width() - size) * 0.5f;
        float offsetY = bounds.top + (bounds.height() - size) * 0.5f;

        int save = canvas.save();
        try {
            canvas.translate(offsetX, offsetY);
            strokePaint.setStrokeWidth(2.0f * scale);

            // Outer rounded calendar body: x=3.5..20.5, y=4.5..20.5, corner=2.6
            framePath.reset();
            tempRect.set(3.5f * scale, 4.5f * scale, 20.5f * scale, 20.5f * scale);
            framePath.addRoundRect(tempRect, 2.6f * scale, 2.6f * scale, Path.Direction.CW);
            // Top binding pegs at x=8 and x=16
            framePath.moveTo(8.0f * scale, 2.5f * scale);
            framePath.lineTo(8.0f * scale, 6.0f * scale);
            framePath.moveTo(16.0f * scale, 2.5f * scale);
            framePath.lineTo(16.0f * scale, 6.0f * scale);
            // Horizontal header divider at y=9.2
            framePath.moveTo(3.8f * scale, 9.2f * scale);
            framePath.lineTo(20.2f * scale, 9.2f * scale);
            canvas.drawPath(framePath, strokePaint);

            // Event highlight block in lower-right quadrant: x=12..17.2, y=12.4..17.4
            tempRect.set(12.0f * scale, 12.4f * scale, 17.2f * scale, 17.4f * scale);
            canvas.drawRoundRect(tempRect, 1.1f * scale, 1.1f * scale, fillPaint);
        } finally {
            canvas.restoreToCount(save);
        }
    }

    @Override
    public void setAlpha(int alpha) {
        int clamped = Math.max(0, Math.min(255, alpha));
        if (this.alpha != clamped) {
            this.alpha = clamped;
            syncColors();
            invalidateSelf();
        }
    }

    @Override
    public int getAlpha() {
        return alpha;
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        this.explicitColorFilter = colorFilter;
        syncColors();
        invalidateSelf();
    }

    @Override
    public void setTintList(ColorStateList tint) {
        this.tintList = tint;
        updateTintFilter();
        syncColors();
        invalidateSelf();
    }

    @Override
    public void setTintMode(PorterDuff.Mode tintMode) {
        this.tintMode = tintMode != null ? tintMode : PorterDuff.Mode.SRC_IN;
        updateTintFilter();
        syncColors();
        invalidateSelf();
    }

    private void updateTintFilter() {
        if (tintList == null || tintMode == null) {
            tintFilter = null;
            return;
        }
        int tintColor = tintList.getColorForState(getState(), baseColor);
        tintFilter = new PorterDuffColorFilter(tintColor, tintMode);
    }

    @Override
    public Drawable mutate() {
        return this;
    }

    @Override
    public int getIntrinsicWidth() {
        return INTRINSIC_SIZE_PX;
    }

    @Override
    public int getIntrinsicHeight() {
        return INTRINSIC_SIZE_PX;
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
