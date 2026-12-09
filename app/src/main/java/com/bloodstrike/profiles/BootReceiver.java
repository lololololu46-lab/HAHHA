package com.bloodstrike.profiles;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * Startup recovery check. If a recovery record survived a restart (meaning
 * the display may still be modified), the user gets a notification pointing
 * at the app - the actual restore is one tap away, nothing changes silently.
 */
public class BootReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "recovery";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            return;
        }
        if (!RecoveryManager.hasRecord(context)) {
            return;
        }
        NotificationManager nm = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL_ID,
                    "Display recovery", NotificationManager.IMPORTANCE_HIGH));
        }
        Intent open = new Intent(context, MainActivity.class);
        PendingIntent pending = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification notification = new Notification.Builder(context, CHANNEL_ID)
                .setContentTitle(context.getString(R.string.app_name))
                .setContentText("Display profile session was interrupted. Tap to restore your original display.")
                .setSmallIcon(android.R.drawable.ic_menu_revert)
                .setContentIntent(pending)
                .setAutoCancel(true)
                .build();
        nm.notify(2, notification);
    }
}
