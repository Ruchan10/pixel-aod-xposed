package dev.codex.pixelaod;

import android.content.ContentProvider;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Universal ColorOS Fluid Cloud (Pantanal Seedling / NotificationCapsuleContainer) adapter for
 * AOD Live Updates.
 *
 * <p>On ColorOS 17, live activities such as timers can run exclusively inside Fluid Cloud without
 * keeping an active {@code StatusBarNotification}. This adapter observes generic capsule
 * containers and non-notification capsule payloads, normalizes countdowns to minute granularity,
 * and only pushes semantic updates when the minute-level display changes (never per second).</p>
 */
final class OplusFluidCapsuleLiveUpdateAdapter {
    private static final String NOTIFICATION_CAPSULE_CONTAINER =
            "com.oplus.systemui.notification.lockscreen.capsule.NotificationCapsuleContainer";
    private static final String CARD_PROVIDER_AUTHORITY_MARKER = "card.server";
    private static final String METHOD_CALLBACK = "callback";
    private static final String METHOD_BATCH_CALLBACK = "batch_callback";
    private static final String KEY_CALLBACK_DATA = "RESULT_CALLBACK_DATA";
    private static final String KEY_CALLBACK_ID = "RESULT_CALLBACK_ID";
    private static final String KEY_CALLBACK_ID_LIST = "RESULT_CALLBACK_ID_LIST";
    private static final String REVERSED_B64_MARKER = ",yyy##";
    private static final String NOTIFICATION_CAPSULE_PREFIX = "notification_capsule";
    private static final int MAX_CALLBACK_DIAG_LOGS = 8;

    private static final Pattern CAPSULE_ITEM_ID_PATTERN =
            Pattern.compile("CapsuleItemView\\(([^)|&#,\\s]+)");
    private static final Pattern COLON_HMS_PATTERN =
            Pattern.compile("^(\\d{1,2}):(\\d{2}):(\\d{2})$");
    private static final Pattern COLON_MS_PATTERN =
            Pattern.compile("^(\\d{1,3}):(\\d{2})$");
    private static final Pattern WORD_HOURS_PATTERN =
            Pattern.compile("(\\d+)\\s*(?:h|hr|hrs|hour|hours|小时)");
    private static final Pattern WORD_MINUTES_PATTERN =
            Pattern.compile("(\\d+)\\s*(?:m|min|mins|minute|minutes|分|分钟)");
    private static final Pattern WORD_SECONDS_PATTERN =
            Pattern.compile("(\\d+)\\s*(?:s|sec|secs|second|seconds|秒)");

    private static final int MAX_TITLE_LENGTH = 44;
    private static final int MAX_SUBTITLE_LENGTH = 56;
    private static final int MAX_CHIP_LENGTH = 16;
    private static final long STALE_PAYLOAD_MS = 120_000L;
    private static final long STALE_RUNNING_SLOT_MS = 4_500L;
    private static final long SAME_TIMER_END_TOLERANCE_MS = 4_500L;
    private static final int MAX_ACTIVE_SLOTS = 6;
    private static final int MAX_SCAN_DEPTH = 10;

    private static final AtomicBoolean INSTALLED = new AtomicBoolean(false);
    private static final AtomicInteger CALLBACK_DIAG_LOG_COUNT = new AtomicInteger(0);
    private static Handler mainHandler;
    private static final Object LOCK = new Object();

    private static WeakReference<ViewGroup> capsuleContainerRef = new WeakReference<>(null);
    private static WeakReference<ViewGroup> hostRootRef = new WeakReference<>(null);
    private static Context appContext;

    private static final class FluidSlot {
        final String serviceId;
        String title;
        String subtitle;
        String chip;
        boolean paused;
        boolean isTimer;
        long estimatedEndMs;
        long updatedAtMs;

        FluidSlot(String serviceId, String title, String subtitle, String chip,
                boolean paused, boolean isTimer, long estimatedEndMs, long updatedAtMs) {
            this.serviceId = serviceId;
            this.title = title;
            this.subtitle = subtitle;
            this.chip = chip;
            this.paused = paused;
            this.isTimer = isTimer;
            this.estimatedEndMs = estimatedEndMs;
            this.updatedAtMs = updatedAtMs;
        }

        String signature() {
            return "fluid:" + (serviceId.isEmpty() ? "active" : serviceId)
                    + "|" + title + "|" + subtitle + "|" + chip;
        }
    }

    private static final Map<String, FluidSlot> ACTIVE_SLOTS = new LinkedHashMap<>();
    private static int nextSlotSeq = 1;
    private static String lastPublishedSignature = "";

    private OplusFluidCapsuleLiveUpdateAdapter() {
    }

    static void install(Context context, ClassLoader classLoader) {
        if (context != null) {
            appContext = context.getApplicationContext() != null
                    ? context.getApplicationContext() : context;
        }
        if (!INSTALLED.compareAndSet(false, true)) {
            return;
        }
        hookContainerClass(NOTIFICATION_CAPSULE_CONTAINER, classLoader, true);
        hookChannelServerProvider();
    }

    static void observeHostRoot(ViewGroup root) {
        if (root == null) {
            return;
        }
        hostRootRef = new WeakReference<>(root);
        if (capsuleContainerRef.get() == null) {
            ViewGroup found = findContainerByClassName(root, NOTIFICATION_CAPSULE_CONTAINER, 0);
            if (found != null) {
                capsuleContainerRef = new WeakReference<>(found);
            }
        }
    }

