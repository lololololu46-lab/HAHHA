package com.bloodstrike.profiles;

import android.content.Context;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Deque;
import java.util.Locale;

/**
 * Activity and error log. In-memory ring buffer plus a file mirror for
 * diagnosis after a crash. Errors are always recorded; info lines respect
 * the file-logging setting.
 */
public class LogManager {

    private static final int MAX_LINES = 500;

    private final Deque<String> lines = new ArrayDeque<>();
    private final Context context;
    private volatile boolean fileLogging = true;

    public LogManager(Context context) {
        this.context = context.getApplicationContext();
    }

    public void setFileLogging(boolean enabled) {
        fileLogging = enabled;
    }

    public void log(String message) {
        add("INFO", message);
    }

    public void logError(String message) {
        add("ERR ", message);
    }

    private void add(String tag, String message) {
        String stamped = new SimpleDateFormat("HH:mm:ss", Locale.US)
                .format(new Date()) + " [" + tag + "] " + message;
        synchronized (this) {
            lines.addLast(stamped);
            while (lines.size() > MAX_LINES) {
                lines.removeFirst();
            }
        }
        if (fileLogging || tag.startsWith("ERR")) {
            appendToFile(stamped);
        }
    }

    public synchronized String snapshot() {
        StringBuilder sb = new StringBuilder();
        for (String line : lines) {
            sb.append(line).append('\n');
        }
        return sb.toString();
    }

    public synchronized void clearMemory() {
        lines.clear();
    }

    private void appendToFile(String line) {
        try {
            File file = new File(context.getFilesDir(), "activity.log");
            FileWriter w = new FileWriter(file, true);
            w.write(line);
            w.write('\n');
            w.close();
        } catch (IOException ignored) {
        }
    }
}
