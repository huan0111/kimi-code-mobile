package com.kimirc.shell;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.SharedPreferences;

import java.util.List;

/** Only used in the main process. Never copy the pairing URL to preferences. */
final class StartupStore {
    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("startup", Context.MODE_PRIVATE);
    }

    static boolean secure(Context context) {
        KeyguardManager manager = (KeyguardManager) context.getSystemService(Context.KEYGUARD_SERVICE);
        return manager != null && manager.isDeviceSecure();
    }

    static void initialize(Context context) {
        SharedPreferences settings = prefs(context);
        if (!settings.contains("app_lock")) {
            // Run before AccountStore.active() creates the initial account.
            boolean existing = !AccountStore.load(context).isEmpty();
            settings.edit().putBoolean("app_lock", existing && secure(context)).apply();
        }
    }

    static boolean locked(Context context) {
        return prefs(context).getBoolean("app_lock", false);
    }

    static void setLocked(Context context, boolean enabled) {
        prefs(context).edit().putBoolean("app_lock", enabled).apply();
    }

    private static String name(String account) {
        return "recent_device_" + account;
    }

    static void remember(Context context, String account, String key) {
        prefs(context).edit().putString(name(account), key).apply();
    }

    static void forget(Context context, String account, String url) {
        SharedPreferences settings = prefs(context);
        if (url == null || WebActivity.connectionKey(account, url).equals(settings.getString(name(account), ""))) {
            settings.edit().remove(name(account)).apply();
        }
    }

    static DeviceStore.Device last(Context context, String account) {
        String wanted = prefs(context).getString(name(account), "");
        List<DeviceStore.Device> devices = DeviceStore.load(context, account);
        if (wanted.isEmpty()) return devices.size() == 1 ? devices.get(0) : null;
        for (DeviceStore.Device device : devices) {
            if (wanted.equals(WebActivity.connectionKey(account, device.url))) return device;
        }
        return null;
    }
}
