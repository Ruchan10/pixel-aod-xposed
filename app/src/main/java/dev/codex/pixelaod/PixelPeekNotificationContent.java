package dev.codex.pixelaod;

import android.graphics.drawable.Drawable;
import android.text.Layout;

import java.util.Locale;

/** Privacy-processed notification content derived from the active system notification state. */
final class PixelPeekNotificationContent {
    final String notificationKey;
    final String packageName;
    final CharSequence appName;
    final CharSequence title;
    final CharSequence message;
    final Drawable appIcon;
    final Drawable badgeIcon;
    final PixelPeekIconClassifier.Classification appIconClassification;
    final PixelPeekIconClassifier.Classification badgeIconClassification;
    final long postTimeMillis;
    final boolean alerting;
    final int accentColor;

    PixelPeekNotificationContent(String notificationKey, String packageName, CharSequence appName,
            CharSequence title, CharSequence message, Drawable appIcon) {
        this(notificationKey, packageName, appName, title, message, appIcon, null, 0L, false, 0);
    }

    PixelPeekNotificationContent(String notificationKey, String packageName, CharSequence appName,
            CharSequence title, CharSequence message, Drawable appIcon, Drawable badgeIcon,
            long postTimeMillis, boolean alerting, int accentColor) {
        this(notificationKey, packageName, appName, title, message, appIcon, badgeIcon,
                null, null, postTimeMillis, alerting, accentColor);
    }

    PixelPeekNotificationContent(String notificationKey, String packageName, CharSequence appName,
            CharSequence title, CharSequence message, Drawable appIcon, Drawable badgeIcon,
            PixelPeekIconClassifier.Classification appIconClassification,
            PixelPeekIconClassifier.Classification badgeIconClassification,
            long postTimeMillis, boolean alerting, int accentColor) {
        this.notificationKey = notificationKey;
        this.packageName = packageName;
        this.appName = clean(appName);
        this.title = clean(title);
        this.message = clean(message);
        this.appIcon = appIcon;
        this.badgeIcon = badgeIcon;
        this.appIconClassification = appIconClassification;
        this.badgeIconClassification = badgeIconClassification;
        this.postTimeMillis = postTimeMillis;
        this.alerting = alerting;
        this.accentColor = accentColor;
    }

    boolean hasRenderableText() {
        return appName.length() > 0 || title.length() > 0 || message.length() > 0;
    }

    static String formatRelativeTime(long postTimeMillis, long nowMillis, Locale locale) {
        if (postTimeMillis <= 0L || nowMillis <= 0L) {
            return "";
        }
        long deltaMinutes = Math.max(0L, (nowMillis - postTimeMillis) / 60_000L);
        boolean chinese = locale != null && "zh".equalsIgnoreCase(locale.getLanguage());
        if (deltaMinutes < 1L) {
            return chinese ? "刚刚" : "now";
        }
        if (deltaMinutes < 60L) {
            return chinese ? (deltaMinutes + " 分钟") : (deltaMinutes + "m");
        }
        long hours = deltaMinutes / 60L;
        if (hours < 24L) {
            return chinese ? (hours + " 小时") : (hours + "h");
        }
        long days = hours / 24L;
        return chinese ? (days + " 天") : (days + "d");
    }

    static CharSequence textFromLayout(Object value) {
        if (!(value instanceof Layout)) {
            return "";
        }
        CharSequence text = ((Layout) value).getText();
        return clean(text);
    }

    private static CharSequence clean(CharSequence text) {
        if (text == null) {
            return "";
        }
        return text.toString().trim();
    }
}
