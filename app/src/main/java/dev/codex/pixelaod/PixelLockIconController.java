package dev.codex.pixelaod;

import android.animation.Animator;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.View;
import android.widget.ImageView;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Replaces ColorOS circular face-unlock animation inside OplusLockIconView with a clean
 * AOSP/Pixel-style padlock drawable while preserving ColorOS layout, tap handling, tips,
 * AOD fade, and wallpaper light/dark polarity tracking.
 */
final class PixelLockIconController {
    private static final String OPLUS_LOCK_ICON_VIEW =
            "com.android.keyguard.OplusLockIconView";
    private static final String OPLUS_LOCK_ICON_CONTROLLER_EX =
            "com.oplus.keyguard.OplusLockIconViewControllerExImpl";
    private static final String METHOD_SET_IMAGE_DRAWABLE = "setImageDrawable";
    private static final String FIELD_LAST_STATE = "lastState";
    private static final String FIELD_IS_LIGHT_MODE = "isLightMode";
    private static final String FIELD_CURRENT_ANIMATOR = "currentAnimator";
    private static final String FIELD_LOOP_ANIMATOR = "loopAnimator";
    private static final String FIELD_LOCK_ICON_VIEW = "lockIconView";
    private static final String FIELD_M_LOCK_ICON = "mLockIcon";
    private static final String FIELD_CONTEXT = "context";
    private static final String LOG_CTRL_SKIP = "Pixel lock icon controller hook skipped";
    private static final String LOG_VIEW_SKIP = "Pixel lock icon view hook skipped";

    private static final AtomicBoolean INSTALLED = new AtomicBoolean(false);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final WeakHashMap<Object, PixelLockIconDrawable> DRAWABLES =
            new WeakHashMap<>();
    private static WeakReference<Object> lastControllerRef = new WeakReference<>(null);

    private PixelLockIconController() {
    }

    static void install(ClassLoader classLoader) {
        if (classLoader == null || !INSTALLED.compareAndSet(false, true)) {
            return;
        }
        boolean controllerHooked = hookControllerEx(classLoader);
        boolean viewHooked = hookLockIconView(classLoader);
        PixelAodLog.i("installed Pixel lock icon hooks controller=" + controllerHooked
                + " view=" + viewHooked);
    }

    static void refreshLast(Context context, String source) {
        Object controller = lastControllerRef.get();
        if (controller == null) {
            return;
        }
        MAIN.post(() -> syncFromController(controller, false));
    }

    private static boolean hookControllerEx(ClassLoader classLoader) {
        try {
            Class<?> ctrlClass = ModernHookBridge.findClass(
                    OPLUS_LOCK_ICON_CONTROLLER_EX, classLoader);
            for (Method method : ctrlClass.getDeclaredMethods()) {
                String name = method.getName();
                Class<?>[] params = method.getParameterTypes();
                if ("init".equals(name) && params.length == 2) {
                    ModernHookBridge.hookAfter(method, param -> {
                        lastControllerRef = new WeakReference<>(param.thisObject);
                        syncFromController(param.thisObject, false);
                    });
                } else if ("updateAnimation".equals(name) && params.length == 3
                        && params[0] == int.class && params[1] == int.class
                        && params[2] == int.class) {
                    ModernHookBridge.hookBefore(method, param -> {
                        Object controller = param.thisObject;
                        lastControllerRef = new WeakReference<>(controller);
                        if (!isActiveForController(controller)) {
                            return;
                        }
                        int newState = (Integer) param.args[1];
                        cancelOplusAnimations(controller);
                        applyDrawableState(controller, newState, true);
                        param.setResult(null);
                    });
                } else if ("checkUpdateStateAndVisibility".equals(name) && params.length == 1) {
                    ModernHookBridge.hookAfter(method, param -> {
                        lastControllerRef = new WeakReference<>(param.thisObject);
                        syncFromController(param.thisObject, false);
                    });
                } else if ("setWallpaperColor".equals(name) && params.length == 3
                        && params[2] == boolean.class) {
                    ModernHookBridge.hookAfter(method, param -> {
                        Object controller = param.thisObject;
                        lastControllerRef = new WeakReference<>(controller);
                        if (!isActiveForController(controller)) {
                            return;
                        }
                        boolean isLight = Boolean.TRUE.equals(param.args[2]);
                        updateLightWallpaper(controller, isLight);
                    });
                } else if ("onViewDetached".equals(name) && params.length == 0) {
                    ModernHookBridge.hookAfter(method, param -> stopAnimations(param.thisObject));
                }
            }
            return true;
        } catch (Throwable t) {
            PixelAodLog.log(LOG_CTRL_SKIP, t);
            return false;
        }
    }

