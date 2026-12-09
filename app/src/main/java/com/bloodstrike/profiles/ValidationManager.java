package com.bloodstrike.profiles;

/** Validation of user-entered profile values. Pure logic, unit-testable. */
public class ValidationManager {

    public static final int MIN_DIMENSION = 200;
    public static final int MAX_DIMENSION = 8192;
    public static final int MIN_DENSITY = 100;
    public static final int MAX_DENSITY = 800;

    private ValidationManager() {
    }

    /** @return null when the resolution is acceptable, otherwise the reason. */
    public static String validateResolution(String resolution) {
        if (resolution == null || resolution.trim().isEmpty()) {
            return "resolution is empty";
        }
        String r = resolution.trim();
        if (!r.matches("\\d+x\\d+")) {
            return "resolution must look like 1080x2340";
        }
        String[] parts = r.split("x");
        int w;
        int h;
        try {
            w = Integer.parseInt(parts[0]);
            h = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return "resolution numbers are too large";
        }
        if (w < MIN_DIMENSION || w > MAX_DIMENSION) {
            return "width must be " + MIN_DIMENSION + ".." + MAX_DIMENSION;
        }
        if (h < MIN_DIMENSION || h > MAX_DIMENSION) {
            return "height must be " + MIN_DIMENSION + ".." + MAX_DIMENSION;
        }
        return null;
    }

    /** @return null when the density is acceptable, otherwise the reason. */
    public static String validateDensity(int density) {
        if (density < MIN_DENSITY || density > MAX_DENSITY) {
            return "density must be " + MIN_DENSITY + ".." + MAX_DENSITY;
        }
        return null;
    }

    /** @return null when the profile is structurally valid, otherwise the reason. */
    public static String validateProfile(GameConfig.Profile profile) {
        if (profile == null) {
            return "profile is missing";
        }
        if (profile.name == null || profile.name.trim().isEmpty()) {
            return "profile has no name";
        }
        if (profile.packageName == null || !profile.packageName.matches("[A-Za-z0-9_.]+")) {
            return "profile has an invalid package name";
        }
        String res = validateResolution(profile.resolution);
        if (res != null) {
            return res;
        }
        return validateDensity(profile.density);
    }
}
