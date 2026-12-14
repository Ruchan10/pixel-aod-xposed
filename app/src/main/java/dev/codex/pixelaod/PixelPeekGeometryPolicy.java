package dev.codex.pixelaod;

/** Pure geometry for the transient Android 17 Material 3 incoming-notification card. */
final class PixelPeekGeometryPolicy {
    // Matches Android 17 compact AOD geometry: compact clock + date/weather ends around 183 dp,
    // and the M3 Peek card starts ~200 dp from the top when the 18 dp icon row is suppressed.
    static final float MIN_CARD_TOP_DP = 200f;
    static final float AMBIENT_CONTENT_GAP_DP = 18f;
    static final float CARD_MIN_HEIGHT_DP = 72f;
    static final float CARD_MAX_HEIGHT_DP = 104f;
    static final float BOTTOM_SAFE_AREA_DP = 96f;

    static final float CARD_HORIZONTAL_MARGIN_DP = 16f;
    static final float CARD_CORNER_RADIUS_DP = 24f;
    static final float CARD_HORIZONTAL_PADDING_DP = 16f;
    static final float CARD_VERTICAL_PADDING_DP = 14f;
    static final float AVATAR_SIZE_DP = 38f;
    static final float AVATAR_TEXT_GAP_DP = 14f;
    static final float EXPAND_PILL_WIDTH_DP = 26f;
    static final float EXPAND_PILL_HEIGHT_DP = 18f;
    static final float TEXT_PILL_GAP_DP = 12f;
    static final float ALERT_BELL_SIZE_DP = 12f;

    private PixelPeekGeometryPolicy() {
    }

    static float resolveCardTopPx(float density, int hostHeightPx, float ambientBottomPx) {
        float safeDensity = density > 0f ? density : 1f;
        float minimumTop = MIN_CARD_TOP_DP * safeDensity;
        float desiredTop = Math.max(minimumTop,
                ambientBottomPx + AMBIENT_CONTENT_GAP_DP * safeDensity);
        if (hostHeightPx <= 0) {
            return desiredTop;
        }
        float maximumTop = hostHeightPx
                - (CARD_MAX_HEIGHT_DP + BOTTOM_SAFE_AREA_DP) * safeDensity;
        if (maximumTop < minimumTop) {
            maximumTop = minimumTop;
        }
        return Math.min(desiredTop, maximumTop);
    }
}
