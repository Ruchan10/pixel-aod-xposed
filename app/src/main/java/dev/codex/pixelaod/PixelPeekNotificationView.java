package dev.codex.pixelaod;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;

import java.util.Locale;

/**
 * Transient ambient incoming-notification Peek renderer.
 * Supports both Android 17 Material 3 rounded surface card and Classic pure OLED black
 * borderless text modes, with Force Dark disabled, per-session palette locking, and universal
 * pixel-classification-aware icon rendering.
 */
final class PixelPeekNotificationView extends View {
    static final float CLASSIC_SIDE_MARGIN_DP = PixelClockGeometryPolicy.PARTIAL_CONTENT_X_DP;

    private static final float TITLE_TEXT_SP = 15f;
    private static final float META_TEXT_SP = 13f;
    private static final float BODY_TEXT_SP = 14f;
    private static final float TITLE_BODY_GAP_DP = 2.5f;
    private static final float FALLBACK_INNER_ICON_DP = 20f;
    private static final float TRANSPARENT_COLOR_TONAL_INNER_ICON_DP = 24f;

    private static final float CLASSIC_HEADER_ICON_DP = 17f;
    private static final float CLASSIC_HEADER_ICON_GAP_DP = 8f;
    private static final float CLASSIC_HEADER_BOTTOM_GAP_DP = 6f;
    private static final float CLASSIC_TITLE_BODY_GAP_DP = 3f;
    private static final float CLASSIC_FULL_BLEED_CORNER_DP = 4f;
    private static final float CLASSIC_HEADER_TEXT_SP = 12.5f;
    private static final float CLASSIC_TITLE_TEXT_SP = 16f;
    private static final float CLASSIC_BODY_TEXT_SP = 14.5f;
    private static final int CLASSIC_HEADER_TEXT_COLOR = Color.rgb(160, 165, 172);
    private static final int CLASSIC_PRIMARY_TEXT_COLOR = Color.rgb(242, 242, 242);
    private static final int CLASSIC_SECONDARY_TEXT_COLOR = Color.rgb(184, 188, 194);

    private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint chevronPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint avatarFallbackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bellPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint titlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint metaPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint bodyPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint classicHeaderPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint classicTitlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint classicBodyPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final RectF cardRect = new RectF();
    private final RectF pillRect = new RectF();
    private final RectF classicIconRect = new RectF();
    private final Path avatarClipPath = new Path();
    private final Path classicIconClipPath = new Path();
    private final Path chevronPath = new Path();
    private final Path bellPath = new Path();
    private final Rect oldIconBounds = new Rect();

    private PixelPeekNotificationContent content;
    private boolean classicStyle;
    private PixelPeekMaterialYouPalette.CardColors lockedCardColors;
    private int lockedClassicIconTint;
    private Drawable preparedFallbackIcon;
    private Drawable preparedBadgeIcon;
    private Drawable preparedClassicIcon;
    private PixelPeekIconClassifier.Classification resolvedAppIconClassification;
    private PixelPeekIconClassifier.Classification resolvedBadgeIconClassification;
    private float cardTopPx = Float.NaN;

    PixelPeekNotificationView(Context context) {
        super(context);
        setWillNotDraw(false);
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            setForceDarkAllowed(false);
        }

        cardPaint.setStyle(Paint.Style.FILL);
        pillPaint.setStyle(Paint.Style.FILL);
        avatarFallbackPaint.setStyle(Paint.Style.FILL);

        chevronPaint.setStyle(Paint.Style.STROKE);
        chevronPaint.setStrokeCap(Paint.Cap.ROUND);
        chevronPaint.setStrokeJoin(Paint.Join.ROUND);

        bellPaint.setStyle(Paint.Style.FILL);

        titlePaint.setTextSize(sp(TITLE_TEXT_SP));
        applyPeekTypeface(context, titlePaint, 500, "sans-serif-medium");

        metaPaint.setTextSize(sp(META_TEXT_SP));
        applyPeekTypeface(context, metaPaint, 450, "sans-serif");

        bodyPaint.setTextSize(sp(BODY_TEXT_SP));
        applyPeekTypeface(context, bodyPaint, 400, "sans-serif");

