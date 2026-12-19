package dev.codex.pixelaod;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableWrapper;
import android.graphics.drawable.LayerDrawable;
import android.os.Build;

/**
 * Universal optical classifier for notification icons rendered inside Pixel Peek cards.
 *
 * <p>Eliminates per-app icon hacks by inspecting rasterized pixels to distinguish blank/corrupt
 * drawables, true monochrome alpha-mask silhouettes, full-bleed opaque icons (e.g., vendor push
 * launcher icons, adaptive icons, contact photos), and colorful transparent-background emblems.</p>
 */
final class PixelPeekIconClassifier {
    static final int SAMPLE_SIZE_PX = 32;

    private static final int VISIBLE_ALPHA_THRESHOLD = 24;
    private static final int OPAQUE_ALPHA_THRESHOLD = 200;
    private static final int CHROMA_THRESHOLD = 28;
    private static final int CHROMA_MIN_MAX_CHANNEL = 24;
    private static final float CHROMA_MIN_SATURATION = 0.16f;

    private static final float MIN_VISIBLE_RATIO = 0.005f;
    private static final float CHROMATIC_PIXEL_RATIO_THRESHOLD = 0.08f;
    private static final float FULL_BLEED_OPAQUE_RATIO_THRESHOLD = 0.55f;
    private static final float SOLID_RECT_OPAQUE_RATIO_THRESHOLD = 0.86f;
    private static final int UNIFORM_COLOR_SPAN_THRESHOLD = 14;
    private static final float DARK_LUMINANCE_THRESHOLD = 0.25f;
    private static final float BRIGHT_LUMINANCE_THRESHOLD = 0.65f;
    private static final float MULTI_TONE_EXTREME_RATIO_THRESHOLD = 0.05f;
    private static final float INTERNAL_LUMINANCE_SPAN_THRESHOLD = 0.18f;
    private static final float INTERNAL_CONTRAST_DELTA = 0.12f;
    private static final float INTERNAL_CONTRAST_RATIO_THRESHOLD = 0.03f;

    enum Mode {
        BLANK,
        MONOCHROME_SILHOUETTE,
        FULL_BLEED_COLOR,
        TRANSPARENT_COLOR
    }

    static final class Classification {
        static final Classification BLANK = new Classification(Mode.BLANK, 0f, 0f, 0f, 0f);
        static final Classification DEFAULT_MONOCHROME =
                new Classification(Mode.MONOCHROME_SILHOUETTE, 0.25f, 0.20f, 0f, 1f);

        final Mode mode;
        final float visibleRatio;
        final float opaqueRatio;
        final float chromaticRatio;
        final float meanLuminance;
        final boolean chromatic;
        final boolean multiTone;

        Classification(Mode mode, float visibleRatio, float opaqueRatio,
                float chromaticRatio, float meanLuminance) {
            this(mode, visibleRatio, opaqueRatio, chromaticRatio, meanLuminance,
                    chromaticRatio >= CHROMATIC_PIXEL_RATIO_THRESHOLD, false);
        }

        Classification(Mode mode, float visibleRatio, float opaqueRatio,
                float chromaticRatio, float meanLuminance,
                boolean chromatic, boolean multiTone) {
            this.mode = mode != null ? mode : Mode.BLANK;
            this.visibleRatio = visibleRatio;
            this.opaqueRatio = opaqueRatio;
            this.chromaticRatio = chromaticRatio;
            this.meanLuminance = meanLuminance;
            this.chromatic = chromatic;
            this.multiTone = multiTone;
        }

        boolean isBlank() {
            return mode == Mode.BLANK;
        }

        boolean shouldTintMonochrome() {
            return mode == Mode.MONOCHROME_SILHOUETTE;
        }

        boolean isFullBleed() {
            return mode == Mode.FULL_BLEED_COLOR;
        }

        boolean isTransparentColor() {
            return mode == Mode.TRANSPARENT_COLOR;
        }

        boolean shouldPreserveOriginalColor() {
            return mode == Mode.TRANSPARENT_COLOR || mode == Mode.FULL_BLEED_COLOR;
        }

        boolean isChromatic() {
            return chromatic;
        }

        boolean isAchromaticMultiTone() {
            return multiTone && !chromatic;
        }

        boolean shouldPreserveOriginalColorOnAod() {
            return shouldPreserveOriginalColor() && !isAchromaticMultiTone();
        }
    }

    private PixelPeekIconClassifier() {
    }