    static void clearPayloadForTest() {
        synchronized (LOCK) {
            ACTIVE_SLOTS.clear();
            nextSlotSeq = 1;
            lastPublishedSignature = "";
        }
    }

    static PixelAodLiveUpdatePolicy.LiveUpdateData currentLiveUpdate(Context context) {
        Context effective = context != null ? context : appContext;
        if (effective == null || !PixelAodSettings.getBoolean(
                effective, PixelAodSettings.KEY_AOD_LIVE_UPDATES, false)) {
            return PixelAodLiveUpdatePolicy.LiveUpdateData.empty();
        }
        long now = System.currentTimeMillis();
        ViewGroup container = resolveCapsuleContainer();
        if (container != null) {
            PixelAodLiveUpdatePolicy.LiveUpdateData fromViews =
                    extractFromCapsuleContainer(effective, container, now);
            if (fromViews.hasDisplayableText()) {
                return fromViews;
            }
        }
        FluidSlot winner;
        synchronized (LOCK) {
            pruneStaleSlotsLocked(now);
            winner = selectBestSlotLocked();
        }
        if (winner != null && (!winner.title.isEmpty() || !winner.chip.isEmpty())) {
            String title = winner.title.isEmpty()
                    ? resolveFallbackLabel(effective, winner.paused)
                    : winner.title;
            String key = "fluid:" + (winner.serviceId.isEmpty() ? "active" : winner.serviceId);
            return new PixelAodLiveUpdatePolicy.LiveUpdateData(
                    key, "", title, winner.subtitle, winner.chip,
                    0, 0, false, 0, false,
                    PixelAodLiveUpdatePolicy.PRIORITY_OOS_FLUID_CARRIER,
                    winner.updatedAtMs, null);
        }
        return PixelAodLiveUpdatePolicy.LiveUpdateData.empty();
    }

    static boolean isNotificationCapsuleId(String capsuleId) {
        if (capsuleId == null || capsuleId.isEmpty()) {
            return false;
        }
        return capsuleId.toLowerCase(Locale.US).startsWith(NOTIFICATION_CAPSULE_PREFIX);
    }

    static String extractServiceId(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        Matcher matcher = CAPSULE_ITEM_ID_PATTERN.matcher(raw);
        if (matcher.find()) {
            String id = matcher.group(1);
            return normalizeServiceId(id);
        }
        int cut = raw.length();
        char[] delimiters = new char[]{'|', '&', '#', ','};
        for (char delim : delimiters) {
            int idx = raw.indexOf(delim);
            if (idx > 0 && idx < cut) {
                cut = idx;
            }
        }
        return normalizeServiceId(raw.substring(0, cut));
    }

    private static String normalizeServiceId(String raw) {
        if (raw == null) {
            return "";
        }
        String id = raw.trim();
        if (id.regionMatches(true, 0, "card:", 0, 5)) {
            id = id.substring(5).trim();
        }
        if (id.isEmpty() || isNotificationCapsuleId(id)) {
            return "";
        }
        return id;
    }

    static String normalizeMinuteChip(String rawText) {
        if (rawText == null) {
            return "";
        }
        String text = rawText.replaceAll("\\s+", " ").trim();
        if (text.isEmpty()) {
            return "";
        }
        Matcher hms = COLON_HMS_PATTERN.matcher(text);
        if (hms.matches()) {
            int h = safeParseInt(hms.group(1));
            int m = safeParseInt(hms.group(2));
            int s = safeParseInt(hms.group(3));
            return formatMinuteDuration(h * 3600L + m * 60L + s);
        }
        Matcher ms = COLON_MS_PATTERN.matcher(text);
        if (ms.matches()) {
            int m = safeParseInt(ms.group(1));
            int s = safeParseInt(ms.group(2));
            return formatMinuteDuration(m * 60L + s);
        }
        String lower = text.toLowerCase(Locale.US);
        boolean hasUnit = lower.contains("min") || lower.contains("sec")
                || lower.contains("hour") || lower.contains("hr")
                || text.contains("小时") || text.contains("分") || text.contains("秒");
        if (hasUnit) {
            Matcher hm = WORD_HOURS_PATTERN.matcher(lower);
            Matcher mm = WORD_MINUTES_PATTERN.matcher(lower);
            Matcher sm = WORD_SECONDS_PATTERN.matcher(lower);
            int h = hm.find() ? safeParseInt(hm.group(1)) : 0;
            int m = mm.find() ? safeParseInt(mm.group(1)) : 0;
            int s = sm.find() ? safeParseInt(sm.group(1)) : 0;
            long seconds = h * 3600L + m * 60L + s;
            if (seconds > 0L) {
                return formatMinuteDuration(seconds);
            }
        }
        return "";
    }

    static String formatMinuteDuration(long totalSeconds) {
        if (totalSeconds <= 0L) {
            return "";
        }
        if (totalSeconds < 60L) {
            return "<1m";
        }
        long totalMinutes = (totalSeconds + 59L) / 60L;
        long hours = totalMinutes / 60L;
        long minutes = totalMinutes % 60L;
        if (hours <= 0L) {
            return totalMinutes + "m";
        }
        if (minutes <= 0L) {
            return hours + "h";
        }
        return hours + "h " + minutes + "m";
    }

