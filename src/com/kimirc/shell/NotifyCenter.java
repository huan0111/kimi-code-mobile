package com.kimirc.shell;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class NotifyCenter {

    private static final String TAG = "KA01Remote";
    private static final String CHANNEL_SOUND = "rc_alerts";
    private static final String CHANNEL_SILENT = "rc_alerts_silent";
    private static final String ASKED_FILE = "notify_permission_asked";
    private static volatile boolean deniedInProcess;

    private NotifyCenter() {
    }

    static String permissionState(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return "granted";
        }
        if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) {
            return "granted";
        }
        return deniedInProcess ? "denied" : "default";
    }

    static void rememberDenied() {
        deniedInProcess = true;
    }

    static boolean shouldAsk(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return false;
        }
        return "default".equals(permissionState(context)) && !askedFile(context).exists();
    }

    static void markAsked(Context context) {
        try (FileOutputStream out = new FileOutputStream(askedFile(context))) {
            out.write("1".getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignored) {
        }
    }

    static void show(WebActivity host, String tag, boolean silent) {
        if (tag == null || tag.isEmpty()) {
            return;
        }
        if (!"granted".equals(permissionState(host))) {
            Log.i(TAG, "notify dropped: permission not granted");
            return;
        }
        ensureChannels(host);
        NotificationManager manager =
                (NotificationManager) host.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }
        String title = host.getString(R.string.notify_generic_title);
        String body = host.getString(R.string.notify_masked_body);
        Notification.Builder builder = new Notification.Builder(host,
                silent ? CHANNEL_SILENT : CHANNEL_SOUND)
                .setSmallIcon(R.drawable.ic_stat_notify)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setShowWhen(true)
                .setWhen(System.currentTimeMillis())
                .setVisibility(Notification.VISIBILITY_SECRET)
                .setContentIntent(PendingIntent.getActivity(host, tag.hashCode(),
                        host.notificationIntent(tag),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        Bitmap largeIcon = BitmapFactory.decodeResource(host.getResources(),
                R.drawable.ic_notify_large);
        if (largeIcon != null) {
            builder.setLargeIcon(largeIcon);
        }
        manager.notify(tag.hashCode(), builder.build());
        Log.i(TAG, "notify shown, silent=" + silent);
    }

    static void cancel(Context context, String tag) {
        if (tag == null || tag.isEmpty()) {
            return;
        }
        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.cancel(tag.hashCode());
        }
    }

    static void ensureChannels(Context context) {
        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }
        if (manager.getNotificationChannel(CHANNEL_SOUND) == null) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_SOUND,
                    context.getString(R.string.notify_channel_sound),
                    NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription(context.getString(R.string.notify_channel_sound_desc));
            channel.setLockscreenVisibility(Notification.VISIBILITY_SECRET);
            manager.createNotificationChannel(channel);
        }
        if (manager.getNotificationChannel(CHANNEL_SILENT) == null) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_SILENT,
                    context.getString(R.string.notify_channel_silent),
                    NotificationManager.IMPORTANCE_LOW);
            channel.setDescription(context.getString(R.string.notify_channel_silent_desc));
            channel.setSound(null, null);
            channel.setLockscreenVisibility(Notification.VISIBILITY_SECRET);
            manager.createNotificationChannel(channel);
        }
    }

    private static File askedFile(Context context) {
        return new File(context.getApplicationContext().getFilesDir(), ASKED_FILE);
    }
}
