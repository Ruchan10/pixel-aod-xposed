package dev.codex.pixelaod;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class PixelPeekIconClassifierTest {
    private static final int SIZE = 32;

    @Test
    public void transparentBlankCanvasClassifiesAsBlank() {
        int[] pixels = new int[SIZE * SIZE];
        PixelPeekIconClassifier.Classification result =
                PixelPeekIconClassifier.classifyPixels(pixels, SIZE, SIZE);

        assertEquals(PixelPeekIconClassifier.Mode.BLANK, result.mode);
        assertTrue(result.isBlank());
        assertFalse(result.shouldTintMonochrome());
    }

    @Test
    public void standardWhiteSilhouetteOnTransparentClassifiesAsMonochrome() {
        int[] pixels = new int[SIZE * SIZE];
        for (int y = 6; y < 26; y++) {
            for (int x = 10; x < 22; x++) {
                pixels[y * SIZE + x] = 0xffffffff;
            }
        }
        PixelPeekIconClassifier.Classification result =
                PixelPeekIconClassifier.classifyPixels(pixels, SIZE, SIZE);

        assertEquals(PixelPeekIconClassifier.Mode.MONOCHROME_SILHOUETTE, result.mode);
        assertTrue(result.shouldTintMonochrome());
    }

    @Test
    public void fullBleedOpaqueBrandPushIconClassifiesAsFullBleedColor() {
        // Simulates vendor push orange square bitmap (e.g., 192x192 scaled to 32x32).
        int[] pixels = new int[SIZE * SIZE];
        Arrays.fill(pixels, 0xffff5000);
        for (int y = 8; y < 24; y++) {
            for (int x = 8; x < 24; x++) {
                pixels[y * SIZE + x] = 0xffffffff;
            }
        }
        PixelPeekIconClassifier.Classification result =
                PixelPeekIconClassifier.classifyPixels(pixels, SIZE, SIZE);

        assertEquals(PixelPeekIconClassifier.Mode.FULL_BLEED_COLOR, result.mode);
        assertTrue(result.isFullBleed());
        assertFalse(result.shouldTintMonochrome());
    }

    @Test
    public void fullBleedBlackAndWhiteAppIconClassifiesAsFullBleedNotMonochromeBlob() {
        // Simulates high-contrast black-and-white full-bleed app icon (e.g., X / Uber).
        int[] pixels = new int[SIZE * SIZE];
        Arrays.fill(pixels, 0xff000000);
        for (int i = 6; i < 26; i++) {
            pixels[i * SIZE + i] = 0xffffffff;
            pixels[i * SIZE + (SIZE - 1 - i)] = 0xffffffff;
            pixels[i * SIZE + Math.min(SIZE - 1, i + 1)] = 0xffffffff;
            pixels[i * SIZE + Math.max(0, SIZE - 2 - i)] = 0xffffffff;
        }
        PixelPeekIconClassifier.Classification result =
                PixelPeekIconClassifier.classifyPixels(pixels, SIZE, SIZE);

        assertEquals(PixelPeekIconClassifier.Mode.FULL_BLEED_COLOR, result.mode);
        assertFalse(result.shouldTintMonochrome());
    }

    @Test
    public void transparentMultiColorEmblemClassifiesAsTransparentColor() {
        // Simulates transparent-background multi-color logo (e.g., Gemini sparkle / Google G).
        int[] pixels = new int[SIZE * SIZE];
        for (int y = 8; y < 16; y++) {
            for (int x = 10; x < 22; x++) {
                pixels[y * SIZE + x] = 0xff4285f4;
            }
        }
        for (int y = 16; y < 24; y++) {
            for (int x = 10; x < 22; x++) {
                pixels[y * SIZE + x] = 0xffea4335;
            }
        }
        PixelPeekIconClassifier.Classification result =
                PixelPeekIconClassifier.classifyPixels(pixels, SIZE, SIZE);

        assertEquals(PixelPeekIconClassifier.Mode.TRANSPARENT_COLOR, result.mode);
        assertTrue(result.isTransparentColor());
        assertTrue(result.shouldPreserveOriginalColor());
        assertFalse(result.shouldTintMonochrome());
    }

    @Test
    public void circularNeutralAvatarWithLightLetterClassifiesAsFullBleedColor() {
        // Simulates Gmail sender avatar (grey circle #C2C2C2 with white letter, transparent corners).
        int[] pixels = new int[SIZE * SIZE];
        double center = (SIZE - 1) * 0.5;
        double radius = SIZE * 0.5;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double dx = x - center;
                double dy = y - center;
                if (dx * dx + dy * dy <= radius * radius) {
                    pixels[y * SIZE + x] = 0xffc2c2c2;
                }
            }
        }
        for (int y = 10; y < 22; y++) {
            for (int x = 12; x < 20; x++) {
                pixels[y * SIZE + x] = 0xffffffff;
            }
        }
        PixelPeekIconClassifier.Classification result =
                PixelPeekIconClassifier.classifyPixels(pixels, SIZE, SIZE);

        assertEquals(PixelPeekIconClassifier.Mode.FULL_BLEED_COLOR, result.mode);
        assertTrue(result.isFullBleed());
        assertTrue(result.shouldPreserveOriginalColor());
        assertFalse(result.shouldTintMonochrome());
    }

    @Test
    public void circularWhiteAvatarWithSmallDarkLogoClassifiesAsFullBleedColor() {
        // Simulates white circular sender avatar with compact dark emblem (~4% dark area).
        int[] pixels = new int[SIZE * SIZE];
        double center = (SIZE - 1) * 0.5;
        double radius = SIZE * 0.5;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double dx = x - center;
                double dy = y - center;
                if (dx * dx + dy * dy <= radius * radius) {
                    pixels[y * SIZE + x] = 0xffffffff;
                }
            }
        }
        for (int y = 13; y < 19; y++) {
            for (int x = 13; x < 19; x++) {
                pixels[y * SIZE + x] = 0xff000000;
            }
        }
        PixelPeekIconClassifier.Classification result =
                PixelPeekIconClassifier.classifyPixels(pixels, SIZE, SIZE);

        assertEquals(PixelPeekIconClassifier.Mode.FULL_BLEED_COLOR, result.mode);
        assertTrue(result.isFullBleed());
        assertFalse(result.shouldTintMonochrome());
    }

    @Test
    public void circularWhiteAlphaMaskWithTransparentCutoutRemainsMonochrome() {
        int[] pixels = new int[SIZE * SIZE];
        double center = (SIZE - 1) * 0.5;
        double outer = SIZE * 0.48;
        double inner = SIZE * 0.24;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double distSq = (x - center) * (x - center) + (y - center) * (y - center);
                if (distSq <= outer * outer && distSq >= inner * inner) {
                    pixels[y * SIZE + x] = 0xffffffff;
                }
            }
        }
        PixelPeekIconClassifier.Classification result =
                PixelPeekIconClassifier.classifyPixels(pixels, SIZE, SIZE);

        assertEquals(PixelPeekIconClassifier.Mode.MONOCHROME_SILHOUETTE, result.mode);
        assertTrue(result.shouldTintMonochrome());
        assertFalse(result.shouldPreserveOriginalColor());
    }

    @Test
    public void solidUniformOpaqueWhiteRectangleClassifiesAsBlankForAppIconFallback() {
        // Flat solid opaque square has zero silhouette and zero artwork; reject as BLANK
        // so the loader falls back to the app icon instead of rendering a blank white circle.
        int[] pixels = new int[SIZE * SIZE];
        Arrays.fill(pixels, 0xffffffff);
        PixelPeekIconClassifier.Classification result =
                PixelPeekIconClassifier.classifyPixels(pixels, SIZE, SIZE);

        assertEquals(PixelPeekIconClassifier.Mode.BLANK, result.mode);
        assertTrue(result.isBlank());
        assertFalse(result.shouldTintMonochrome());
    }

    @Test
    public void darkFilledCircleWithWhiteOutlineBecomesTransparentMaskOnAod() {
        int[] pixels = new int[SIZE * SIZE];
        double center = (SIZE - 1) * 0.5;
        double outer = SIZE * 0.45;
        double inner = SIZE * 0.36;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double dx = x - center;
                double dy = y - center;
                double dist = Math.sqrt(dx * dx + dy * dy);
                if (dist <= inner) {
                    pixels[y * SIZE + x] = 0xff14171a;
                } else if (dist <= outer) {
                    pixels[y * SIZE + x] = 0xffffffff;
                }
            }
        }
        // White center stroke simulating a glyph inside the dark disc.
        for (int y = 11; y < 21; y++) {
            pixels[y * SIZE + 15] = 0xffffffff;
            pixels[y * SIZE + 16] = 0xffffffff;
        }

        PixelPeekIconClassifier.Classification result =
                PixelPeekIconClassifier.classifyPixels(pixels, SIZE, SIZE);

        assertFalse(result.isChromatic());
        assertTrue(result.isAchromaticMultiTone());
        assertFalse(result.shouldPreserveOriginalColorOnAod());

        int[] masked = PixelPeekIconClassifier.convertAchromaticToAlphaMask(pixels, SIZE, SIZE);
        assertEquals(SIZE * SIZE, masked.length);
        // Outer transparent background remains transparent.
        assertEquals(0, (masked[0] >>> 24) & 0xff);
        // Dark interior near center-left becomes transparent cutout on AOD.
        assertEquals(0, (masked[15 * SIZE + 10] >>> 24) & 0xff);
        // White glyph in center remains opaque white.
        assertEquals(255, (masked[15 * SIZE + 15] >>> 24) & 0xff);
        // White border ring remains opaque white.
        assertEquals(255, (masked[15 * SIZE + 3] >>> 24) & 0xff);
    }
}
