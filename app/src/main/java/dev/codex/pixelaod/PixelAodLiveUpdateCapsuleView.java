package dev.codex.pixelaod;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Compact, dark AOD-safe Material 3 capsule view for promoted ongoing notifications and live
 * activities (navigation, rideshare/delivery, timers, calls, recordings).
 *
 * <p>Updated only on notification state transitions and minute ticks; never schedules per-second
 * AOD invalidation.</p>
 */
final class PixelAodLiveUpdateCapsuleView extends LinearLayout {
    private static final int SURFACE_FILL_COLOR = 0xFF171A1F;
    private static final int SURFACE_STROKE_COLOR = 0x38FFFFFF;
    private static final int TITLE_COLOR = 0xFFF2F5F9;
    private static final int SUBTITLE_COLOR = 0xFFC2C9D4;
    private static final int CHIP_BG_COLOR = 0x26FFFFFF;
    private static final int PROGRESS_TRACK_COLOR = 0x33FFFFFF;
    private static final int DEFAULT_ACCENT_COLOR = 0xFFD2E3FC;

    private final LinearLayout headerRow;
    private final ImageView iconView;
    private final TextView titleView;
    private final TextView chipView;
    private final TextView subtitleView;
    private final SlimProgressView progressView;
    private final GradientDrawable capsuleBackground;
    private final GradientDrawable chipBackground;

    private PixelAodLiveUpdatePolicy.LiveUpdateData current =
            PixelAodLiveUpdatePolicy.LiveUpdateData.empty();
    private float densityScale = 1f;

