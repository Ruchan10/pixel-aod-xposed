package dev.codex.pixelaod;

import android.animation.ValueAnimator;
import android.graphics.Camera;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.LinearInterpolator;

import androidx.core.graphics.PathParser;

import java.util.EnumMap;

// Renders the authentic SystemUIGoogle FaceUnlockImageView and Material lock vectors
// (face_scanning, face_success, face_not_verified, ic_lock_locked) with matching animations.
final class PixelLockIconDrawable extends Drawable {
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Camera flipCamera = new Camera();
    private final Matrix flipMatrix = new Matrix();
    private final Matrix scaleMatrix = new Matrix();
    private final EnumMap<PixelLockIconPolicy.IconState, Path> basePaths =
            new EnumMap<>(PixelLockIconPolicy.IconState.class);
    private final EnumMap<PixelLockIconPolicy.IconState, Path> scaledPaths =
            new EnumMap<>(PixelLockIconPolicy.IconState.class);

    private float glyphSizePx;
    private int iconColor = PixelLockIconPolicy.DARK_WALLPAPER_ICON_COLOR;
    private boolean drawShadow = true;
    private int drawableAlpha = 255;
    private PixelLockIconPolicy.IconState currentState = PixelLockIconPolicy.IconState.LOCKED;

    // Continuous scale pulse [1.0, 1.2, 1.0] during SCANNING (1000ms linear loop).
    private float scanScale = 1f;
    // 3D Y-axis rotation [0, 360] during UNLOCKED (800ms AccelerateDecelerate).
    private float successRotationYDeg = 0f;
    // Normalized horizontal shake [-1, 1] during FAILED (500ms AccelerateDecelerate).
    private float shakeOffsetUnits = 0f;

    private ValueAnimator scanAnimator;
    private ValueAnimator successFlipAnimator;
    private ValueAnimator shakeAnimator;

    PixelLockIconDrawable(float glyphSizePx) {
        this.glyphSizePx = Math.max(12f, glyphSizePx);
        fillPaint.setStyle(Paint.Style.FILL);
        initBasePaths();
        rebuildScaledPaths();
        applyPaintStyle();
    }

    private void initBasePaths() {
        for (PixelLockIconPolicy.IconState state : PixelLockIconPolicy.IconState.values()) {
            PixelLockIconPolicy.VectorSpec spec = PixelLockIconPolicy.resolveVectorSpec(state);
            Path combined = new Path();
            combined.setFillType(spec.evenOddFill ? Path.FillType.EVEN_ODD : Path.FillType.WINDING);
            for (String data : spec.pathData) {
                Path parsed = PathParser.createPathFromPathData(data);
                if (parsed != null) {
                    combined.addPath(parsed);
                }
            }
            basePaths.put(state, combined);
            scaledPaths.put(state, new Path());
        }
    }

    private void rebuildScaledPaths() {
        float halfViewport = PixelLockIconPolicy.VECTOR_VIEWPORT_SIZE * 0.5f;
        float unit = glyphSizePx / PixelLockIconPolicy.VECTOR_VIEWPORT_SIZE;
        scaleMatrix.reset();
        scaleMatrix.setTranslate(-halfViewport, -halfViewport);
        scaleMatrix.postScale(unit, unit);
        for (PixelLockIconPolicy.IconState state : PixelLockIconPolicy.IconState.values()) {
            Path base = basePaths.get(state);
            Path scaled = scaledPaths.get(state);
            if (base != null && scaled != null) {
                scaled.reset();
                base.transform(scaleMatrix, scaled);
                scaled.setFillType(base.getFillType());
            }
        }
    }

    void setGlyphSizePx(float glyphSizePx) {
        float clamped = Math.max(12f, glyphSizePx);
        if (Math.abs(this.glyphSizePx - clamped) > 0.5f) {
            this.glyphSizePx = clamped;
            rebuildScaledPaths();
            applyPaintStyle();
            invalidateSelf();
        }
    }

    void setLightWallpaper(boolean lightWallpaper) {
        int nextColor = PixelLockIconPolicy.resolveIconColor(lightWallpaper);
        boolean nextShadow = PixelLockIconPolicy.shouldDrawDropShadow(lightWallpaper);
        if (iconColor != nextColor || drawShadow != nextShadow) {
            iconColor = nextColor;
            drawShadow = nextShadow;
            applyPaintStyle();
            invalidateSelf();
        }
    }

    void setState(PixelLockIconPolicy.IconState nextState, boolean animate) {
        PixelLockIconPolicy.IconState resolved = nextState != null
                ? nextState
                : PixelLockIconPolicy.IconState.LOCKED;
        boolean changed = resolved != currentState;
        currentState = resolved;

        if (resolved == PixelLockIconPolicy.IconState.SCANNING) {
            cancelSuccessFlipAnimator();
            cancelShakeAnimator();
            startScanAnimator();
        } else {
            cancelScanAnimator();
            if (resolved == PixelLockIconPolicy.IconState.UNLOCKED) {
                cancelShakeAnimator();
                if (animate && changed) {
                    startSuccessFlipAnimator();
                } else {
                    cancelSuccessFlipAnimator();
                }
            } else if (resolved == PixelLockIconPolicy.IconState.FAILED) {
                cancelSuccessFlipAnimator();
                if (animate) {
                    startShakeAnimator();
                } else {
                    cancelShakeAnimator();
                }
            } else {
                cancelSuccessFlipAnimator();
                cancelShakeAnimator();
            }
        }
        invalidateSelf();
    }

