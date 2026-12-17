package dev.codex.pixelaod;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.Collections;

public class SystemWeatherForecastTest {
    private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");

    @Test
    public void buildsTwoLineSmartspaceForecastFromColorOsWeatherInfoRows() {
        LocalDate today = LocalDate.of(2026, 12, 15);
        long nowMillis = ZonedDateTime.of(2026, 12, 15, 22, 40, 0, 0, SHANGHAI)
                .toInstant().toEpochMilli();
        long todayMillis = ZonedDateTime.of(2026, 12, 15, 7, 0, 0, 0, SHANGHAI)
                .toInstant().toEpochMilli();
        long tomorrowMillis = ZonedDateTime.of(2026, 12, 16, 7, 0, 0, 0, SHANGHAI)
                .toInstant().toEpochMilli();

        BreezyWeatherForecast todayEntry = SystemWeatherProvider.buildSystemForecastEntry(
                "Xinzheng", todayMillis, 0, "-1", "-4", "2", "Cloudy",
                nowMillis, today, SHANGHAI);
        BreezyWeatherForecast tomorrowEntry = SystemWeatherProvider.buildSystemForecastEntry(
                "Xinzheng", tomorrowMillis, 1, "3", "-4", "1", "Sunny",
                nowMillis, today, SHANGHAI);

        assertTrue(todayEntry.isComplete());
        assertTrue(tomorrowEntry.isComplete());
        assertEquals(800, tomorrowEntry.weatherCode);
        assertEquals("3°C in Xinzheng tomorrow",
                tomorrowEntry.formatSmartspaceTitle("%1$d°C in %2$s tomorrow", "%1$d°C tomorrow"));
        assertEquals("4° warmer than today",
                tomorrowEntry.formatSmartspaceSubtitle(todayEntry,
                        "%1$d° warmer than today", "%1$d° cooler than today",
                        "Same as today", "High %1$d° · Low %2$d°"));
    }

    @Test
    public void selectsSystemForecastAccordingToSourceMode() {
        LocalDate today = LocalDate.of(2026, 12, 15);
        LocalDate tomorrow = today.plusDays(1);
        long nowMillis = ZonedDateTime.of(2026, 12, 15, 22, 40, 0, 0, SHANGHAI)
                .toInstant().toEpochMilli();

        BreezyWeatherForecast breezyTomorrow = BreezyWeatherForecast.forDaytimeFields(
                "34.48,113.81,BreezyCity", tomorrow, 801, "Cloudy", 5.0, -2.0, nowMillis);
        BreezyWeatherSnapshot breezy = BreezyWeatherSnapshot.queried(
                "34.48,113.81,BreezyCity", Collections.emptyList(),
                Collections.singletonList(breezyTomorrow), nowMillis);

        BreezyWeatherForecast sysToday = BreezyWeatherForecast.forDaytimeFields(
                "Xinzheng", today, 801, "Cloudy", -1.0, -4.0, nowMillis);
        BreezyWeatherForecast sysTomorrow = BreezyWeatherForecast.forDaytimeFields(
                "Xinzheng", tomorrow, 800, "Sunny", 3.0, -4.0, nowMillis);
        BreezyWeatherSnapshot system = BreezyWeatherSnapshot.queried(
                "Xinzheng", Collections.emptyList(),
                Arrays.asList(sysToday, sysTomorrow), nowMillis);

        // AUTO falls back to system when Breezy has no forecast
        BreezyWeatherSnapshot autoFallback = SystemWeatherProvider.selectForecastSnapshot(
                PixelAodSettingsSchema.WEATHER_DATA_SOURCE_AUTO,
                BreezyWeatherSnapshot.empty(), system, nowMillis, SHANGHAI);
        assertEquals("Xinzheng", autoFallback.forecastFor(tomorrow).locationId);

        // AUTO prefers Breezy when both are fresh
        BreezyWeatherSnapshot autoPreferBreezy = SystemWeatherProvider.selectForecastSnapshot(
                PixelAodSettingsSchema.WEATHER_DATA_SOURCE_AUTO,
                breezy, system, nowMillis, SHANGHAI);
        assertEquals("34.48,113.81,BreezyCity", autoPreferBreezy.forecastFor(tomorrow).locationId);

        // SYSTEM forces system forecast even when Breezy is present
        BreezyWeatherSnapshot systemForced = SystemWeatherProvider.selectForecastSnapshot(
                PixelAodSettingsSchema.WEATHER_DATA_SOURCE_SYSTEM,
                breezy, system, nowMillis, SHANGHAI);
        assertEquals("Xinzheng", systemForced.forecastFor(tomorrow).locationId);

        // BREEZY ignores system forecast when Breezy is empty
        BreezyWeatherSnapshot breezyOnly = SystemWeatherProvider.selectForecastSnapshot(
                PixelAodSettingsSchema.WEATHER_DATA_SOURCE_BREEZY,
                BreezyWeatherSnapshot.empty(), system, nowMillis, SHANGHAI);
        assertTrue(!breezyOnly.forecastFor(tomorrow).isComplete());
    }
}