    static PixelAodLiveUpdatePolicy.LiveUpdateData parseSeedlingJson(
            String json, String serviceId, String fallbackTitle, String pausedLabel,
            Drawable icon, long nowMillis) {
        if (json == null || json.isEmpty()) {
            return PixelAodLiveUpdatePolicy.LiveUpdateData.empty();
        }
        try {
            long totalSeconds = parseTimerTotalSeconds(json);
            String chip = totalSeconds > 0L ? formatMinuteDuration(totalSeconds) : "";
            boolean hasTimerFields = totalSeconds > 0L
                    || !extractJsonString(json, "timer_minute").isEmpty()
                    || !extractJsonString(json, "timer_second").isEmpty()
                    || !extractJsonString(json, "timer_hour").isEmpty()
                    || !extractJsonString(json, "lc_timer_time").isEmpty();
            boolean playing = extractJsonBoolean(json, "timer_capsule_play", true)
                    && extractJsonBoolean(json, "timer_operate_checked", true)
                    && extractJsonBoolean(json, "timer_runing", true);
            String title = firstNonEmpty(
                    extractJsonString(json, "title"),
                    extractJsonString(json, "capsule_title"),
                    extractJsonString(json, "main_title"),
                    extractJsonString(json, "lc_timer_description"),
                    extractJsonString(json, "app_name"),
                    hasTimerFields ? fallbackTitle : "");
            String subtitle = "";
            if (hasTimerFields && !playing && pausedLabel != null && !pausedLabel.isEmpty()) {
                subtitle = pausedLabel;
            } else {
                String candidateSub = firstNonEmpty(
                        extractJsonString(json, "subTitle"),
                        extractJsonString(json, "subtitle"),
                        extractJsonString(json, "capsule_text"),
                        extractJsonString(json, "capsule_content"),
                        extractJsonString(json, "content"),
                        extractJsonString(json, "desc"));
                if (!candidateSub.isEmpty()) {
                    String maybeChip = normalizeMinuteChip(candidateSub);
                    if (chip.isEmpty() && !maybeChip.isEmpty()) {
                        chip = maybeChip;
                    } else if (maybeChip.isEmpty()) {
                        subtitle = PixelAodLiveUpdatePolicy.normalizeText(
                                candidateSub, MAX_SUBTITLE_LENGTH);
                    }
                }
            }
            if (chip.isEmpty()) {
                String statusDesc = firstNonEmpty(
                        extractJsonString(json, "timer_status_desc"),
                        extractJsonString(json, "capsule_card_str"),
                        extractJsonString(json, "status_text"));
                chip = normalizeMinuteChip(statusDesc);
            }
            title = PixelAodLiveUpdatePolicy.normalizeText(title, MAX_TITLE_LENGTH);
            chip = PixelAodLiveUpdatePolicy.normalizeText(chip, MAX_CHIP_LENGTH);
            if (title.isEmpty() && chip.isEmpty()) {
                return PixelAodLiveUpdatePolicy.LiveUpdateData.empty();
            }
            String normalizedId = normalizeServiceId(serviceId);
            String key = "fluid:" + (normalizedId.isEmpty() ? "card" : normalizedId);
            return new PixelAodLiveUpdatePolicy.LiveUpdateData(
                    key, "", title.isEmpty() ? fallbackTitle : title, subtitle, chip,
                    0, 0, false, 0, false,
                    PixelAodLiveUpdatePolicy.PRIORITY_OOS_FLUID_CARRIER,
                    nowMillis, icon);
        } catch (Throwable ignored) {
            return PixelAodLiveUpdatePolicy.LiveUpdateData.empty();
        }
    }

    static PixelAodLiveUpdatePolicy.LiveUpdateData parseCapsuleTexts(
            String serviceId, List<String> rawTexts, String fallbackTitle,
            Drawable icon, long nowMillis) {
        String chip = "";
        String title = "";
        String subtitle = "";
        if (rawTexts != null) {
            for (String raw : rawTexts) {
                if (raw == null) {
                    continue;
                }
                String cleaned = raw.replaceAll("\\s+", " ").trim();
                if (cleaned.isEmpty() || isNoiseToken(cleaned)) {
                    continue;
                }
                String normalizedChip = normalizeMinuteChip(cleaned);
                if (!normalizedChip.isEmpty()) {
                    if (chip.isEmpty()) {
                        chip = normalizedChip;
                    }
                    continue;
                }
                if (title.isEmpty()) {
                    title = PixelAodLiveUpdatePolicy.normalizeText(cleaned, MAX_TITLE_LENGTH);
                } else if (subtitle.isEmpty() && !cleaned.equals(title)) {
                    subtitle = PixelAodLiveUpdatePolicy.normalizeText(cleaned, MAX_SUBTITLE_LENGTH);
                }
            }
        }
        if (title.isEmpty() && !chip.isEmpty()) {
            title = PixelAodLiveUpdatePolicy.normalizeText(fallbackTitle, MAX_TITLE_LENGTH);
        }
        if (title.isEmpty() && chip.isEmpty()) {
            return PixelAodLiveUpdatePolicy.LiveUpdateData.empty();
        }
        String key = "fluid:" + (serviceId == null || serviceId.isEmpty() ? "view" : serviceId);
        return new PixelAodLiveUpdatePolicy.LiveUpdateData(
                key, "", title, subtitle, chip,
                0, 0, false, 0, false,
                PixelAodLiveUpdatePolicy.PRIORITY_OOS_FLUID_CARRIER,
                nowMillis, icon);
    }

