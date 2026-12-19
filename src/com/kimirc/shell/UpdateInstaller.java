package com.kimirc.shell;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.IntentSender;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.Uri;
import android.os.Build;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Locale;

// 本地与网络升级共用包名、版本、完整签名集合和系统安装确认。
final class UpdateInstaller {

    static final int OK = 0;
    static final int ERR_PERMISSION = 1;
    static final int ERR_READ = 2;
    static final int ERR_PACKAGE = 3;
    static final int ERR_SIGNATURE = 4;
    static final int ERR_INSTALL = 5;
    static final int ERR_DOWNLOAD = 6;
    static final int ERR_HASH = 7;

    private static final int SOURCE_FAILED = 0;
    private static final int SOURCE_OK = 1;
    private static final int SOURCE_MISMATCH = 2;

    interface Listener {
        void onProgress(long copied, long total);
        void onVerified(String versionName);
        void onError(int code);
    }

    private final Context context;
    private volatile boolean cancelled;
    private volatile HttpURLConnection activeConnection;

    UpdateInstaller(Context context) {
        this.context = context.getApplicationContext();
    }

    void cancel() {
        cancelled = true;
        HttpURLConnection connection = activeConnection;
        if (connection != null) {
            connection.disconnect();
        }
    }

    void install(Uri source, Listener listener) {
        if (!context.getPackageManager().canRequestPackageInstalls()) {
            listener.onError(ERR_PERMISSION);
            return;
        }
        File apk = new File(updateDir(), "local-update.apk");
        long total = querySize(source);
        try {
            copyLocal(source, apk, total, listener);
            if (cancelled) {
                return;
            }
            PackageInfo archive = verifyArchive(apk, 0L, listener);
            if (archive == null) {
                return;
            }
            finishInstall(apk, archive.versionName, listener);
        } catch (IOException e) {
            if (!cancelled) {
                listener.onError(ERR_READ);
            }
        } finally {
            apk.delete();
        }
    }

    void install(UpdateChecker.Info info, Listener listener) {
        if (!context.getPackageManager().canRequestPackageInstalls()) {
            listener.onError(ERR_PERMISSION);
            return;
        }
        if (info == null || info.versionCode <= 0L || info.sha256.isEmpty()
                || info.size < 0L || info.size > UpdateChecker.MAX_APK_BYTES) {
            listener.onError(ERR_HASH);
            return;
        }
        File apk = new File(updateDir(), "network-update.apk");
        boolean mismatch = false;
        boolean downloaded = false;
        try {
            String[] urls = info.downloadUrls(UpdateChecker.config(context));
            for (String url : urls) {
                if (cancelled) {
                    return;
                }
                if (url == null || url.isEmpty()) {
                    continue;
                }
                int status = download(url, apk, info, listener);
                if (status == SOURCE_OK) {
                    downloaded = true;
                    break;
                }
                if (status == SOURCE_MISMATCH) {
                    mismatch = true;
                }
            }
            if (cancelled) {
                return;
            }
            if (!downloaded) {
                listener.onError(mismatch ? ERR_HASH : ERR_DOWNLOAD);
                return;
            }
            PackageInfo archive = verifyArchive(apk, info.versionCode, listener);
            if (archive == null) {
                return;
            }
            finishInstall(apk, archive.versionName, listener);
        } finally {
            activeConnection = null;
            apk.delete();
        }
    }

    private PackageInfo verifyArchive(File apk, long expectedVersion, Listener listener) {
        PackageInfo archive = archiveInfo(apk.getAbsolutePath());
        PackageInfo local = localInfo();
        if (archive == null || local == null
                || !context.getPackageName().equals(archive.packageName)
                || versionCode(archive) <= versionCode(local)
                || expectedVersion > 0L && versionCode(archive) != expectedVersion) {
            listener.onError(ERR_PACKAGE);
            return null;
        }
        if (!sameSigners(archive, local)) {
            listener.onError(ERR_SIGNATURE);
            return null;
        }
        return archive;
    }

    private void finishInstall(File apk, String versionName, Listener listener) {
        if (cancelled) {
            return;
        }
        int result = commit(apk);
        if (result == OK) {
            listener.onVerified(versionName == null ? "" : versionName);
        } else if (!cancelled) {
            listener.onError(result);
        }
    }

    private void copyLocal(Uri source, File target, long total, Listener listener) throws IOException {
        InputStream in = context.getContentResolver().openInputStream(source);
        if (in == null) {
            throw new IOException("Unable to open selected APK");
        }
        try (InputStream input = in; FileOutputStream output = new FileOutputStream(target)) {
            byte[] buffer = new byte[64 * 1024];
            long copied = 0L;
            listener.onProgress(0L, total);
            int read;
            while ((read = input.read(buffer)) != -1) {
                if (cancelled) {
                    throw new IOException("Local update cancelled");
                }
                if (copied + read > UpdateChecker.MAX_APK_BYTES) {
                    throw new IOException("Local update is too large");
                }
                output.write(buffer, 0, read);
                copied += read;
                listener.onProgress(copied, total);
            }
            output.getFD().sync();
        }
    }

