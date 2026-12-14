package dev.codex.pixelaod;

/** Pure Pixel host policy for AOD notification icon overflow presentation. */
final class PixelClockNotificationOverflowPolicy {
    static final int MAX_VISIBLE_ICONS_PLUS_COUNT = 5;
    static final int MAX_VISIBLE_ICONS_DOT = 3;
    static final int MAX_VISIBLE_ICONS = MAX_VISIBLE_ICONS_PLUS_COUNT;
    static final String OVERFLOW_DOT = "\u2022";

    enum Style {
        PLUS_COUNT,
        DOT;

        static Style fromSetting(String value) {
            if (PixelAodSettingsSchema.NOTIFICATION_OVERFLOW_STYLE_DOT.equalsIgnoreCase(value)) {
                return DOT;
            }
            return PLUS_COUNT;
        }
    }

    private PixelClockNotificationOverflowPolicy() {
    }

    static Plan forCount(int totalIconCount) {
        return forCount(totalIconCount, Style.PLUS_COUNT);
    }

    static Plan forCount(int totalIconCount, Style style) {
        Style resolvedStyle = style == null ? Style.PLUS_COUNT : style;
        int maxVisible = resolvedStyle == Style.DOT
                ? MAX_VISIBLE_ICONS_DOT : MAX_VISIBLE_ICONS_PLUS_COUNT;
        int total = Math.max(0, totalIconCount);
        int visible = Math.min(maxVisible, total);
        return new Plan(total, visible, resolvedStyle);
    }

    static final class Plan {
        private final int totalCount;
        private final int visibleCount;
        private final Style style;

        private Plan(int totalCount, int visibleCount, Style style) {
            this.totalCount = totalCount;
            this.visibleCount = visibleCount;
            this.style = style;
        }

        int totalCount() {
            return totalCount;
        }

        int visibleCount() {
            return visibleCount;
        }

        int hiddenCount() {
            return totalCount - visibleCount;
        }

        Style style() {
            return style;
        }

        boolean hasOverflow() {
            return hiddenCount() > 0;
        }

        String overflowText() {
            if (!hasOverflow()) {
                return "";
            }
            return style == Style.DOT ? OVERFLOW_DOT : "+" + hiddenCount();
        }
    }
}
