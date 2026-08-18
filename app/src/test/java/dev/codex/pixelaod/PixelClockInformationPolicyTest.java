package dev.codex.pixelaod;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class PixelClockInformationPolicyTest {
    @Test
    public void mapsExistingDateAndWeatherTextWithoutDroppingEitherSlot() {
        PixelClockInformationPolicy.Data data = PixelClockInformationPolicy.from(
                "Mon, Aug 3", "33°");

        assertFalse(data.dateText.isEmpty());
        assertEquals("33°", data.weatherText);
    }
}
