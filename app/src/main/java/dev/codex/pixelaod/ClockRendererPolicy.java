package dev.codex.pixelaod;

import java.util.Locale;

/**
 * Immutable startup policy for the primary clock owner.
 */
public final class ClockRendererPolicy {
    public enum Mode {
        LEGACY,
        PRIMARY
    }

    public static final String VALUE_LEGACY = "legacy";
    public static final String VALUE_PRIMARY = "primary";

    private static final ClockRendererPolicy LEGACY_POLICY =
            new ClockRendererPolicy(Mode.LEGACY);
    private static final ClockRendererPolicy PRIMARY_POLICY =
            new ClockRendererPolicy(Mode.PRIMARY);

    private final Mode mode;

    private ClockRendererPolicy(Mode mode) {
        this.mode = mode;
    }

    public static ClockRendererPolicy parse(String configured) {
        // M4 cutover: PRIMARY is the production owner. LEGACY remains an explicit startup-only
        // rollback value, but missing/invalid values must never silently recreate the old primary
        // renderer on a clean install or after a settings migration.
        if (configured == null) {
            return PRIMARY_POLICY;
        }
        String normalized = configured.trim().toLowerCase(Locale.ROOT);
        if (VALUE_LEGACY.equals(normalized)) {
            return LEGACY_POLICY;
        }
        return PRIMARY_POLICY;
    }

    public Mode mode() {
        return mode;
    }

    public boolean useLegacyOwner() {
        return mode == Mode.LEGACY;
    }

    public boolean usePixelOwner() {
        return mode == Mode.PRIMARY;
    }

    public String storedValue() {
        return mode == Mode.PRIMARY ? VALUE_PRIMARY : VALUE_LEGACY;
    }
}
