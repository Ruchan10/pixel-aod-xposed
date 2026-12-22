package dev.codex.pixelaod;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Person;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import java.util.Collections;

public final class TestNotificationReceiver extends BroadcastReceiver {
    public static final String ACTION_POST = "dev.codex.pixelaod.TEST_NOTIFICATION";
    public static final String ACTION_CLEAR = "dev.codex.pixelaod.CLEAR_TEST_NOTIFICATION";
    public static final String EXTRA_PRESET = "preset";
    public static final String EXTRA_DELAY_MS = "delay_ms";

    public static final String PRESET_MONOCHROME = "monochrome";
    public static final String PRESET_COLOR_TRANSPARENT = "color_transparent";
    public static final String PRESET_FULL_BLEED = "full_bleed";
    public static final String PRESET_AVATAR_MESSAGING = "avatar_messaging";
    public static final String PRESET_GROUP_MESSAGING = "group_messaging";
    public static final String PRESET_GROUP_NO_ICON = "group_no_icon";
    public static final String PRESET_DARK_OUTLINE = "dark_outline";
    public static final String PRESET_LIVE_TIMER = "live_update_timer";
    public static final String PRESET_LIVE_PROGRESS = "live_update_progress";

    static final String TEST_TAG = "pixel_aod_test";
    private static final String CHANNEL_ID = "pixel_aod_test_high";
    private static final String GROUP_SHORTCUT_ID = "pixel_aod_test_group";
    private static final String GROUP_NO_ICON_SHORTCUT_ID = "pixel_aod_test_group_no_icon";
    private static final int ID_MONOCHROME = 1001;
    private static final int ID_COLOR_TRANSPARENT = 1002;
    private static final int ID_FULL_BLEED = 1003;
    private static final int ID_AVATAR_MESSAGING = 1004;
    private static final int ID_DARK_OUTLINE = 1005;
    private static final int ID_LIVE_TIMER = 1006;
    private static final int ID_LIVE_PROGRESS = 1007;
    private static final int ID_GROUP_MESSAGING = 1008;
    private static final int ID_GROUP_NO_ICON = 1009;
    private static final int[] ALL_IDS = new int[]{
            ID_MONOCHROME, ID_COLOR_TRANSPARENT, ID_FULL_BLEED,
            ID_AVATAR_MESSAGING, ID_DARK_OUTLINE, ID_LIVE_TIMER, ID_LIVE_PROGRESS,
            ID_GROUP_MESSAGING, ID_GROUP_NO_ICON
    };
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) {
            return;
        }
        String action = intent.getAction();
        if (ACTION_CLEAR.equals(action)) {
            clearAll(context);
            return;
        }
        if (!ACTION_POST.equals(action)) {
            return;
        }
        String preset = intent.getStringExtra(EXTRA_PRESET);
        long delayMs = intent.getLongExtra(EXTRA_DELAY_MS, 0L);
        String title = intent.getStringExtra("title");
        String text = intent.getStringExtra("text");
        if (delayMs > 0L) {
            schedulePreset(context, preset, delayMs, title, text);
        } else {
            postPreset(context, preset, title, text);
        }
    }

    public static void schedulePreset(Context context, String preset, long delayMs) {
        schedulePreset(context, preset, delayMs, null, null);
    }

    public static void schedulePreset(Context context, String preset, long delayMs,
            String titleOverride, String textOverride) {
        if (context == null) {
            return;
        }
        Context app = context.getApplicationContext() != null
                ? context.getApplicationContext() : context;
        long clamped = Math.max(0L, Math.min(delayMs, 30_000L));
        MAIN.postDelayed(() -> postPreset(app, preset, titleOverride, textOverride), clamped);
    }

    public static boolean postPreset(Context context, String preset) {
        return postPreset(context, preset, null, null);
    }

    public static boolean postPreset(Context context, String preset,
            String titleOverride, String textOverride) {
        if (context == null) {
            return false;
        }
        NotificationManager manager = notificationManager(context);
        if (manager == null) {
            return false;
        }
        if (Build.VERSION.SDK_INT >= 33
                && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            PixelAodLog.log("test notification skipped; POST_NOTIFICATIONS is not granted");
            return false;
        }
        ensureChannel(manager);
        String key = preset == null || preset.trim().isEmpty()
                ? PRESET_MONOCHROME : preset.trim();
        int notificationId;
        Notification.Builder builder = new Notification.Builder(context, CHANNEL_ID)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setShowWhen(true)
                .setAutoCancel(false);

        switch (key) {
            case PRESET_COLOR_TRANSPARENT:
                notificationId = ID_COLOR_TRANSPARENT;
                builder.setSmallIcon(Icon.createWithBitmap(createColorStarBitmap(96)))
                        .setContentTitle(orDefault(titleOverride, "Color emblem test"))
                        .setContentText(orDefault(textOverride, "Transparent multicolor sparkle icon"))
                        .setCategory(Notification.CATEGORY_MESSAGE);
                break;
            case PRESET_FULL_BLEED:
                notificationId = ID_FULL_BLEED;
                builder.setSmallIcon(Icon.createWithBitmap(createFullBleedBitmap(96)))
                        .setContentTitle(orDefault(titleOverride, "Full-bleed icon test"))
                        .setContentText(orDefault(textOverride, "Opaque rounded launcher-style icon"))
                        .setColor(0xFF1A73E8)
                        .setCategory(Notification.CATEGORY_SOCIAL);
                break;
            case PRESET_AVATAR_MESSAGING:
                notificationId = ID_AVATAR_MESSAGING;
                Bitmap avatar = createAvatarBitmap(128);
                builder.setSmallIcon(R.drawable.ic_stat_pixel_aod_test)
                        .setLargeIcon(avatar)
                        .setContentTitle(orDefault(titleOverride, "Alex"))
                        .setContentText(orDefault(textOverride, "Circular avatar & badge check"))
                        .setColor(0xFF00A884)
                        .setCategory(Notification.CATEGORY_MESSAGE);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    Person sender = new Person.Builder()
                            .setName("Alex")
                            .setIcon(Icon.createWithBitmap(avatar))
                            .build();
                    Notification.MessagingStyle style = new Notification.MessagingStyle(sender)
                            .addMessage(orDefault(textOverride, "Circular avatar & badge check"),
                                    System.currentTimeMillis(), sender);
                    builder.setStyle(style);
                }
                break;
            case PRESET_GROUP_MESSAGING: {
                notificationId = ID_GROUP_MESSAGING;
                String groupTitle = orDefault(titleOverride, "Weekend crew");
                String body = orDefault(textOverride, "Group shortcut avatar check");
                Bitmap groupAvatar = createLabeledCircleBitmap(128, 0xFF00897B, "G");
                Bitmap senderAvatar = createLabeledCircleBitmap(128, 0xFFE65100, "S");
                publishTestShortcut(context, GROUP_SHORTCUT_ID, groupTitle, groupAvatar);
                builder.setSmallIcon(R.drawable.ic_stat_pixel_aod_test)
                        .setShortcutId(GROUP_SHORTCUT_ID)
                        .setContentTitle(groupTitle)
                        .setContentText(body)
                        .setColor(0xFF00897B)
                        .setCategory(Notification.CATEGORY_MESSAGE);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    Person me = new Person.Builder().setName("Me").build();
                    Person sender = new Person.Builder()
                            .setName("Alex")
                            .setIcon(Icon.createWithBitmap(senderAvatar))
                            .build();
                    Notification.MessagingStyle style = new Notification.MessagingStyle(me)
                            .setGroupConversation(true)
                            .setConversationTitle(groupTitle)
                            .addMessage(body, System.currentTimeMillis(), sender);
                    builder.setStyle(style);
                }
                break;
            }
            case PRESET_GROUP_NO_ICON: {
                notificationId = ID_GROUP_NO_ICON;
                String groupTitle = orDefault(titleOverride, "No-photo group");
                String body = orDefault(textOverride, "Group without shortcut photo check");
                Bitmap senderAvatar = createLabeledCircleBitmap(128, 0xFFE65100, "S");
                publishTestShortcut(context, GROUP_NO_ICON_SHORTCUT_ID, groupTitle, null);
                builder.setSmallIcon(R.drawable.ic_stat_pixel_aod_test)
                        .setShortcutId(GROUP_NO_ICON_SHORTCUT_ID)
                        .setContentTitle(groupTitle)
                        .setContentText(body)
                        .setColor(0xFF1A73E8)
                        .setCategory(Notification.CATEGORY_MESSAGE);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    Person me = new Person.Builder().setName("Me").build();
                    Person sender = new Person.Builder()
                            .setName("Alex")
                            .setIcon(Icon.createWithBitmap(senderAvatar))
                            .build();
                    Notification.MessagingStyle style = new Notification.MessagingStyle(me)
                            .setGroupConversation(true)
                            .setConversationTitle(groupTitle)
                            .addMessage(body, System.currentTimeMillis(), sender);
                    builder.setStyle(style);
                }
                break;
            }
            case PRESET_DARK_OUTLINE:
                notificationId = ID_DARK_OUTLINE;
                builder.setSmallIcon(Icon.createWithBitmap(createDarkOutlineBitmap(96)))
                        .setContentTitle(orDefault(titleOverride, "GitHub Actions"))
                        .setContentText(orDefault(textOverride, "Dark interior with white border check"))
                        .setCategory(Notification.CATEGORY_EMAIL);
                break;
            case PRESET_LIVE_TIMER:
                notificationId = ID_LIVE_TIMER;
                long endMillis = System.currentTimeMillis() + 4 * 60_000L;
                Bundle timerExtras = new Bundle();
                timerExtras.putBoolean(PixelAodLiveUpdatePolicy.EXTRA_REQUEST_PROMOTED_ONGOING, true);
                timerExtras.putCharSequence(PixelAodLiveUpdatePolicy.EXTRA_SHORT_CRITICAL_TEXT, "4m");
                timerExtras.putBoolean(Notification.EXTRA_SHOW_CHRONOMETER, true);
                timerExtras.putBoolean(PixelAodLiveUpdatePolicy.EXTRA_CHRONOMETER_COUNT_DOWN, true);
                builder.setSmallIcon(R.drawable.ic_stat_pixel_aod_test)
                        .setContentTitle(orDefault(titleOverride, "Kitchen timer"))
                        .setContentText(orDefault(textOverride, "Live Update countdown capsule"))
                        .setWhen(endMillis)
                        .setUsesChronometer(true)
                        .setChronometerCountDown(true)
                        .setOngoing(true)
                        .setColor(0xFFA8C7FA)
                        .setCategory(Notification.CATEGORY_STOPWATCH)
                        .addExtras(timerExtras);
                break;
            case PRESET_LIVE_PROGRESS:
                notificationId = ID_LIVE_PROGRESS;
                Bundle progressExtras = new Bundle();
                progressExtras.putBoolean(PixelAodLiveUpdatePolicy.EXTRA_REQUEST_PROMOTED_ONGOING, true);
                progressExtras.putCharSequence(PixelAodLiveUpdatePolicy.EXTRA_SHORT_CRITICAL_TEXT, "8m");
                builder.setSmallIcon(R.drawable.ic_stat_pixel_aod_test)
                        .setContentTitle(orDefault(titleOverride, "Delivery arriving"))
                        .setContentText(orDefault(textOverride, "2 stops away · 62%"))
                        .setProgress(100, 62, false)
                        .setOngoing(true)
                        .setColor(0xFF7FD9A6)
                        .setCategory(Notification.CATEGORY_NAVIGATION)
                        .addExtras(progressExtras);
                break;
            case PRESET_MONOCHROME:
            default:
                notificationId = ID_MONOCHROME;
                builder.setSmallIcon(R.drawable.ic_stat_pixel_aod_test)
                        .setContentTitle(orDefault(titleOverride, "Pixel AOD test"))
                        .setContentText(orDefault(textOverride, "Monochrome silhouette notification"))
                        .setCategory(Notification.CATEGORY_REMINDER);
                break;
        }
        manager.notify(TEST_TAG, notificationId, builder.build());
        return true;
    }

    public static void clearAll(Context context) {
        NotificationManager manager = notificationManager(context);
        if (manager == null) {
            return;
        }
        for (int id : ALL_IDS) {
            manager.cancel(TEST_TAG, id);
        }
    }

    private static String orDefault(String value, String fallback) {
        return value != null && !value.trim().isEmpty() ? value : fallback;
    }

    private static NotificationManager notificationManager(Context context) {
        return (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    private static void ensureChannel(NotificationManager manager) {
        if (manager == null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "Pixel AOD test",
                NotificationManager.IMPORTANCE_HIGH);
        channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        channel.enableVibration(false);
        channel.setSound(null, null);
        manager.createNotificationChannel(channel);
    }

    private static Bitmap createColorStarBitmap(int size) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new LinearGradient(0f, 0f, size, size,
                new int[]{0xFF4285F4, 0xFF9B72CB, 0xFFD96570, 0xFFFABB05},
                null, Shader.TileMode.CLAMP));
        float cx = size * 0.5f;
        float cy = size * 0.5f;
        float r = size * 0.44f;
        float inner = size * 0.14f;
        Path path = new Path();
        path.moveTo(cx, cy - r);
        path.quadTo(cx + inner, cy - inner, cx + r, cy);
        path.quadTo(cx + inner, cy + inner, cx, cy + r);
        path.quadTo(cx - inner, cy + inner, cx - r, cy);
        path.quadTo(cx - inner, cy - inner, cx, cy - r);
        path.close();
        canvas.drawPath(path, paint);
        return bitmap;
    }

    private static Bitmap createFullBleedBitmap(int size) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setShader(new LinearGradient(0f, 0f, size, size,
                0xFF2962FF, 0xFF00B8D4, Shader.TileMode.CLAMP));
        float pad = size * 0.04f;
        canvas.drawRoundRect(new RectF(pad, pad, size - pad, size - pad),
                size * 0.24f, size * 0.24f, bg);
        Paint glyph = new Paint(Paint.ANTI_ALIAS_FLAG);
        glyph.setColor(Color.WHITE);
        glyph.setStyle(Paint.Style.STROKE);
        glyph.setStrokeWidth(size * 0.10f);
        glyph.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawCircle(size * 0.5f, size * 0.5f, size * 0.22f, glyph);
        return bitmap;
    }

    private static Bitmap createAvatarBitmap(int size) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setShader(new LinearGradient(0f, 0f, size, size,
                0xFF0F766E, 0xFF2DD4BF, Shader.TileMode.CLAMP));
        canvas.drawCircle(size * 0.5f, size * 0.5f, size * 0.5f, bg);
        Paint head = new Paint(Paint.ANTI_ALIAS_FLAG);
        head.setColor(Color.WHITE);
        canvas.drawCircle(size * 0.5f, size * 0.37f, size * 0.16f, head);
        canvas.drawArc(new RectF(size * 0.18f, size * 0.56f, size * 0.82f, size * 1.12f),
                180f, 180f, true, head);
        return bitmap;
    }

    private static Bitmap createDarkOutlineBitmap(int size) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint outer = new Paint(Paint.ANTI_ALIAS_FLAG);
        outer.setColor(Color.WHITE);
        canvas.drawCircle(size * 0.5f, size * 0.5f, size * 0.45f, outer);
        Paint inner = new Paint(Paint.ANTI_ALIAS_FLAG);
        inner.setColor(0xFF14171A);
        canvas.drawCircle(size * 0.5f, size * 0.5f, size * 0.36f, inner);
        Paint mark = new Paint(Paint.ANTI_ALIAS_FLAG);
        mark.setColor(Color.WHITE);
        mark.setTextAlign(Paint.Align.CENTER);
        mark.setTextSize(size * 0.38f);
        mark.setFakeBoldText(true);
        canvas.drawText("G", size * 0.5f, size * 0.63f, mark);
        return bitmap;
    }

    private static void publishTestShortcut(Context context, String shortcutId, String label,
            Bitmap iconBitmap) {
        ShortcutManager shortcutManager = context.getSystemService(ShortcutManager.class);
        if (shortcutManager == null) {
            return;
        }
        ShortcutInfo.Builder shortcutBuilder = new ShortcutInfo.Builder(context, shortcutId)
                .setShortLabel(label)
                .setLongLabel(label)
                .setIntent(new Intent(Intent.ACTION_VIEW).setPackage(context.getPackageName()));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            shortcutBuilder.setLongLived(true);
        }
        if (iconBitmap != null) {
            shortcutBuilder.setIcon(Icon.createWithBitmap(iconBitmap));
        }
        ShortcutInfo shortcut = shortcutBuilder.build();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            shortcutManager.pushDynamicShortcut(shortcut);
        } else {
            shortcutManager.addDynamicShortcuts(Collections.singletonList(shortcut));
        }
    }

    private static Bitmap createLabeledCircleBitmap(int size, int bgColor, String glyph) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(bgColor);
        canvas.drawCircle(size * 0.5f, size * 0.5f, size * 0.5f, bg);
        Paint mark = new Paint(Paint.ANTI_ALIAS_FLAG);
        mark.setColor(Color.WHITE);
        mark.setTextAlign(Paint.Align.CENTER);
        mark.setTextSize(size * 0.52f);
        mark.setFakeBoldText(true);
        Paint.FontMetrics fm = mark.getFontMetrics();
        float baseline = (size * 0.5f) - ((fm.ascent + fm.descent) * 0.5f);
        canvas.drawText(glyph, size * 0.5f, baseline, mark);
        return bitmap;
    }
}
