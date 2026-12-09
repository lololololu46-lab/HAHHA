package com.bloodstrike.profiles;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;

/**
 * Foreground monitor that drives ProfileManager.
 *
 * Polls UsageStatsManager events every 2 s. If Usage Access is revoked
 * mid-run the service stops itself and restores the display, so the device
 * is never left modified by a half-running watcher.
 */
public class GameMonitorService extends Service {

    private static final String CHANNEL_ID = "watcher";
    private static final int NOTIFICATION_ID = 1;
    private static final long POLL_MS = 2000;
    private static final long EVENT_WINDOW_MS = 15000;

    public static volatile boolean running = false;

    private HandlerThread thread;
    private Handler handler;
    private UsageStatsManager usageManager;

    private final Runnable poll = new Runnable() {
        @Override
        public void run() {
            try {
                if (!hasUsageAccess()) {
                    Engine.logErrorSafe("usage access revoked, stopping watcher");
                    stopSelf();
                    return;
                }
                String fg = latestForeground();
                Engine.profiles.update(fg, System.currentTimeMillis());
            } catch (Throwable t) {
                Engine.logErrorSafe("watcher error: " + t);
            } finally {
                if (running) {
                    handler.postDelayed(this, POLL_MS);
                }
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        Engine.init(this);
        usageManager = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        thread = new HandlerThread("GameMonitor");
        thread.start();
        handler = new Handler(thread.getLooper());
        running = true;
        Engine.logSafe("monitor service created");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startAsForeground();
        handler.removeCallbacks(poll);
        handler.post(poll);
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        if (handler != null) {
            handler.removeCallbacks(poll);
        }
        if (thread != null) {
            thread.quitSafely();
        }
        Engine.profiles.stop();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void startAsForeground() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                    "Game monitor", NotificationManager.IMPORTANCE_LOW);
            nm.createNotificationChannel(channel);
        }
        Notification notification = new Notification.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.app_name))
                .setContentText("Watching for Blood Strike Global")
                .setSmallIcon(android.R.drawable.ic_menu_manage)
                .setOngoing(true)
                .build();
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    private boolean hasUsageAccess() {
        android.app.AppOpsManager ops = (android.app.AppOpsManager)
                getSystemService(Context.APP_OPS_SERVICE);
        if (ops == null) {
            return false;
        }
        int mode = ops.checkOpNoThrow(
                android.app.AppOpsManager.OPSTR_PACKAGE_USAGE_STATS,
                android.os.Process.myUid(), getPackageName());
        return mode == android.app.AppOpsManager.MODE_ALLOWED;
    }

    private String latestForeground() {
        long now = System.currentTimeMillis();
        UsageEvents events = usageManager.queryEvents(now - EVENT_WINDOW_MS, now);
        UsageEvents.Event event = new UsageEvents.Event();
        String foreground = null;
        while (events.hasNextEvent()) {
            events.getNextEvent(event);
            if (event.getEventType() == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                foreground = event.getPackageName();
            } else if (event.getEventType() == UsageEvents.Event.MOVE_TO_BACKGROUND
                    && foreground != null && foreground.equals(event.getPackageName())) {
                foreground = null;
            }
        }
        return foreground;
    }
}