    void stopAnimations() {
        cancelScanAnimator();
        cancelSuccessFlipAnimator();
        cancelShakeAnimator();
    }

    private void startScanAnimator() {
        if (scanAnimator != null && scanAnimator.isRunning()) {
            return;
        }
        scanAnimator = ValueAnimator.ofFloat(
                1.0f,
                PixelLockIconPolicy.SCANNING_PULSE_PEAK_SCALE,
                1.0f
        );
        scanAnimator.setDuration(PixelLockIconPolicy.SCANNING_PULSE_DURATION_MS);
        scanAnimator.setRepeatCount(ValueAnimator.INFINITE);
        scanAnimator.setInterpolator(new LinearInterpolator());
        scanAnimator.addUpdateListener(anim -> {
            scanScale = (Float) anim.getAnimatedValue();
            invalidateSelf();
        });
        scanAnimator.start();
    }

    private void cancelScanAnimator() {
        if (scanAnimator != null) {
            scanAnimator.cancel();
            scanAnimator = null;
        }
        scanScale = 1f;
    }

    private void startSuccessFlipAnimator() {
        cancelSuccessFlipAnimator();
        successFlipAnimator = ValueAnimator.ofFloat(0f, PixelLockIconPolicy.SUCCESS_FLIP_DEGREES);
        successFlipAnimator.setDuration(PixelLockIconPolicy.SUCCESS_FLIP_DURATION_MS);
        successFlipAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        successFlipAnimator.addUpdateListener(anim -> {
            successRotationYDeg = (Float) anim.getAnimatedValue();
            invalidateSelf();
        });
        successFlipAnimator.start();
    }

    private void cancelSuccessFlipAnimator() {
        if (successFlipAnimator != null) {
            successFlipAnimator.cancel();
            successFlipAnimator = null;
        }
        successRotationYDeg = 0f;
    }

    private void startShakeAnimator() {
        cancelShakeAnimator();
        shakeAnimator = ValueAnimator.ofFloat(0f, 1f, -1f, 1f, -1f, 0f);
        shakeAnimator.setDuration(PixelLockIconPolicy.FAILURE_SHAKE_DURATION_MS);
        shakeAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        shakeAnimator.addUpdateListener(anim -> {
            shakeOffsetUnits = (Float) anim.getAnimatedValue();
            invalidateSelf();
        });
        shakeAnimator.start();
    }

    private void cancelShakeAnimator() {
        if (shakeAnimator != null) {
            shakeAnimator.cancel();
            shakeAnimator = null;
        }
        shakeOffsetUnits = 0f;
    }

    private void applyPaintStyle() {
        int baseAlpha = (iconColor >>> 24) & 0xFF;
        int effectiveAlpha = Math.round(baseAlpha * (drawableAlpha / 255f));
        int rgb = iconColor & 0x00FFFFFF;
        int finalColor = (effectiveAlpha << 24) | rgb;
        fillPaint.setColor(finalColor);

        if (drawShadow && effectiveAlpha > 0) {
            float shadowRadius = Math.max(1.5f, glyphSizePx * 0.08f);
            float shadowDy = Math.max(0.75f, glyphSizePx * 0.03f);
            fillPaint.setShadowLayer(shadowRadius, 0f, shadowDy,
                    PixelLockIconPolicy.DARK_WALLPAPER_SHADOW_COLOR);
        } else {
            fillPaint.clearShadowLayer();
        }
    }

    @Override
    public int getIntrinsicWidth() {
        // Extra headroom around the 24dp glyph prevents clipping during 1.2x scan pulse and shake.
        return Math.round(glyphSizePx * 1.5f);
    }

    @Override
    public int getIntrinsicHeight() {
        return Math.round(glyphSizePx * 1.5f);
    }

    @Override
    public void draw(Canvas canvas) {
        Path activePath = scaledPaths.get(currentState);
        if (activePath == null) {
            return;
        }
        Rect b = getBounds();
        float cx = b.isEmpty() ? getIntrinsicWidth() * 0.5f : b.exactCenterX();
        float cy = b.isEmpty() ? getIntrinsicHeight() * 0.5f : b.exactCenterY();
        float shakeAmplitudePx = glyphSizePx
                * (PixelLockIconPolicy.FAILURE_SHAKE_AMPLITUDE_DP
                / PixelLockIconPolicy.ICON_GLYPH_SIZE_DP);
        float shakePx = shakeOffsetUnits * shakeAmplitudePx;

        canvas.save();
        canvas.translate(cx + shakePx, cy);
        if (successRotationYDeg > 0.01f && successRotationYDeg < 359.99f) {
            flipCamera.save();
            flipCamera.rotateY(successRotationYDeg);
            flipCamera.getMatrix(flipMatrix);
            flipCamera.restore();
            canvas.concat(flipMatrix);
        }
        if (Math.abs(scanScale - 1f) > 0.001f) {
            canvas.scale(scanScale, scanScale);
        }
        canvas.drawPath(activePath, fillPaint);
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
        fillPaint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
