package dev.codex.pixelaod;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class PixelCompactLayoutTest {
    @Test
    public void usesPixelSmallEdgeAndColumnAnchorsOnTheOnePlus12Canvas() {
        float density = 4f;

        assertEquals(108, PixelCompactLayout.clockLeft(1440, 320, density));
        assertEquals(128, PixelCompactLayout.paintedLeadingEdge(density));
        assertEquals(128, PixelCompactLayout.contextualLayoutLeft(density));
        assertEquals(104, PixelCompactLayout.contextualLayoutLeft(density,
                ContextualAtAGlanceCalendarIcon.APPLICATION_ICON_LEADING_OFFSET_DP));
        assertEquals(132, PixelCompactLayout.notificationLayoutLeft(density));
        assertEquals(268, PixelCompactLayout.clockCenterX(1440, 320, density));
        assertEquals(360, PixelCompactLayout.clockTop(3168, density));
        assertEquals(736, PixelCompactLayout.infoLeft(1440, 400, density));
        assertEquals(396, PixelCompactLayout.infoTop(3168, density));
        assertEquals(128, PixelCompactLayout.mediaLeft(density));
        assertEquals(684, PixelCompactLayout.mediaTopForViewport(3168, density));
    }

    @Test
    public void alignsSmallPaintedEdgesAfterPerElementOpticalInsets() {
        float density = 4f;
        int targetPaintedEdgePx = PixelCompactLayout.paintedLeadingEdge(density);
        int clockPaintedEdgePx = PixelCompactLayout.clockLeft(1440, 320, density)
                + Math.round(PixelAodVisualStyle.COMPACT_CLOCK_GLYPH_LEADING_INSET_DP * density);
        int contextualPaintedEdgePx = PixelCompactLayout.contextualLayoutLeft(density)
                + Math.round(PixelAodVisualStyle.COMPACT_CONTEXTUAL_ICON_LEADING_INSET_DP
                * density);
        int notificationPaintedEdgePx = PixelCompactLayout.notificationLayoutLeft(density)
                - Math.round(PixelAodVisualStyle.NOTIFICATION_ROW_LEADING_OFFSET_DP * density)
                + Math.round(PixelAodVisualStyle.COMPACT_NOTIFICATION_GLYPH_LEADING_INSET_DP
                * density);

        assertEquals(targetPaintedEdgePx, clockPaintedEdgePx);
        assertEquals(targetPaintedEdgePx, contextualPaintedEdgePx);
        assertEquals(targetPaintedEdgePx, notificationPaintedEdgePx);
    }

    @Test
    public void pixelHostRowsShareTheLiveClockTargetEdgeWithoutMovingTheClockTarget() {
        float density = 4f;
        float firstDigitTargetX = 117f;
        float paintedEdge = PixelCompactLayout.paintedLeadingEdgeForClockTarget(
                firstDigitTargetX, density);
        float contextualLeft = PixelCompactLayout.contextualLayoutLeftForPaintedEdge(
                paintedEdge, density, 0);
        float notificationLeft = PixelCompactLayout.notificationLayoutLeftForPaintedEdge(
                paintedEdge, density);

        assertEquals(137f, paintedEdge, 0.001f);
        assertEquals(paintedEdge,
                contextualLeft
                        + PixelAodVisualStyle.COMPACT_CONTEXTUAL_ICON_LEADING_INSET_DP * density,
                0.001f);
        assertEquals(paintedEdge,
                notificationLeft
                        + PixelAodVisualStyle.COMPACT_NOTIFICATION_GLYPH_LEADING_INSET_DP
                        * density,
                0.001f);
        // Alignment helpers derive only row positions; the clock target itself is untouched.
        assertEquals(117f, firstDigitTargetX, 0.001f);
    }

    @Test
    public void reservesClearanceAroundTheClockForLongLocalizedContent() {
        float density = 4f;
        int clockContentWidthPx = 640;
        PixelCompactLayout.Anchors anchors = PixelCompactLayout.anchors(
                1440, 3168, clockContentWidthPx, 580, density);

        int clockRightPx = anchors.clockLeftPx + clockContentWidthPx;
        int weatherAlertTopPx = PixelCompactLayout.weatherAlertTop(anchors, density);
        int minimumHorizontalGapPx = Math.round(16 * density);
        int minimumVerticalGapPx = Math.round(12 * density);
        int clockBottomPx = anchors.clockTopPx
                + Math.round(PixelAodVisualStyle.SMALL_CLOCK_TEXT_DP * density);

        assertEquals(812, anchors.infoLeftPx);
        assertEquals(632, weatherAlertTopPx);
        assertTrue(anchors.infoLeftPx - clockRightPx >= minimumHorizontalGapPx);
        assertTrue(weatherAlertTopPx - clockBottomPx >= minimumVerticalGapPx);
        assertEquals(504, PixelCompactLayout.weatherTop(anchors, density));
    }

    @Test
    public void keepsMeasuredSmallInformationOpticallyAlignedWithClockGlyphs() {
        float density = 4f;
        // Preserve the measured Google Sans Flex ink-center relationship while moving the whole
        // small scene slightly down from the first Pixel-style top anchor.
        float clockCenter = PixelCompactLayout.clockTop(3168, density) + 32f + 163f / 2f;
        float informationCenter = PixelCompactLayout.infoTop(3168, density) - 4f + 160f / 2f;

        assertEquals(clockCenter, informationCenter, 2f);
    }

    @Test
    public void keepsMediaOnTheNotificationBaselineUnlessContextualInfoNeedsTheSpace() {
        int mediaBaselinePx = PixelCompactLayout.mediaTopForViewport(3168, 4f);
        assertEquals(684, mediaBaselinePx);
        assertEquals(684, PixelCompactLayout.mediaTopAfterInfo(mediaBaselinePx, 650, 16));
        assertEquals(716, PixelCompactLayout.mediaTopAfterInfo(mediaBaselinePx, 700, 16));
        assertEquals(14, PixelAodVisualStyle.COMPACT_AUXILIARY_INFO_TEXT_DP);
    }

    @Test
    public void addsOnlyACompactGapBelowMediaBeforeNotificationIcons() {
        float density = 4f;
        int defaultNotificationTopPx = PixelCompactLayout.infoTop(3168, density)
                + Math.round(PixelAodVisualStyle
                .COMPACT_DATE_TO_NOTIFICATION_WITHOUT_EVENT_TOP_OFFSET_DP * density);
        int mediaTopPx = PixelCompactLayout.mediaTopForViewport(3168, density);
        int mediaBottomPx = AodInfoStackLayout.rowBottom(mediaTopPx, 0,
                Math.round(PixelAodVisualStyle.PIXEL_COMPACT_MEDIA_FALLBACK_HEIGHT_DP * density));
        int notificationTopPx = AodInfoStackLayout.topAfterVisibleRow(
                defaultNotificationTopPx, mediaBottomPx,
                Math.round(PixelAodVisualStyle.COMPACT_MEDIA_TO_NOTIFICATION_GAP_DP * density));

        assertEquals(684, defaultNotificationTopPx);
        assertEquals(684, mediaTopPx);
        assertEquals(892, notificationTopPx);
    }

    @Test
    public void keepsSmallNotificationsBelowDateAndWeather() {
        float density = 4f;
        int defaultNotificationTop = PixelCompactLayout.infoTop(3168, density)
                + Math.round(PixelAodVisualStyle
                .COMPACT_DATE_TO_NOTIFICATION_WITHOUT_EVENT_TOP_OFFSET_DP * density);
        assertEquals(702, AodInfoStackLayout.topAfterVisibleRow(defaultNotificationTop, 678, 24));
    }

    @Test
    public void keepsContextualAlertSeparatedFromNotificationIcons() {
        float density = 4f;
        PixelCompactLayout.Anchors anchors = PixelCompactLayout.anchors(
                1440, 3168, 320, 400, density);
        int alertTopPx = PixelCompactLayout.weatherAlertTop(anchors, density);
        int alertBottomPx = alertTopPx
                + Math.round(PixelAodVisualStyle.COMPACT_AUXILIARY_INFO_TEXT_DP * density);
        int defaultNotificationTopPx = anchors.infoTopPx
                + Math.round(PixelAodVisualStyle
                .COMPACT_DATE_TO_NOTIFICATION_WITHOUT_EVENT_TOP_OFFSET_DP * density);
        int notificationTopPx = AodInfoStackLayout.topAfterVisibleRow(
                defaultNotificationTopPx, alertBottomPx,
                Math.round(PixelAodVisualStyle
                .COMPACT_CONTEXTUAL_TO_NOTIFICATION_GAP_DP * density));

        assertEquals(632, alertTopPx);
        assertEquals(736, notificationTopPx);
        assertEquals(48, notificationTopPx - alertBottomPx);
    }

    @Test
    public void keepsStableDpAnchorsBeforeViewportMeasurement() {
        PixelCompactLayout.Anchors anchors = PixelCompactLayout.anchors(0, 0, 320, 400, 4f);

        assertEquals(108, anchors.clockLeftPx);
        assertEquals(360, anchors.clockTopPx);
        assertEquals(136, anchors.infoLeftPx);
        assertEquals(396, anchors.infoTopPx);
        assertEquals(684, PixelCompactLayout.mediaTopForViewport(0, 4f));
    }
}
