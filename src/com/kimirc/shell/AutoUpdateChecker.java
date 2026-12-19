package com.kimirc.shell;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.lang.ref.WeakReference;

final class AutoUpdateChecker {

    interface Listener {
        void onUpdateState();
    }

    private static final Object LOCK = new Object();
    private static final int TIMEOUT_MS = 4000;
    private static boolean running;
    private static WeakReference<Listener> listener = new WeakReference<Listener>(null);

    private AutoUpdateChecker() {
    }

    static void check(Context context, Listener updateListener) {
        final Context app = context.getApplicationContext();
        final long token;
        synchronized (LOCK) {
            if (updateListener != null) {
                listener = new WeakReference<Listener>(updateListener);
            }
            if (running || !UpdateStore.autoCheckEnabled(app) || !UpdateChecker.hasSources(app)) {
                return;
            }
            long elapsed = System.currentTimeMillis() - UpdateStore.lastCheck(app);
            if (elapsed >= 0L && elapsed < UpdateStore.AUTO_CHECK_INTERVAL_MS) {
                return;
            }
            running = true;
            UpdateStore.markChecked(app);
            token = UpdateStore.newCheckToken();
        }
        Thread worker = new Thread(new Runnable() {
            @Override
            public void run() {
                complete(app, token);
            }
        }, "kimi-code-mobile-auto-update");
        worker.start();
    }

    private static void complete(Context context, long token) {
        UpdateChecker.Info info = null;
        UpdateChecker.Config config = UpdateChecker.config(context);
        if (!config.cnbManifest.isEmpty()) {
            try {
                info = UpdateChecker.fetch(context, UpdateChecker.SOURCE_CNB, TIMEOUT_MS);
            } catch (UpdateChecker.Failure | RuntimeException ignored) {
            }
        }
        if (info == null && !config.githubApi.isEmpty()) {
            try {
                info = UpdateChecker.fetch(context, UpdateChecker.SOURCE_GITHUB, TIMEOUT_MS);
            } catch (UpdateChecker.Failure | RuntimeException ignored) {
            }
        }
        UpdateStore.applyResult(context, token, info, true);
        Listener current;
        synchronized (LOCK) {
            running = false;
            current = listener.get();
        }
        if (current != null) {
            final Listener callback = current;
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override
                public void run() {
                    callback.onUpdateState();
                }
            });
        }
    }
}
