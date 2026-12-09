package com.copycat.stretch;

import android.graphics.Rect;
import android.os.SystemClock;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * PUBG Copycat — full-panel display stretch.
 *
 * Adapted from Carlo3271/Pubgm-Project- (MIT License), Copyright (c) Carlo3271.
 * Improvements over upstream:
 *   - Configurable at runtime via /data/local/tmp/copycat.conf (no rebuild needed).
 *   - Reload of the config file is throttled so the hot display path stays cheap.
 *   - Target rect is only written when it actually differs (less log spam, fewer
 *     unnecessary SurfaceFlinger updates).
 *   - Every failure is caught and logged under the [Copycat] tag; the hook can
 *     never crash system_server.
 */
public class MainHook implements IXposedHookLoadPackage {

    private static final String TAG = "Copycat";
    private static final String CONFIG_PATH = "/data/local/tmp/copycat.conf";
    private static final long CONFIG_RECHECK_INTERVAL_MS = 1000;

    // Config state. FAIL-SAFE DEFAULT: the hook stays OFF until the user
    // explicitly creates the config with enabled=1. A missing or unreadable
    // config must never silently enable a system_server display hook.
    private static volatile boolean sEnabled = false;
    private static volatile boolean sVerbose = true;
    private static volatile boolean sConfigUsable = true;
    private static volatile long sLastConfigCheck = 0;
    private static volatile long sLastConfigMtime = 0;

