package dev.codex.pixelaod;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class PixelMediaLineTest {
    @Test
    public void preservesTitleAndArtistAsSeparateLines() {
        PixelMediaLine line = PixelMediaLine.of("vampire", "Olivia Rodrigo");

        assertEquals("vampire", line.title);
        assertEquals("Olivia Rodrigo", line.artist);
        assertEquals("vampire - Olivia Rodrigo", line.signature());
        assertFalse(line.isEmpty());
    }

    @Test
    public void removesARepeatedArtist() {
        PixelMediaLine line = PixelMediaLine.of("冬の花", "冬の花");

        assertEquals("", line.artist);
        assertEquals("冬の花", line.signature());
        assertTrue(PixelMediaLine.of("", "artist").isEmpty());
    }
}