    static Classification classifyDrawable(Drawable drawable) {
        if (drawable == null) {
            return Classification.BLANK;
        }
        Bitmap sample = rasterizeToSoftwareSample(drawable);
        if (sample == null) {
            return Classification.BLANK;
        }
        try {
            int w = sample.getWidth();
            int h = sample.getHeight();
            if (w <= 0 || h <= 0) {
                return Classification.BLANK;
            }
            int[] pixels = new int[w * h];
            sample.getPixels(pixels, 0, w, 0, 0, w, h);
            return classifyPixels(pixels, w, h);
        } catch (Throwable ignored) {
            return Classification.BLANK;
        } finally {
            sample.recycle();
        }
    }

    /**
     * Produces a software-backed Drawable copy when the source is backed by a HARDWARE Bitmap so
     * software rasterization and arbitrary Canvas drawing never throw IllegalArgumentException.
     */
    static Drawable ensureSoftwareDrawable(Drawable drawable, android.content.res.Resources res) {
        return ensureSoftwareDrawableDepth(drawable, res, 0);
    }

    private static Drawable ensureSoftwareDrawableDepth(Drawable drawable,
            android.content.res.Resources res, int depth) {
        if (drawable == null || depth > 4) {
            return drawable;
        }
        if (drawable instanceof BitmapDrawable) {
            Bitmap bitmap = ((BitmapDrawable) drawable).getBitmap();
            if (bitmap == null || bitmap.isRecycled()) {
                return null;
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    && bitmap.getConfig() == Bitmap.Config.HARDWARE) {
                try {
                    Bitmap copy = bitmap.copy(Bitmap.Config.ARGB_8888, false);
                    if (copy == null) {
                        return null;
                    }
                    return new BitmapDrawable(res, copy);
                } catch (Throwable ignored) {
                    return null;
                }
            }
            return drawable;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && drawable instanceof AdaptiveIconDrawable) {
            AdaptiveIconDrawable adaptive = (AdaptiveIconDrawable) drawable;
            Drawable bg = adaptive.getBackground();
            Drawable fg = adaptive.getForeground();
            Drawable safeBg = bg != null ? ensureSoftwareDrawableDepth(bg, res, depth + 1) : null;
            Drawable safeFg = fg != null ? ensureSoftwareDrawableDepth(fg, res, depth + 1) : null;
            if (safeBg != bg || safeFg != fg) {
                return new AdaptiveIconDrawable(safeBg, safeFg);
            }
            return drawable;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                && drawable instanceof DrawableWrapper) {
            DrawableWrapper wrapper = (DrawableWrapper) drawable;
            Drawable inner = wrapper.getDrawable();
            Drawable safeInner = ensureSoftwareDrawableDepth(inner, res, depth + 1);
            if (safeInner != inner && safeInner != null) {
                wrapper.setDrawable(safeInner);
            }
            return drawable;
        }
        if (drawable instanceof LayerDrawable) {
            LayerDrawable layers = (LayerDrawable) drawable;
            int count = layers.getNumberOfLayers();
            for (int i = 0; i < count; i++) {
                Drawable layer = layers.getDrawable(i);
                Drawable safeLayer = ensureSoftwareDrawableDepth(layer, res, depth + 1);
                if (safeLayer != layer && safeLayer != null) {
                    layers.setDrawable(i, safeLayer);
                }
            }
            return drawable;
        }
        return drawable;
    }

