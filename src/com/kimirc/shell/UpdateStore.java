package com.kimirc.shell;

import android.content.Context;
import android.content.SharedPreferences;

// 只在主进程使用，记录自动检查节奏及待查看的新版本红点。
public final class UpdateStore {

    public static final long AUTO_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L;

    private static final String PREFS_NAME = "update";
    private static final String KEY_AUTO_CHECK = "auto_check";
    private static final String KEY_LAST_CHECK = "last_check";
    private static final String KEY_SKIPPED_TAG = "skipped_tag";
    private static final String KEY_AVAILABLE_TAG = "available_tag";
    private static final String KEY_AVAILABLE_CODE = "available_code";

    private UpdateStore() {
    }

    public static boolean autoCheckEnabled(Context context) {
        return prefs(context).getBoolean(KEY_AUTO_CHECK, true);
    }

    public static void setAutoCheckEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_AUTO_CHECK, enabled).apply();
    }

    public static long lastCheck(Context context) {
        return prefs(context).getLong(KEY_LAST_CHECK, 0L);
    }

    public static void markChecked(Context context) {
        prefs(context).edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply();
    }

    public static boolean isSkipped(Context context, String tag) {
        return tag != null && !tag.isEmpty()
                && tag.equals(prefs(context).getString(KEY_SKIPPED_TAG, ""));
    }

    public static void skip(Context context, String tag) {
        prefs(context).edit().putString(KEY_SKIPPED_TAG, tag == null ? "" : tag).apply();
    }

    public static void setAvailable(Context context, UpdateChecker.Info info) {
        prefs(context).edit()
                .putString(KEY_AVAILABLE_TAG, info == null ? "" : info.tag)
                .putLong(KEY_AVAILABLE_CODE, info == null ? 0L : info.versionCode)
                .apply();
    }

    public static boolean hasAvailable(Context context) {
        return !prefs(context).getString(KEY_AVAILABLE_TAG, "").isEmpty()
                && prefs(context).getLong(KEY_AVAILABLE_CODE, 0L)
                > UpdateChecker.installedVersionCode(context);
    }

    public static void clearAvailable(Context context) {
        prefs(context).edit()
                .putString(KEY_AVAILABLE_TAG, "")
                .putLong(KEY_AVAILABLE_CODE, 0L)
                .apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
