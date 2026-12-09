package com.bloodstrike.profiles;

import android.content.Context;

import java.util.function.BooleanSupplier;

/**
 * Shared singletons for the activity and the monitor service.
 * Construction is cheap and root-free; anything that shells out happens on
 * background threads in the callers.
 */
public final class Engine {

    public static volatile LogManager log;
    public static volatile SettingsManager settings;
    public static volatile DisplayManager display;
    public static volatile ProfileManager profiles;
    public static volatile boolean safeMode = false;
    public static volatile boolean deviceCollected = false;

    private Engine() {
    }

    public static synchronized void init(Context context) {
        if (log != null) {
            return;
        }
        Context app = context.getApplicationContext();
        LogManager theLog = new LogManager(app);
        SettingsManager theSettings = new SettingsManager(app);
        theLog.setFileLogging(theSettings.fileLogging());
        DisplayManager theDisplay = new DisplayManager(app);
        ProfileManager theProfiles = new ProfileManager(
                theSettings.loadProfiles(), theDisplay, new BooleanSupplier() {
            @Override
            public boolean getAsBoolean() {
                return safeMode;
            }
        });
        log = theLog;
        settings = theSettings;
        display = theDisplay;
        profiles = theProfiles;
        theLog.log("engine started");
    }

    /** Null-safe logging helpers for components that may run before init(). */
    public static void logSafe(String message) {
        LogManager l = log;
        if (l != null) {
            l.log(message);
        }
    }

    public static void logErrorSafe(String message) {
        LogManager l = log;
        if (l != null) {
            l.logError(message);
        }
    }

    /** Collects device information on a background thread and updates safe mode. */
    public static void collectDeviceAsync(final Context context) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                DeviceInfo info = DeviceInfo.collect(context);
                safeMode = !info.recognized;
                deviceCollected = true;
                if (!info.recognized) {
                    logErrorSafe("safe mode: device " + info.model + " not recognized");
                }
            }
        }, "DeviceInfo").start();
    }
}