    private static boolean isNoiseToken(String value) {
        return value.equals(":") || value.equals("·") || value.equals("-")
                || value.equals("|") || value.equals("•");
    }

    private static void hookContainerClass(String className, ClassLoader classLoader,
            boolean primaryContainer) {
        try {
            Class<?> clazz = ModernHookBridge.findClass(className, classLoader);
            ModernHookBridge.hookAfter(clazz, "onAttachedToWindow", param -> {
                if (param.thisObject instanceof ViewGroup) {
                    ViewGroup vg = (ViewGroup) param.thisObject;
                    if (primaryContainer) {
                        capsuleContainerRef = new WeakReference<>(vg);
                    }
                    scheduleSemanticCheck("fluid-attach");
                }
            });
            ModernHookBridge.hookAfter(clazz, "onViewAdded", param -> {
                if (param.thisObject instanceof ViewGroup && primaryContainer) {
                    capsuleContainerRef = new WeakReference<>((ViewGroup) param.thisObject);
                }
                scheduleSemanticCheck("fluid-add");
                LockscreenStackPositionController.requestRefresh("fluid-cloud-add");
            }, View.class);
            ModernHookBridge.hookAfter(clazz, "onViewRemoved", param -> {
                View removed = param.args != null && param.args.length > 0
                        && param.args[0] instanceof View ? (View) param.args[0] : null;
                handleCapsuleViewRemoved(removed);
                LockscreenStackPositionController.requestRefresh("fluid-cloud-remove");
            }, View.class);
            PixelAodLog.i("hooked Fluid Cloud container class=" + className);
        } catch (Throwable t) {
            PixelAodLog.log("skipped Fluid Cloud container hook class=" + className, t);
        }
    }

    private static void hookChannelServerProvider() {
        try {
            ModernHookBridge.hookAfter(ContentProvider.class, "call", param -> {
                if (param.args == null || param.args.length < 4) {
                    return;
                }
                if (!(param.args[1] instanceof String) || !(param.args[3] instanceof Bundle)) {
                    return;
                }
                String method = (String) param.args[1];
                if (!METHOD_CALLBACK.equals(method) && !METHOD_BATCH_CALLBACK.equals(method)) {
                    return;
                }
                String authority = param.args[0] instanceof String ? (String) param.args[0] : "";
                if (!authority.contains(CARD_PROVIDER_AUTHORITY_MARKER)) {
                    return;
                }
                String clientName = param.args[2] instanceof String ? (String) param.args[2] : "";
                handleCardServerCallback(authority, method, clientName, (Bundle) param.args[3]);
            }, String.class, String.class, String.class, Bundle.class);
            PixelAodLog.i("hooked ContentProvider.call for Fluid Cloud card callbacks");
        } catch (Throwable t) {
            PixelAodLog.log("skipped ContentProvider.call hook", t);
        }
    }

    private static void handleCardServerCallback(
            String authority, String method, String clientName, Bundle extras) {
        Context context = appContext;
        if (context == null || !PixelAodSettings.getBoolean(
                context, PixelAodSettings.KEY_AOD_LIVE_UPDATES, false)) {
            return;
        }
        byte[] data = extras.getByteArray(KEY_CALLBACK_DATA);
        if (data == null || data.length == 0) {
            return;
        }
        String firstRawId = "";
        String serviceId = "";
        boolean sawAnyId = false;
        boolean allNotificationCapsules = true;
        if (METHOD_BATCH_CALLBACK.equals(method)) {
            String[] ids = extras.getStringArray(KEY_CALLBACK_ID_LIST);
            if (ids != null) {
                for (String rawId : ids) {
                    if (rawId == null || rawId.isEmpty()) {
                        continue;
                    }
                    sawAnyId = true;
                    if (firstRawId.isEmpty()) {
                        firstRawId = rawId;
                    }
                    String candidate = extractServiceId(rawId);
                    if (!candidate.isEmpty()) {
                        allNotificationCapsules = false;
                        if (serviceId.isEmpty()) {
                            serviceId = candidate;
                        }
                    }
                }
            }
        }
        String singleId = extras.getString(KEY_CALLBACK_ID);
        if (singleId != null && !singleId.isEmpty()) {
            sawAnyId = true;
            if (firstRawId.isEmpty()) {
                firstRawId = singleId;
            }
            String candidate = extractServiceId(singleId);
            if (!candidate.isEmpty()) {
                allNotificationCapsules = false;
                if (serviceId.isEmpty()) {
                    serviceId = candidate;
                }
            }
        }
        String json = extractJsonFromCallbackBytes(data);
        if (CALLBACK_DIAG_LOG_COUNT.getAndIncrement() < MAX_CALLBACK_DIAG_LOGS) {
            String idPreview = firstRawId.length() > 64 ? firstRawId.substring(0, 64) : firstRawId;
            String preview = sanitizeLogPreview(json.isEmpty() ? decodePrintableUtf8(data) : json);
            PixelAodLog.i("fluid callback authority=" + authority
                    + " method=" + method
                    + " client=" + clientName
                    + " id=" + idPreview
                    + " bytes=" + data.length
                    + " jsonLen=" + json.length()
                    + " preview=" + preview);
        }
        if (sawAnyId && allNotificationCapsules) {
            return;
        }
        if (!json.isEmpty()) {
            ingestSeedlingJson(serviceId, json);
        }
    }

