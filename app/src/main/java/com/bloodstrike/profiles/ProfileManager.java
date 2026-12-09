package com.bloodstrike.profiles;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Coordinates game detection with display control. Driven by the monitor
 * service calling {@link #update} on every poll with the current foreground
 * package and a timestamp.
 *
 * Behaviour:
 *  - supported game with enabled profile: apply (restore first when another
 *    profile was active); never re-applies while the same game stays active
 *  - unsupported app or disabled profile: starts a grace period, and only
 *    restores once the foreground stays non-game for GRACE_MS. This avoids
 *    restoring when the user briefly opens a permission dialog, the
 *    notification shade or rotates the device
 *  - safe mode (unrecognized device) blocks automatic profile application
 */
public class ProfileManager {

    public static final long GRACE_MS = 5000;

    private final List<GameConfig.Profile> profiles;
    private final DisplayOps display;
    private final BooleanSupplier safeMode;

    private String activePackage = "";
    private boolean pendingExit = false;
    private long pendingSince = 0;
    private boolean safeWarned = false;

    public ProfileManager(List<GameConfig.Profile> profiles, DisplayOps display,
                          BooleanSupplier safeMode) {
        this.profiles = profiles;
        this.display = display;
        this.safeMode = safeMode;
    }

    public synchronized void update(String foreground, long now) {
        String fg = foreground == null ? "" : foreground;
        GameConfig.Profile profile = find(fg);
        if (profile != null && !profile.enabled) {
            // A disabled profile must behave exactly like a non-game package.
            profile = null;
        }
        boolean recognized = profile != null;

        if (recognized && safeMode.getAsBoolean()) {
            if (!safeWarned) {
                Engine.logErrorSafe("safe mode: automatic profiles blocked on unrecognized device");
                safeWarned = true;
            }
            profile = null;
        } else if (recognized) {
            safeWarned = false;
        }

        if (profile != null) {
            pendingExit = false;
            if (fg.equals(activePackage)) {
                return;
            }
            if (!activePackage.isEmpty()) {
                Engine.logSafe("switching games: restoring display for " + activePackage);
                display.restore();
            }
            Engine.logSafe("applying profile: " + profile.label()
                    + " (" + profile.resolution + " @ " + profile.density + ")");
            if (display.apply(profile.resolution, profile.density)) {
                activePackage = fg;
                Engine.logSafe("profile active: " + profile.label());
            } else {
                display.restore();
                activePackage = "";
                Engine.logErrorSafe("profile failed, display restored: " + profile.label());
            }
            return;
        }

        if (activePackage.isEmpty()) {
            return;
        }
        if (!pendingExit) {
            pendingExit = true;
            pendingSince = now;
            Engine.logSafe("left " + activePackage + ", grace period before restore");
            return;
        }
        if (now - pendingSince >= GRACE_MS) {
            if (display.restore()) {
                Engine.logSafe("display restored after leaving " + activePackage);
            } else {
                Engine.logErrorSafe("restoration failed after leaving " + activePackage);
            }
            activePackage = "";
            pendingExit = false;
        }
    }

    public synchronized String activePackage() {
        return activePackage;
    }

    public synchronized void stop() {
        if (!activePackage.isEmpty()) {
            if (display.restore()) {
                Engine.logSafe("watcher stopped, display restored");
            } else {
                Engine.logErrorSafe("watcher stopped, restoration failed - use manual recovery");
            }
            activePackage = "";
        }
        pendingExit = false;
    }

    private GameConfig.Profile find(String packageName) {
        for (GameConfig.Profile p : profiles) {
            if (p.packageName.equals(packageName)) {
                return p;
            }
        }
        return null;
    }
}
