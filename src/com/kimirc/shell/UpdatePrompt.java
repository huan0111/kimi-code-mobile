package com.kimirc.shell;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.provider.Settings;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

// 检查只取元数据；查看更新内容并主动确认后才下载，下载后可重试或取消。
final class UpdatePrompt {

    static final int REQUEST_LOCAL_APK = 73;
    private static final int CHECK_TIMEOUT_MS = 8000;
    private static final int SILENT_TIMEOUT_MS = 4000;

    private final Activity activity;
    private final Runnable updateBadgeChanged;
    private volatile boolean checking;
    private Thread worker;
    private UpdateInstaller installer;
    private AlertDialog dialog;
    private AlertDialog progressDialog;
    private TextView progressDetail;
    private ProgressBar progressBar;
    private Uri pendingLocalInstall;
    private UpdateChecker.Info pendingNetworkInstall;
    private boolean keepPendingInstall;
    private boolean destroyed;
    private boolean verified;
    private Runnable checkFinished;
    private long checkToken;

    UpdatePrompt(Activity activity, Runnable updateBadgeChanged) {
        this.activity = activity;
        this.updateBadgeChanged = updateBadgeChanged;
    }

    void onResume() {
        if (destroyed || !activity.getPackageManager().canRequestPackageInstalls()) {
            return;
        }
        if (pendingLocalInstall != null) {
            Uri source = pendingLocalInstall;
            pendingLocalInstall = null;
            startLocalInstall(source);
        } else if (pendingNetworkInstall != null) {
            UpdateChecker.Info info = pendingNetworkInstall;
            pendingNetworkInstall = null;
            startNetworkInstall(info);
        }
    }

    void destroy() {
        destroyed = true;
        pendingLocalInstall = null;
        pendingNetworkInstall = null;
        if (installer != null) {
            installer.cancel();
        }
        if (worker != null) {
            worker.interrupt();
        }
        dismissProgress();
        if (dialog != null) {
            dialog.dismiss();
            dialog = null;
        }
    }

