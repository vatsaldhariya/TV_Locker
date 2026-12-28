package com.tvlocker.configuration.Data;

import android.content.Context;
import android.content.SharedPreferences;

public class LockPrefs {

    private static final String PREF_NAME = "tv_config_prefs";
    private static final String KEY_ACTIVATED = "is_activated";
    private static final String KEY_LOCKED = "is_locked";
    private static final String KEY_SERIAL = "serial_number";
    private static final String KEY_SECURE_CODE = "secure_code";
    private static final String KEY_SUPPORT_PHONE = "support_phone";

    private static SharedPreferences getPrefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static void saveActivation(Context context, String serial, String secureCode, String supportPhone) {
        getPrefs(context).edit()
                .putBoolean(KEY_ACTIVATED, true)
                .putString(KEY_SERIAL, serial)
                .putString(KEY_SECURE_CODE, secureCode)
                .putString(KEY_SUPPORT_PHONE, supportPhone)
                .apply();
    }

    public static boolean isActivated(Context context) {
        return getPrefs(context).getBoolean(KEY_ACTIVATED, false);
    }

    public static void setLocked(Context context, boolean locked) {
        getPrefs(context).edit().putBoolean(KEY_LOCKED, locked).apply();
    }

    public static boolean isLocked(Context context) {
        return getPrefs(context).getBoolean(KEY_LOCKED, false);
    }

    public static String getSerial(Context context) {
        return getPrefs(context).getString(KEY_SERIAL, "N/A");
    }

    public static String getSecureCode(Context context) {
        return getPrefs(context).getString(KEY_SECURE_CODE, "N/A");
    }

    public static String getSupportPhone(Context context) {
        return getPrefs(context).getString(KEY_SUPPORT_PHONE, "");
    }

    public static void clearAll(Context context) {
        getPrefs(context).edit().clear().apply();
    }
}