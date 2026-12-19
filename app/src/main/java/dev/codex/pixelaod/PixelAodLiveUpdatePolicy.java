package dev.codex.pixelaod;

import android.app.Notification;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Parcelable;
import android.os.SystemClock;
import android.service.notification.StatusBarNotification;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Locale;

/**
 * Pure classification, priority selection, and Android 16/17 Promoted Notification (Live Update)
 * extraction policy for AOD.
 *
 * <p>Supports Android 16/17 {@code FLAG_PROMOTED_ONGOING}, {@code shortCriticalText}, and
 * {@code Notification.ProgressStyle} alongside live ongoing activities (navigation, calls,
 * timers/recordings, and ColorOS Fluid Cloud carriers) while excluding media and flashlight
 * (which own dedicated surfaces).</p>
 */
final class PixelAodLiveUpdatePolicy {
    static final int FLAG_PROMOTED_ONGOING = resolvePromotedOngoingFlag();
    static final String EXTRA_REQUEST_PROMOTED_ONGOING = "android.requestPromotedOngoing";
    static final String EXTRA_SHORT_CRITICAL_TEXT = "android.shortCriticalText";
    static final String EXTRA_PROGRESS_SEGMENTS = "android.progressSegments";
    static final String EXTRA_CHRONOMETER_BASE = "android.chronometerBase";
    static final String EXTRA_CHRONOMETER_COUNT_DOWN = "android.chronometerCountDown";
    static final String EXTRA_OPLUS_LIVE_ALERT_CAPSULE = "oplus.livealert.capsule";
    static final String PROGRESS_STYLE_SUFFIX = "Notification$ProgressStyle";

    static final int PRIORITY_NONE = 0;
    static final int PRIORITY_OOS_FLUID_CARRIER = 240;
    static final int PRIORITY_LIVE_TIMER_OR_RECORDING = 280;
    static final int PRIORITY_LIVE_CALL = 320;
    static final int PRIORITY_LIVE_NAVIGATION = 340;
    static final int PRIORITY_PROMOTED_GENERIC = 420;
    static final int PRIORITY_PROMOTED_PROGRESS = 500;

    private static final String CATEGORY_STOPWATCH = "stopwatch";
    private static final int MAX_TITLE_LENGTH = 44;
    private static final int MAX_SUBTITLE_LENGTH = 56;
    private static final int MAX_CHIP_LENGTH = 16;

    static final class LiveUpdateData {
        private static final LiveUpdateData EMPTY = new LiveUpdateData(
                "", "", "", "", "", 0, 0, false, 0, false, PRIORITY_NONE, 0L, null);

        final String notificationKey;
        final String packageName;
        final String title;
        final String subtitle;
        final String shortCriticalText;
        final int progress;
        final int progressMax;
        final boolean progressIndeterminate;
        final int accentColor;
        final boolean promoted;
        final int priority;
        final long postTime;
        final Drawable icon;

        LiveUpdateData(String notificationKey, String packageName, String title, String subtitle,
                String shortCriticalText, int progress, int progressMax,
                boolean progressIndeterminate, int accentColor, boolean promoted,
                int priority, long postTime, Drawable icon) {
            this.notificationKey = notificationKey != null ? notificationKey : "";
            this.packageName = packageName != null ? packageName : "";
            this.title = title != null ? title : "";
            this.subtitle = subtitle != null ? subtitle : "";
            this.shortCriticalText = shortCriticalText != null ? shortCriticalText : "";
            this.progress = Math.max(0, progress);
            this.progressMax = Math.max(0, progressMax);
            this.progressIndeterminate = progressIndeterminate;
            this.accentColor = accentColor;
            this.promoted = promoted;
            this.priority = Math.max(0, priority);
            this.postTime = Math.max(0L, postTime);
            this.icon = icon;
        }

        static LiveUpdateData empty() {
            return EMPTY;
        }

        boolean hasDisplayableText() {
            return priority > PRIORITY_NONE && (!title.isEmpty() || !shortCriticalText.isEmpty());
        }

        boolean hasDeterminateProgress() {
            return !progressIndeterminate && progressMax > 0;
        }
    }

    private PixelAodLiveUpdatePolicy() {
    }

    static boolean isPromotedSignal(int flags, String shortCriticalText,
            String templateClass, boolean hasProgressSegments) {
        return isPromotedSignal(flags, false, shortCriticalText, templateClass, hasProgressSegments);
    }

