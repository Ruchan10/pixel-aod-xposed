package dev.codex.pixelaod;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;

import java.lang.reflect.Method;
import java.util.Locale;

/**
 * Observation-only touch coordinator for interactive lockscreen Smartspace tap actions.
 *
 * <p>Hooked after {@code NotificationShadeWindowView#dispatchTouchEvent} without intercepting or
 * consuming touch streams so shade pull-down, notification swipes, and bouncer gestures remain
 * completely unaffected.</p>
 */
final class PixelSmartspaceTapCoordinator {
    private static final String DEPENDENCY_CLASS = "com.android.systemui.Dependency";
    private static final String ACTIVITY_STARTER_CLASS =
            "com.android.systemui.plugins.ActivityStarter";
    private static final float EXPANDED_QS_MIN_HEIGHT_DP = 140f;

    private static float downRawX = Float.NaN;
    private static float downRawY = Float.NaN;
    private static long downTimeMs = 0L;
    private static boolean multiTouch = false;
    private static boolean cancelled = false;
    private static PixelSmartspaceTapPolicy.Target armedTarget =
            PixelSmartspaceTapPolicy.Target.NONE;
    private static long lastTriggerElapsedMs = 0L;
    private static volatile Object cachedActivityStarter;

    private PixelSmartspaceTapCoordinator() {
    }

    static void registerActivityStarter(Object starter, String source) {
        if (starter == null || starter == cachedActivityStarter) {
            return;
        }
        cachedActivityStarter = starter;
        PixelAodLog.i("smartspace tap captured ActivityStarter=" + starter.getClass().getName()
                + " source=" + source);
    }

