package com.bloodstrike.profiles;

public class GameDetector {

    public static String identify(String packageName) {
        GameConfig.Profile profile = GameConfig.defaultFor(packageName);
        return profile == null ? "Unknown" : profile.label();
    }

    public static boolean isSupported(String packageName) {
        return GameConfig.defaultFor(packageName) != null;
    }
}