    private static boolean hookLockIconView(ClassLoader classLoader) {
        try {
            Class<?> viewClass = ModernHookBridge.findClass(OPLUS_LOCK_ICON_VIEW, classLoader);
            Method setDrawable = ModernHookBridge.findMethod(
                    viewClass, METHOD_SET_IMAGE_DRAWABLE, Drawable.class);
            ModernHookBridge.hookBefore(setDrawable, param -> {
                if (!(param.thisObject instanceof View)) {
                    return;
                }
                View lockIconView = (View) param.thisObject;
                if (!isActive(lockIconView.getContext())) {
                    return;
                }
                if (param.args != null && param.args.length > 0
                        && param.args[0] instanceof PixelLockIconDrawable) {
                    return;
                }
                PixelLockIconDrawable drawable = getOrCreateDrawable(lockIconView);
                if (drawable != null && param.args != null && param.args.length > 0) {
                    param.args[0] = drawable;
                }
            });
            return true;
        } catch (Throwable t) {
            PixelAodLog.log(LOG_VIEW_SKIP, t);
            return false;
        }
    }

    private static boolean isActiveForController(Object controller) {
        View lockIconView = readLockIconView(controller);
        Context context = lockIconView != null ? lockIconView.getContext() : readContext(controller);
        return isActive(context);
    }

    private static boolean isActive(Context context) {
        if (context == null) {
            return false;
        }
        return PixelAodSettings.getBoolean(context, PixelAodSettings.KEY_MODULE_ENABLED, true)
                && PixelAodSettings.getBoolean(context,
                        PixelAodSettings.KEY_LOCKSCREEN_CLOCK, true);
    }

    private static void syncFromController(Object controller, boolean animate) {
        if (!isActiveForController(controller)) {
            return;
        }
        int state = readIntField(controller, FIELD_LAST_STATE,
                PixelLockIconPolicy.OPLUS_STATE_LOCKED);
        boolean lightWallpaper = readBooleanField(controller, FIELD_IS_LIGHT_MODE, false);
        cancelOplusAnimations(controller);
        updateLightWallpaper(controller, lightWallpaper);
        applyDrawableState(controller, state, animate);
    }

    private static void updateLightWallpaper(Object controller, boolean lightWallpaper) {
        View lockIconView = readLockIconView(controller);
        if (lockIconView == null) {
            return;
        }
        PixelLockIconDrawable drawable = getOrCreateDrawable(lockIconView);
        if (drawable != null) {
            drawable.setLightWallpaper(lightWallpaper);
            ensureAttachedToImageView(lockIconView, drawable);
        }
    }

    private static void applyDrawableState(Object controller, int oplusState, boolean animate) {
        View lockIconView = readLockIconView(controller);
        if (lockIconView == null) {
            return;
        }
        PixelLockIconDrawable drawable = getOrCreateDrawable(lockIconView);
        if (drawable == null) {
            return;
        }
        ensureAttachedToImageView(lockIconView, drawable);
        drawable.setState(PixelLockIconPolicy.mapOplusState(oplusState), animate);
    }

