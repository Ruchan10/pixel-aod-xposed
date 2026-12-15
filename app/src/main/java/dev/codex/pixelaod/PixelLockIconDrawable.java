package dev.codex.pixelaod;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;

/**
 * Crisp AOSP/Pixel-style lock and face-unlock status drawable rendered inside OplusLockIconView.
 * Supports locked, scanning (subtle pulse + rotating arc), unlocked (lifted open shackle), and
 * auth-failed (damped horizontal shake) states.
 */
final class PixelLockIconDrawable extends Drawable {
    private static final float VIEWPORT = 24f;
    private static final long UNLOCK_TRANSITION_MS = 240L;
    private static final long SCAN_CYCLE_MS = 1200L;
    private static final long FAILURE_SHAKE_MS = 360L;

    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint scanArcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bodyRect = new RectF();
    private final RectF arcRect = new RectF();
    private final Path shacklePath = new Path();

    private float glyphSizePx;
    private int iconColor = PixelLockIconPolicy.DARK_WALLPAPER_ICON_COLOR;
    private boolean drawShadow = true;
    private int drawableAlpha = 255;
    private PixelLockIconPolicy.IconState currentState = PixelLockIconPolicy.IconState.LOCKED;

    // 0f = closed padlock, 1f = unlocked open shackle.
    private float unlockFraction = 0f;
    // 0f..1f continuous phase while face scanning.
    private float scanPhase = 0f;
    // -1f..1f horizontal shake factor during failure feedback.
    private float shakeOffsetFraction = 0f;

    private ValueAnimator unlockAnimator;
    private ValueAnimator scanAnimator;
    private ValueAnimator shakeAnimator;

    PixelLockIconDrawable(float glyphSizePx) {
        this.glyphSizePx = Math.max(12f, glyphSizePx);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        fillPaint.setStyle(Paint.Style.FILL);
        scanArcPaint.setStyle(Paint.Style.STROKE);
        scanArcPaint.setStrokeCap(Paint.Cap.ROUND);
        applyPaintStyle();
    }

    void setGlyphSizePx(float glyphSizePx) {
        float clamped = Math.max(12f, glyphSizePx);
        if (Math.abs(this.glyphSizePx - clamped) > 0.5f) {
            this.glyphSizePx = clamped;
            invalidateSelf();
        }
    }

    void setLightWallpaper(boolean lightWallpaper) {
        int targetColor = PixelLockIconPolicy.resolveIconColor(lightWallpaper);
        boolean targetShadow = PixelLockIconPolicy.shouldDrawDropShadow(lightWallpaper);
        if (iconColor != targetColor || drawShadow != targetShadow) {
            iconColor = targetColor;
            drawShadow = targetShadow;
            applyPaintStyle();
            invalidateSelf();
        }
    }

    void setState(PixelLockIconPolicy.IconState nextState, boolean animate) {
        PixelLockIconPolicy.IconState resolved = nextState == null
                ? PixelLockIconPolicy.IconState.LOCKED : nextState;
        boolean changed = resolved != currentState;
        currentState = resolved;

        if (resolved == PixelLockIconPolicy.IconState.SCANNING) {
            animateUnlockTo(0f, animate);
            stopShakeAnimator();
            startScanAnimator();
        } else if (resolved == PixelLockIconPolicy.IconState.UNLOCKED) {
            stopScanAnimator();
            stopShakeAnimator();
            animateUnlockTo(1f, animate);
        } else if (resolved == PixelLockIconPolicy.IconState.FAILED) {
            stopScanAnimator();
            animateUnlockTo(0f, false);
            if (animate || changed) {
                startShakeAnimator();
            }
        } else {
            stopScanAnimator();
            stopShakeAnimator();
            animateUnlockTo(0f, animate);
        }
        invalidateSelf();
    }

    PixelLockIconPolicy.IconState currentState() {
        return currentState;
    }

    void stopAnimations() {
        cancelAnimator(unlockAnimator);
        unlockAnimator = null;
        stopScanAnimator();
        stopShakeAnimator();
    }

    private void animateUnlockTo(float target, boolean animate) {
        if (!animate) {
            cancelAnimator(unlockAnimator);
            unlockAnimator = null;
            unlockFraction = target;
            return;
        }
        if (Math.abs(unlockFraction - target) < 0.01f) {
            unlockFraction = target;
            return;
        }
        cancelAnimator(unlockAnimator);
        ValueAnimator anim = ValueAnimator.ofFloat(unlockFraction, target);
        anim.setDuration(UNLOCK_TRANSITION_MS);
        anim.setInterpolator(new DecelerateInterpolator());
        anim.addUpdateListener(a -> {
            unlockFraction = (Float) a.getAnimatedValue();
            invalidateSelf();
        });
        unlockAnimator = anim;
        anim.start();
    }

    private void startScanAnimator() {
        if (scanAnimator != null && scanAnimator.isRunning()) {
            return;
        }
        cancelAnimator(scanAnimator);
        ValueAnimator anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(SCAN_CYCLE_MS);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setInterpolator(new LinearInterpolator());
        anim.addUpdateListener(a -> {
            scanPhase = (Float) a.getAnimatedValue();
            invalidateSelf();
        });
        scanAnimator = anim;
        anim.start();
    }

