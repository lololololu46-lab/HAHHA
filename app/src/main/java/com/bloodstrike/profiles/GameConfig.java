package com.bloodstrike.profiles;

import java.util.ArrayList;
import java.util.List;

/**
 * Game definition and editable profile. This project supports Blood Strike
 * Global ONLY (package com.netease.newspike).
 *
 * The profile starts disabled with an unverified starting value (per spec):
 * the user must test it manually before enabling automatic switching.
 */
public class GameConfig {

    public static final String BLOOD_STRIKE = "com.netease.newspike";

    public static final String REFRESH_SYSTEM = "system";

    public static class Profile {

        public String name;
        public final String packageName;
        public String resolution;
        public int density;
        public boolean enabled;
        public String refreshPreference;
        public boolean autoActivate;
        public boolean restoreOnExit;

        public Profile(String name, String packageName, String resolution,
                       int density, boolean enabled) {
            this.name = name;
            this.packageName = packageName;
            this.resolution = resolution;
            this.density = density;
            this.enabled = enabled;
            this.refreshPreference = REFRESH_SYSTEM;
            this.autoActivate = true;
            this.restoreOnExit = true;
        }

        public String label() {
            return name;
        }
    }

    public static Profile bloodDefault() {
        // Starting value from the project spec - NOT verified on device yet.
        return new Profile("Blood Strike Global", BLOOD_STRIKE, "1080x2340", 300, false);
    }

    public static List<Profile> defaults() {
        List<Profile> list = new ArrayList<>();
        list.add(bloodDefault());
        return list;
    }

    public static Profile defaultFor(String packageName) {
        if (BLOOD_STRIKE.equals(packageName)) {
            return bloodDefault();
        }
        return null;
    }
}