    private static void stopAnimations(Object controller) {
        View lockIconView = readLockIconView(controller);
        if (lockIconView == null) {
            return;
        }
        PixelLockIconDrawable drawable;
        synchronized (DRAWABLES) {
            drawable = DRAWABLES.get(lockIconView);
        }
        if (drawable != null) {
            drawable.stopAnimations();
        }
    }

    private static PixelLockIconDrawable getOrCreateDrawable(View lockIconView) {
        if (lockIconView == null) {
            return null;
        }
        Context context = lockIconView.getContext();
        DisplayMetrics dm = context != null ? context.getResources().getDisplayMetrics() : null;
        int widthPx = dm != null ? dm.widthPixels : 1440;
        float glyphSizePx = PixelLockIconPolicy.resolveGlyphSizePx(widthPx, widthPx);
        synchronized (DRAWABLES) {
            PixelLockIconDrawable existing = DRAWABLES.get(lockIconView);
            if (existing != null) {
                existing.setGlyphSizePx(glyphSizePx);
                return existing;
            }
            PixelLockIconDrawable created = new PixelLockIconDrawable(glyphSizePx);
            DRAWABLES.put(lockIconView, created);
            return created;
        }
    }

    private static void ensureAttachedToImageView(View lockIconView,
            PixelLockIconDrawable drawable) {
        ImageView iconView = readInnerLockIcon(lockIconView);
        if (iconView == null) {
            return;
        }
        cancelLottieIfPossible(iconView);
        iconView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        iconView.setImageTintList(null);
        iconView.clearColorFilter();
        if (iconView.getDrawable() != drawable) {
            iconView.setImageDrawable(drawable);
        }
    }

    private static void cancelOplusAnimations(Object controller) {
        cancelAnimatorField(controller, FIELD_CURRENT_ANIMATOR);
        cancelAnimatorField(controller, FIELD_LOOP_ANIMATOR);
        View lockIconView = readLockIconView(controller);
        ImageView iconView = readInnerLockIcon(lockIconView);
        if (iconView != null) {
            cancelLottieIfPossible(iconView);
        }
    }

    private static void cancelAnimatorField(Object target, String fieldName) {
        try {
            Object value = ModernHookBridge.getObjectField(target, fieldName);
            if (value instanceof Animator) {
                ((Animator) value).cancel();
            }
        } catch (Throwable ignored) {
        }
    }

    private static void cancelLottieIfPossible(ImageView iconView) {
        try {
            Method cancel = iconView.getClass().getMethod("cancelAnimation");
            cancel.invoke(iconView);
        } catch (Throwable ignored) {
        }
    }

    private static View readLockIconView(Object controller) {
        if (controller == null) {
            return null;
        }
        try {
            Object view = ModernHookBridge.getObjectField(controller, FIELD_LOCK_ICON_VIEW);
            return view instanceof View ? (View) view : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static ImageView readInnerLockIcon(View lockIconView) {
        if (lockIconView == null) {
            return null;
        }
        try {
            Object icon = ModernHookBridge.getObjectField(lockIconView, FIELD_M_LOCK_ICON);
            if (icon instanceof ImageView) {
                return (ImageView) icon;
            }
        } catch (Throwable ignored) {
        }
        try {
            Method getter = lockIconView.getClass().getMethod("getLockIcon");
            Object icon = getter.invoke(lockIconView);
            if (icon instanceof ImageView) {
                return (ImageView) icon;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Context readContext(Object controller) {
        try {
            Object ctx = ModernHookBridge.getObjectField(controller, FIELD_CONTEXT);
            return ctx instanceof Context ? (Context) ctx : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static int readIntField(Object target, String fieldName, int fallback) {
        try {
            Object value = ModernHookBridge.getObjectField(target, fieldName);
            return value instanceof Number ? ((Number) value).intValue() : fallback;
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    private static boolean readBooleanField(Object target, String fieldName, boolean fallback) {
        try {
            Object value = ModernHookBridge.getObjectField(target, fieldName);
            return value instanceof Boolean ? (Boolean) value : fallback;
        } catch (Throwable ignored) {
            return fallback;
        }
    }
}