    static Classification classifyPixels(int[] argbPixels, int width, int height) {
        if (argbPixels == null || width <= 0 || height <= 0 || argbPixels.length < width * height) {
            return Classification.BLANK;
        }
        int total = width * height;
        int visibleCount = 0;
        int opaqueCount = 0;
        int chromaticCount = 0;
        int darkVisibleCount = 0;
        int brightVisibleCount = 0;
        int minR = 255;
        int maxR = 0;
        int minG = 255;
        int maxG = 0;
        int minB = 255;
        int maxB = 0;
        double lumSum = 0d;
        double opaqueLumSum = 0d;

        for (int i = 0; i < total; i++) {
            int pixel = argbPixels[i];
            int a = (pixel >>> 24) & 0xff;
            if (a < VISIBLE_ALPHA_THRESHOLD) {
                continue;
            }
            visibleCount++;
            boolean opaque = a >= OPAQUE_ALPHA_THRESHOLD;
            if (opaque) {
                opaqueCount++;
            }
            int r = (pixel >>> 16) & 0xff;
            int g = (pixel >>> 8) & 0xff;
            int b = pixel & 0xff;
            if (r < minR) minR = r;
            if (r > maxR) maxR = r;
            if (g < minG) minG = g;
            if (g > maxG) maxG = g;
            if (b < minB) minB = b;
            if (b > maxB) maxB = b;
            int max = Math.max(r, Math.max(g, b));
            int min = Math.min(r, Math.min(g, b));
            int chroma = max - min;
            if (chroma >= CHROMA_THRESHOLD && max >= CHROMA_MIN_MAX_CHANNEL
                    && (chroma / (float) max) >= CHROMA_MIN_SATURATION) {
                chromaticCount++;
            }
            float lum = (0.2126f * r + 0.7152f * g + 0.0722f * b) / 255f;
            lumSum += lum;
            if (opaque) {
                opaqueLumSum += lum;
            }
            if (lum <= DARK_LUMINANCE_THRESHOLD) {
                darkVisibleCount++;
            } else if (lum >= BRIGHT_LUMINANCE_THRESHOLD) {
                brightVisibleCount++;
            }
        }

        float visibleRatio = visibleCount / (float) total;
        if (visibleRatio < MIN_VISIBLE_RATIO || visibleCount == 0) {
            return new Classification(Mode.BLANK, visibleRatio, 0f, 0f, 0f);
        }

        float opaqueRatio = opaqueCount / (float) total;
        float chromaticRatio = chromaticCount / (float) visibleCount;
        float meanLuminance = (float) (lumSum / visibleCount);
        int maxChannelSpan = Math.max(maxR - minR, Math.max(maxG - minG, maxB - minB));
        if (opaqueRatio >= SOLID_RECT_OPAQUE_RATIO_THRESHOLD
                && maxChannelSpan <= UNIFORM_COLOR_SPAN_THRESHOLD) {
            return new Classification(Mode.BLANK, visibleRatio, opaqueRatio, chromaticRatio,
                    meanLuminance);
        }
        boolean chromatic = chromaticRatio >= CHROMATIC_PIXEL_RATIO_THRESHOLD;
        boolean multiTone = (darkVisibleCount / (float) visibleCount) >= MULTI_TONE_EXTREME_RATIO_THRESHOLD
                && (brightVisibleCount / (float) visibleCount) >= MULTI_TONE_EXTREME_RATIO_THRESHOLD;
        int opaqueCorners = countOpaqueCorners(argbPixels, width, height);
        boolean solidFilledCard = opaqueRatio >= SOLID_RECT_OPAQUE_RATIO_THRESHOLD
                || (opaqueRatio >= FULL_BLEED_OPAQUE_RATIO_THRESHOLD && opaqueCorners >= 3);

        boolean opaqueInteriorArtwork = opaqueRatio >= FULL_BLEED_OPAQUE_RATIO_THRESHOLD
                && opaqueCount > 0
                && hasOpaqueInteriorArtwork(argbPixels, total, opaqueCount, opaqueLumSum);

        if (opaqueRatio >= FULL_BLEED_OPAQUE_RATIO_THRESHOLD
                && (chromatic || multiTone || solidFilledCard || opaqueInteriorArtwork)) {
            return new Classification(Mode.FULL_BLEED_COLOR,
                    visibleRatio, opaqueRatio, chromaticRatio, meanLuminance,
                    chromatic, multiTone);
        }
        if (chromatic || multiTone) {
            return new Classification(Mode.TRANSPARENT_COLOR,
                    visibleRatio, opaqueRatio, chromaticRatio, meanLuminance,
                    chromatic, multiTone);
        }
        return new Classification(Mode.MONOCHROME_SILHOUETTE,
                visibleRatio, opaqueRatio, chromaticRatio, meanLuminance,
                chromatic, multiTone);
    }

    private static boolean hasOpaqueInteriorArtwork(int[] pixels, int total,
            int opaqueCount, double opaqueLumSum) {
        float meanOpaqueLum = (float) (opaqueLumSum / opaqueCount);
        float minLum = 1f;
        float maxLum = 0f;
        int contrastCount = 0;
        for (int i = 0; i < total; i++) {
            int pixel = pixels[i];
            if (((pixel >>> 24) & 0xff) < OPAQUE_ALPHA_THRESHOLD) {
                continue;
            }
            int r = (pixel >>> 16) & 0xff;
            int g = (pixel >>> 8) & 0xff;
            int b = pixel & 0xff;
            float lum = (0.2126f * r + 0.7152f * g + 0.0722f * b) / 255f;
            if (lum < minLum) minLum = lum;
            if (lum > maxLum) maxLum = lum;
            if (Math.abs(lum - meanOpaqueLum) >= INTERNAL_CONTRAST_DELTA) {
                contrastCount++;
            }
        }
        return (maxLum - minLum) >= INTERNAL_LUMINANCE_SPAN_THRESHOLD
                && (contrastCount / (float) opaqueCount) >= INTERNAL_CONTRAST_RATIO_THRESHOLD;
    }