    private void stopScanAnimator() {
        cancelAnimator(scanAnimator);
        scanAnimator = null;
        scanPhase = 0f;
    }

    private void startShakeAnimator() {
        cancelAnimator(shakeAnimator);
        ValueAnimator anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(FAILURE_SHAKE_MS);
        anim.setInterpolator(new LinearInterpolator());
        anim.addUpdateListener(a -> {
            float t = (Float) a.getAnimatedValue();
            // 3 damped oscillations matching AOSP biometric error feedback.
            shakeOffsetFraction = (float) (Math.sin(t * Math.PI * 6.0) * (1.0 - t));
            invalidateSelf();
        });
        shakeAnimator = anim;
        anim.start();
    }

    private void stopShakeAnimator() {
        cancelAnimator(shakeAnimator);
        shakeAnimator = null;
        shakeOffsetFraction = 0f;
    }

    private static void cancelAnimator(ValueAnimator animator) {
        if (animator != null) {
            animator.cancel();
        }
}

    private void applyPaintStyle() {
        int combinedAlpha = (((iconColor >>> 24) & 0xFF) * drawableAlpha) / 255;
        int rgb = iconColor & 0x00FFFFFF;
        int finalColor = (combinedAlpha << 24) | rgb;
        strokePaint.setColor(finalColor);
        fillPaint.setColor(finalColor);
        int arcAlpha = Math.round(combinedAlpha * 0.78f);
        scanArcPaint.setColor((arcAlpha << 24) | rgb);
        if (drawShadow) {
            float shadowRadius = Math.max(1f, glyphSizePx * 0.045f);
            float shadowDy = Math.max(0.5f, glyphSizePx * 0.018f);
            strokePaint.setShadowLayer(shadowRadius, 0f, shadowDy,
                    PixelLockIconPolicy.DARK_WALLPAPER_SHADOW_COLOR);
            fillPaint.setShadowLayer(shadowRadius, 0f, shadowDy,
                    PixelLockIconPolicy.DARK_WALLPAPER_SHADOW_COLOR);
        } else {
            strokePaint.clearShadowLayer();
            fillPaint.clearShadowLayer();
        }
    }

    @Override
    public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        if (bounds.isEmpty()) {
            return;
        }
        float cx = bounds.exactCenterX();
        float cy = bounds.exactCenterY();
        float size = Math.min(glyphSizePx, Math.min(bounds.width(), bounds.height()));
        float unit = size / VIEWPORT;

        float pulseScale = 1f;
        if (currentState == PixelLockIconPolicy.IconState.SCANNING) {
            pulseScale = 1f + 0.055f * (float) Math.sin(scanPhase * Math.PI * 2.0);
        }
        float shakePx = shakeOffsetFraction * unit * 2.8f;

        canvas.save();
        canvas.translate(cx + shakePx, cy);
        canvas.scale(pulseScale, pulseScale);

        // Padlock sits in a 24x24 AOSP Material Symbols grid centered on (0,0) -> (-12..+12).
        float strokeW = unit * 2.05f;
        strokePaint.setStrokeWidth(strokeW);
        scanArcPaint.setStrokeWidth(unit * 1.55f);

        // 1. Padlock body: x = -6.5..6.5, y = -1.5..9.5 (Material rounded padlock proportions).
        bodyRect.set(-6.5f * unit, -1.5f * unit, 6.5f * unit, 9.5f * unit);
        float corner = unit * 2.4f;
        canvas.drawRoundRect(bodyRect, corner, corner, strokePaint);

        // 2. Center keyhole dot.
        canvas.drawCircle(0f, 4.0f * unit, unit * 1.35f, fillPaint);

        // 3. Padlock shackle: smoothly lifts & opens on UNLOCKED.
        float lift = unlockFraction * unit * 2.1f;
        shacklePath.reset();
        shacklePath.moveTo(-4.0f * unit, -1.5f * unit);
        shacklePath.lineTo(-4.0f * unit, -5.5f * unit - lift);
        arcRect.set(-4.0f * unit, -9.5f * unit - lift, 4.0f * unit, -1.5f * unit - lift);
        shacklePath.arcTo(arcRect, 180f, 180f, false);
        float rightStemBottom = (-1.5f - unlockFraction * 3.6f) * unit;
        shacklePath.lineTo(4.0f * unit, rightStemBottom);
        canvas.drawPath(shacklePath, strokePaint);

        // 4. Subtle AOSP face-scan halo sweep while actively scanning.
        if (currentState == PixelLockIconPolicy.IconState.SCANNING) {
            float haloR = 13.0f * unit;
            arcRect.set(-haloR, -haloR, haloR, haloR);
            float startDeg = scanPhase * 360f - 90f;
            canvas.drawArc(arcRect, startDeg, 95f, false, scanArcPaint);
            canvas.drawArc(arcRect, startDeg + 180f, 95f, false, scanArcPaint);
        }

        canvas.restore();
    }

    @Override
    public void setAlpha(int alpha) {
        int clamped = Math.max(0, Math.min(255, alpha));
        if (drawableAlpha != clamped) {
            drawableAlpha = clamped;
            applyPaintStyle();
            invalidateSelf();
        }
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        strokePaint.setColorFilter(colorFilter);
        fillPaint.setColorFilter(colorFilter);
        scanArcPaint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
