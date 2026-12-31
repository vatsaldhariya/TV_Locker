package com.tvlocker.configuration;

import android.app.Application;
import android.content.SharedPreferences;
import android.util.Log;

public class Configuration extends Application {
    public static final String PREF_CRASH = "tv_crash_log";
    public static final String KEY_LAST_CRASH = "last_crash";

    @Override
    public void onCreate() {
        super.onCreate();

        final Thread.UncaughtExceptionHandler defaultHandler =
                Thread.getDefaultUncaughtExceptionHandler();

        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            String trace = throwable.getClass().getSimpleName() + ": "
                    + throwable.getMessage() + "\n\n"
                    + Log.getStackTraceString(throwable);

            SharedPreferences prefs = getSharedPreferences(PREF_CRASH, MODE_PRIVATE);
            prefs.edit().putString(KEY_LAST_CRASH, trace).commit();

            if (defaultHandler != null) {
                defaultHandler.uncaughtException(thread, throwable);
            }
        });
    }
}