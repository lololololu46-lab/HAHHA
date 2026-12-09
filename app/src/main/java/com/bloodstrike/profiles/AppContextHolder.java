package com.bloodstrike.profiles;

import android.content.Context;

/** Static application context for logging from non-Activity classes. */
public final class AppContextHolder {

    private static volatile Context appContext;

    private AppContextHolder() {
    }

    public static void init(Context context) {
        appContext = context.getApplicationContext();
    }

    public static Context get() {
        if (appContext == null) {
            throw new IllegalStateException("AppContextHolder not initialised");
        }
        return appContext;
    }
}