    static boolean isPromotedSignal(int flags, boolean requestPromotedOngoing,
            String shortCriticalText, String templateClass, boolean hasProgressSegments) {
        if ((flags & FLAG_PROMOTED_ONGOING) != 0 || requestPromotedOngoing) {
            return true;
        }
        if (shortCriticalText != null && !shortCriticalText.trim().isEmpty()) {
            return true;
        }
        if (hasProgressSegments) {
            return true;
        }
        return templateClass != null && templateClass.endsWith(PROGRESS_STYLE_SUFFIX);
    }

    static int classifyPriority(boolean promoted, boolean hasDeterminateProgress,
            String category, boolean oosLiveCarrier, boolean hasChronometer,
            boolean navigationSignal, boolean callSignal, boolean timerOrRecordingSignal) {
        if (promoted) {
            return hasDeterminateProgress ? PRIORITY_PROMOTED_PROGRESS : PRIORITY_PROMOTED_GENERIC;
        }
        if (navigationSignal || Notification.CATEGORY_NAVIGATION.equals(category)) {
            return PRIORITY_LIVE_NAVIGATION;
        }
        if (callSignal || Notification.CATEGORY_CALL.equals(category)) {
            return PRIORITY_LIVE_CALL;
        }
        if (timerOrRecordingSignal || CATEGORY_STOPWATCH.equals(category) || hasChronometer) {
            return PRIORITY_LIVE_TIMER_OR_RECORDING;
        }
        if (oosLiveCarrier) {
            return PRIORITY_OOS_FLUID_CARRIER;
        }
        return PRIORITY_NONE;
    }

    static LiveUpdateData selectBest(List<LiveUpdateData> candidates, boolean enabled) {
        if (!enabled || candidates == null || candidates.isEmpty()) {
            return LiveUpdateData.empty();
        }
        LiveUpdateData best = null;
        for (LiveUpdateData candidate : candidates) {
            if (candidate == null || !candidate.hasDisplayableText()) {
                continue;
            }
            if (best == null
                    || candidate.priority > best.priority
                    || (candidate.priority == best.priority && candidate.postTime > best.postTime)) {
                best = candidate;
            }
        }
        return best != null ? best : LiveUpdateData.empty();
    }

    static float progressFraction(LiveUpdateData data) {
        if (data == null || !data.hasDeterminateProgress()) {
            return -1f;
        }
        float ratio = (float) data.progress / (float) data.progressMax;
        if (ratio < 0f) {
            return 0f;
        }
        return Math.min(1f, ratio);
    }

    static boolean sameSemanticData(LiveUpdateData a, LiveUpdateData b) {
        LiveUpdateData left = a != null ? a : LiveUpdateData.empty();
        LiveUpdateData right = b != null ? b : LiveUpdateData.empty();
        if (left == right) {
            return true;
        }
        return left.priority == right.priority
                && left.promoted == right.promoted
                && left.progress == right.progress
                && left.progressMax == right.progressMax
                && left.progressIndeterminate == right.progressIndeterminate
                && left.accentColor == right.accentColor
                && left.notificationKey.equals(right.notificationKey)
                && left.packageName.equals(right.packageName)
                && left.title.equals(right.title)
                && left.subtitle.equals(right.subtitle)
                && left.shortCriticalText.equals(right.shortCriticalText)
                && (left.icon != null) == (right.icon != null);
    }

    static String normalizeText(CharSequence raw, int maxLen) {
        if (raw == null || maxLen <= 0) {
            return "";
        }
        String collapsed = raw.toString().replaceAll("\\s+", " ").trim();
        if (collapsed.isEmpty()) {
            return "";
        }
        if (collapsed.length() <= maxLen) {
            return collapsed;
        }
        if (maxLen <= 1) {
            return collapsed.substring(0, 1);
        }
        return collapsed.substring(0, maxLen - 1).trim() + "\u2026";
    }

