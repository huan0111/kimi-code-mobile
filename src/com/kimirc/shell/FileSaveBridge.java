package com.kimirc.shell;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

final class FileSaveBridge {
    static final int REQUEST_CREATE_DOCUMENT = 45;
    private static final int MAX_BYTES = 50 * 1024 * 1024;
    private static final int MAX_BASE64_CHARS = MAX_BYTES * 2;

    interface Callback {
        String fileDownloadSession();
        void onFileDownloadFinished(int requestId);
    }

    private final Activity activity;
    private final Callback callback;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean busy;
    private int generation;
    private File pendingFile;
    private String pendingName;
    private String pendingMime;
    private int pendingRequest;

    FileSaveBridge(Activity activity, Callback callback) {
        this.activity = activity;
        this.callback = callback;
    }

    static String sessionFromUrl(String value) {
        String prefix = "https://code-rc.kimi.com/";
        if (value == null || !value.startsWith(prefix)) return "";
        String path = value.substring(prefix.length());
        int query = path.indexOf('?');
        if (query >= 0) path = path.substring(0, query);
        int hash = path.indexOf('#');
        if (hash >= 0) path = path.substring(0, hash);
        path = "/" + path;
        String marker = "/sessions/";
        int start = path.indexOf(marker);
        if (start < 0) return "";
        start += marker.length();
        int end = path.indexOf('/', start);
        String session = end < 0 ? path.substring(start) : path.substring(start, end);
        return session.length() > 0 && session.length() <= 256 ? session : "";
    }