    void chooseLocalUpdate() {
        if (destroyed) {
            return;
        }
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "application/vnd.android.package-archive", "application/octet-stream"
        });
        activity.startActivityForResult(Intent.createChooser(intent,
                activity.getString(R.string.local_update_picker_title)), REQUEST_LOCAL_APK);
    }

    boolean onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQUEST_LOCAL_APK) {
            return false;
        }
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            return true;
        }
        Uri source = data.getData();
        try {
            activity.getContentResolver().takePersistableUriPermission(
                    source, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (RuntimeException ignored) {
        }
        if (activity.getPackageManager().canRequestPackageInstalls()) {
            startLocalInstall(source);
        } else {
            pendingLocalInstall = source;
            showPermission();
        }
        return true;
    }

    void checkManually(Runnable onFinished) {
        if (destroyed) {
            return;
        }
        if (checking) {
            if (onFinished != null) {
                onFinished.run();
            }
            return;
        }
        if (!UpdateChecker.hasSources(activity)) {
            showMessage(R.string.update_dialog_title,
                    activity.getString(R.string.update_no_source), "", 0, null);
            if (onFinished != null) {
                onFinished.run();
            }
            return;
        }
        checkFinished = onFinished;
        runCheck(true);
    }

    void checkSilently() {
        if (destroyed || checking || !UpdateChecker.hasSources(activity)
                || !UpdateStore.autoCheckEnabled(activity)) {
            return;
        }
        long elapsed = System.currentTimeMillis() - UpdateStore.lastCheck(activity);
        if (elapsed >= 0L && elapsed < UpdateStore.AUTO_CHECK_INTERVAL_MS) {
            return;
        }
        runCheck(false);
    }

    void showAvailable() {
        if (destroyed) {
            return;
        }
        UpdateChecker.Info info = UpdateStore.available(activity);
        if (info != null) {
            showUpdate(info);
        }
    }

    private void runCheck(final boolean manual) {
        if (checking || destroyed) {
            return;
        }
        checking = true;
        checkToken = UpdateStore.newCheckToken();
        startWorker(new Runnable() {
            @Override
            public void run() {
                postResult(fetchBest(manual), manual);
            }
        });
    }

    private static final class Result {
        UpdateChecker.Info info;
        int error = UpdateChecker.OK;
    }

    private Result fetchBest(boolean manual) {
        Result result = new Result();
        int timeout = manual ? CHECK_TIMEOUT_MS : SILENT_TIMEOUT_MS;
        UpdateChecker.Config config = UpdateChecker.config(activity);
        if (!config.cnbManifest.isEmpty()) {
            try {
                result.info = UpdateChecker.fetch(activity, UpdateChecker.SOURCE_CNB, timeout);
            } catch (UpdateChecker.Failure failure) {
                result.error = failure.code;
            }
        }
        if (result.info == null && !config.githubApi.isEmpty() && !destroyed) {
            try {
                result.info = UpdateChecker.fetch(activity, UpdateChecker.SOURCE_GITHUB, timeout);
                result.error = UpdateChecker.OK;
            } catch (UpdateChecker.Failure failure) {
                result.error = failure.code;
            }
        }
        if (result.info == null && result.error == UpdateChecker.OK) {
            result.error = UpdateChecker.ERR_NO_SOURCE;
        }
        return result;
    }

    private void postResult(final Result result, final boolean manual) {
        post(new Runnable() {
            @Override
            public void run() {
                checking = false;
                if (!manual) {
                    UpdateStore.markChecked(activity);
                }
                UpdateStore.applyResult(activity, checkToken,
                        result.error == UpdateChecker.OK ? result.info : null, !manual);
                Runnable finished = checkFinished;
                checkFinished = null;
                if (finished != null) {
                    finished.run();
                }
                if (result.error != UpdateChecker.OK || result.info == null) {
                    if (manual) {
                        showCheckFailure(result.error);
                    }
                    return;
                }
                UpdateChecker.Info info = result.info;
                if (!UpdateChecker.isNewer(activity, info)) {
                    notifyBadgeChanged();
                    if (manual) {
                        showMessage(R.string.update_dialog_title,
                                activity.getString(R.string.update_up_to_date,
                                        UpdateChecker.installedVersionName(activity)),
                                info.pageUrl, 0, null);
                    }
                    return;
                }
                if (!manual && UpdateStore.isSkipped(activity, info.tag)) {
                    notifyBadgeChanged();
                    return;
                }
                notifyBadgeChanged();
                if (manual) {
                    showUpdate(info);
                }
            }
        });
    }

    private void showUpdate(final UpdateChecker.Info info) {
        UpdateStore.clearAvailableForTag(activity, info.tag);
        notifyBadgeChanged();
        View content = activity.getLayoutInflater().inflate(R.layout.dialog_update, null);
        TextView current = content.findViewById(R.id.update_current);
        TextView latest = content.findViewById(R.id.update_latest);
        TextView notes = content.findViewById(R.id.update_notes);
        TextView notesLabel = content.findViewById(R.id.update_notes_label);
        TextView source = content.findViewById(R.id.update_source);
        current.setText(activity.getString(R.string.settings_version_value,
                UpdateChecker.installedVersionName(activity)));
        latest.setText(activity.getString(R.string.settings_version_value, info.versionName));
        String visibleNotes = displayNotes(info.notes);
        if (visibleNotes.isEmpty()) {
            notes.setVisibility(View.GONE);
            notesLabel.setVisibility(View.GONE);
        } else {
            notes.setText(visibleNotes);
        }
        source.setText(activity.getString(R.string.update_source_line,
                UpdateChecker.sourceName(activity, info.source)));
        dialog = new SecureAlertDialog.Builder(activity, R.style.Theme_KimiRC_Dialog_Alert)
                .setTitle(activity.getString(R.string.update_new_title, info.versionName))
                .setView(content)
                .setPositiveButton(R.string.update_download_install, null)
                .setNeutralButton(R.string.update_skip, null)
                .setNegativeButton(R.string.update_later, null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                .setTextColor(activity.getColor(R.color.text_secondary));
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                .setTextColor(activity.getColor(R.color.text_secondary));
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
                startNetworkInstall(info);
            }
        });
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                UpdateStore.skip(activity, info.tag);
                dialog.dismiss();
            }
        });
    }

    private String displayNotes(String raw) {
        StringBuilder visible = new StringBuilder();
        String[] lines = raw.replace("\r", "").split("\n");
        for (String line : lines) {
            if (line.contains("版本代码") || line.contains("versionCode")) {
                continue;
            }
            if (visible.length() > 0) {
                visible.append('\n');
            }
            visible.append(line);
        }
        return visible.toString().trim();
    }

    private void showCheckFailure(int code) {
        int message;
        switch (code) {
            case UpdateChecker.ERR_NO_SOURCE:
                message = R.string.update_no_source;
                break;
            case UpdateChecker.ERR_RATE_LIMIT:
                message = R.string.update_err_rate_limit;
                break;
            case UpdateChecker.ERR_NOT_FOUND:
                message = R.string.update_err_not_found;
                break;
            case UpdateChecker.ERR_PARSE:
                message = R.string.update_err_parse;
                break;
            default:
                message = R.string.update_err_network;
                break;
        }
        showMessage(R.string.update_dialog_title, activity.getString(message), "", 0, null);
    }

    private void startNetworkInstall(final UpdateChecker.Info info) {
        if (!activity.getPackageManager().canRequestPackageInstalls()) {
            pendingNetworkInstall = info;
            showPermission();
            return;
        }
        pendingNetworkInstall = null;
        installer = new UpdateInstaller(activity);
        verified = false;
        showProgress(false);
        final UpdateInstaller current = installer;
        startWorker(new Runnable() {
            @Override
            public void run() {
                current.install(info, installListener(false, info, null));
            }
        });
    }

    private void startLocalInstall(final Uri source) {
        if (!activity.getPackageManager().canRequestPackageInstalls()) {
            pendingLocalInstall = source;
            showPermission();
            return;
        }
        pendingLocalInstall = null;
        installer = new UpdateInstaller(activity);
        verified = false;
        showProgress(true);
        final UpdateInstaller current = installer;
        startWorker(new Runnable() {
            @Override
            public void run() {
                current.install(source, installListener(true, null, source));
            }
        });
    }

    private UpdateInstaller.Listener installListener(final boolean local,
            final UpdateChecker.Info info, final Uri localSource) {
        return new UpdateInstaller.Listener() {
            @Override
            public void onProgress(final long copied, final long total) {
                post(new Runnable() {
                    @Override
                    public void run() {
                        updateProgress(copied, total);
                    }
                });
            }

            @Override
            public void onVerified(final String versionName) {
                post(new Runnable() {
                    @Override
                    public void run() {
                        verified = true;
                        dismissProgress();
                        Toast.makeText(activity, local
                                        ? activity.getString(R.string.local_update_verified, versionName)
                                        : activity.getString(R.string.update_verified),
                                Toast.LENGTH_LONG).show();
                    }
                });
            }

            @Override
            public void onError(final int code) {
                post(new Runnable() {
                    @Override
                    public void run() {
                        verified = true;
                        dismissProgress();
                        if (code == UpdateInstaller.ERR_PERMISSION) {
                            if (local) {
                                pendingLocalInstall = localSource;
                            } else {
                                pendingNetworkInstall = info;
                            }
                            showPermission();
                        } else if (local) {
                            showLocalFailure(code);
                        } else {
                            showNetworkFailure(info, code);
                        }
                    }
                });
            }
        };
    }

    private void showLocalFailure(int code) {
        int message;
        switch (code) {
            case UpdateInstaller.ERR_READ:
                message = R.string.local_update_read_error;
                break;
            case UpdateInstaller.ERR_PACKAGE:
            case UpdateInstaller.ERR_SIGNATURE:
                message = R.string.local_update_invalid;
                break;
            default:
                message = R.string.update_install_failed;
                break;
        }
        showMessage(R.string.update_install_title, activity.getString(message), "", 0, null);
    }

    private void showNetworkFailure(final UpdateChecker.Info info, int code) {
        int message;
        switch (code) {
            case UpdateInstaller.ERR_DOWNLOAD:
                message = R.string.update_err_download;
                break;
            case UpdateInstaller.ERR_HASH:
                message = R.string.update_err_hash;
                break;
            case UpdateInstaller.ERR_SIGNATURE:
                message = R.string.update_sign_mismatch;
                break;
            case UpdateInstaller.ERR_PACKAGE:
                message = R.string.update_install_invalid;
                break;
            default:
                message = R.string.update_install_failed;
                break;
        }
        showMessage(R.string.update_install_title, activity.getString(message),
                info == null ? "" : info.pageUrl, R.string.update_retry,
                new Runnable() {
                    @Override
                    public void run() {
                        startNetworkInstall(info);
                    }
                });
    }

    private void showMessage(int titleRes, CharSequence message, final String pageUrl,
            int retryText, final Runnable retry) {
        SecureAlertDialog.Builder builder = new SecureAlertDialog.Builder(activity,
                R.style.Theme_KimiRC_Dialog_Alert);
        builder.setTitle(titleRes);
        builder.setMessage(message);
        builder.setNegativeButton(R.string.update_close, null);
        if (retry != null) {
            builder.setPositiveButton(retryText, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int which) {
                    retry.run();
                }
            });
        } else if (pageUrl != null && !pageUrl.isEmpty()) {
            builder.setPositiveButton(R.string.update_open_release,
                    new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int which) {
                            openPage(pageUrl);
                        }
                    });
        }
        dialog = builder.create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                .setTextColor(activity.getColor(R.color.text_secondary));
    }

    private void showPermission() {
        keepPendingInstall = false;
        dialog = new SecureAlertDialog.Builder(activity, R.style.Theme_KimiRC_Dialog_Alert)
                .setTitle(R.string.update_unknown_source_title)
                .setMessage(R.string.update_unknown_source_message)
                .setPositiveButton(R.string.update_goto_settings,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int which) {
                                keepPendingInstall = true;
                                openUnknownSourceSettings();
                            }
                        })
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface d) {
                if (!keepPendingInstall) {
                    pendingLocalInstall = null;
                    pendingNetworkInstall = null;
                }
                keepPendingInstall = false;
            }
        });
        dialog.show();
    }

    private void openUnknownSourceSettings() {
        try {
            activity.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + activity.getPackageName())));
        } catch (RuntimeException e) {
            Toast.makeText(activity, R.string.external_error, Toast.LENGTH_SHORT).show();
        }
    }

    private void openPage(String url) {
        try {
            Uri uri = Uri.parse(url);
            String host = uri.getHost();
            if (!"https".equals(uri.getScheme())
                    || !("cnb.cool".equals(host) || "github.com".equals(host))) {
                return;
            }
            activity.startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (RuntimeException e) {
            Toast.makeText(activity, R.string.external_error, Toast.LENGTH_SHORT).show();
        }
    }

    private void showProgress(boolean local) {
        View content = activity.getLayoutInflater().inflate(R.layout.dialog_download, null);
        progressDetail = content.findViewById(R.id.download_detail);
        progressBar = content.findViewById(R.id.download_progress);
        progressBar.setProgress(0);
        progressDetail.setText(local ? R.string.update_download_preparing
                : R.string.update_network_preparing);
        progressDialog = new SecureAlertDialog.Builder(activity, R.style.Theme_KimiRC_Dialog_Alert)
                .setTitle(local ? R.string.update_download_title : R.string.update_network_title)
                .setView(content)
                .setNegativeButton(R.string.cancel, null)
                .create();
        progressDialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface d) {
                if (!verified && installer != null) {
                    installer.cancel();
                }
                progressDialog = null;
                progressBar = null;
                progressDetail = null;
            }
        });
        progressDialog.show();
    }

    private void updateProgress(long copied, long total) {
        if (progressBar == null || progressDetail == null) {
            return;
        }
        if (total > 0L) {
            progressBar.setIndeterminate(false);
            progressBar.setProgress((int) Math.min(100L, copied * 100L / total));
            progressDetail.setText(activity.getString(R.string.update_download_progress,
                    formatSize(copied), formatSize(total)));
        } else {
            progressBar.setIndeterminate(true);
            progressDetail.setText(activity.getString(
                    R.string.update_download_progress_unknown, formatSize(copied)));
        }
    }

    private void dismissProgress() {
        if (progressDialog != null) {
            progressDialog.dismiss();
            progressDialog = null;
        }
    }

    private void notifyBadgeChanged() {
        if (updateBadgeChanged != null) {
            updateBadgeChanged.run();
        }
    }

    private void startWorker(Runnable task) {
        worker = new Thread(task, "kimi-code-mobile-update");
        worker.start();
    }

    private void post(final Runnable action) {
        if (destroyed || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        activity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (!destroyed && !activity.isFinishing() && !activity.isDestroyed()) {
                    action.run();
                }
            }
        });
    }

    private static String formatSize(long bytes) {
        if (bytes < 1024L) {
            return bytes + " B";
        }
        if (bytes < 1024L * 1024L) {
            return String.format(Locale.US, "%.0f KB", bytes / 1024.0);
        }
        return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
    }
}