    static void onShadeDispatchTouchEvent(ViewGroup shadeView, MotionEvent event,
            ClassLoader classLoader) {
        if (shadeView == null || event == null) {
            return;
        }
        Context context = shadeView.getContext();
        if (context == null) {
            return;
        }
        int action = event.getActionMasked();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                handleDown(shadeView, context, event);
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                multiTouch = true;
                armedTarget = PixelSmartspaceTapPolicy.Target.NONE;
                break;
            case MotionEvent.ACTION_MOVE:
                handleMove(context, event);
                break;
            case MotionEvent.ACTION_CANCEL:
                cancelled = true;
                armedTarget = PixelSmartspaceTapPolicy.Target.NONE;
                break;
            case MotionEvent.ACTION_UP:
                handleUp(shadeView, context, event, classLoader);
                break;
            default:
                break;
        }
    }

    private static void handleDown(ViewGroup shadeView, Context context, MotionEvent event) {
        resetGesture();
        if (!PixelAodSettings.getBoolean(context, PixelAodSettings.KEY_SMARTSPACE_TAP_ACTIONS,
                true)) {
            return;
        }
        if (!PixelAodRuntimeState.isDeviceInteractive(context) || !isKeyguardLocked(context)) {
            return;
        }
        float rawX = event.getRawX();
        float rawY = event.getRawY();
        PixelSmartspaceTapPolicy.Target target =
                PixelClockPluginHostController.hitTestLockscreenSmartspace(rawX, rawY);
        if (target == PixelSmartspaceTapPolicy.Target.NONE) {
            return;
        }
        if (PixelAodHook.hasVisibleKeyguardBouncer(shadeView)) {
            PixelAodLog.i("smartspace tap ignored at down target=" + target
                    + " reason=visible-bouncer");
            return;
        }
        if (LockscreenStackPositionController.isQsExpanded()) {
            PixelAodLog.i("smartspace tap ignored at down target=" + target
                    + " reason=qs-expanded");
            return;
        }
        View blocker = findInteractiveBlockerAtPoint(shadeView, rawX, rawY, 0);
        if (blocker != null) {
            PixelAodLog.i("smartspace tap ignored at down target=" + target
                    + " reason=shade-blocker blocker=" + blocker.getClass().getName());
            return;
        }
        downRawX = rawX;
        downRawY = rawY;
        downTimeMs = event.getEventTime();
        armedTarget = target;
        PixelAodLog.log("smartspace tap armed target=" + target
                + " x=" + Math.round(rawX) + " y=" + Math.round(rawY));
    }

    private static void handleMove(Context context, MotionEvent event) {
        if (armedTarget == PixelSmartspaceTapPolicy.Target.NONE) {
            return;
        }
        float slop = touchSlopPx(context);
        float dx = event.getRawX() - downRawX;
        float dy = event.getRawY() - downRawY;
        if ((dx * dx + dy * dy) > (slop * slop)) {
            armedTarget = PixelSmartspaceTapPolicy.Target.NONE;
        }
    }

    private static void handleUp(ViewGroup shadeView, Context context, MotionEvent event,
            ClassLoader classLoader) {
        PixelSmartspaceTapPolicy.Target target = armedTarget;
        float startX = downRawX;
        float startY = downRawY;
        long startTime = downTimeMs;
        boolean wasMultiTouch = multiTouch;
        boolean wasCancelled = cancelled;
        resetGesture();
        if (target == PixelSmartspaceTapPolicy.Target.NONE) {
            return;
        }
        if (!PixelAodRuntimeState.isDeviceInteractive(context) || !isKeyguardLocked(context)
                || PixelAodHook.hasVisibleKeyguardBouncer(shadeView)) {
            return;
        }
        float upRawX = event.getRawX();
        float upRawY = event.getRawY();
        if (!PixelSmartspaceTapPolicy.isValidTapGesture(startX, startY, upRawX, upRawY,
                startTime, event.getEventTime(), touchSlopPx(context),
                wasMultiTouch, wasCancelled)) {
            return;
        }
        long nowElapsed = SystemClock.uptimeMillis();
        if (PixelSmartspaceTapPolicy.isDebounced(lastTriggerElapsedMs, nowElapsed)) {
            return;
        }
        View blocker = findInteractiveBlockerAtPoint(shadeView, upRawX, upRawY, 0);
        if (blocker != null) {
            PixelAodLog.i("smartspace tap ignored at up target=" + target
                    + " reason=shade-blocker blocker=" + blocker.getClass().getName());
            return;
        }
        PixelSmartspaceTapPolicy.Target confirmed =
                PixelClockPluginHostController.hitTestLockscreenSmartspace(upRawX, upRawY);
        if (confirmed != target) {
            return;
        }
        lastTriggerElapsedMs = nowElapsed;
        dispatchAction(context, target, classLoader);
    }

    private static void dispatchAction(Context context, PixelSmartspaceTapPolicy.Target target,
            ClassLoader classLoader) {
        if (target == PixelSmartspaceTapPolicy.Target.CONTEXTUAL_FLASHLIGHT) {
            boolean turnedOff = PixelAodHook.turnOffActiveTorch(context, classLoader);
            PixelAodLog.i("smartspace tap flashlight off turnedOff=" + turnedOff);
            return;
        }
        String weatherDataSource = PixelAodSettings.getString(context,
                PixelAodSettings.KEY_WEATHER_DATA_SOURCE,
                PixelAodSettings.WEATHER_DATA_SOURCE_AUTO);
        String preferredCalendarPackage = PixelAodSettings.getString(context,
                PixelAodSettings.KEY_CALENDAR_ICON_PACKAGE, "");
        Intent intent = PixelSmartspaceTapPolicy.buildLaunchIntent(
                context, target, weatherDataSource, preferredCalendarPackage);
        if (intent == null) {
            PixelAodLog.i("smartspace tap no launch intent for target=" + target);
            return;
        }
        boolean dispatched = startActivityViaSystemUi(intent, classLoader);
        if (!dispatched) {
            try {
                context.startActivity(intent);
                dispatched = true;
            } catch (Throwable t) {
                PixelAodLog.log("smartspace tap fallback startActivity failed target=" + target, t);
            }
        }
        PixelAodLog.i("smartspace tap target=" + target + " dispatched=" + dispatched
                + " component=" + intent.getComponent() + " action=" + intent.getAction());
    }

    private static boolean startActivityViaSystemUi(Intent intent, ClassLoader classLoader) {
        Object starter = cachedActivityStarter;
        if (starter == null) {
            ClassLoader loader = classLoader != null
                    ? classLoader : PixelSmartspaceTapCoordinator.class.getClassLoader();
            if (loader != null) {
                try {
                    Class<?> dependencyClass = Class.forName(DEPENDENCY_CLASS, false, loader);
                    Class<?> starterClass = Class.forName(ACTIVITY_STARTER_CLASS, false, loader);
                    Method getMethod = dependencyClass.getMethod("get", Class.class);
                    starter = getMethod.invoke(null, starterClass);
                    if (starter != null) {
                        cachedActivityStarter = starter;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        if (starter == null) {
            PixelAodLog.i("smartspace tap ActivityStarter missing; using fallback startActivity");
            return false;
        }
        Class<?> implClass = starter.getClass();
        try {
            Method dismissMethod = implClass.getMethod(
                    "postStartActivityDismissingKeyguard", Intent.class, int.class);
            dismissMethod.invoke(starter, intent, 0);
            PixelAodLog.i("smartspace tap dispatched via "
                    + implClass.getSimpleName() + "#postStartActivityDismissingKeyguard(2)");
            return true;
        } catch (NoSuchMethodException ignored) {
        } catch (Throwable t) {
            PixelAodLog.log("smartspace tap postStartActivityDismissingKeyguard(2) failed", t);
        }
        try {
            for (Method method : implClass.getMethods()) {
                if (!"postStartActivityDismissingKeyguard".equals(method.getName())) {
                    continue;
                }
                Class<?>[] params = method.getParameterTypes();
                if (params.length == 3 && params[0] == Intent.class && params[1] == int.class) {
                    method.invoke(starter, intent, 0, null);
                    PixelAodLog.i("smartspace tap dispatched via "
                            + implClass.getSimpleName() + "#postStartActivityDismissingKeyguard(3)");
                    return true;
                }
            }
        } catch (Throwable t) {
            PixelAodLog.log("smartspace tap postStartActivityDismissingKeyguard(3) failed", t);
        }
        try {
            Method startMethod = implClass.getMethod(
                    "startActivity", Intent.class, boolean.class);
            startMethod.invoke(starter, intent, true);
            PixelAodLog.i("smartspace tap dispatched via "
                    + implClass.getSimpleName() + "#startActivity(2)");
            return true;
        } catch (NoSuchMethodException ignored) {
        } catch (Throwable t) {
            PixelAodLog.log("smartspace tap startActivity(2) failed", t);
        }
        try {
            Method startMethod3 = implClass.getMethod(
                    "startActivity", Intent.class, boolean.class, boolean.class);
            startMethod3.invoke(starter, intent, true, true);
            PixelAodLog.i("smartspace tap dispatched via "
                    + implClass.getSimpleName() + "#startActivity(3)");
            return true;
        } catch (Throwable t) {
            PixelAodLog.log("smartspace tap ActivityStarter dispatch failed", t);
        }
        return false;
    }

    private static View findInteractiveBlockerAtPoint(View view, float rawX, float rawY,
            int depth) {
        if (view == null || depth > 24 || view.getVisibility() != View.VISIBLE
                || !view.isShown() || view.getAlpha() < 0.25f
                || view instanceof PixelClockHostView
                || view instanceof PixelAodClockView
                || view instanceof PixelLockscreenClockView) {
            return null;
        }
        BlockerKind blockerKind = classifyInteractiveBlocker(view);
        if (blockerKind != BlockerKind.NONE && containsVisiblePoint(view, rawX, rawY, blockerKind)) {
            return view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = group.getChildCount() - 1; i >= 0; i--) {
                View found = findInteractiveBlockerAtPoint(group.getChildAt(i), rawX, rawY,
                        depth + 1);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private enum BlockerKind { NONE, NOTIFICATION_ROW, BOUNCER, QS_PANEL }

    private static BlockerKind classifyInteractiveBlocker(View view) {
        String name = view.getClass().getName().toLowerCase(Locale.US);
        if (name.contains("expandablenotificationrow")) {
            return BlockerKind.NOTIFICATION_ROW;
        }
        if (name.contains("keyguardbouncer") || name.contains("securitycontainer")) {
            return BlockerKind.BOUNCER;
        }
        if (name.contains("qspanel")) {
            return BlockerKind.QS_PANEL;
        }
        int id = view.getId();
        if (id != View.NO_ID && view.getResources() != null) {
            try {
                String entry = view.getResources().getResourceEntryName(id)
                        .toLowerCase(Locale.US);
                if (entry.contains("keyguard_bouncer")) {
                    return BlockerKind.BOUNCER;
                }
                if ((entry.contains("quick_settings") || entry.contains("qs_panel"))
                        && !name.contains("composeview")) {
                    return BlockerKind.QS_PANEL;
                }
            } catch (Throwable ignored) {
            }
        }
        return BlockerKind.NONE;
    }

    private static boolean containsVisiblePoint(View view, float rawX, float rawY,
            BlockerKind kind) {
        Rect visibleRect = new Rect();
        if (!view.getGlobalVisibleRect(visibleRect) || visibleRect.isEmpty()) {
            return false;
        }
        if (kind == BlockerKind.QS_PANEL) {
            float density = view.getResources() != null
                    ? view.getResources().getDisplayMetrics().density : 3f;
            if (visibleRect.height() < Math.round(EXPANDED_QS_MIN_HEIGHT_DP * density)) {
                return false;
            }
        }
        if (!hasEffectiveAlpha(view, 0.2f)) {
            return false;
        }
        return rawX >= visibleRect.left && rawX <= visibleRect.right
                && rawY >= visibleRect.top && rawY <= visibleRect.bottom;
    }

    private static boolean hasEffectiveAlpha(View view, float minAlpha) {
        float alpha = 1f;
        View current = view;
        while (current != null) {
            if (current.getVisibility() != View.VISIBLE) {
                return false;
            }
            alpha *= current.getAlpha();
            if (alpha < minAlpha) {
                return false;
            }
            android.view.ViewParent parent = current.getParent();
            current = parent instanceof View ? (View) parent : null;
        }
        return true;
    }

    private static boolean isKeyguardLocked(Context context) {
        try {
            KeyguardManager km = context.getSystemService(KeyguardManager.class);
            return km != null && km.isKeyguardLocked();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static float touchSlopPx(Context context) {
        try {
            return Math.max(PixelSmartspaceTapPolicy.DEFAULT_SLOP_PX,
                    ViewConfiguration.get(context).getScaledTouchSlop());
        } catch (Throwable ignored) {
            return PixelSmartspaceTapPolicy.DEFAULT_SLOP_PX;
        }
    }

    private static void resetGesture() {
        downRawX = Float.NaN;
        downRawY = Float.NaN;
        downTimeMs = 0L;
        multiTouch = false;
        cancelled = false;
        armedTarget = PixelSmartspaceTapPolicy.Target.NONE;
    }
}
