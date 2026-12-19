package com.kimirc.shell;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;

// 更新地址只能由构建脚本写入 update_config.properties；默认空配置不会发起请求。
final class UpdateChecker {

    static final int SOURCE_CNB = 0;
    static final int SOURCE_GITHUB = 1;

    static final int OK = 0;
    static final int ERR_NETWORK = 1;
    static final int ERR_RATE_LIMIT = 2;
    static final int ERR_NOT_FOUND = 3;
    static final int ERR_PARSE = 4;
    static final int ERR_NO_SOURCE = 5;

    static final long MAX_APK_BYTES = 64L * 1024L * 1024L;
    private static final int MAX_METADATA_BYTES = 512 * 1024;
    private static final int MAX_REDIRECTS = 3;
    private static final String[] DOWNLOAD_HOSTS = {
            "cnb.cool", "api.github.com", "github.com",
            "release-assets.githubusercontent.com", "objects.githubusercontent.com"
    };

    private static volatile Config cachedConfig;

    private UpdateChecker() {
    }

    static final class Failure extends Exception {
        final int code;

        Failure(int code) {
            super("update check failure " + code);
            this.code = code;
        }
    }

    static final class Config {
        String cnbManifest = "";
        String githubApi = "";
        String cnbRepo = "";
        String githubRepo = "";
    }

    static final class Info {
        int source;
        String versionName = "";
        long versionCode;
        String tag = "";
        String notes = "";
        String pageUrl = "";
        String apkUrl = "";
        String apkName = "";
        long size;
        String sha256 = "";

        String[] downloadUrls(Config config) {
            String secondary = source == SOURCE_CNB
                    ? githubApkUrl(config, tag, apkName)
                    : cnbApkUrl(config, tag, apkName);
            if (secondary.isEmpty() || secondary.equals(apkUrl)) {
                return new String[]{apkUrl};
            }
            return new String[]{apkUrl, secondary};
        }
    }

    static boolean hasSources(Context context) {
        Config config = config(context);
        return !config.cnbManifest.isEmpty() || !config.githubApi.isEmpty();
    }

    static Config config(Context context) {
        Config result = cachedConfig;
        if (result != null) {
            return result;
        }
        result = new Config();
        Properties properties = new Properties();
        try (InputStream input = context.getResources().openRawResource(R.raw.update_config)) {
            properties.load(input);
        } catch (IOException | Resources.NotFoundException ignored) {
        }
        try {
            String cnb = properties.getProperty("cnb_manifest", "").trim();
            String github = properties.getProperty("github_api", "").trim();
            if (!cnb.isEmpty()) {
                result.cnbRepo = cnbRepo(cnb);
                result.cnbManifest = cnb;
            }
            if (!github.isEmpty()) {
                result.githubRepo = githubRepo(github);
                result.githubApi = github;
            }
        } catch (Failure ignored) {
            result = new Config();
        }
        cachedConfig = result;
        return result;
    }

    static Info fetch(Context context, int source, int timeoutMs) throws Failure {
        Config config = config(context);
        if (source == SOURCE_CNB) {
            if (config.cnbManifest.isEmpty()) {
                throw new Failure(ERR_NO_SOURCE);
            }
            String body = readText(openMetadata(config.cnbManifest, SOURCE_CNB,
                    context, timeoutMs));
            return parseCnbManifest(body, config);
        }
        if (config.githubApi.isEmpty()) {
            throw new Failure(ERR_NO_SOURCE);
        }
        String body = readText(openMetadata(config.githubApi, SOURCE_GITHUB,
                context, timeoutMs));
        return parseGithubRelease(body, config);
    }

    static String sourceName(Context context, int source) {
        return context.getString(source == SOURCE_CNB
                ? R.string.update_source_cnb : R.string.update_source_github);
    }

    static boolean isNewer(Context context, Info info) {
        return info != null && info.versionCode > installedVersionCode(context);
    }

    static String installedVersionName(Context context) {
        try {
            PackageInfo info = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            return info.versionName == null ? "" : info.versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "";
        }
    }

    static long installedVersionCode(Context context) {
        try {
            PackageInfo info = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            return Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
        } catch (PackageManager.NameNotFoundException e) {
            return 0L;
        }
    }

    static String releasePage(Context context, Info info) {
        return info == null ? "" : info.pageUrl;
    }

    static HttpURLConnection openDownload(String url, Context context, int timeoutMs)
            throws Failure {
        Config config = config(context);
        if (!ownedApkUrl(url, config)) {
            throw new Failure(ERR_NOT_FOUND);
        }
        return open(url, context, timeoutMs, false, -1, config);
    }

