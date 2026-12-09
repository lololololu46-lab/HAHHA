package com.bloodstrike.profiles;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/**
 * Persistent user settings. Editing a setting never changes the display on
 * its own - an explicit Apply action is always required (enforced by the UI).
 */
public class SettingsManager {

    private final SharedPreferences prefs;

    public SettingsManager(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences("bloodstrike_settings", Context.MODE_PRIVATE);
    }

    public boolean autoDetection() {
        return prefs.getBoolean("auto_detection", false);
    }

    public void setAutoDetection(boolean value) {
        prefs.edit().putBoolean("auto_detection", value).apply();
    }

    public boolean restoreOnExit() {
        return prefs.getBoolean("restore_on_exit", true);
    }

    public void setRestoreOnExit(boolean value) {
        prefs.edit().putBoolean("restore_on_exit", value).apply();
    }

    public boolean fileLogging() {
        return prefs.getBoolean("file_logging", true);
    }

    public void setFileLogging(boolean value) {
        prefs.edit().putBoolean("file_logging", value).apply();
    }

    public boolean profileEnabled(String packageName) {
        return prefs.getBoolean("enabled_" + packageName, false);
    }

    public void setProfileEnabled(String packageName, boolean value) {
        prefs.edit().putBoolean("enabled_" + packageName, value).apply();
    }

    public String profileResolution(String packageName, String defaultValue) {
        return prefs.getString("res_" + packageName, defaultValue);
    }

    public void setProfileResolution(String packageName, String value) {
        prefs.edit().putString("res_" + packageName, value).apply();
    }

    public int profileDensity(String packageName, int defaultValue) {
        return prefs.getInt("den_" + packageName, defaultValue);
    }

    public void setProfileDensity(String packageName, int value) {
        prefs.edit().putInt("den_" + packageName, value).apply();
    }

    /** Merges the built-in defaults with user edits. Profiles stay disabled unless enabled in settings. */
    public List<GameConfig.Profile> loadProfiles() {
        List<GameConfig.Profile> result = new ArrayList<>();
        for (GameConfig.Profile def : GameConfig.defaults()) {
            GameConfig.Profile p = new GameConfig.Profile(def.name, def.packageName,
                    def.resolution, def.density, def.enabled);
            p.resolution = profileResolution(p.packageName, def.resolution);
            p.density = profileDensity(p.packageName, def.density);
            p.enabled = profileEnabled(p.packageName);
            p.restoreOnExit = restoreOnExit();
            p.autoActivate = autoDetection();
            result.add(p);
        }
        return result;
    }
}