    private static int countOpaqueCorners(int[] pixels, int width, int height) {
        int insetX = Math.min(2, Math.max(0, width - 1));
        int insetY = Math.min(2, Math.max(0, height - 1));
        int maxX = Math.max(0, width - 1 - insetX);
        int maxY = Math.max(0, height - 1 - insetY);
        int[] coords = new int[]{
                insetY * width + insetX,
                insetY * width + maxX,
                maxY * width + insetX,
                maxY * width + maxX
        };
        int count = 0;
        for (int index : coords) {
            if (index >= 0 && index < pixels.length
                    && ((pixels[index] >>> 24) & 0xff) >= OPAQUE_ALPHA_THRESHOLD) {
                count++;
            }
        }
        return count;
    }

    private static Bitmap rasterizeToSoftwareSample(Drawable drawable) {
        try {
            Drawable safe = ensureSoftwareDrawable(drawable, null);
            if (safe == null) {
                return null;
            }
            if (safe instanceof BitmapDrawable) {
                Bitmap src = ((BitmapDrawable) safe).getBitmap();
                if (src == null || src.isRecycled() || src.getWidth() <= 0 || src.getHeight() <= 0) {
                    return null;
                }
                return Bitmap.createScaledBitmap(src, SAMPLE_SIZE_PX, SAMPLE_SIZE_PX, true);
            }
            Bitmap bitmap = Bitmap.createBitmap(
                    SAMPLE_SIZE_PX, SAMPLE_SIZE_PX, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            android.graphics.Rect prevBounds = new android.graphics.Rect(safe.getBounds());
            int prevAlpha = safe.getAlpha();
            safe.setAlpha(255);
            safe.setBounds(0, 0, SAMPLE_SIZE_PX, SAMPLE_SIZE_PX);
            safe.draw(canvas);
            safe.setBounds(prevBounds);
            safe.setAlpha(prevAlpha);
            return bitmap;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Converts an achromatic multi-tone icon (such as a dark-filled circle with a white outline
     * and glyph) into a crisp white alpha mask so dark interiors become transparent cutouts on
     * pure black AOD surfaces instead of rendering black fill or solid white blobs.
     */
    static int[] convertAchromaticToAlphaMask(int[] argbPixels, int width, int height) {
        if (argbPixels == null || width <= 0 || height <= 0 || argbPixels.length < width * height) {
            return new int[0];
        }
        int total = width * height;
        int[] out = new int[total];
        final float darkFloor = 0.18f;
        final float brightCeiling = 0.82f;
        final float span = brightCeiling - darkFloor;
        for (int i = 0; i < total; i++) {
            int pixel = argbPixels[i];
            int a = (pixel >>> 24) & 0xff;
            if (a < VISIBLE_ALPHA_THRESHOLD) {
                out[i] = 0;
                continue;
            }
            int r = (pixel >>> 16) & 0xff;
            int g = (pixel >>> 8) & 0xff;
            int b = pixel & 0xff;
            float lum = (0.2126f * r + 0.7152f * g + 0.0722f * b) / 255f;
            float normalized;
            if (lum <= darkFloor) {
                normalized = 0f;
            } else if (lum >= brightCeiling) {
                normalized = 1f;
            } else {
                normalized = (lum - darkFloor) / span;
            }
            int outAlpha = Math.round(a * normalized);
            if (outAlpha < 0) outAlpha = 0;
            if (outAlpha > 255) outAlpha = 255;
            out[i] = (outAlpha << 24) | 0x00FFFFFF;
        }
        return out;
    }

    static Drawable extractAodLuminanceMask(android.content.res.Resources res, Drawable drawable) {
        if (drawable == null) {
            return null;
        }
        Drawable safe = ensureSoftwareDrawable(drawable, res);
        if (safe == null) {
            return null;
        }
        int width = safe.getIntrinsicWidth();
        int height = safe.getIntrinsicHeight();
        android.graphics.Rect prevBounds = new android.graphics.Rect(safe.getBounds());
        if (width <= 0) {
            width = prevBounds.width() > 0 ? prevBounds.width() : 96;
        }
        if (height <= 0) {
            height = prevBounds.height() > 0 ? prevBounds.height() : 96;
        }
        width = Math.max(1, Math.min(width, 128));
        height = Math.max(1, Math.min(height, 128));
        Bitmap src = null;
        try {
            src = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(src);
            int prevAlpha = safe.getAlpha();
            safe.setAlpha(255);
            safe.setBounds(0, 0, width, height);
            safe.draw(canvas);
            safe.setBounds(prevBounds);
            safe.setAlpha(prevAlpha);
            int[] pixels = new int[width * height];
            src.getPixels(pixels, 0, width, 0, 0, width, height);
            int[] masked = convertAchromaticToAlphaMask(pixels, width, height);
            if (masked.length < width * height) {
                return null;
            }
            Bitmap outBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            outBitmap.setPixels(masked, 0, width, 0, 0, width, height);
            return new BitmapDrawable(res, outBitmap);
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (src != null && !src.isRecycled()) {
                src.recycle();
            }
        }
    }
}
