package com.bloodstrike.profiles;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Persistent recovery record.
 *
 * Written before every profile application, holding the original effective
 * size/density and whether overrides existed before us. The record is never
 * deleted until restoration has been verified, so it survives app crashes,
 * service kills and phone restarts.
 */
public class RecoveryManager {

    public static class Record {

        public String size;
        public String density;
        public boolean hadSizeOverride;
        public boolean hadDensityOverride;
        public String activeProfile;
        public long timestamp;

        public String describe() {
            String when = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                    .format(new Date(timestamp));
            return (activeProfile == null ? "(no profile)" : activeProfile)
                    + "\nsaved original: " + size + " @ " + density + " DPI"
                    + "\noverrides before session: size=" + (hadSizeOverride ? "yes" : "no")
                    + " density=" + (hadDensityOverride ? "yes" : "no")
                    + "\nsaved at: " + when;
        }
    }

    private static File file(Context context) {
        return new File(context.getFilesDir(), "recovery.record");
    }

    public static boolean hasRecord(Context context) {
        return file(context).exists();
    }

    public static void save(Context context, String size, String density,
                            boolean hadSizeOverride, boolean hadDensityOverride,
                            String activeProfile) {
        StringBuilder sb = new StringBuilder();
        sb.append("size=").append(size).append('\n');
        sb.append("density=").append(density).append('\n');
        sb.append("hadSizeOverride=").append(hadSizeOverride ? 1 : 0).append('\n');
        sb.append("hadDensityOverride=").append(hadDensityOverride ? 1 : 0).append('\n');
        sb.append("activeProfile=").append(activeProfile == null ? "" : activeProfile).append('\n');
        sb.append("timestamp=").append(System.currentTimeMillis()).append('\n');
        try {
            FileWriter w = new FileWriter(file(context), false);
            w.write(sb.toString());
            w.close();
        } catch (IOException e) {
            Engine.logErrorSafe("cannot write recovery record: " + e);
        }
    }

    public static Record read(Context context) {
        File f = file(context);
        if (!f.exists()) {
            return null;
        }
        Record r = new Record();
        try {
            BufferedReader reader = new BufferedReader(new FileReader(f));
            String line;
            while ((line = reader.readLine()) != null) {
                int eq = line.indexOf('=');
                if (eq < 0) {
                    continue;
                }
                String key = line.substring(0, eq);
                String value = line.substring(eq + 1);
                if ("size".equals(key)) {
                    r.size = value;
                } else if ("density".equals(key)) {
                    r.density = value;
                } else if ("hadSizeOverride".equals(key)) {
                    r.hadSizeOverride = "1".equals(value);
                } else if ("hadDensityOverride".equals(key)) {
                    r.hadDensityOverride = "1".equals(value);
                } else if ("activeProfile".equals(key)) {
                    r.activeProfile = value.isEmpty() ? null : value;
                } else if ("timestamp".equals(key)) {
                    try {
                        r.timestamp = Long.parseLong(value);
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            reader.close();
            return r;
        } catch (IOException e) {
            Engine.logErrorSafe("cannot read recovery record: " + e);
            return null;
        }
    }

    public static void clear(Context context) {
        try {
            file(context).delete();
        } catch (Exception ignored) {
        }
    }
}