    private static void handleCapsuleViewRemoved(View removed) {
        if (removed != null) {
            String removedId = extractServiceId(removed.toString());
            if (removedId.isEmpty() && removed.getTag() != null) {
                removedId = extractServiceId(removed.getTag().toString());
            }
            if (!removedId.isEmpty()) {
                synchronized (LOCK) {
                    Iterator<Map.Entry<String, FluidSlot>> it = ACTIVE_SLOTS.entrySet().iterator();
                    while (it.hasNext()) {
                        FluidSlot slot = it.next().getValue();
                        if (removedId.equals(slot.serviceId)) {
                            it.remove();
                        }
                    }
                }
            }
        }
        scheduleSemanticCheck("fluid-remove");
    }

    static String extractJsonFromCallbackBytes(byte[] rawBytes) {
        if (rawBytes == null || rawBytes.length == 0) {
            return "";
        }
        String utf8 = new String(rawBytes, StandardCharsets.UTF_8);
        String direct = findBestLiveUpdateJson(utf8);
        if (!direct.isEmpty()) {
            return direct;
        }
        int markerIdx = utf8.indexOf(REVERSED_B64_MARKER);
        while (markerIdx >= 0) {
            int start = markerIdx + REVERSED_B64_MARKER.length();
            int end = start;
            while (end < utf8.length()) {
                char ch = utf8.charAt(end);
                if (utf8.startsWith("xxx", end)) {
                    break;
                }
                boolean b64Char = (ch >= 'A' && ch <= 'Z')
                        || (ch >= 'a' && ch <= 'z')
                        || (ch >= '0' && ch <= '9')
                        || ch == '+' || ch == '/' || ch == '=' || ch == '-' || ch == '_';
                if (!b64Char) {
                    break;
                }
                end++;
            }
            if (end > start) {
                String decoded = decodeReversedBase64Payload(utf8.substring(start, end));
                String nested = findBestLiveUpdateJson(decoded);
                if (!nested.isEmpty()) {
                    return nested;
                }
            }
            markerIdx = utf8.indexOf(REVERSED_B64_MARKER, start);
        }
        return "";
    }