    private static HttpURLConnection openMetadata(String url, int source,
            Context context, int timeoutMs) throws Failure {
        return open(url, context, timeoutMs, true, source, config(context));
    }

    // 元数据跳转不离开原主机；下载初始地址必须属于配置仓库，后续仅可跳到固定 CDN 白名单。
    private static HttpURLConnection open(String urlString, Context context, int timeoutMs,
            boolean metadata, int source, Config config) throws Failure {
        URL url;
        try {
            url = new URL(urlString);
        } catch (MalformedURLException e) {
            throw new Failure(ERR_NOT_FOUND);
        }
        String metadataHost = url.getHost();
        for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
            if (!"https".equals(url.getProtocol()) || url.getPort() > 0
                    || url.getUserInfo() != null || !allowedDownloadHost(url.getHost())) {
                throw new Failure(ERR_NOT_FOUND);
            }
            if (metadata && (!metadataHost.equals(url.getHost())
                    || !ownedMetadataUrl(url, source, config))) {
                throw new Failure(ERR_NOT_FOUND);
            }
            if (!metadata && hop > 0 && repositoryHost(url.getHost())
                    && !ownedApkUrl(url.toString(), config)) {
                throw new Failure(ERR_NOT_FOUND);
            }
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) url.openConnection();
                conn.setInstanceFollowRedirects(false);
                conn.setConnectTimeout(timeoutMs);
                conn.setReadTimeout(timeoutMs);
                conn.setUseCaches(false);
                conn.setRequestProperty("Accept", metadata ? "application/json" : "application/octet-stream");
                conn.setRequestProperty("User-Agent", userAgent(context));
                int code = conn.getResponseCode();
                if (code >= 300 && code < 400) {
                    String location = conn.getHeaderField("Location");
                    conn.disconnect();
                    if (location == null) {
                        throw new Failure(ERR_NOT_FOUND);
                    }
                    url = new URL(url, location);
                    continue;
                }
                if (code == 403 || code == 429) {
                    boolean throttled = code == 429
                            || "0".equals(conn.getHeaderField("X-RateLimit-Remaining"));
                    conn.disconnect();
                    throw new Failure(throttled ? ERR_RATE_LIMIT : ERR_NETWORK);
                }
                if (code == 404) {
                    conn.disconnect();
                    throw new Failure(ERR_NOT_FOUND);
                }
                if (code != 200) {
                    conn.disconnect();
                    throw new Failure(ERR_NETWORK);
                }
                return conn;
            } catch (IOException e) {
                if (conn != null) {
                    conn.disconnect();
                }
                throw new Failure(ERR_NETWORK);
            }
        }
        throw new Failure(ERR_NETWORK);
    }

    private static String readText(HttpURLConnection conn) throws Failure {
        try {
            if (conn.getContentLengthLong() > MAX_METADATA_BYTES) {
                throw new Failure(ERR_PARSE);
            }
            try (InputStream in = conn.getInputStream()) {
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                byte[] chunk = new byte[4096];
                int read;
                while ((read = in.read(chunk)) != -1) {
                    if (buffer.size() + read > MAX_METADATA_BYTES) {
                        throw new Failure(ERR_PARSE);
                    }
                    buffer.write(chunk, 0, read);
                }
                return new String(buffer.toByteArray(), StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            throw new Failure(ERR_NETWORK);
        } finally {
            conn.disconnect();
        }
    }

    private static Info parseCnbManifest(String body, Config config) throws Failure {
        try {
            JSONObject root = new JSONObject(body);
            Info info = baseInfo(root.optString("version", ""),
                    root.optString("tag", ""), root.optLong("versionCode", 0L),
                    root.optString("notes", ""), SOURCE_CNB, config);
            JSONObject android = root.optJSONObject("android");
            if (android == null) {
                throw new Failure(ERR_PARSE);
            }
            info.apkName = safeApkName(android.optString("name", ""),
                    info.versionName);
            info.size = android.optLong("size", 0L);
            info.sha256 = normalizeHex(android.optString("sha256", ""));
            info.apkUrl = android.optString("url", "").trim();
            if (info.apkUrl.isEmpty()) {
                info.apkUrl = cnbApkUrl(config, info.tag, info.apkName);
            }
            validateRemote(info, config);
            info.pageUrl = "https://cnb.cool/" + config.cnbRepo + "/-/releases/tag/"
                    + info.tag;
            return info;
        } catch (JSONException e) {
            throw new Failure(ERR_PARSE);
        }
    }

    private static Info parseGithubRelease(String body, Config config) throws Failure {
        try {
            JSONObject root = new JSONObject(body);
            String tag = root.optString("tag_name", "").trim();
            String version = tag.startsWith("v") ? tag.substring(1) : tag;
            String notes = root.optString("body", "");
            Info info = baseInfo(version, tag, versionCodeLine(notes), notes,
                    SOURCE_GITHUB, config);
            info.apkName = "Kimi-Code-Mobile-" + version + ".apk";
            info.sha256 = normalizeHex(lineSha256(notes, "文件 SHA-256"));
            if (info.sha256.isEmpty()) {
                info.sha256 = normalizeHex(lineSha256(notes, "APK SHA-256"));
            }
            JSONArray assets = root.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject asset = assets.optJSONObject(i);
                    if (asset == null || !info.apkName.equals(asset.optString("name", ""))) {
                        continue;
                    }
                    info.size = asset.optLong("size", 0L);
                    info.apkUrl = asset.optString("browser_download_url", "").trim();
                    String digest = normalizeHex(asset.optString("digest", ""));
                    if (!digest.isEmpty()) {
                        info.sha256 = digest;
                    }
                    break;
                }
            }
            validateRemote(info, config);
            info.pageUrl = "https://github.com/" + config.githubRepo + "/releases/tag/"
                    + info.tag;
            return info;
        } catch (JSONException e) {
            throw new Failure(ERR_PARSE);
        }
    }

    private static Info baseInfo(String version, String tag, long code, String notes,
            int source, Config config) throws Failure {
        if (!safeVersion(version) || code <= 0L) {
            throw new Failure(ERR_PARSE);
        }
        Info info = new Info();
        info.source = source;
        info.versionName = version;
        info.versionCode = code;
        info.tag = tag == null || tag.trim().isEmpty() ? "v" + version : tag.trim();
        if (!safeTag(info.tag)) {
            throw new Failure(ERR_PARSE);
        }
        info.notes = notes == null ? "" : notes.trim();
        if (info.notes.length() > 16000) {
            info.notes = info.notes.substring(0, 16000);
        }
        return info;
    }

    private static void validateRemote(Info info, Config config) throws Failure {
        if (info.size < 0L || info.size > MAX_APK_BYTES || info.sha256.isEmpty()
                || info.apkUrl.isEmpty() || !ownedApkUrl(info.apkUrl, config)) {
            throw new Failure(ERR_PARSE);
        }
    }

    private static boolean ownedApkUrl(String value, Config config) {
        try {
            URI uri = new URI(value);
            if (!"https".equals(uri.getScheme()) || uri.getUserInfo() != null
                    || uri.getPort() > 0) {
                return false;
            }
            String host = uri.getHost();
            String path = uri.getPath();
            if (host == null || path == null) {
                return false;
            }
            if ("cnb.cool".equals(host) && !config.cnbRepo.isEmpty()) {
                return path.startsWith("/" + config.cnbRepo + "/-/releases/download/");
            }
            if ("github.com".equals(host) && !config.githubRepo.isEmpty()) {
                return path.startsWith("/" + config.githubRepo + "/releases/download/");
            }
            return false;
        } catch (URISyntaxException e) {
            return false;
        }
    }

    private static String cnbApkUrl(Config config, String tag, String name) {
        if (config.cnbRepo.isEmpty()) {
            return "";
        }
        return "https://cnb.cool/" + config.cnbRepo + "/-/releases/download/"
                + tag + "/" + name;
    }

    private static String githubApkUrl(Config config, String tag, String name) {
        if (config.githubRepo.isEmpty()) {
            return "";
        }
        return "https://github.com/" + config.githubRepo + "/releases/download/"
                + tag + "/" + name;
    }

    private static String cnbRepo(String value) throws Failure {
        URI uri = configUri(value);
        if (!"cnb.cool".equals(uri.getHost())) {
            throw new Failure(ERR_PARSE);
        }
        String path = uri.getPath();
        int marker = path.indexOf("/-/");
        if (marker < 1 || !safeRepo(path.substring(1, marker))) {
            throw new Failure(ERR_PARSE);
        }
        return path.substring(1, marker);
    }

    private static String githubRepo(String value) throws Failure {
        URI uri = configUri(value);
        if (!"api.github.com".equals(uri.getHost())) {
            throw new Failure(ERR_PARSE);
        }
        String path = uri.getPath();
        String prefix = "/repos/";
        String suffix = "/releases/latest";
        if (!path.startsWith(prefix) || !path.endsWith(suffix)) {
            throw new Failure(ERR_PARSE);
        }
        String repo = path.substring(prefix.length(), path.length() - suffix.length());
        if (!safeRepo(repo)) {
            throw new Failure(ERR_PARSE);
        }
        return repo;
    }

    private static URI configUri(String value) throws Failure {
        try {
            URI uri = new URI(value);
            if (!"https".equals(uri.getScheme()) || uri.getHost() == null
                    || uri.getPort() > 0 || uri.getUserInfo() != null
                    || uri.getQuery() != null || uri.getFragment() != null) {
                throw new Failure(ERR_PARSE);
            }
            return uri;
        } catch (URISyntaxException e) {
            throw new Failure(ERR_PARSE);
        }
    }

    private static boolean safeRepo(String repo) {
        String[] parts = repo.split("/", -1);
        if (parts.length != 2) {
            return false;
        }
        return safePathPart(parts[0]) && safePathPart(parts[1]);
    }

    private static boolean safePathPart(String value) {
        if (value.isEmpty()) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (!(c == '-' || c == '_' || c == '.' || c >= '0' && c <= '9'
                    || c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z')) {
                return false;
            }
        }
        return true;
    }

    private static boolean safeVersion(String value) {
        return value != null && value.length() <= 64 && safePathPart(value)
                && !value.startsWith(".") && !value.endsWith(".");
    }

    private static boolean safeTag(String value) {
        return safeVersion(value);
    }

    private static String safeApkName(String configured, String version) throws Failure {
        String name = configured == null || configured.trim().isEmpty()
                ? "Kimi-Code-Mobile-" + version + ".apk" : configured.trim();
        if (!name.endsWith(".apk") || name.length() > 128) {
            throw new Failure(ERR_PARSE);
        }
        String stem = name.substring(0, name.length() - 4);
        if (!safePathPart(stem)) {
            throw new Failure(ERR_PARSE);
        }
        return name;
    }

    private static long versionCodeLine(String body) {
        if (body == null) {
            return 0L;
        }
        String[] lines = body.replace("\r", "").split("\n");
        for (String line : lines) {
            if (!line.contains("版本代码")) {
                continue;
            }
            String digits = line.replaceAll("[^0-9]", "");
            try {
                return digits.isEmpty() ? 0L : Long.parseLong(digits);
            } catch (NumberFormatException ignored) {
                return 0L;
            }
        }
        return 0L;
    }

    private static String lineSha256(String body, String marker) {
        if (body == null) {
            return "";
        }
        String[] lines = body.replace("\r", "").split("\n");
        for (String line : lines) {
            if (!line.contains(marker)) {
                continue;
            }
            StringBuilder hex = new StringBuilder();
            for (int i = 0; i < line.length(); i++) {
                char c = Character.toLowerCase(line.charAt(i));
                if (c >= '0' && c <= '9' || c >= 'a' && c <= 'f') {
                    hex.append(c);
                    if (hex.length() == 64) {
                        return hex.toString();
                    }
                } else {
                    hex.setLength(0);
                }
            }
        }
        return "";
    }

    private static String normalizeHex(String value) {
        String hex = value == null ? "" : value.trim().toLowerCase(Locale.US);
        if (hex.startsWith("sha256:")) {
            hex = hex.substring(7);
        }
        if (hex.length() != 64) {
            return "";
        }
        for (int i = 0; i < hex.length(); i++) {
            char c = hex.charAt(i);
            if (!(c >= '0' && c <= '9' || c >= 'a' && c <= 'f')) {
                return "";
            }
        }
        return hex;
    }

    private static boolean ownedMetadataUrl(URL url, int source, Config config) {
        String path = url.getPath();
        if (source == SOURCE_CNB) {
            return !config.cnbRepo.isEmpty()
                    && path.startsWith("/" + config.cnbRepo + "/-/");
        }
        return !config.githubRepo.isEmpty()
                && path.startsWith("/repos/" + config.githubRepo + "/");
    }

    private static boolean repositoryHost(String host) {
        return "cnb.cool".equals(host) || "github.com".equals(host)
                || "api.github.com".equals(host);
    }

    private static boolean allowedDownloadHost(String host) {
        if (host == null) {
            return false;
        }
        for (String allowed : DOWNLOAD_HOSTS) {
            if (host.equals(allowed) || host.endsWith("." + allowed)) {
                return true;
            }
        }
        return false;
    }

    private static String userAgent(Context context) {
        String version = installedVersionName(context);
        return "KimiCodeMobile/" + (version.isEmpty() ? "unknown" : version);
    }
}