    static LiveUpdateData extractFromNotification(Context context, StatusBarNotification sbn,
            boolean sensitiveHidden) {
        if (sbn == null || sbn.getNotification() == null) {
            return null;
        }
        if (AodNotificationPipeline.isMediaIconCandidate(sbn)
                || AodNotificationPipeline.isOosFlashlightLiveAlert(sbn)) {
            return null;
        }
        Notification notification = sbn.getNotification();
        int flags = notification.flags;
        Bundle extras = notification.extras;
        String templateClass = extras != null ? extras.getString(Notification.EXTRA_TEMPLATE) : null;
        String shortCriticalText = extractShortCriticalText(notification, extras);
        int progress = extras != null ? extras.getInt(Notification.EXTRA_PROGRESS, 0) : 0;
        int progressMax = extras != null ? extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0) : 0;
        boolean progressIndeterminate = extras != null
                && extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false);
        int segmentsTotal = extractProgressSegmentsTotal(extras);
        boolean hasProgressSegments = segmentsTotal > 0;
        if (progressMax <= 0 && segmentsTotal > 0) {
            progressMax = segmentsTotal;
            progressIndeterminate = false;
        }
        boolean requestPromotedOngoing = extras != null
                && extras.getBoolean(EXTRA_REQUEST_PROMOTED_ONGOING, false);
        boolean promoted = isPromotedSignal(flags, requestPromotedOngoing, shortCriticalText,
                templateClass, hasProgressSegments);
        boolean eligibleFlags = isEligibleLiveActivityFlags(sbn.isOngoing(), flags);
        if (!promoted && !eligibleFlags) {
            return null;
        }
        if (notification.visibility == Notification.VISIBILITY_SECRET) {
            return null;
        }
        boolean oosLiveCarrier = AodNotificationPipeline.isOosLiveAlertCarrier(sbn);
        boolean hasChronometer = extras != null
                && extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false);
        String pkg = sbn.getPackageName() != null ? sbn.getPackageName() : "";
        String pkgLower = pkg.toLowerCase(Locale.US);
        String channelId = notification.getChannelId();
        boolean navigationSignal = Notification.CATEGORY_NAVIGATION.equals(notification.category)
                || pkgLower.contains("maps")
                || pkgLower.contains("autonavi")
                || pkgLower.contains("baidumap")
                || pkgLower.contains("tencent.map");
        boolean callSignal = Notification.CATEGORY_CALL.equals(notification.category);
        boolean timerOrRecordingSignal = AodNotificationPipeline.isOosDeskClockLiveAlert(sbn)
                || AodNotificationPipeline.isOosScreenRecorderLiveAlert(sbn)
                || CATEGORY_STOPWATCH.equals(notification.category)
                || isTimerOrStopwatchChannel(channelId)
                || pkgLower.contains("soundrecorder")
                || pkgLower.contains("recorder");
        boolean hasDeterminateProgress = !progressIndeterminate && progressMax > 0;
        int priority = classifyPriority(promoted, hasDeterminateProgress, notification.category,
                oosLiveCarrier, hasChronometer, navigationSignal, callSignal,
                timerOrRecordingSignal);
        if (priority <= PRIORITY_NONE) {
            return null;
        }

        Notification textSource = notification;
        boolean redacted = false;
        if (sensitiveHidden && notification.visibility == Notification.VISIBILITY_PRIVATE) {
            if (notification.publicVersion != null) {
                textSource = notification.publicVersion;
            } else {
                redacted = true;
            }
        }

        String title;
        String subtitle;
        String chip;
        if (redacted) {
            title = resolveAppLabel(context, pkg);
            subtitle = "";
            chip = "";
            progress = 0;
            progressMax = 0;
            progressIndeterminate = false;
        } else {
            Bundle textExtras = textSource.extras;
            CharSequence rawTitle = textExtras != null
                    ? textExtras.getCharSequence(Notification.EXTRA_TITLE) : null;
            CharSequence rawText = textExtras != null
                    ? textExtras.getCharSequence(Notification.EXTRA_TEXT) : null;
            CharSequence rawSub = textExtras != null
                    ? textExtras.getCharSequence(Notification.EXTRA_SUB_TEXT) : null;
            title = normalizeText(rawTitle, MAX_TITLE_LENGTH);
            subtitle = normalizeText(rawText, MAX_SUBTITLE_LENGTH);
            if (subtitle.isEmpty()) {
                subtitle = normalizeText(rawSub, MAX_SUBTITLE_LENGTH);
            }
            chip = normalizeText(shortCriticalText, MAX_CHIP_LENGTH);
            if (chip.isEmpty() && hasChronometer) {
                boolean countDown = extras != null
                        && extras.getBoolean(EXTRA_CHRONOMETER_COUNT_DOWN, false);
                long baseElapsed = extras != null ? extras.getLong(EXTRA_CHRONOMETER_BASE, 0L) : 0L;
                chip = resolveChronometerChip(true, countDown, notification.when, baseElapsed,
                        System.currentTimeMillis(), SystemClock.elapsedRealtime());
            }
            if (chip.isEmpty() && extras != null) {
                chip = extractOplusCapsuleChip(extras.getString(EXTRA_OPLUS_LIVE_ALERT_CAPSULE),
                        System.currentTimeMillis());
            }
            if (title.isEmpty()) {
                title = !subtitle.isEmpty() ? subtitle : resolveAppLabel(context, pkg);
                if (title.equals(subtitle)) {
                    subtitle = "";
                }
            }
        }

        Drawable icon = context != null
                ? PixelAodClockView.loadSmallIconDrawable(context, sbn) : null;
        String key = sbn.getKey() != null ? sbn.getKey() : (pkg + ":" + sbn.getId());
        LiveUpdateData data = new LiveUpdateData(
                key, pkg, title, subtitle, chip,
                progress, progressMax, progressIndeterminate,
                notification.color, promoted, priority, sbn.getPostTime(), icon);
        return data.hasDisplayableText() ? data : null;
    }

    static boolean isEligibleLiveActivityFlags(boolean isOngoing, int flags) {
        return isOngoing
                || (flags & Notification.FLAG_ONGOING_EVENT) != 0
                || (flags & Notification.FLAG_FOREGROUND_SERVICE) != 0
                || (flags & Notification.FLAG_NO_CLEAR) != 0;
    }

    static boolean isTimerOrStopwatchChannel(String channelId) {
        if (channelId == null || channelId.isEmpty()) {
            return false;
        }
        String lower = channelId.toLowerCase(Locale.US);
        return lower.contains("timer")
                || lower.contains("stopwatch")
                || lower.contains("countdown")
                || lower.contains("chronometer")
                || lower.contains("record");
    }

    static String resolveChronometerChip(boolean hasChronometer, boolean countDown,
            long whenWallMillis, long baseElapsedMillis,
            long nowWallMillis, long nowElapsedMillis) {
        if (!hasChronometer) {
            return "";
        }
        if (countDown) {
            if (whenWallMillis > 0L) {
                String wallChip = formatCountdownChip(whenWallMillis - nowWallMillis);
                if (!wallChip.isEmpty()) {
                    return wallChip;
                }
            }
            if (baseElapsedMillis > 0L) {
                return formatCountdownChip(baseElapsedMillis - nowElapsedMillis);
            }
            return "";
        }
        if (whenWallMillis > 0L && nowWallMillis >= whenWallMillis) {
            return formatElapsedChip(nowWallMillis - whenWallMillis);
        }
        if (baseElapsedMillis > 0L && nowElapsedMillis >= baseElapsedMillis) {
            return formatElapsedChip(nowElapsedMillis - baseElapsedMillis);
        }
        return "";
    }

    static String formatCountdownChip(long remainingMillis) {
        if (remainingMillis <= 0L) {
            return "";
        }
        if (remainingMillis < 60000L) {
            return "<1m";
        }
        long totalMinutes = (remainingMillis + 59999L) / 60000L;
        return formatMinutesChip(totalMinutes);
    }

    static String formatElapsedChip(long elapsedMillis) {
        if (elapsedMillis < 0L) {
            return "";
        }
        if (elapsedMillis < 60000L) {
            return "<1m";
        }
        long totalMinutes = elapsedMillis / 60000L;
        return formatMinutesChip(totalMinutes);
    }

    private static String formatMinutesChip(long totalMinutes) {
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

    static String extractOplusCapsuleChip(String capsuleJson, long nowWallMillis) {
        if (capsuleJson == null || capsuleJson.isEmpty()) {
            return "";
        }
        long whenMillis = extractJsonLong(capsuleJson, "when");
        if (whenMillis > 0L) {
            boolean countDown = extractJsonBoolean(capsuleJson, "countDown");
            return resolveChronometerChip(true, countDown, whenMillis, 0L, nowWallMillis, 0L);
        }
        return "";
    }

    private static boolean extractJsonBoolean(String json, String key) {
        String token = '"' + key + '"';
        int keyIndex = json.indexOf(token);
        if (keyIndex < 0) {
            return false;
        }
        int colon = json.indexOf(':', keyIndex + token.length());
        if (colon < 0) {
            return false;
        }
        int i = colon + 1;
        while (i < json.length() && json.charAt(i) == ' ') {
            i++;
        }
        return json.startsWith("true", i);
    }

    private static long extractJsonLong(String json, String key) {
        String token = '"' + key + '"';
        int keyIndex = json.indexOf(token);
        if (keyIndex < 0) {
            return 0L;
        }
        int colon = json.indexOf(':', keyIndex + token.length());
        if (colon < 0) {
            return 0L;
        }
        int i = colon + 1;
        while (i < json.length() && (json.charAt(i) == ' ' || json.charAt(i) == '"')) {
            i++;
        }
        int start = i;
        while (i < json.length() && json.charAt(i) >= '0' && json.charAt(i) <= '9') {
            i++;
        }
        if (i <= start) {
            return 0L;
        }
        try {
            return Long.parseLong(json.substring(start, i));
        } catch (NumberFormatException ignored) {
            return 0L;
        }
    }

    static String contentSignatureForCandidate(StatusBarNotification sbn) {
        if (sbn == null || sbn.getNotification() == null) {
            return "";
        }
        if (AodNotificationPipeline.isMediaIconCandidate(sbn)
                || AodNotificationPipeline.isOosFlashlightLiveAlert(sbn)) {
            return "";
        }
        Notification notification = sbn.getNotification();
        Bundle extras = notification.extras;
        boolean requestPromoted = extras != null
                && extras.getBoolean(EXTRA_REQUEST_PROMOTED_ONGOING, false);
        boolean promoted = (notification.flags & FLAG_PROMOTED_ONGOING) != 0 || requestPromoted;
        if (!promoted && !isEligibleLiveActivityFlags(sbn.isOngoing(), notification.flags)) {
            return "";
        }
        String title = extras != null
                ? normalizeText(extras.getCharSequence(Notification.EXTRA_TITLE), MAX_TITLE_LENGTH)
                : "";
        String text = extras != null
                ? normalizeText(extras.getCharSequence(Notification.EXTRA_TEXT), MAX_SUBTITLE_LENGTH)
                : "";
        String chip = extractShortCriticalText(notification, extras);
        int progress = extras != null ? extras.getInt(Notification.EXTRA_PROGRESS, 0) : 0;
        int progressMax = extras != null ? extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0) : 0;
        return sbn.getKey()
                + ':' + notification.when
                + ':' + progress + '/' + progressMax
                + ':' + title + '|' + text + '|' + chip;
    }

    private static int resolvePromotedOngoingFlag() {
        try {
            return Notification.class.getField("FLAG_PROMOTED_ONGOING").getInt(null);
        } catch (Throwable ignored) {
            return 0x00010000;
        }
    }

    private static String extractShortCriticalText(Notification notification, Bundle extras) {
        try {
            Method getter = Notification.class.getMethod("getShortCriticalText");
            Object result = getter.invoke(notification);
            if (result instanceof CharSequence) {
                String normalized = normalizeText((CharSequence) result, MAX_CHIP_LENGTH);
                if (!normalized.isEmpty()) {
                    return normalized;
                }
            }
        } catch (Throwable ignored) {
        }
        if (extras != null) {
            CharSequence extra = extras.getCharSequence(EXTRA_SHORT_CRITICAL_TEXT);
            if (extra != null) {
                return normalizeText(extra, MAX_CHIP_LENGTH);
            }
        }
        return "";
    }

    private static int extractProgressSegmentsTotal(Bundle extras) {
        if (extras == null) {
            return 0;
        }
        try {
            Parcelable[] array = extras.getParcelableArray(EXTRA_PROGRESS_SEGMENTS);
            if (array == null || array.length == 0) {
                return 0;
            }
            int total = 0;
            for (Parcelable item : array) {
                if (item == null) {
                    continue;
                }
                if (item instanceof Bundle) {
                    total += Math.max(0, ((Bundle) item).getInt("length", 0));
                    continue;
                }
                try {
                    Method getLength = item.getClass().getMethod("getLength");
                    Object len = getLength.invoke(item);
                    if (len instanceof Integer) {
                        total += Math.max(0, (Integer) len);
                    }
                } catch (Throwable ignored) {
                }
            }
            return total;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static String resolveAppLabel(Context context, String packageName) {
        if (context == null || packageName == null || packageName.isEmpty()) {
            return "";
        }
        try {
            PackageManager pm = context.getPackageManager();
            ApplicationInfo info = pm.getApplicationInfo(packageName, 0);
            CharSequence label = pm.getApplicationLabel(info);
            return normalizeText(label, MAX_TITLE_LENGTH);
        } catch (Throwable ignored) {
            return "";
        }
    }
}