    static String safeName(String value) {
        String name = value == null ? "" : value;
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0) name = name.substring(slash + 1);
        StringBuilder cleaned = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (c >= 0x20 && c != 0x7f && c != '/' && c != '\\') cleaned.append(c);
        }
        String result = cleaned.toString().trim();
        if (result.isEmpty() || ".".equals(result) || "..".equals(result)) result = "download";
        return result.length() > 160 ? result.substring(result.length() - 160) : result;
    }

    static String safeMime(String value) {
        if (value == null) return "application/octet-stream";
        String mime = value.toLowerCase(Locale.ROOT).trim();
        if ("text/html".equals(mime)) return "";
        if (!mime.matches("[a-z0-9][a-z0-9.+-]*/[a-z0-9][a-z0-9.+-]*")) {
            return "application/octet-stream";
        }
        return mime;
    }

    static boolean validBytes(byte[] bytes, String name, String mime) {
        if (bytes == null || bytes.length > MAX_BYTES || "text/html".equals(mime)) return false;
        String extension = "";
        int dot = name.lastIndexOf('.');
        if (dot >= 0 && dot + 1 < name.length()) extension = name.substring(dot + 1).toLowerCase(Locale.ROOT);
        if ("pdf".equals(extension)) return startsWith(bytes, new byte[]{0x25, 0x50, 0x44, 0x46, 0x2d});
        if ("zip".equals(extension) || "docx".equals(extension)
                || "xlsx".equals(extension) || "pptx".equals(extension)) {
            return startsWith(bytes, new byte[]{0x50, 0x4b});
        }
        if ("doc".equals(extension) || "xls".equals(extension) || "ppt".equals(extension)) {
            return startsWith(bytes, new byte[]{(byte) 0xd0, (byte) 0xcf, 0x11, (byte) 0xe0});
        }
        return true;
    }

    private static boolean startsWith(byte[] bytes, byte[] prefix) {
        if (bytes.length < prefix.length) return false;
        for (int i = 0; i < prefix.length; i++) {
            if (bytes[i] != prefix[i]) return false;
        }
        return true;
    }

    static String mimeForName(String name, String value) {
        String current = safeMime(value);
        if (!"application/octet-stream".equals(current)) return current;
        String extension = "";
        String safeName = safeName(name);
        int dot = safeName.lastIndexOf('.');
        if (dot >= 0 && dot + 1 < safeName.length()) {
            extension = safeName.substring(dot + 1).toLowerCase(Locale.ROOT);
        }
        if ("pdf".equals(extension)) return "application/pdf";
        if ("doc".equals(extension)) return "application/msword";
        if ("docx".equals(extension)) {
            return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        }
        if ("xls".equals(extension)) return "application/vnd.ms-excel";
        if ("xlsx".equals(extension)) {
            return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        }
        if ("ppt".equals(extension)) return "application/vnd.ms-powerpoint";
        if ("pptx".equals(extension)) {
            return "application/vnd.openxmlformats-officedocument.presentationml.presentation";
        }
        if ("zip".equals(extension)) return "application/zip";
        return current;
    }

    static boolean requestAllowed(boolean busy, int requestId, String session, String base64,
            String currentSession) {
        return !busy && requestId > 0 && base64 != null && base64.length() <= MAX_BASE64_CHARS
                && session != null && !session.isEmpty() && session.equals(currentSession);
    }

    @JavascriptInterface
    public void save(final int requestId, final String session, final String name,
            final String mime, final String base64) {
        handler.post(new Runnable() {
            @Override public void run() {
                if (!requestAllowed(busy, requestId, session, base64, callback.fileDownloadSession())) {
                    if (!busy) callback.onFileDownloadFinished(requestId);
                    return;
                }
                busy = true;
                final int ticket = ++generation;
                final String safeName = safeName(name);
                final String safeMime = mimeForName(safeName, mime);
                new Thread(new Runnable() {
                    @Override public void run() {
                        prepare(requestId, ticket, safeName, safeMime, base64);
                    }
                }, "KA01FileSave").start();
            }
        });
    }

    private void prepare(final int requestId, final int ticket, final String name,
            final String mime, final String base64) {
        File output = null;
        try {
            if (mime.isEmpty()) throw new IOException("html is not a file download");
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            if (!validBytes(bytes, name, mime)) throw new IOException("invalid file bytes");
            output = File.createTempFile("save-", ".bin", activity.getCacheDir());
            FileOutputStream stream = new FileOutputStream(output);
            try {
                stream.write(bytes);
                stream.getFD().sync();
            } finally {
                stream.close();
            }
            final File ready = output;
            handler.post(new Runnable() {
                @Override public void run() { launchCreateDocument(requestId, ticket, ready, name, mime); }
            });
        } catch (Exception error) {
            delete(output);
            handler.post(new Runnable() {
                @Override public void run() { finishError(requestId); }
            });
        }
    }

    private void launchCreateDocument(int requestId, int ticket, File file, String name, String mime) {
        if (ticket != generation || !busy) {
            delete(file);
            return;
        }
        pendingFile = file;
        pendingName = name;
        pendingMime = mime;
        pendingRequest = requestId;
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(mime);
        intent.putExtra(Intent.EXTRA_TITLE, name);
        try {
            activity.startActivityForResult(intent, REQUEST_CREATE_DOCUMENT);
        } catch (ActivityNotFoundException error) {
            finishError(requestId);
        }
    }

    void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQUEST_CREATE_DOCUMENT || pendingFile == null) return;
        final File source = pendingFile;
        final int requestId = pendingRequest;
        pendingFile = null;
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            delete(source);
            finish(requestId);
            return;
        }
        final Uri target = data.getData();
        new Thread(new Runnable() {
            @Override public void run() {
                boolean success = false;
                try (InputStream input = new java.io.FileInputStream(source);
                     java.io.OutputStream output = activity.getContentResolver().openOutputStream(target, "w")) {
                    if (output == null) throw new IOException("missing output stream");
                    byte[] buffer = new byte[32768];
                    int count;
                    while ((count = input.read(buffer)) >= 0) {
                        if (count > 0) output.write(buffer, 0, count);
                    }
                    output.flush();
                    success = true;
                } catch (Exception ignored) {
                } finally {
                    delete(source);
                }
                final boolean saved = success;
                handler.post(new Runnable() {
                    @Override public void run() {
                        if (!saved) Toast.makeText(activity, R.string.file_save_failed, Toast.LENGTH_LONG).show();
                        finish(requestId);
                    }
                });
            }
        }, "KA01FileSaveResult").start();
    }

    @JavascriptInterface
    public void fail(final String message) {
        handler.post(new Runnable() {
            @Override public void run() {
                Toast.makeText(activity, R.string.file_save_failed, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void finishError(int requestId) {
        cleanupPending();
        Toast.makeText(activity, R.string.file_save_failed, Toast.LENGTH_LONG).show();
        finish(requestId);
    }

    private void finish(int requestId) {
        busy = false;
        generation++;
        pendingFile = null;
        pendingName = null;
        pendingMime = null;
        pendingRequest = 0;
        callback.onFileDownloadFinished(requestId);
    }

    void cancel() {
        generation++;
        cleanupPending();
        busy = false;
        pendingRequest = 0;
    }

    private void cleanupPending() {
        delete(pendingFile);
        pendingFile = null;
        pendingName = null;
        pendingMime = null;
    }

    private static void delete(File file) {
        if (file != null && file.exists()) file.delete();
    }
}