    static String decodeReversedBase64Payload(String encoded) {
        if (encoded == null || encoded.isEmpty()) {
            return "";
        }
        StringBuilder reversed = new StringBuilder(encoded.length());
        for (int i = encoded.length() - 1; i >= 0; i--) {
            char ch = encoded.charAt(i);
            if (ch == ' ' || ch == '\n' || ch == '\r' || ch == '\t') {
                continue;
            }
            reversed.append(ch);
        }
        if (reversed.length() < 4) {
            return "";
        }
        String candidate = reversed.toString();
        try {
            return new String(Base64.getDecoder().decode(candidate), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ignored) {
            try {
                return new String(Base64.getUrlDecoder().decode(candidate), StandardCharsets.UTF_8);
            } catch (IllegalArgumentException ignored2) {
                return "";
            }
        }
    }

    private static String findBestLiveUpdateJson(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        String best = "";
        int bestScore = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) != '{') {
                continue;
            }
            int end = findMatchingJsonBrace(text, i);
            if (end <= i) {
                continue;
            }
            String candidate = text.substring(i, end + 1);
            int score = scoreLiveUpdateJson(candidate);
            if (score > bestScore || (score == bestScore && score > 0
                    && (best.isEmpty() || candidate.length() < best.length()))) {
                bestScore = score;
                best = candidate;
            }
        }
        return best;
    }

    private static int findMatchingJsonBrace(String text, int start) {
        int depth = 0;
        boolean inString = false;
        boolean escape = false;
        for (int i = start; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (inString) {
                if (escape) {
                    escape = false;
                } else if (ch == '\\') {
                    escape = true;
                } else if (ch == '"') {
                    inString = false;
                }
                continue;
            }
            if (ch == '"') {
                inString = true;
            } else if (ch == '{') {
                depth++;
            } else if (ch == '}') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    private static int scoreLiveUpdateJson(String json) {
        int score = 0;
        if (json.contains("\"timer_minute\"") || json.contains("\"timer_hour\"")
                || json.contains("\"timer_second\"") || json.contains("\"lc_timer_time\"")) {
            score += 10;
        }
        if (json.contains("\"timer_capsule_play\"") || json.contains("\"timer_operate_checked\"")
                || json.contains("\"timer_status_desc\"") || json.contains("\"timer_runing\"")) {
            score += 8;
        }
        if (json.contains("\"capsule_title\"") || json.contains("\"capsule_text\"")
                || json.contains("\"capsule_content\"") || json.contains("\"capsule_card_str\"")) {
            score += 6;
        }
        if (json.contains("\"subTitle\"") || json.contains("\"subtitle\"")
                || json.contains("\"main_title\"") || json.contains("\"title\"")
                || json.contains("\"status_text\"")) {
            score += 2;
        }
        return score;
    }

    private static String decodePrintableUtf8(byte[] data) {
        String raw = new String(data, StandardCharsets.UTF_8);
        StringBuilder out = new StringBuilder(Math.min(raw.length(), 160));
        for (int i = 0; i < raw.length() && out.length() < 160; i++) {
            char ch = raw.charAt(i);
            if (ch >= 0x20 && ch <= 0x7e) {
                out.append(ch);
            } else if (ch == '\n' || ch == '\r' || ch == '\t') {
                out.append(' ');
            } else if (out.length() == 0 || out.charAt(out.length() - 1) != '.') {
                out.append('.');
            }
        }
        return out.toString();
    }

    private static String sanitizeLogPreview(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String flat = raw.replace('\n', ' ').replace('\r', ' ').replace('\t', ' ').trim();
        return flat.length() > 160 ? flat.substring(0, 160) : flat;
    }

    static void ingestSeedlingJson(String serviceId, String json) {
        ingestSeedlingJsonAt(serviceId, json, System.currentTimeMillis(),
                resolveFallbackLabel(appContext, false), resolvePausedLabel(appContext));
    }

    /**
     * Updates the active Fluid Cloud slot registry and returns the winning signature if and only
     * if the displayed minute-level semantic signature changed (prevents per-second AOD churn).
     */
    static String ingestSeedlingJsonAt(
            String serviceId, String json, long nowMillis, String fallback, String pausedLabel) {
        String normalizedId = normalizeServiceId(serviceId);
        PixelAodLiveUpdatePolicy.LiveUpdateData parsed =
                parseSeedlingJson(json, normalizedId, fallback, pausedLabel, null, nowMillis);
        if (!parsed.hasDisplayableText()) {
            return "";
        }
        long remainingSec = parseTimerTotalSeconds(json);
        boolean isTimer = remainingSec > 0L
                || !extractJsonString(json, "timer_minute").isEmpty()
                || !extractJsonString(json, "lc_timer_time").isEmpty();
        boolean isPaused = pausedLabel != null && !pausedLabel.isEmpty()
                && pausedLabel.equals(parsed.subtitle);
        long estimatedEndMs = (isTimer && !isPaused && remainingSec > 0L)
                ? (nowMillis + remainingSec * 1000L) : 0L;
        String publishedSig;
        boolean changed;
        synchronized (LOCK) {
            pruneStaleSlotsLocked(nowMillis);
            upsertSlotLocked(normalizedId, parsed.title, parsed.subtitle, parsed.shortCriticalText,
                    isPaused, isTimer, estimatedEndMs, nowMillis);
            FluidSlot winner = selectBestSlotLocked();
            publishedSig = winner != null ? winner.signature() : "";
            changed = !publishedSig.equals(lastPublishedSignature);
            if (changed) {
                lastPublishedSignature = publishedSig;
            }
        }
        if (changed && appContext != null) {
            PixelAodLog.log("fluid capsule semantic update sig=" + publishedSig);
            mainHandler().post(() -> ActiveClockRendererController.refreshAll("fluid-json"));
        }
        return changed ? publishedSig : "";
    }

    private static long parseTimerTotalSeconds(String json) {
        String hour = extractJsonString(json, "timer_hour");
        String minute = extractJsonString(json, "timer_minute");
        String second = extractJsonString(json, "timer_second");
        if (!hour.isEmpty() || !minute.isEmpty() || !second.isEmpty()) {
            return safeParseInt(hour) * 3600L + safeParseInt(minute) * 60L + safeParseInt(second);
        }
        String lcTime = extractJsonString(json, "lc_timer_time");
        if (!lcTime.isEmpty()) {
            Matcher hms = COLON_HMS_PATTERN.matcher(lcTime);
            if (hms.matches()) {
                return safeParseInt(hms.group(1)) * 3600L
                        + safeParseInt(hms.group(2)) * 60L
                        + safeParseInt(hms.group(3));
            }
            Matcher ms = COLON_MS_PATTERN.matcher(lcTime);
            if (ms.matches()) {
                return safeParseInt(ms.group(1)) * 60L + safeParseInt(ms.group(2));
            }
        }
        return 0L;
    }

    private static void upsertSlotLocked(String serviceId, String title, String subtitle,
            String chip, boolean paused, boolean isTimer, long estimatedEndMs, long nowMillis) {
        FluidSlot matched = null;
        if (isTimer && !paused && estimatedEndMs > 0L) {
            for (FluidSlot slot : ACTIVE_SLOTS.values()) {
                if (serviceId.equals(slot.serviceId) && slot.isTimer && !slot.paused
                        && slot.estimatedEndMs > 0L
                        && Math.abs(slot.estimatedEndMs - estimatedEndMs) <= SAME_TIMER_END_TOLERANCE_MS) {
                    matched = slot;
                    break;
                }
            }
        } else {
            for (FluidSlot slot : ACTIVE_SLOTS.values()) {
                if (serviceId.equals(slot.serviceId) && slot.isTimer == isTimer
                        && slot.paused == paused && title.equals(slot.title)) {
                    matched = slot;
                    break;
                }
            }
        }
        if (matched != null) {
            matched.title = title;
            matched.subtitle = subtitle;
            matched.chip = chip;
            matched.paused = paused;
            matched.isTimer = isTimer;
            matched.estimatedEndMs = estimatedEndMs;
            matched.updatedAtMs = nowMillis;
            return;
        }
        while (ACTIVE_SLOTS.size() >= MAX_ACTIVE_SLOTS) {
            Iterator<String> it = ACTIVE_SLOTS.keySet().iterator();
            if (it.hasNext()) {
                it.next();
                it.remove();
            } else {
                break;
            }
        }
        String slotKey = serviceId + "#" + (nextSlotSeq++);
        ACTIVE_SLOTS.put(slotKey, new FluidSlot(
                serviceId, title, subtitle, chip, paused, isTimer, estimatedEndMs, nowMillis));
    }

    private static void pruneStaleSlotsLocked(long nowMillis) {
        Iterator<Map.Entry<String, FluidSlot>> it = ACTIVE_SLOTS.entrySet().iterator();
        while (it.hasNext()) {
            FluidSlot slot = it.next().getValue();
            long maxAge = (slot.isTimer && !slot.paused) ? STALE_RUNNING_SLOT_MS : STALE_PAYLOAD_MS;
            if (slot.updatedAtMs <= 0L || nowMillis - slot.updatedAtMs > maxAge) {
                it.remove();
            }
        }
    }

    private static FluidSlot selectBestSlotLocked() {
        FluidSlot best = null;
        for (FluidSlot candidate : ACTIVE_SLOTS.values()) {
            if (best == null) {
                best = candidate;
                continue;
            }
            if (candidate.paused != best.paused) {
                if (!candidate.paused) {
                    best = candidate;
                }
                continue;
            }
            if (candidate.isTimer && best.isTimer && !candidate.paused
                    && candidate.estimatedEndMs > 0L && best.estimatedEndMs > 0L) {
                if (candidate.estimatedEndMs < best.estimatedEndMs) {
                    best = candidate;
                }
                continue;
            }
            if (candidate.updatedAtMs > best.updatedAtMs) {
                best = candidate;
            }
        }
        return best;
    }

    private static Handler mainHandler() {
        synchronized (LOCK) {
            if (mainHandler == null) {
                mainHandler = new Handler(Looper.getMainLooper());
            }
            return mainHandler;
        }
    }

    private static void scheduleSemanticCheck(String source) {
        mainHandler().post(() -> {
            Context context = appContext;
            if (context == null || !PixelAodSettings.getBoolean(
                    context, PixelAodSettings.KEY_AOD_LIVE_UPDATES, false)) {
                return;
            }
            PixelAodLiveUpdatePolicy.LiveUpdateData current = currentLiveUpdate(context);
            String sig = current.hasDisplayableText()
                    ? (current.notificationKey + "|" + current.title + "|"
                    + current.subtitle + "|" + current.shortCriticalText)
                    : "";
            boolean changed;
            synchronized (LOCK) {
                changed = !sig.equals(lastPublishedSignature);
                if (changed) {
                    lastPublishedSignature = sig;
                }
            }
            if (changed) {
                ActiveClockRendererController.refreshAll(source);
            }
        });
    }

    static final float EXPANDED_FLUID_CARD_MAX_TOP_RATIO = 0.72f;

    static boolean isExpandedFluidCloudCardBounds(int topOnScreenPx, int widthPx, int heightPx,
            int screenHeightPx, float density) {
        float safeDensity = density > 0f ? density : 1f;
        int minWidthPx = Math.round(160f * safeDensity);
        int minHeightPx = Math.round(36f * safeDensity);
        if (widthPx < minWidthPx || heightPx < minHeightPx) {
            return false;
        }
        int minTopPx = Math.round(40f * safeDensity);
        int maxTopPx = screenHeightPx > 0
                ? Math.round(screenHeightPx * EXPANDED_FLUID_CARD_MAX_TOP_RATIO)
                : Integer.MAX_VALUE;
        return topOnScreenPx >= minTopPx && topOnScreenPx < maxTopPx;
    }

    static boolean hasVisibleLockscreenFluidCloudCard(View fallbackRoot) {
        ViewGroup container = resolveCapsuleContainer();
        if (container == null && fallbackRoot != null) {
            ViewGroup found = findContainerByClassName(
                    fallbackRoot, NOTIFICATION_CAPSULE_CONTAINER, 0);
            if (found != null) {
                capsuleContainerRef = new WeakReference<>(found);
                container = found;
            }
        }
        if (container == null || !container.isShown() || container.getAlpha() <= 0.05f) {
            return false;
        }
        float density = container.getResources().getDisplayMetrics().density;
        int screenHeight = container.getResources().getDisplayMetrics().heightPixels;
        int[] location = new int[2];
        int childCount = container.getChildCount();
        for (int i = 0; i < childCount; i++) {
            View child = container.getChildAt(i);
            if (child == null || child.getVisibility() != View.VISIBLE
                    || child.getAlpha() <= 0.05f) {
                continue;
            }
            child.getLocationOnScreen(location);
            if (isExpandedFluidCloudCardBounds(
                    location[1], child.getWidth(), child.getHeight(), screenHeight, density)) {
                return true;
            }
        }
        return false;
    }

    private static ViewGroup resolveCapsuleContainer() {
        ViewGroup container = capsuleContainerRef.get();
        if (container != null && container.isAttachedToWindow()) {
            return container;
        }
        ViewGroup root = hostRootRef.get();
        if (root != null && root.isAttachedToWindow()) {
            ViewGroup found = findContainerByClassName(root, NOTIFICATION_CAPSULE_CONTAINER, 0);
            if (found != null) {
                capsuleContainerRef = new WeakReference<>(found);
                return found;
            }
        }
        return null;
    }

    private static ViewGroup findContainerByClassName(View view, String className, int depth) {
        if (view == null || depth > 12) {
            return null;
        }
        if (className.equals(view.getClass().getName()) && view instanceof ViewGroup) {
            return (ViewGroup) view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                ViewGroup found = findContainerByClassName(group.getChildAt(i), className, depth + 1);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static PixelAodLiveUpdatePolicy.LiveUpdateData extractFromCapsuleContainer(
            Context context, ViewGroup container, long nowMillis) {
        int count = container.getChildCount();
        for (int i = 0; i < count; i++) {
            View child = container.getChildAt(i);
            if (child == null) {
                continue;
            }
            String rawId = child.toString();
            String serviceId = extractServiceId(rawId);
            if (serviceId.isEmpty()) {
                Object tag = child.getTag();
                if (tag != null) {
                    serviceId = extractServiceId(tag.toString());
                }
            }
            if (serviceId.isEmpty() || isNotificationCapsuleId(serviceId)) {
                continue;
            }
            ArrayList<String> texts = new ArrayList<>();
            Drawable[] iconHolder = new Drawable[1];
            collectCapsuleContent(child, texts, iconHolder, 0);
            PixelAodLiveUpdatePolicy.LiveUpdateData candidate = parseCapsuleTexts(
                    serviceId, texts, resolveFallbackLabel(context, false),
                    iconHolder[0], nowMillis);
            if (candidate.hasDisplayableText()) {
                return candidate;
            }
            synchronized (LOCK) {
                pruneStaleSlotsLocked(nowMillis);
                FluidSlot winner = selectBestSlotLocked();
                if (winner != null && (!winner.title.isEmpty() || !winner.chip.isEmpty())) {
                    return new PixelAodLiveUpdatePolicy.LiveUpdateData(
                            "fluid:" + serviceId, "",
                            winner.title.isEmpty()
                                    ? resolveFallbackLabel(context, winner.paused)
                                    : winner.title,
                            winner.subtitle, winner.chip,
                            0, 0, false, 0, false,
                            PixelAodLiveUpdatePolicy.PRIORITY_OOS_FLUID_CARRIER,
                            winner.updatedAtMs, iconHolder[0]);
                }
            }
        }
        return PixelAodLiveUpdatePolicy.LiveUpdateData.empty();
    }

    private static void collectCapsuleContent(View view, List<String> texts,
            Drawable[] iconHolder, int depth) {
        if (view == null || depth > MAX_SCAN_DEPTH) {
            return;
        }
        if (view instanceof TextView) {
            CharSequence text = ((TextView) view).getText();
            if (text != null && text.length() > 0) {
                texts.add(text.toString());
            }
        }
        CharSequence cd = view.getContentDescription();
        if (cd != null && cd.length() > 0) {
            texts.add(cd.toString());
        }
        if (iconHolder[0] == null && view instanceof ImageView) {
            Drawable drawable = ((ImageView) view).getDrawable();
            if (drawable != null) {
                iconHolder[0] = drawable;
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                collectCapsuleContent(group.getChildAt(i), texts, iconHolder, depth + 1);
            }
        }
    }

    private static String resolveFallbackLabel(Context context, boolean paused) {
        if (context == null) {
            return paused ? "Timer paused" : "Timer";
        }
        Locale locale = SystemPresentationLocalePolicy.resolveLocale(context);
        boolean zh = locale != null && "zh".equalsIgnoreCase(locale.getLanguage());
        if (paused) {
            return zh ? "计时已暂停" : "Timer paused";
        }
        return zh ? "计时器" : "Timer";
    }

    private static String resolvePausedLabel(Context context) {
        if (context == null) {
            return "Paused";
        }
        Locale locale = SystemPresentationLocalePolicy.resolveLocale(context);
        boolean zh = locale != null && "zh".equalsIgnoreCase(locale.getLanguage());
        return zh ? "已暂停" : "Paused";
    }

    private static String extractJsonString(String json, String key) {
        String token = '"' + key + '"';
        int keyIndex = json.indexOf(token);
        if (keyIndex < 0) {
            return "";
        }
        int colon = json.indexOf(':', keyIndex + token.length());
        if (colon < 0) {
            return "";
        }
        int i = colon + 1;
        while (i < json.length() && Character.isWhitespace(json.charAt(i))) {
            i++;
        }
        if (i >= json.length() || json.charAt(i) != '"') {
            return "";
        }
        i++;
        StringBuilder out = new StringBuilder();
        while (i < json.length()) {
            char ch = json.charAt(i);
            if (ch == '\\' && i + 1 < json.length()) {
                out.append(json.charAt(i + 1));
                i += 2;
                continue;
            }
            if (ch == '"') {
                break;
            }
            out.append(ch);
            i++;
        }
        String value = out.toString().trim();
        return value.startsWith("$r(") ? "" : value;
    }

    private static boolean extractJsonBoolean(String json, String key, boolean fallback) {
        String token = '"' + key + '"';
        int keyIndex = json.indexOf(token);
        if (keyIndex < 0) {
            return fallback;
        }
        int colon = json.indexOf(':', keyIndex + token.length());
        if (colon < 0) {
            return fallback;
        }
        int i = colon + 1;
        while (i < json.length() && Character.isWhitespace(json.charAt(i))) {
            i++;
        }
        if (json.startsWith("true", i)) {
            return true;
        }
        if (json.startsWith("false", i)) {
            return false;
        }
        return fallback;
    }

    private static String firstNonEmpty(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) {
                return value.trim();
            }
        }
        return "";
    }

    private static int safeParseInt(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return 0;
        }
        try {
            return Math.max(0, Integer.parseInt(raw.trim()));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }
}
