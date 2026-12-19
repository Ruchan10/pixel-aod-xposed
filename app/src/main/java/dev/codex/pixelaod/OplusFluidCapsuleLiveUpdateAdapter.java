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
import java.util.List;
import java.util.Locale;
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
    private static final int MAX_SCAN_DEPTH = 10;

    private static final AtomicBoolean INSTALLED = new AtomicBoolean(false);
    private static final AtomicInteger CALLBACK_DIAG_LOG_COUNT = new AtomicInteger(0);
    private static Handler mainHandler;
    private static final Object LOCK = new Object();

    private static WeakReference<ViewGroup> capsuleContainerRef = new WeakReference<>(null);
    private static WeakReference<ViewGroup> hostRootRef = new WeakReference<>(null);
    private static Context appContext;

    private static String lastSeedlingServiceId = "";
    private static String lastSeedlingTitle = "";
    private static String lastSeedlingSubtitle = "";
    private static String lastSeedlingChip = "";
    private static boolean lastSeedlingPaused;
    private static long lastSeedlingUpdatedAtMs;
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
            lastSeedlingServiceId = "";
            lastSeedlingTitle = "";
            lastSeedlingSubtitle = "";
            lastSeedlingChip = "";
            lastSeedlingPaused = false;
            lastSeedlingUpdatedAtMs = 0L;
            lastPublishedSignature = "";
        }
    }

    static PixelAodLiveUpdatePolicy.LiveUpdateData currentLiveUpdate(Context context) {
        Context effective = context != null ? context : appContext;
        if (effective == null) {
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
        synchronized (LOCK) {
            if (!lastSeedlingTitle.isEmpty() || !lastSeedlingChip.isEmpty()) {
                long age = now - lastSeedlingUpdatedAtMs;
                if (lastSeedlingUpdatedAtMs > 0L && age <= STALE_PAYLOAD_MS) {
                    String title = lastSeedlingTitle.isEmpty()
                            ? resolveFallbackLabel(effective, lastSeedlingPaused)
                            : lastSeedlingTitle;
                    String key = "fluid:" + (lastSeedlingServiceId.isEmpty()
                            ? "active" : lastSeedlingServiceId);
                    return new PixelAodLiveUpdatePolicy.LiveUpdateData(
                            key, "", title, lastSeedlingSubtitle, lastSeedlingChip,
                            0, 0, false, 0, false,
                            PixelAodLiveUpdatePolicy.PRIORITY_OOS_FLUID_CARRIER,
                            lastSeedlingUpdatedAtMs, null);
                }
            }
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
            return isNotificationCapsuleId(id) ? "" : (id != null ? id.trim() : "");
        }
        int cut = raw.length();
        char[] delimiters = new char[]{'|', '&', '#', ','};
        for (char delim : delimiters) {
            int idx = raw.indexOf(delim);
            if (idx > 0 && idx < cut) {
                cut = idx;
            }
        }
        String head = raw.substring(0, cut).trim();
        if (head.isEmpty() || isNotificationCapsuleId(head)) {
            return "";
        }
        return head;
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
            String hour = extractJsonString(json, "timer_hour");
            String minute = extractJsonString(json, "timer_minute");
            String second = extractJsonString(json, "timer_second");
            String chip = "";
            boolean hasTimerFields = !hour.isEmpty() || !minute.isEmpty() || !second.isEmpty();
            if (hasTimerFields) {
                long totalSeconds = safeParseInt(hour) * 3600L
                        + safeParseInt(minute) * 60L
                        + safeParseInt(second);
                chip = formatMinuteDuration(totalSeconds);
            }
            boolean playing = extractJsonBoolean(json, "timer_capsule_play", true)
                    && extractJsonBoolean(json, "timer_operate_checked", true);
            String title = firstNonEmpty(
                    extractJsonString(json, "title"),
                    extractJsonString(json, "capsule_title"),
                    extractJsonString(json, "main_title"),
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
            String key = "fluid:" + (serviceId == null || serviceId.isEmpty() ? "card" : serviceId);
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
            }, View.class);
            ModernHookBridge.hookAfter(clazz, "onViewRemoved", param -> {
                View removed = param.args != null && param.args.length > 0
                        && param.args[0] instanceof View ? (View) param.args[0] : null;
                handleCapsuleViewRemoved(removed);
            }, View.class);
            PixelAodLog.i("hooked Fluid Cloud container class=" + className);
        } catch (Throwable t) {
            PixelAodLog.log("skipped Fluid Cloud container hook class=" + className, t);
        }
    }

    private static void hookChannelServerProvider() {
        try {
            ModernHookBridge.hookAfter(ContentProvider.class, "_call_", param -> {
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
                String authority = param.args[0] instanceof String ? (String) param.args[0] : "__";
                if (!authority.contains(CARD_PROVIDER_AUTHORITY_MARKER)) {
                    return;
                }
                String clientName = param.args[2] instanceof String ? (String) param.args[2] : "__";
                handleCardServerCallback(authority, method, clientName, (Bundle) param.args[3]);
            }, String.class, String.class, String.class, Bundle.class);
            PixelAodLog.i("_hooked ContentProvider.call for Fluid Cloud card callbacks_");
        } catch (Throwable t) {
            PixelAodLog.log("_skipped ContentProvider.call hook_", t);
        }
    }

    private static void handleCardServerCallback(
            String authority, String method, String clientName, Bundle extras) {
        byte[] data = extras.getByteArray(KEY_CALLBACK_DATA);
        if (data == null || data.length == 0) {
            return;
        }
        String firstRawId = "__";
        String serviceId = "__";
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
            PixelAodLog.i("_fluid callback authority=_" + authority
                    + " method=_"_ + method
                    + " client=_"_ + clientName
                    + " id=_"_ + idPreview
                    + " bytes=_"_ + data.length
                    + " jsonLen=_"_ + json.length()
                    + " preview=_"_ + preview);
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
                    if (removedId.equals(lastSeedlingServiceId)) {
                        lastSeedlingServiceId = "__";
                        lastSeedlingTitle = "__";
                        lastSeedlingSubtitle = "__";
                        lastSeedlingChip = "__";
                        lastSeedlingPaused = false;
                        lastSeedlingUpdatedAtMs = 0L;
                    }
                }
            }
        }
        scheduleSemanticCheck("_fluid-remove_");
    }

    static String extractJsonFromCallbackBytes(byte[] rawBytes) {
        if (rawBytes == null || rawBytes.length == 0) {
            return "__";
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
                if (utf8.startsWith("_xxx_", end)) {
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
        return "__";
    }

    static String decodeReversedBase64Payload(String encoded) {
        if (encoded == null || encoded.isEmpty()) {
            return "__";
        }
        StringBuilder reversed = new StringBuilder(encoded.length());
        for (int i = encoded.length() - 1; i >= 0; i--) {
            char ch = encoded.charAt(i);
            if (ch == ' ' || ch == '_\_n' || ch == '_\_r' || ch == '_\_t') {
                continue;
            }
            reversed.append(ch);
        }
        if (reversed.length() < 4) {
            return "__";
        }
        String candidate = reversed.toString();
        try {
            return new String(Base64.getDecoder().decode(candidate), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ignored) {
            try {
                return new String(Base64.getUrlDecoder().decode(candidate), StandardCharsets.UTF_8);
            } catch (IllegalArgumentException ignored2) {
                return "__";
            }
        }
    }

    private static String findBestLiveUpdateJson(String text) {
        if (text == null || text.isEmpty()) {
            return "__";
        }
        String best = "__";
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
                } else if (ch == '\__\') {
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
        if (json.contains("__\__"_timer_minute_\__"__") || json.contains("__\__"_timer_hour_\__"__")
                || json.contains("__\__"_timer_second_\__"__")) {
            score += 10;
        }
        if (json.contains("__\__"_timer_capsule_play_\__"__") || json.contains("__\__"_timer_operate_checked_\__"__")
                || json.contains("__\__"_timer_status_desc_\__"__")) {
            score += 8;
        }
        if (json.contains("__\__"_capsule_title_\__"__") || json.contains("__\__"_capsule_text_\__"__")
                || json.contains("__\__"_capsule_content_\__"__") || json.contains("__\__"_capsule_card_str_\__"__")) {
            score += 6;
        }
        if (json.contains("__\__"_subTitle_\__"__") || json.contains("__\__"_subtitle_\__"__")
                || json.contains("__\__"_main_title_\__"__") || json.contains("__\__"_title_\__"__")
                || json.contains("__\__"_status_text_\__"__")) {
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
            } else if (ch == '_\_n' || ch == '_\_r' || ch == '_\_t') {
                out.append(' ');
            } else if (out.length() == 0 || out.charAt(out.length() - 1) != '.') {
                out.append('.');
            }
        }
        return out.toString();
    }

    private static String sanitizeLogPreview(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "__";
        }
        String flat = raw.replace('_\_n', ' ').replace('_\_r', ' ').replace('_\_t', ' ').trim();
        return flat.length() > 160 ? flat.substring(0, 160) : flat;
    }

    static void ingestSeedlingJson(String serviceId, String json) {
        Context context = appContext;
        String fallback = resolveFallbackLabel(context, false);
        String paused = resolvePausedLabel(context);
        PixelAodLiveUpdatePolicy.LiveUpdateData parsed =
                parseSeedlingJson(json, serviceId, fallback, paused, null,
                        System.currentTimeMillis());
        if (!parsed.hasDisplayableText()) {
            return;
        }
        String sig = parsed.notificationKey + "|" + parsed.title + "|"
                + parsed.subtitle + "|" + parsed.shortCriticalText;
        boolean changed;
        synchronized (LOCK) {
            lastSeedlingServiceId = serviceId != null ? serviceId : "";
            lastSeedlingTitle = parsed.title;
            lastSeedlingSubtitle = parsed.subtitle;
            lastSeedlingChip = parsed.shortCriticalText;
            lastSeedlingPaused = paused != null && !paused.isEmpty() && paused.equals(parsed.subtitle);
            lastSeedlingUpdatedAtMs = System.currentTimeMillis();
            changed = !sig.equals(lastPublishedSignature);
            if (changed) {
                lastPublishedSignature = sig;
            }
        }
        if (changed) {
            PixelAodLog.log("fluid capsule semantic update sig=" + sig);
            mainHandler().post(() -> ActiveClockRendererController.refreshAll("fluid-json"));
        }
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
            if (context == null) {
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
                if (lastSeedlingUpdatedAtMs > 0L
                        && nowMillis - lastSeedlingUpdatedAtMs <= STALE_PAYLOAD_MS
                        && (!lastSeedlingTitle.isEmpty() || !lastSeedlingChip.isEmpty())) {
                    return new PixelAodLiveUpdatePolicy.LiveUpdateData(
                            "fluid:" + serviceId, "",
                            lastSeedlingTitle.isEmpty()
                                    ? resolveFallbackLabel(context, lastSeedlingPaused)
                                    : lastSeedlingTitle,
                            lastSeedlingSubtitle, lastSeedlingChip,
                            0, 0, false, 0, false,
                            PixelAodLiveUpdatePolicy.PRIORITY_OOS_FLUID_CARRIER,
                            lastSeedlingUpdatedAtMs, iconHolder[0]);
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
