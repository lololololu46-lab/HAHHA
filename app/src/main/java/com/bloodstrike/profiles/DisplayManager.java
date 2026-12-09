package com.bloodstrike.profiles;

import android.content.Context;

/**
 * Real display operations through the root shell, with recovery records and
 * verification on every apply and restore.
 *
 * Safety behaviour:
 *  - apply() writes wm size + wm density, then reads the state back and
 *    compares requested vs actual; a mismatch is a failure, never a success
 *  - applyProfile() validates, saves the recovery record, applies and
 *    rolls back on failure
 *  - restore() prefers recorded previous overrides and only uses reset
 *    when no override existed; it verifies the result and only then clears
 *    the recovery record
 */
public class DisplayManager implements DisplayOps {

    private final Context context;

    public DisplayManager(Context context) {
        this.context = context.getApplicationContext();
    }

    public static class DisplayState {

        public boolean ok;
        public String physicalSize;
        public String overrideSize;
        public String effectiveSize;
        public String physicalDensity;
        public String overrideDensity;
        public String effectiveDensity;
    }

    public DisplayState readState() {
        DisplayState s = new DisplayState();
        RootManager.Result size = RootManager.get().exec("wm size");
        RootManager.Result dens = RootManager.get().exec("wm density");
        s.ok = size.success && dens.success;
        s.physicalSize = extract(size.output, "Physical size: ");
        s.overrideSize = extract(size.output, "Override size: ");
        s.physicalDensity = extract(dens.output, "Physical density: ");
        s.overrideDensity = extract(dens.output, "Override density: ");
        s.effectiveSize = s.overrideSize != null ? s.overrideSize : s.physicalSize;
        s.effectiveDensity = s.overrideDensity != null ? s.overrideDensity : s.physicalDensity;
        if (!s.ok) {
            Engine.logErrorSafe("cannot read display state: " + size.error + " / " + dens.error);
        }
        return s;
    }

    private static String extract(String source, String prefix) {
        if (source == null) {
            return null;
        }
        for (String line : source.split("\n")) {
            int idx = line.indexOf(prefix);
            if (idx >= 0) {
                return line.substring(idx + prefix.length()).trim();
            }
        }
        return null;
    }

    @Override
    public boolean apply(String resolution, int density) {
        RootManager.Result size = RootManager.get().exec("wm size " + resolution);
        if (!size.success) {
            Engine.logErrorSafe("wm size failed: " + size.error);
            return false;
        }
        RootManager.Result dens = RootManager.get().exec("wm density " + density);
        if (!dens.success) {
            Engine.logErrorSafe("wm density failed: " + dens.error);
            return false;
        }
        DisplayState after = readState();
        boolean sizeOk = resolution.equals(after.effectiveSize);
        boolean densOk = String.valueOf(density).equals(after.effectiveDensity);
        if (!sizeOk || !densOk) {
            Engine.logErrorSafe("verification failed: requested " + resolution + " @ " + density
                    + ", actual " + after.effectiveSize + " @ " + after.effectiveDensity);
            return false;
        }
        Engine.logSafe("display verified: " + resolution + " @ " + density + " DPI");
        return true;
    }

    /** Validates, saves the recovery record, applies, and rolls back on any failure. */
    public boolean applyProfile(GameConfig.Profile profile) {
        String problem = ValidationManager.validateProfile(profile);
        if (problem != null) {
            Engine.logErrorSafe("profile invalid: " + problem);
            return false;
        }
        DisplayState before = readState();
        if (!before.ok || before.effectiveSize == null || before.effectiveDensity == null) {
            Engine.logErrorSafe("refusing to apply: cannot read current display state");
            return false;
        }
        RecoveryManager.save(context, before.effectiveSize, before.effectiveDensity,
                before.overrideSize != null, before.overrideDensity != null,
                profile.label());
        Engine.logSafe("recovery record saved: " + before.effectiveSize
                + " @ " + before.effectiveDensity + " DPI");
        if (!apply(profile.resolution, profile.density)) {
            Engine.logErrorSafe("apply failed, rolling back");
            restore();
            return false;
        }
        return true;
    }

    @Override
    public boolean restore() {
        RecoveryManager.Record rec = RecoveryManager.read(context);
        boolean ok = true;
        if (rec != null && rec.hadSizeOverride && rec.size != null) {
            ok &= execChecked("wm size " + rec.size, "restore size");
        } else {
            ok &= execChecked("wm size reset", "reset size");
        }
        if (rec != null && rec.hadDensityOverride && rec.density != null) {
            ok &= execChecked("wm density " + rec.density, "restore density");
        } else {
            ok &= execChecked("wm density reset", "reset density");
        }
        DisplayState after = readState();
        if (!after.ok) {
            Engine.logErrorSafe("cannot verify restoration (readback failed)");
            return false;
        }
        boolean sizeVerified = rec != null && rec.hadSizeOverride
                ? rec.size.equals(after.overrideSize)
                : after.overrideSize == null;
        boolean densVerified = rec != null && rec.hadDensityOverride
                ? rec.density.equals(after.overrideDensity)
                : after.overrideDensity == null;
        if (sizeVerified && densVerified) {
            RecoveryManager.clear(context);
            Engine.logSafe("restoration verified, recovery record cleared");
            return true;
        }
        Engine.logErrorSafe("restoration NOT verified: size=" + after.effectiveSize
                + " density=" + after.effectiveDensity + " (recovery record kept)");
        return false;
    }

    private boolean execChecked(String command, String what) {
        RootManager.Result r = RootManager.get().exec(command);
        if (!r.success) {
            Engine.logErrorSafe(what + " failed: " + r.error);
            return false;
        }
        return true;
    }
}