    PixelAodLiveUpdateCapsuleView(Context context) {
        super(context);
        setOrientation(VERTICAL);
        setGravity(Gravity.START);
        setClipChildren(false);
        setClipToPadding(false);
        setClickable(false);
        setFocusable(false);
        setAlpha(0f);

        capsuleBackground = new GradientDrawable();
        capsuleBackground.setShape(GradientDrawable.RECTANGLE);
        capsuleBackground.setColor(SURFACE_FILL_COLOR);
        setBackground(capsuleBackground);

        headerRow = new LinearLayout(context);
        headerRow.setOrientation(HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);
        headerRow.setClipChildren(false);
        addView(headerRow, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        iconView = new ImageView(context);
        iconView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iconView.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        iconView.setVisibility(GONE);
        headerRow.addView(iconView, new LayoutParams(dp(16), dp(16)));

        titleView = createText(context, 14f, 550, TITLE_COLOR);
        LayoutParams titleParams = new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        headerRow.addView(titleView, titleParams);

        chipBackground = new GradientDrawable();
        chipBackground.setShape(GradientDrawable.RECTANGLE);
        chipBackground.setColor(CHIP_BG_COLOR);
        chipView = createText(context, 12f, 600, TITLE_COLOR);
        chipView.setBackground(chipBackground);
        chipView.setVisibility(GONE);
        headerRow.addView(chipView, new LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        subtitleView = createText(context, 12.5f, 450, SUBTITLE_COLOR);
        subtitleView.setVisibility(GONE);
        addView(subtitleView, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        progressView = new SlimProgressView(context);
        progressView.setVisibility(GONE);
        addView(progressView, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(4)));

        applyDesignMetrics(context.getResources().getDisplayMetrics().density, dp(296));
    }

    boolean bind(PixelAodLiveUpdatePolicy.LiveUpdateData next, int fallbackAccentColor) {
        PixelAodLiveUpdatePolicy.LiveUpdateData safe = next == null
                ? PixelAodLiveUpdatePolicy.LiveUpdateData.empty() : next;
        if (PixelAodLiveUpdatePolicy.sameSemanticData(current, safe)) {
            return false;
        }
        current = safe;
        if (!safe.hasDisplayableText()) {
            titleView.setText(null);
            subtitleView.setText(null);
            subtitleView.setVisibility(GONE);
            chipView.setText(null);
            chipView.setVisibility(GONE);
            iconView.setImageDrawable(null);
            iconView.setVisibility(GONE);
            progressView.setVisibility(GONE);
            requestLayout();
            return true;
        }

        int accent = resolveAodSafeAccent(safe.accentColor, fallbackAccentColor);
        titleView.setText(safe.title);
        if (!safe.shortCriticalText.isEmpty()) {
            chipView.setText(safe.shortCriticalText);
            chipView.setTextColor(accent);
            chipBackground.setColor(withAlpha(accent, 42));
            chipView.setVisibility(VISIBLE);
        } else {
            chipView.setText(null);
            chipView.setVisibility(GONE);
        }

        if (!safe.subtitle.isEmpty() && !safe.subtitle.equals(safe.title)) {
            subtitleView.setText(safe.subtitle);
            subtitleView.setVisibility(VISIBLE);
        } else {
            subtitleView.setText(null);
            subtitleView.setVisibility(GONE);
        }

        if (safe.icon != null) {
            Drawable icon = safe.icon.mutate();
            PixelPeekIconClassifier.Classification iconClass =
                    PixelPeekIconClassifier.classifyDrawable(icon);
            if (iconClass.isAchromaticMultiTone()) {
                Drawable mask = PixelPeekIconClassifier.extractAodLuminanceMask(
                        getResources(), icon);
                if (mask != null) {
                    icon = mask.mutate();
                }
            }
            if (iconClass.shouldPreserveOriginalColorOnAod()) {
                icon.clearColorFilter();
                icon.setTintList(null);
            } else {
                icon.setColorFilter(accent, PorterDuff.Mode.SRC_IN);
            }
            iconView.setImageDrawable(icon);
            iconView.setVisibility(VISIBLE);
        } else {
            iconView.setImageDrawable(null);
            iconView.setVisibility(GONE);
        }

        float fraction = PixelAodLiveUpdatePolicy.progressFraction(safe);
        if (fraction >= 0f) {
            progressView.setProgress(fraction, accent);
            progressView.setVisibility(VISIBLE);
        } else {
            progressView.setVisibility(GONE);
        }
        requestLayout();
        return true;
    }

    boolean hasContent() {
        return current != null && current.hasDisplayableText();
    }

    String accessibleDescription() {
        if (!hasContent()) {
            return null;
        }
        return KeyguardAccessibilitySemantics.join(
                current.title, current.shortCriticalText, current.subtitle);
    }

    void applyDesignMetrics(float unitPxPerDp, int maxWidthPx) {
        densityScale = Math.max(1f, unitPxPerDp);
        int padH = dp(12);
        int padV = dp(9);
        setPadding(padH, padV, padH, padV);
        capsuleBackground.setCornerRadius(dp(16));
        capsuleBackground.setStroke(Math.max(1, dp(1)), SURFACE_STROKE_COLOR);
        chipBackground.setCornerRadius(dp(9));

        ViewGroup.LayoutParams lp = getLayoutParams();
        if (lp != null && maxWidthPx > 0) {
            lp.width = maxWidthPx;
        }

        titleView.setTextSize(TypedValue.COMPLEX_UNIT_PX, dpFloat(14f));
        chipView.setTextSize(TypedValue.COMPLEX_UNIT_PX, dpFloat(11.5f));
        subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_PX, dpFloat(12.5f));
        chipView.setPadding(dp(7), dp(2), dp(7), dp(2));

        LayoutParams iconParams = (LayoutParams) iconView.getLayoutParams();
        if (iconParams != null) {
            iconParams.width = dp(16);
            iconParams.height = dp(16);
            iconParams.setMarginEnd(dp(8));
        }
        LayoutParams chipParams = (LayoutParams) chipView.getLayoutParams();
        if (chipParams != null) {
            chipParams.setMarginStart(dp(8));
        }
        LayoutParams subParams = (LayoutParams) subtitleView.getLayoutParams();
        if (subParams != null) {
            subParams.topMargin = dp(3);
        }
        LayoutParams progressParams = (LayoutParams) progressView.getLayoutParams();
        if (progressParams != null) {
            progressParams.height = Math.max(3, dp(3.5f));
            progressParams.topMargin = dp(7);
        }
        requestLayout();
    }

    private static TextView createText(Context context, float sizeSp, int weight, int color) {
        TextView view = new TextView(context);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        view.setTextColor(color);
        view.setIncludeFontPadding(false);
        view.setMaxLines(1);
        view.setEllipsize(TextUtils.TruncateAt.END);
        String variation = PixelClockFontPolicy.informationVariation(weight, false);
        Typeface typeface = PixelClockFontLoader.buildCustomFont(context, variation);
        view.setTypeface(typeface != null ? typeface : Typeface.DEFAULT);
        view.setFontVariationSettings(variation);
        view.setClickable(false);
        view.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        return view;
    }

    private static int resolveAodSafeAccent(int notificationColor, int fallbackAccentColor) {
        int base = notificationColor != 0 ? notificationColor
                : (fallbackAccentColor != 0 ? fallbackAccentColor : DEFAULT_ACCENT_COLOR);
        int r = Color.red(base);
        int g = Color.green(base);
        int b = Color.blue(base);
        // Lift dark notification colors toward a pastel AOD-legible tint without burning OLED white.
        int liftedR = Math.min(232, Math.max(150, (r * 3 + 255 * 2) / 5));
        int liftedG = Math.min(232, Math.max(150, (g * 3 + 255 * 2) / 5));
        int liftedB = Math.min(232, Math.max(150, (b * 3 + 255 * 2) / 5));
        return Color.rgb(liftedR, liftedG, liftedB);
    }

    private static int withAlpha(int rgb, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)),
                Color.red(rgb), Color.green(rgb), Color.blue(rgb));
    }

    private int dp(float value) {
        return Math.round(value * densityScale);
    }

    private float dpFloat(float value) {
        return value * densityScale;
    }

    private static final class SlimProgressView extends View {
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private float progressFraction;

        SlimProgressView(Context context) {
            super(context);
            trackPaint.setColor(PROGRESS_TRACK_COLOR);
            fillPaint.setColor(DEFAULT_ACCENT_COLOR);
        }

        void setProgress(float fraction, int fillColor) {
            progressFraction = Math.max(0f, Math.min(1f, fraction));
            fillPaint.setColor(fillColor);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }
            float radius = h * 0.5f;
            rect.set(0f, 0f, w, h);
            canvas.drawRoundRect(rect, radius, radius, trackPaint);
            float fillW = Math.max(h, w * progressFraction);
            if (progressFraction > 0f) {
                rect.set(0f, 0f, Math.min(w, fillW), h);
                canvas.drawRoundRect(rect, radius, radius, fillPaint);
            }
        }
    }
}
