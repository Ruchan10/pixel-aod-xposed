package dev.codex.pixelaod;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelSmartspaceTapPolicyTest {
    @Test
    public void contextualKindsMapToExpectedTargets() {
        assertEquals(PixelSmartspaceTapPolicy.Target.CONTEXTUAL_FLASHLIGHT,
                PixelSmartspaceTapPolicy.resolveContextualTarget(
                        ContextualAtAGlanceCard.Kind.FLASHLIGHT));
        assertEquals(PixelSmartspaceTapPolicy.Target.CONTEXTUAL_CALENDAR,
                PixelSmartspaceTapPolicy.resolveContextualTarget(
                        ContextualAtAGlanceCard.Kind.CALENDAR_EVENT));
        assertEquals(PixelSmartspaceTapPolicy.Target.CONTEXTUAL_WEATHER,
                PixelSmartspaceTapPolicy.resolveContextualTarget(
                        ContextualAtAGlanceCard.Kind.WEATHER_ALERT));
        assertEquals(PixelSmartspaceTapPolicy.Target.CONTEXTUAL_WEATHER,
                PixelSmartspaceTapPolicy.resolveContextualTarget(
                        ContextualAtAGlanceCard.Kind.WEATHER_FORECAST));
        assertEquals(PixelSmartspaceTapPolicy.Target.NONE,
                PixelSmartspaceTapPolicy.resolveContextualTarget(
                        ContextualAtAGlanceCard.Kind.NATIVE_SMARTSPACE));
        assertEquals(PixelSmartspaceTapPolicy.Target.NONE,
                PixelSmartspaceTapPolicy.resolveContextualTarget(null));
    }

    @Test
    public void tapGestureValidationRejectsSwipesLongPressMultiTouchAndCancel() {
        assertTrue(PixelSmartspaceTapPolicy.isValidTapGesture(
                100f, 200f, 108f, 206f, 1000L, 1180L, 24f, false, false));
        // Swipe beyond touch slop
        assertFalse(PixelSmartspaceTapPolicy.isValidTapGesture(
                100f, 200f, 140f, 200f, 1000L, 1100L, 24f, false, false));
        // Long press beyond max duration
        assertFalse(PixelSmartspaceTapPolicy.isValidTapGesture(
                100f, 200f, 102f, 201f, 1000L, 1600L, 24f, false, false));
        // Multi-touch
        assertFalse(PixelSmartspaceTapPolicy.isValidTapGesture(
                100f, 200f, 100f, 200f, 1000L, 1100L, 24f, true, false));
        // Cancelled
        assertFalse(PixelSmartspaceTapPolicy.isValidTapGesture(
                100f, 200f, 100f, 200f, 1000L, 1100L, 24f, false, true));
    }

    @Test
    public void debounceAndActivityLaunchClassificationWork() {
        assertTrue(PixelSmartspaceTapPolicy.isDebounced(1000L, 1200L));
        assertFalse(PixelSmartspaceTapPolicy.isDebounced(1000L, 1400L));
        assertFalse(PixelSmartspaceTapPolicy.isDebounced(0L, 100L));

        assertFalse(PixelSmartspaceTapPolicy.requiresActivityLaunch(
                PixelSmartspaceTapPolicy.Target.NONE));
        assertFalse(PixelSmartspaceTapPolicy.requiresActivityLaunch(
                PixelSmartspaceTapPolicy.Target.CONTEXTUAL_FLASHLIGHT));
        assertTrue(PixelSmartspaceTapPolicy.requiresActivityLaunch(
                PixelSmartspaceTapPolicy.Target.CLOCK));
        assertTrue(PixelSmartspaceTapPolicy.requiresActivityLaunch(
                PixelSmartspaceTapPolicy.Target.DATE));
        assertTrue(PixelSmartspaceTapPolicy.requiresActivityLaunch(
                PixelSmartspaceTapPolicy.Target.WEATHER));
        assertTrue(PixelSmartspaceTapPolicy.requiresActivityLaunch(
                PixelSmartspaceTapPolicy.Target.ALARM));
        assertTrue(PixelSmartspaceTapPolicy.preferredCalendarPackages()
                .contains("com.oplus.calendar"));
    }

    @Test
    public void weatherPackagePreferenceRespectsWeatherDataSource() {
        List<String> autoPackages = PixelSmartspaceTapPolicy.preferredWeatherPackages(
                PixelAodSettings.WEATHER_DATA_SOURCE_AUTO);
        assertEquals("org.breezyweather", autoPackages.get(0));

        List<String> systemPackages = PixelSmartspaceTapPolicy.preferredWeatherPackages(
                PixelAodSettings.WEATHER_DATA_SOURCE_SYSTEM);
        assertEquals("net.oneplus.weather", systemPackages.get(0));
    }
}
