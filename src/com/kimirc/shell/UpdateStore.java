package com.kimirc.shell;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.concurrent.atomic.AtomicLong;

// 只在主进程使用，记录自动检查节奏及待查看的新版本红点。
public final class UpdateStore {

    public static final long AUTO_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L;

    private static final String PREFS_NAME = "update";
    private static final String KEY_AUTO_CHECK = "auto_check";
    private static final String KEY_LAST_CHECK = "last_check";
    private static final String KEY_SKIPPED_TAG = "skipped_tag";
    private static final String KEY_AVAILABLE_TAG = "available_tag";
    private static final String KEY_AVAILABLE_CODE = "available_code";
    private static final String KEY_AVAILABLE_SOURCE = "available_source";
    private static final String KEY_AVAILABLE_VERSION = "available_version";
    private static final String KEY_AVAILABLE_NOTES = "available_notes";
    private static final String KEY_AVAILABLE_PAGE = "available_page";
    private static final String KEY_AVAILABLE_APK_URL = "available_apk_url";
    private static final String KEY_AVAILABLE_APK_NAME = "available_apk_name";
    private static final String KEY_AVAILABLE_SIZE = "available_size";
    private static final String KEY_AVAILABLE_SHA = "available_sha";

    private static final AtomicLong CHECK_SEQUENCE = new AtomicLong();
    private static long newestAppliedCheck;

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

    public static long newCheckToken() {
        return CHECK_SEQUENCE.incrementAndGet();
    }

    public static synchronized boolean applyResult(Context context, long token,
            UpdateChecker.Info info, boolean automatic) {
        if (token < newestAppliedCheck) {
            return false;
        }
        newestAppliedCheck = token;
        if (info == null || automatic && !autoCheckEnabled(context)) {
            return true;
        }
        if (!UpdateChecker.isNewer(context, info) || automatic && isSkipped(context, info.tag)) {
            clearAvailable(context);
        } else {
            setAvailable(context, info);
        }
        return true;
    }

    public static boolean isSkipped(Context context, String tag) {
        return tag != null && !tag.isEmpty()
                && tag.equals(prefs(context).getString(KEY_SKIPPED_TAG, ""));
    }

    public static void skip(Context context, String tag) {
        prefs(context).edit().putString(KEY_SKIPPED_TAG, tag == null ? "" : tag).apply();
    }

    public static void setAvailable(Context context, UpdateChecker.Info info) {
        if (info == null) {
            clearAvailable(context);
            return;
        }
        prefs(context).edit()
                .putString(KEY_AVAILABLE_TAG, info.tag)
                .putLong(KEY_AVAILABLE_CODE, info.versionCode)
                .putInt(KEY_AVAILABLE_SOURCE, info.source)
                .putString(KEY_AVAILABLE_VERSION, info.versionName)
                .putString(KEY_AVAILABLE_NOTES, info.notes)
                .putString(KEY_AVAILABLE_PAGE, info.pageUrl)
                .putString(KEY_AVAILABLE_APK_URL, info.apkUrl)
                .putString(KEY_AVAILABLE_APK_NAME, info.apkName)
                .putLong(KEY_AVAILABLE_SIZE, info.size)
                .putString(KEY_AVAILABLE_SHA, info.sha256)
                .apply();
    }

    public static UpdateChecker.Info available(Context context) {
        SharedPreferences prefs = prefs(context);
        String tag = prefs.getString(KEY_AVAILABLE_TAG, "");
        long code = prefs.getLong(KEY_AVAILABLE_CODE, 0L);
        if (tag.isEmpty() || code <= UpdateChecker.installedVersionCode(context)
                || isSkipped(context, tag)) {
            return null;
        }
        UpdateChecker.Info info = new UpdateChecker.Info();
        info.tag = tag;
        info.versionCode = code;
        info.source = prefs.getInt(KEY_AVAILABLE_SOURCE, UpdateChecker.SOURCE_CNB);
        info.versionName = prefs.getString(KEY_AVAILABLE_VERSION, "");
        info.notes = prefs.getString(KEY_AVAILABLE_NOTES, "");
        info.pageUrl = prefs.getString(KEY_AVAILABLE_PAGE, "");
        info.apkUrl = prefs.getString(KEY_AVAILABLE_APK_URL, "");
        info.apkName = prefs.getString(KEY_AVAILABLE_APK_NAME, "");
        info.size = prefs.getLong(KEY_AVAILABLE_SIZE, 0L);
        info.sha256 = prefs.getString(KEY_AVAILABLE_SHA, "");
        return info;
    }

    public static boolean hasAvailable(Context context) {
        return available(context) != null;
    }

    public static synchronized void clearAvailableForTag(Context context, String tag) {
        if (tag != null && tag.equals(prefs(context).getString(KEY_AVAILABLE_TAG, ""))) {
            clearAvailable(context);
        }
    }

    public static void clearAvailable(Context context) {
        prefs(context).edit()
                .putString(KEY_AVAILABLE_TAG, "")
                .putLong(KEY_AVAILABLE_CODE, 0L)
                .putInt(KEY_AVAILABLE_SOURCE, UpdateChecker.SOURCE_CNB)
                .putString(KEY_AVAILABLE_VERSION, "")
                .putString(KEY_AVAILABLE_NOTES, "")
                .putString(KEY_AVAILABLE_PAGE, "")
                .putString(KEY_AVAILABLE_APK_URL, "")
                .putString(KEY_AVAILABLE_APK_NAME, "")
                .putLong(KEY_AVAILABLE_SIZE, 0L)
                .putString(KEY_AVAILABLE_SHA, "")
                .apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