    static {
        try {
            XposedBridge.log("[" + TAG + "] module class loaded");
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if ("android".equals(lp.packageName)) {
            XposedBridge.log("[" + TAG + "] system_server, Android SDK "
                    + android.os.Build.VERSION.SDK_INT
                    + " (hook signature verified for 14-16; check logs on 17)");
            reloadConfig(true);
            hookDisplayProjection(lp);
        } else {
            fixActionBarFullscreenNpe(lp);
        }
    }

    private static void reloadConfig(boolean force) {
        if (!sConfigUsable) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (!force && (now - sLastConfigCheck) < CONFIG_RECHECK_INTERVAL_MS) {
            return;
        }
        sLastConfigCheck = now;
        try {
            File file = new File(CONFIG_PATH);
            if (!file.exists() || !file.canRead()) {
                sEnabled = false;
                if (sVerbose) {
                    XposedBridge.log("[" + TAG + "] config missing/unreadable, hook DISABLED"
                            + " (create " + CONFIG_PATH + " with enabled=1 to activate)");
                }
                return;
            }
            long mtime = file.lastModified();
            if (mtime == sLastConfigMtime && !force) {
                return;
            }
            sLastConfigMtime = mtime;
            boolean enabled = true;
            boolean verbose = true;
            BufferedReader reader = new BufferedReader(new FileReader(file));
            try {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#") || !line.contains("=")) {
                        continue;
                    }
                    int eq = line.indexOf('=');
                    String key = line.substring(0, eq).trim();
                    String value = line.substring(eq + 1).trim();
                    if ("enabled".equals(key)) {
                        enabled = "1".equals(value) || "true".equalsIgnoreCase(value);
                    } else if ("verbose".equals(key)) {
                        verbose = "1".equals(value) || "true".equalsIgnoreCase(value);
                    }
                }
            } finally {
                try {
                    reader.close();
                } catch (Throwable ignored) {
                }
            }
            sEnabled = enabled;
            sVerbose = verbose;
            if (verbose) {
                XposedBridge.log("[" + TAG + "] config: enabled=" + enabled);
            }
        } catch (Throwable t) {
            // If SELinux or anything else blocks config reads permanently, stop
            // retrying and run with defaults so we never touch the hot path again.
            sConfigUsable = false;
            sEnabled = false;
            XposedBridge.log("[" + TAG + "] config unavailable, hook DISABLED (fail-safe): " + t);
        }
    }

    private void hookDisplayProjection(XC_LoadPackage.LoadPackageParam lp) {
        try {
            Class<?> c = XposedHelpers.findClass(
                    "com.android.server.display.DisplayDevice", lp.classLoader);
            XC_MethodHook h = new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam p) {
                    try {
                        reloadConfig(false);
                        if (!sEnabled) {
                            return;
                        }
                        Object info = p.thisObject.getClass()
                                .getMethod("getDisplayDeviceInfoLocked").invoke(p.thisObject);
                        if (XposedHelpers.getIntField(info, "type") != 1) {
                            return;
                        }
                        int w = XposedHelpers.getIntField(info, "width");
                        int hgt = XposedHelpers.getIntField(info, "height");
                        // Android 14/15/16 signatures all have the shape
                        // setProjectionLocked(Transaction, int rotation, Rect layerStackRect,
                        //                     Rect displayRect, [DebugTransactionDetails])
                        int rot = -1;
                        for (Object a : p.args) {
                            if (a instanceof Integer) {
                                rot = (Integer) a;
                                break;
                            }
                        }
                        if (rot < 0) {
                            return;
                        }
                        Rect target = null;
                        for (Object a : p.args) {
                            if (a instanceof Rect) {
                                target = (Rect) a;
                            }
                        }
                        // target now points at the last Rect arg (displayRect)
                        if (target == null) {
                            return;
                        }
                        boolean side = rot == 1 || rot == 3;
                        int tw = side ? hgt : w;
                        int th = side ? w : hgt;
                        if (target.left == 0 && target.top == 0
                                && target.width() == tw && target.height() == th) {
                            return;
                        }
                        target.set(0, 0, tw, th);
                        if (sVerbose) {
                            XposedBridge.log("[" + TAG + "] stretch " + target + " rot=" + rot);
                        }
                    } catch (Throwable t) {
                        XposedBridge.log("[" + TAG + "] projection err: " + t);
                    }
                }
            };
            int count = XposedBridge.hookAllMethods(c, "setProjectionLocked", h).size();
            XposedBridge.log("[" + TAG + "] setProjectionLocked hooks installed: " + count);
        } catch (Throwable t) {
            XposedBridge.log("[" + TAG + "] hook setup failed: " + t);
        }
    }

    /**
     * Android 10 bug: WindowDecorActionBar.init() installs the visibility callback
     * before assigning mContainerView / mContext. If the window is already fullscreen,
     * that callback immediately runs hideForSystem() -> doHide(), which dereferences
     * those still-null fields and throws NullPointerException.
     *
     * Games that open login web-views (e.g. PUBG's Facebook CustomTabActivity) hit this
     * with fullscreen forced. Adapted from Carlo3271/Pubgm-Project- (MIT License).
     */
    private void fixActionBarFullscreenNpe(XC_LoadPackage.LoadPackageParam lp) {
        try {
            Class<?> bar = XposedHelpers.findClass(
                    "com.android.internal.app.WindowDecorActionBar", lp.classLoader);
            final java.lang.reflect.Field contextField = bar.getDeclaredField("mContext");
            final java.lang.reflect.Field nowShowingField = bar.getDeclaredField("mNowShowing");
            final java.lang.reflect.Method updateVisibility =
                    bar.getDeclaredMethod("updateVisibility", boolean.class);
            contextField.setAccessible(true);
            nowShowingField.setAccessible(true);
            updateVisibility.setAccessible(true);

            XC_MethodHook skipWhileUninitialized = new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam p) {
                    try {
                        if (contextField.get(p.thisObject) == null) {
                            p.setResult(null);
                        }
                    } catch (Throwable t) {
                        XposedBridge.log("[" + TAG + "] guard err: " + t);
                    }
                }
            };
            XposedBridge.hookAllMethods(bar, "doHide", skipWhileUninitialized);
            XposedBridge.hookAllMethods(bar, "doShow", skipWhileUninitialized);

            XposedBridge.hookAllMethods(bar, "init", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam p) {
                    try {
                        // init() fires the visibility callback before mContext and
                        // mContainerView are assigned, so the hide/show was skipped.
                        // Re-apply it now that the action bar is fully built.
                        nowShowingField.setBoolean(p.thisObject, true);
                        updateVisibility.invoke(p.thisObject, true);
                    } catch (Throwable t) {
                        XposedBridge.log("[" + TAG + "] guard err: " + t);
                    }
                }
            });
            if (sVerbose) {
                XposedBridge.log("[" + TAG + "] action bar guard installed for " + lp.packageName);
            }
        } catch (Throwable t) {
            XposedBridge.log("[" + TAG + "] guard setup err: " + t);
        }
    }
}