        classicHeaderPaint.setColor(CLASSIC_HEADER_TEXT_COLOR);
        classicHeaderPaint.setTextSize(sp(CLASSIC_HEADER_TEXT_SP));
        applyPeekTypeface(context, classicHeaderPaint, 450, "sans-serif");

        classicTitlePaint.setColor(CLASSIC_PRIMARY_TEXT_COLOR);
        classicTitlePaint.setTextSize(sp(CLASSIC_TITLE_TEXT_SP));
        applyPeekTypeface(context, classicTitlePaint, 500, "sans-serif-medium");

        classicBodyPaint.setColor(CLASSIC_SECONDARY_TEXT_COLOR);
        classicBodyPaint.setTextSize(sp(CLASSIC_BODY_TEXT_SP));
        applyPeekTypeface(context, classicBodyPaint, 400, "sans-serif");
    }

    private static void applyPeekTypeface(Context context, TextPaint paint, int weight,
            String fallbackFamily) {
        String variation = PixelClockFontPolicy.informationVariation(weight, false);
        Typeface custom = PixelClockFontLoader.buildCustomFont(context, variation);
        if (custom != null) {
            paint.setTypeface(custom);
            paint.setFontVariationSettings(variation);
        } else {
            paint.setTypeface(Typeface.create(fallbackFamily, Typeface.NORMAL));
        }
    }

    void setContent(PixelPeekNotificationContent content) {
        setContent(content, false);
    }

    void setContent(PixelPeekNotificationContent content, boolean classicStyle) {
        this.content = content;
        this.classicStyle = classicStyle;
        ensureLockedPalette(classicStyle);
        prepareTintedIcons(content);
        invalidate();
    }

    private void ensureLockedPalette(boolean classic) {
        if (classic) {
            if (lockedClassicIconTint == 0) {
                int resolved = PixelAodClockView.resolveMaterialInfoColor(getContext());
                lockedClassicIconTint = resolved != 0 ? resolved : CLASSIC_PRIMARY_TEXT_COLOR;
                PixelAodLog.log("Pixel peek locked classic palette iconTint=#"
                        + hexRgb(lockedClassicIconTint));
            }
            return;
        }
        if (lockedCardColors == null) {
            Context paletteContext = getContext() != null && getContext().getApplicationContext() != null
                    ? getContext().getApplicationContext() : getContext();
            lockedCardColors = PixelPeekMaterialYouPalette.cardColors(paletteContext);
            PixelAodLog.log("Pixel peek locked M3 palette"
                    + " cardBg=#" + hexRgb(lockedCardColors.cardBackground)
                    + " pillBg=#" + hexRgb(lockedCardColors.pillBackground)
                    + " primary=#" + hexRgb(lockedCardColors.primaryText)
                    + " secondary=#" + hexRgb(lockedCardColors.secondaryText));
        }
    }

    private void prepareTintedIcons(PixelPeekNotificationContent current) {
        preparedFallbackIcon = null;
        preparedBadgeIcon = null;
        preparedClassicIcon = null;
        resolvedAppIconClassification = null;
        resolvedBadgeIconClassification = null;
        if (current == null) {
            return;
        }
        if (isUsableDrawable(current.appIcon)) {
            resolvedAppIconClassification = resolveClassification(
                    current.appIcon, current.appIconClassification);
        }
        if (isUsableDrawable(current.badgeIcon)) {
            resolvedBadgeIconClassification = resolveClassification(
                    current.badgeIcon, current.badgeIconClassification);
        }
        if (classicStyle) {
            if (isUsableDrawable(current.appIcon)
                    && resolvedAppIconClassification != null
                    && resolvedAppIconClassification.mode
                            == PixelPeekIconClassifier.Mode.MONOCHROME_SILHOUETTE) {
                int tint = lockedClassicIconTint != 0
                        ? lockedClassicIconTint : CLASSIC_PRIMARY_TEXT_COLOR;
                preparedClassicIcon = cloneTintedIcon(current.appIcon, tint);
            }
            return;
        }
        PixelPeekMaterialYouPalette.CardColors colors = lockedCardColors;
        if (colors == null) {
            return;
        }
        int iconTint = PixelPeekMaterialYouPalette.resolveAvatarFallbackIconTint(
                current.accentColor, colors);
        if (isUsableDrawable(current.badgeIcon)
                && resolvedBadgeIconClassification != null
                && resolvedBadgeIconClassification.mode
                        == PixelPeekIconClassifier.Mode.MONOCHROME_SILHOUETTE) {
            preparedBadgeIcon = cloneTintedIcon(current.badgeIcon, iconTint);
        }
        if (isUsableDrawable(current.appIcon)
                && resolvedAppIconClassification != null
                && resolvedAppIconClassification.mode
                        == PixelPeekIconClassifier.Mode.MONOCHROME_SILHOUETTE) {
            preparedFallbackIcon = cloneTintedIcon(current.appIcon, iconTint);
        }
    }

    private static PixelPeekIconClassifier.Classification resolveClassification(
            Drawable drawable, PixelPeekIconClassifier.Classification cached) {
        if (cached != null) {
            return cached;
        }
        return PixelPeekIconClassifier.classifyDrawable(drawable);
    }

    private Drawable cloneTintedIcon(Drawable source, int tintColor) {
        if (!isUsableDrawable(source)) {
            return null;
        }
        Drawable copy = null;
        try {
            Drawable.ConstantState constantState = source.getConstantState();
            if (constantState != null) {
                copy = constantState.newDrawable();
                if (copy == null) {
                    copy = constantState.newDrawable(getResources());
                }
            }
        } catch (Throwable ignored) {
        }
        if (copy == null) {
            copy = source;
        }
        copy = copy.mutate();
        copy.setAlpha(255);
        copy.setTintList(null);
        copy.clearColorFilter();
        copy.setTint(tintColor);
        copy.setTintMode(PorterDuff.Mode.SRC_IN);
        copy.setColorFilter(tintColor, PorterDuff.Mode.SRC_IN);
        return copy;
    }

    private static boolean isUsableDrawable(Drawable drawable) {
        if (drawable == null) {
            return false;
        }
        if (drawable instanceof BitmapDrawable) {
            Bitmap bitmap = ((BitmapDrawable) drawable).getBitmap();
            return bitmap != null && !bitmap.isRecycled()
                    && bitmap.getWidth() > 0 && bitmap.getHeight() > 0;
        }
        return true;
    }

    void setCardTopPx(float cardTopPx) {
        if (Float.compare(this.cardTopPx, cardTopPx) == 0) {
            return;
        }
        this.cardTopPx = cardTopPx;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        PixelPeekNotificationContent current = content;
        if (current == null || !current.hasRenderableText() || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        if (classicStyle) {
            drawClassicPeek(canvas, current);
        } else {
            drawMaterial3Peek(canvas, current);
        }
    }

    private void drawClassicPeek(Canvas canvas, PixelPeekNotificationContent current) {
        float side = designDp(CLASSIC_SIDE_MARGIN_DP);
        float left = side;
        float right = getWidth() - side;
        if (right <= left) {
            return;
        }
        int contentWidth = Math.max(1, Math.round(right - left));
        float top = Float.isNaN(cardTopPx)
                ? dp(PixelPeekGeometryPolicy.MIN_CARD_TOP_DP) : cardTopPx;
        float maxBottom = getHeight() - dp(PixelPeekGeometryPolicy.BOTTOM_SAFE_AREA_DP);

        CharSequence headline = current.title.length() > 0 ? current.title : current.appName;
        boolean showHeaderAppName = current.appName.length() > 0
                && !TextUtils.equals(current.appName, headline);
        CharSequence bodySource = current.message.length() > 0
                ? current.message
                : (current.title.length() > 0 && !showHeaderAppName ? current.appName : "");

        float cursorY = top;
        PixelPeekIconClassifier.Mode appMode = resolvedAppIconClassification != null
                ? resolvedAppIconClassification.mode : PixelPeekIconClassifier.Mode.BLANK;
        Drawable icon = null;
        if (isUsableDrawable(current.appIcon) && appMode != PixelPeekIconClassifier.Mode.BLANK) {
            icon = appMode == PixelPeekIconClassifier.Mode.MONOCHROME_SILHOUETTE
                    && preparedClassicIcon != null
                    ? preparedClassicIcon : current.appIcon;
        }
        float iconSize = dp(CLASSIC_HEADER_ICON_DP);
        float iconGap = dp(CLASSIC_HEADER_ICON_GAP_DP);

        if (icon != null || showHeaderAppName) {
            Paint.FontMetrics headerFm = classicHeaderPaint.getFontMetrics();
            float headerTextHeight = headerFm.descent - headerFm.ascent;
            float rowHeight = Math.max(icon != null ? iconSize : 0f,
                    showHeaderAppName ? headerTextHeight : 0f);
            float rowCenterY = cursorY + (rowHeight / 2f);
            float headerTextLeft = left;
            if (icon != null) {
                float iconLeft = left;
                float iconTop = rowCenterY - (iconSize / 2f);
                if (appMode == PixelPeekIconClassifier.Mode.FULL_BLEED_COLOR) {
                    int save = canvas.save();
                    classicIconRect.set(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize);
                    float corner = dp(CLASSIC_FULL_BLEED_CORNER_DP);
                    classicIconClipPath.reset();
                    classicIconClipPath.addRoundRect(classicIconRect, corner, corner, Path.Direction.CW);
                    canvas.clipPath(classicIconClipPath);
                    drawDrawableAspectFill(canvas, icon, iconLeft + (iconSize * 0.5f),
                            iconTop + (iconSize * 0.5f), iconSize);
                    canvas.restoreToCount(save);
                } else {
                    drawDrawableAspectFit(canvas, icon, iconLeft + (iconSize * 0.5f),
                            iconTop + (iconSize * 0.5f), iconSize);
                }
                headerTextLeft += iconSize + iconGap;
            }
            if (showHeaderAppName) {
                int headerWidth = Math.max(1, Math.round(right - headerTextLeft));
                CharSequence ellipsizedApp = ellipsize(current.appName, classicHeaderPaint,
                        headerWidth);
                float baseline = rowCenterY - ((headerFm.ascent + headerFm.descent) / 2f);
                canvas.drawText(ellipsizedApp, 0, ellipsizedApp.length(),
                        headerTextLeft, baseline, classicHeaderPaint);
            }
            cursorY += rowHeight + dp(CLASSIC_HEADER_BOTTOM_GAP_DP);
        }

        CharSequence ellipsizedTitle = ellipsize(headline, classicTitlePaint, contentWidth);
        if (ellipsizedTitle.length() > 0 && cursorY < maxBottom) {
            Paint.FontMetrics titleFm = classicTitlePaint.getFontMetrics();
            float titleHeight = titleFm.descent - titleFm.ascent;
            float titleBaseline = cursorY - titleFm.ascent;
            canvas.drawText(ellipsizedTitle, 0, ellipsizedTitle.length(),
                    left, titleBaseline, classicTitlePaint);
            cursorY += titleHeight + dp(CLASSIC_TITLE_BODY_GAP_DP);
        }

        StaticLayout bodyLayout = buildBodyLayout(bodySource, classicBodyPaint, contentWidth, 1.18f);
        if (bodyLayout != null && bodyLayout.getHeight() > 0 && cursorY < maxBottom) {
            canvas.save();
            canvas.clipRect(left, cursorY, right, maxBottom);
            canvas.translate(left, cursorY);
            bodyLayout.draw(canvas);
            canvas.restore();
        }
    }

    private void drawMaterial3Peek(Canvas canvas, PixelPeekNotificationContent current) {
        ensureLockedPalette(false);
        PixelPeekMaterialYouPalette.CardColors colors = lockedCardColors;
        cardPaint.setColor(colors.cardBackground);
        pillPaint.setColor(colors.pillBackground);
        chevronPaint.setColor(colors.pillIcon);
        chevronPaint.setStrokeWidth(dp(1.6f));
        titlePaint.setColor(colors.primaryText);
        metaPaint.setColor(colors.secondaryText);
        bodyPaint.setColor(colors.secondaryText);
        bellPaint.setColor(colors.secondaryText);

        float margin = designDp(PixelPeekGeometryPolicy.CARD_HORIZONTAL_MARGIN_DP);
        float cardLeft = margin;
        float cardRight = getWidth() - margin;
        if (cardRight <= cardLeft) {
            return;
        }

        float top = Float.isNaN(cardTopPx)
                ? dp(PixelPeekGeometryPolicy.MIN_CARD_TOP_DP) : cardTopPx;
        float maxBottom = getHeight() - dp(PixelPeekGeometryPolicy.BOTTOM_SAFE_AREA_DP);
        if (maxBottom <= top + dp(36f)) {
            return;
        }

        float padH = designDp(PixelPeekGeometryPolicy.CARD_HORIZONTAL_PADDING_DP);
        float padV = dp(PixelPeekGeometryPolicy.CARD_VERTICAL_PADDING_DP);
        float avatarSize = dp(PixelPeekGeometryPolicy.AVATAR_SIZE_DP);
        float pillWidth = dp(PixelPeekGeometryPolicy.EXPAND_PILL_WIDTH_DP);
        float pillHeight = dp(PixelPeekGeometryPolicy.EXPAND_PILL_HEIGHT_DP);
        boolean hasAvatar = hasRenderableAvatar(current);

        float avatarLeft = cardLeft + padH;
        float pillRight = cardRight - padH;
        float pillLeft = pillRight - pillWidth;
        float textLeft = hasAvatar
                ? (avatarLeft + avatarSize + dp(PixelPeekGeometryPolicy.AVATAR_TEXT_GAP_DP))
                : (cardLeft + padH);
        float textRight = pillLeft - dp(PixelPeekGeometryPolicy.TEXT_PILL_GAP_DP);
        int textColumnWidth = Math.max(1, Math.round(textRight - textLeft));

        CharSequence headline = current.title.length() > 0
                ? current.title
                : (current.appName.length() > 0 ? current.appName : current.message);
        CharSequence bodySource = "";
        if (current.message.length() > 0 && !TextUtils.equals(current.message, headline)) {
            bodySource = current.message;
        }

        Paint.FontMetrics titleFm = titlePaint.getFontMetrics();
        float titleHeight = titleFm.descent - titleFm.ascent;
        StaticLayout bodyLayout = buildBodyLayout(bodySource, bodyPaint, textColumnWidth, 1.15f);
        boolean hasBody = bodyLayout != null && bodyLayout.getHeight() > 0;
        float bodyGap = hasBody ? dp(TITLE_BODY_GAP_DP) : 0f;
        float textBlockHeight = titleHeight + bodyGap + (hasBody ? bodyLayout.getHeight() : 0f);

        float minCardHeight = dp(PixelPeekGeometryPolicy.CARD_MIN_HEIGHT_DP);
        float maxCardHeight = Math.min(dp(PixelPeekGeometryPolicy.CARD_MAX_HEIGHT_DP),
                Math.max(minCardHeight, maxBottom - top));
        float desiredHeight = Math.max(minCardHeight,
                Math.max(avatarSize, textBlockHeight) + (padV * 2f));
        float cardHeight = Math.min(desiredHeight, maxCardHeight);
        float cardBottom = top + cardHeight;
        float cardCenterY = top + (cardHeight * 0.5f);

        float radius = dp(PixelPeekGeometryPolicy.CARD_CORNER_RADIUS_DP);
        cardRect.set(cardLeft, top, cardRight, cardBottom);
        canvas.drawRoundRect(cardRect, radius, radius, cardPaint);

        if (hasAvatar) {
            float avatarTop = cardCenterY - (avatarSize * 0.5f);
            float avatarCenterX = avatarLeft + (avatarSize * 0.5f);
            drawCircularAvatar(canvas, current, colors, avatarLeft, avatarTop,
                    avatarCenterX, cardCenterY, avatarSize);
        }

        float contentHeight = Math.min(textBlockHeight, cardHeight - (padV * 1.4f));
        float blockTop = cardCenterY - (contentHeight * 0.5f);
        float titleBaseline = blockTop - titleFm.ascent;

        String relativeTime = PixelPeekNotificationContent.formatRelativeTime(
                current.postTimeMillis, System.currentTimeMillis(), Locale.getDefault());
        String metaSuffix = relativeTime.isEmpty() ? "" : (" · " + relativeTime);
        float metaWidth = metaSuffix.isEmpty() ? 0f : metaPaint.measureText(metaSuffix);
        float bellSize = dp(PixelPeekGeometryPolicy.ALERT_BELL_SIZE_DP);
        float bellGap = dp(5f);
        float bellReserve = current.alerting ? (bellSize + bellGap) : 0f;
        float availableTitleWidth = Math.max(dp(40f),
                textColumnWidth - metaWidth - bellReserve);
        CharSequence ellipsizedTitle = ellipsize(headline, titlePaint,
                Math.round(availableTitleWidth));
        if (ellipsizedTitle.length() > 0) {
            canvas.drawText(ellipsizedTitle, 0, ellipsizedTitle.length(),
                    textLeft, titleBaseline, titlePaint);
        }
        float cursorX = textLeft + titlePaint.measureText(ellipsizedTitle, 0,
                ellipsizedTitle.length());
        if (!metaSuffix.isEmpty() && cursorX + metaWidth <= textRight) {
            canvas.drawText(metaSuffix, cursorX, titleBaseline, metaPaint);
            cursorX += metaWidth;
        }
        if (current.alerting && cursorX + bellReserve <= textRight) {
            float bellCx = cursorX + bellGap + (bellSize * 0.5f);
            float bellCy = blockTop + (titleHeight * 0.5f);
            drawAlertBell(canvas, bellCx, bellCy, bellSize);
        }

        if (hasBody) {
            float bodyTop = blockTop + titleHeight + bodyGap;
            canvas.save();
            canvas.clipRect(textLeft, bodyTop, textRight, cardBottom - dp(6f));
            canvas.translate(textLeft, bodyTop);
            bodyLayout.draw(canvas);
            canvas.restore();
        }

        float pillTop = cardCenterY - (pillHeight * 0.5f);
        float pillRadius = pillHeight * 0.5f;
        pillRect.set(pillLeft, pillTop, pillRight, pillTop + pillHeight);
        canvas.drawRoundRect(pillRect, pillRadius, pillRadius, pillPaint);
        drawExpandChevron(canvas, (pillLeft + pillRight) * 0.5f, cardCenterY);
    }

    private boolean hasRenderableAvatar(PixelPeekNotificationContent current) {
        boolean hasBadge = isUsableDrawable(current.badgeIcon)
                && resolvedBadgeIconClassification != null
                && resolvedBadgeIconClassification.mode != PixelPeekIconClassifier.Mode.BLANK;
        boolean hasApp = isUsableDrawable(current.appIcon)
                && resolvedAppIconClassification != null
                && resolvedAppIconClassification.mode != PixelPeekIconClassifier.Mode.BLANK;
        return hasBadge || hasApp;
    }

    private void drawCircularAvatar(Canvas canvas, PixelPeekNotificationContent current,
            PixelPeekMaterialYouPalette.CardColors colors, float left, float top,
            float centerX, float centerY, float size) {
        if (isUsableDrawable(current.badgeIcon)
                && resolvedBadgeIconClassification != null
                && resolvedBadgeIconClassification.mode != PixelPeekIconClassifier.Mode.BLANK) {
            drawClassifiedCircleIcon(canvas, current.badgeIcon, preparedBadgeIcon,
                    resolvedBadgeIconClassification, current.accentColor, colors,
                    centerX, centerY, size);
            return;
        }
        if (isUsableDrawable(current.appIcon)
                && resolvedAppIconClassification != null
                && resolvedAppIconClassification.mode != PixelPeekIconClassifier.Mode.BLANK) {
            drawClassifiedCircleIcon(canvas, current.appIcon, preparedFallbackIcon,
                    resolvedAppIconClassification, current.accentColor, colors,
                    centerX, centerY, size);
            return;
        }
        float radius = size * 0.5f;
        int bgColor = PixelPeekMaterialYouPalette.resolveAvatarFallbackBackground(
                current.accentColor, colors);
        avatarFallbackPaint.setColor(bgColor);
        canvas.drawCircle(centerX, centerY, radius, avatarFallbackPaint);
    }

    private void drawClassifiedCircleIcon(Canvas canvas, Drawable rawIcon, Drawable tintedIcon,
            PixelPeekIconClassifier.Classification classification, int accentColor,
            PixelPeekMaterialYouPalette.CardColors colors,
            float centerX, float centerY, float size) {
        float radius = size * 0.5f;
        if (classification.mode == PixelPeekIconClassifier.Mode.FULL_BLEED_COLOR) {
            int save = canvas.save();
            avatarClipPath.reset();
            avatarClipPath.addCircle(centerX, centerY, radius, Path.Direction.CW);
            canvas.clipPath(avatarClipPath);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    && rawIcon instanceof AdaptiveIconDrawable) {
                AdaptiveIconDrawable adaptive = (AdaptiveIconDrawable) rawIcon;
                Drawable bg = adaptive.getBackground();
                Drawable fg = adaptive.getForeground();
                if (bg != null) {
                    float fullLayerSize = size * (1f + (2f * AdaptiveIconDrawable.getExtraInsetFraction()));
                    drawDrawableAspectFill(canvas, bg, centerX, centerY, fullLayerSize);
                    if (fg != null) {
                        drawDrawableAspectFill(canvas, fg, centerX, centerY, fullLayerSize);
                    }
                    canvas.restoreToCount(save);
                    return;
                }
            }
            drawDrawableAspectFill(canvas, rawIcon, centerX, centerY, size);
            canvas.restoreToCount(save);
            return;
        }
        if (classification.mode == PixelPeekIconClassifier.Mode.TRANSPARENT_COLOR) {
            int backing = PixelPeekMaterialYouPalette.resolveTransparentColorIconBacking(
                    classification.meanLuminance, colors);
            if (backing != PixelPeekMaterialYouPalette.TRANSPARENT_ICON_NO_BACKING) {
                avatarFallbackPaint.setColor(backing);
                canvas.drawCircle(centerX, centerY, radius, avatarFallbackPaint);
                drawDrawableAspectFit(canvas, rawIcon, centerX, centerY,
                        dp(TRANSPARENT_COLOR_TONAL_INNER_ICON_DP));
                return;
            }
            int save = canvas.save();
            avatarClipPath.reset();
            avatarClipPath.addCircle(centerX, centerY, radius, Path.Direction.CW);
            canvas.clipPath(avatarClipPath);
            drawDrawableAspectFit(canvas, rawIcon, centerX, centerY, size);
            canvas.restoreToCount(save);
            return;
        }
        int bgColor = PixelPeekMaterialYouPalette.resolveAvatarFallbackBackground(
                accentColor, colors);
        avatarFallbackPaint.setColor(bgColor);
        canvas.drawCircle(centerX, centerY, radius, avatarFallbackPaint);
        Drawable icon = isUsableDrawable(tintedIcon) ? tintedIcon : rawIcon;
        if (isUsableDrawable(icon)) {
            drawDrawableAspectFit(canvas, icon, centerX, centerY, dp(FALLBACK_INNER_ICON_DP));
        }
    }

    private void drawDrawableAspectFill(Canvas canvas, Drawable drawable,
            float centerX, float centerY, float boxSize) {
        if (!isUsableDrawable(drawable) || boxSize <= 0f) {
            return;
        }
        oldIconBounds.set(drawable.getBounds());
        drawable.setAlpha(255);
        int intrinsicW = drawable.getIntrinsicWidth();
        int intrinsicH = drawable.getIntrinsicHeight();
        float drawW = boxSize;
        float drawH = boxSize;
        if (intrinsicW > 0 && intrinsicH > 0 && intrinsicW != intrinsicH) {
            float scale = Math.max(boxSize / intrinsicW, boxSize / intrinsicH);
            drawW = intrinsicW * scale;
            drawH = intrinsicH * scale;
        }
        int left = Math.round(centerX - (drawW * 0.5f));
        int top = Math.round(centerY - (drawH * 0.5f));
        drawable.setBounds(left, top, left + Math.round(drawW), top + Math.round(drawH));
        drawable.draw(canvas);
        drawable.setBounds(oldIconBounds);
    }

    private void drawDrawableAspectFit(Canvas canvas, Drawable drawable,
            float centerX, float centerY, float maxBoxSize) {
        if (!isUsableDrawable(drawable) || maxBoxSize <= 0f) {
            return;
        }
        oldIconBounds.set(drawable.getBounds());
        drawable.setAlpha(255);
        int intrinsicW = drawable.getIntrinsicWidth();
        int intrinsicH = drawable.getIntrinsicHeight();
        float drawW = maxBoxSize;
        float drawH = maxBoxSize;
        if (intrinsicW > 0 && intrinsicH > 0 && intrinsicW != intrinsicH) {
            float scale = Math.min(maxBoxSize / intrinsicW, maxBoxSize / intrinsicH);
            drawW = intrinsicW * scale;
            drawH = intrinsicH * scale;
        }
        int left = Math.round(centerX - (drawW * 0.5f));
        int top = Math.round(centerY - (drawH * 0.5f));
        drawable.setBounds(left, top, left + Math.round(drawW), top + Math.round(drawH));
        drawable.draw(canvas);
        drawable.setBounds(oldIconBounds);
    }

    private void drawAlertBell(Canvas canvas, float cx, float cy, float size) {
        float half = size * 0.5f;
        float domeRadius = size * 0.30f;
        float domeTop = cy - half * 0.72f;
        float skirtBottom = cy + half * 0.42f;
        float skirtHalfWidth = size * 0.40f;
        bellPath.reset();
        bellPath.moveTo(cx - skirtHalfWidth, skirtBottom);
        bellPath.lineTo(cx - domeRadius, cy - half * 0.05f);
        bellPath.arcTo(cx - domeRadius, domeTop, cx + domeRadius, domeTop + (2f * domeRadius),
                180f, 180f, false);
        bellPath.lineTo(cx + skirtHalfWidth, skirtBottom);
        bellPath.close();
        canvas.drawPath(bellPath, bellPaint);
        canvas.drawCircle(cx, domeTop - (size * 0.04f), size * 0.08f, bellPaint);
        canvas.drawCircle(cx, skirtBottom + (size * 0.14f), size * 0.11f, bellPaint);
    }

    private void drawExpandChevron(Canvas canvas, float cx, float cy) {
        float dx = dp(3.5f);
        float dy = dp(1.8f);
        chevronPath.reset();
        chevronPath.moveTo(cx - dx, cy - (dy * 0.55f));
        chevronPath.lineTo(cx, cy + (dy * 0.75f));
        chevronPath.lineTo(cx + dx, cy - (dy * 0.55f));
        canvas.drawPath(chevronPath, chevronPaint);
    }

    private static StaticLayout buildBodyLayout(CharSequence message, TextPaint paint,
            int width, float lineSpacingMult) {
        if (message == null || message.length() == 0) {
            return null;
        }
        return StaticLayout.Builder.obtain(message, 0, message.length(), paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setIncludePad(false)
                .setLineSpacing(0f, lineSpacingMult)
                .setMaxLines(2)
                .setEllipsize(TextUtils.TruncateAt.END)
                .build();
    }

    private static CharSequence ellipsize(CharSequence text, TextPaint paint, int width) {
        if (text == null || text.length() == 0) {
            return "";
        }
        return TextUtils.ellipsize(text, paint, width, TextUtils.TruncateAt.END);
    }

    private static String hexRgb(int color) {
        return String.format(Locale.US, "%06X", color & 0x00ffffff);
    }

    private float designDp(float value) {
        return PixelDesignMetricsPolicy.toPixels(
                value, getWidth(), getResources().getDisplayMetrics().widthPixels);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private float sp(float value) {
        return value * getResources().getDisplayMetrics().scaledDensity;
    }
}