    private int download(String url, File target, UpdateChecker.Info info, Listener listener) {
        HttpURLConnection connection = null;
        FileOutputStream output = null;
        target.delete();
        try {
            connection = UpdateChecker.openDownload(url, context, 12000);
            activeConnection = connection;
            long total = connection.getContentLengthLong() > 0L
                    ? connection.getContentLengthLong() : info.size;
            long limit = info.size > 0L ? info.size : UpdateChecker.MAX_APK_BYTES;
            if (limit > UpdateChecker.MAX_APK_BYTES || total > limit) {
                return SOURCE_MISMATCH;
            }
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            output = new FileOutputStream(target);
            long downloaded = 0L;
            listener.onProgress(0L, total);
            try (InputStream input = connection.getInputStream()) {
                byte[] buffer = new byte[64 * 1024];
                int read;
                while ((read = input.read(buffer)) != -1) {
                    if (cancelled) {
                        return SOURCE_FAILED;
                    }
                    if (downloaded + read > limit) {
                        return SOURCE_MISMATCH;
                    }
                    output.write(buffer, 0, read);
                    digest.update(buffer, 0, read);
                    downloaded += read;
                    listener.onProgress(downloaded, total);
                }
            }
            output.getFD().sync();
            output.close();
            output = null;
            if (info.size > 0L && downloaded != info.size
                    || !info.sha256.equals(hex(digest.digest()))) {
                return SOURCE_MISMATCH;
            }
            return SOURCE_OK;
        } catch (Exception e) {
            return SOURCE_FAILED;
        } finally {
            activeConnection = null;
            if (output != null) {
                try {
                    output.close();
                } catch (IOException ignored) {
                }
            }
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private long querySize(Uri source) {
        try (android.content.res.AssetFileDescriptor descriptor =
                context.getContentResolver().openAssetFileDescriptor(source, "r")) {
            return descriptor == null ? -1L : descriptor.getLength();
        } catch (IOException e) {
            return -1L;
        }
    }

    private PackageInfo archiveInfo(String path) {
        PackageInfo info = context.getPackageManager().getPackageArchiveInfo(
                path, PackageManager.GET_SIGNING_CERTIFICATES);
        return info == null || info.signingInfo == null ? null : info;
    }

    private PackageInfo localInfo() {
        try {
            return context.getPackageManager().getPackageInfo(
                    context.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    private static long versionCode(PackageInfo info) {
        return Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
    }

    private static boolean sameSigners(PackageInfo archive, PackageInfo local) {
        Signature[] remote = archive.signingInfo.getApkContentsSigners();
        Signature[] installed = local.signingInfo.getApkContentsSigners();
        if (remote == null || installed == null || remote.length == 0
                || remote.length != installed.length) {
            return false;
        }
        String[] remoteDigests = digests(remote);
        String[] installedDigests = digests(installed);
        if (remoteDigests == null || installedDigests == null) {
            return false;
        }
        Arrays.sort(remoteDigests);
        Arrays.sort(installedDigests);
        return Arrays.equals(remoteDigests, installedDigests);
    }

    private static String[] digests(Signature[] signatures) {
        try {
            String[] result = new String[signatures.length];
            for (int i = 0; i < signatures.length; i++) {
                result[i] = hex(MessageDigest.getInstance("SHA-256")
                        .digest(signatures[i].toByteArray()));
            }
            return result;
        } catch (Exception e) {
            return null;
        }
    }

    private int commit(File apk) {
        PackageInstaller installer = context.getPackageManager().getPackageInstaller();
        PackageInstaller.Session session = null;
        int sessionId = -1;
        boolean committed = false;
        try {
            PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(
                    PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            params.setAppPackageName(context.getPackageName());
            params.setSize(apk.length());
            sessionId = installer.createSession(params);
            session = installer.openSession(sessionId);
            try (InputStream in = new FileInputStream(apk);
                    OutputStream out = session.openWrite("base.apk", 0L, apk.length())) {
                byte[] buffer = new byte[64 * 1024];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                }
                session.fsync(out);
            }
            if (cancelled) {
                return ERR_READ;
            }
            session.commit(resultIntent());
            committed = true;
            return OK;
        } catch (Exception e) {
            return ERR_INSTALL;
        } finally {
            if (session != null) {
                try {
                    if (committed) {
                        session.close();
                    } else {
                        session.abandon();
                    }
                } catch (Exception ignored) {
                }
            } else if (sessionId >= 0) {
                try {
                    installer.abandonSession(sessionId);
                } catch (Exception ignored) {
                }
            }
        }
    }

    private IntentSender resultIntent() {
        Intent intent = new Intent(context, InstallResultReceiver.class);
        intent.setAction(InstallResultReceiver.ACTION_RESULT);
        return PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE).getIntentSender();
    }

    private File updateDir() {
        File dir = new File(context.getCacheDir(), "update");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    private static String hex(byte[] data) {
        StringBuilder text = new StringBuilder(data.length * 2);
        for (byte b : data) {
            text.append(String.format(Locale.US, "%02x", b));
        }
        return text.toString();
    }
}
