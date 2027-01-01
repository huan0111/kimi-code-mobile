package com.kimirc.shell;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.Base64;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

final class CloudSpeechClient {
    static final int ERROR_NETWORK = 1;
    static final int ERROR_AUTH = 2;
    static final int ERROR_QUOTA = 3;
    static final int ERROR_FAILED = 4;

    static final class CloudException extends IOException {
        final int kind;

        CloudException(int kind, String message) {
            super(message);
            this.kind = kind;
        }
    }

    static final class Auth {
        final String secretId;
        final String secretKey;
        final String token;
        final long expiredTime;

        Auth(String secretId, String secretKey, String token, long expiredTime) {
            this.secretId = secretId;
            this.secretKey = secretKey;
            this.token = token;
            this.expiredTime = expiredTime;
        }

        boolean valid() {
            return !secretId.isEmpty() && !secretKey.isEmpty() && expiredTime > System.currentTimeMillis() / 1000L + 30L;
        }
    }

    private final String endpoint;
    private final boolean mock;
    private final String installationId;
    private Auth auth;

    CloudSpeechClient(String endpoint, boolean mock, String installationId) {
        this.endpoint = endpoint == null ? "" : endpoint.replaceAll("/+$", "");
        this.mock = mock;
        this.installationId = installationId;
    }

    void prefetch() {
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    authorize();
                } catch (CloudException ignored) {
                }
            }
        }, "KA01CloudAuthorization").start();
    }

    synchronized Auth authorize() throws CloudException {
        if (auth != null && auth.valid()) return auth;
        if (endpoint.isEmpty()) throw new CloudException(ERROR_AUTH, "authorization is not configured");
        if (!endpoint.startsWith("https://") && !isLocalEndpoint(endpoint)) {
            throw new CloudException(ERROR_AUTH, "authorization requires HTTPS");
        }
        String body = "{\"installationId\":\"" + json(installationId) + "\"}";
        String response = request("POST", endpoint + "/authorize", body, null, null, 0, false);
        Auth result = new Auth(stringField(response, "secretId"), stringField(response, "secretKey"),
                stringField(response, "token"), longField(response, "expiredTime"));
        if (!result.valid()) throw new CloudException(ERROR_AUTH, "invalid temporary authorization");
        auth = result;
        return auth;
    }

    String recognize(byte[] audio) throws CloudException {
        if (audio == null || audio.length == 0 || audio.length > CloudSpeechStore.MAX_CHUNK_BYTES) {
            throw new CloudException(ERROR_FAILED, "invalid audio length");
        }
        Auth current = authorize();
        String body = "{\"EngSerViceType\":\"16k_zh\",\"SourceType\":1,\"VoiceFormat\":\"pcm\","
                + "\"DataLen\":" + audio.length + ",\"Data\":\""
                + Base64.getEncoder().encodeToString(audio) + "\"}";
        String response;
        if (mock) {
            response = request("POST", endpoint + "/asr", body, null, null, 0, false);
        } else {
            long timestamp = System.currentTimeMillis() / 1000L;
            try {
                response = request("POST", "https://asr.tencentcloudapi.com", body, current,
                        authorization(current, timestamp, body), timestamp, true);
            } catch (CloudException error) {
                if (error.kind != ERROR_AUTH) throw error;
                auth = null;
                current = authorize();
                try {
                    response = request("POST", "https://asr.tencentcloudapi.com", body, current,
                            authorization(current, timestamp, body), timestamp, true);
                } catch (Exception signingError) {
                    throw new CloudException(ERROR_AUTH, "signing failed");
                }
            } catch (Exception signingError) {
                throw new CloudException(ERROR_AUTH, "signing failed");
            }
        }
        String error = errorCode(response);
        if (!error.isEmpty()) {
            if (error.contains("Amount") || error.contains("Isolate") || error.contains("TooMany")) {
                throw new CloudException(ERROR_QUOTA, "recognition quota unavailable");
            }
            if (error.contains("Auth") || error.contains("Signature") || error.contains("Unauthorized")) {
                throw new CloudException(ERROR_AUTH, "temporary authorization rejected");
            }
            throw new CloudException(ERROR_FAILED, "recognition failed");
        }
        String result = stringField(response, "Result");
        if (result.isEmpty() && response.contains("\"Error\"")) {
            throw new CloudException(ERROR_FAILED, "recognition failed");
        }
        return result;
    }

    private String authorization(Auth auth, long timestamp, String body) throws Exception {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        dateFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
        String date = dateFormat.format(new Date(timestamp * 1000L));
        String payloadHash = hex(MessageDigest.getInstance("SHA-256").digest(body.getBytes(StandardCharsets.UTF_8)));
        String canonical = "POST\n/\n\ncontent-type:application/json; charset=utf-8\n"
                + "host:asr.tencentcloudapi.com\n\ncontent-type;host\n" + payloadHash;
        String canonicalHash = hex(MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8)));
        String scope = date + "/asr/tc3_request";
        String toSign = "TC3-HMAC-SHA256\n" + timestamp + "\n" + scope + "\n" + canonicalHash;
        byte[] dateKey = hmac(("TC3" + auth.secretKey).getBytes(StandardCharsets.UTF_8), date);
        byte[] serviceKey = hmac(dateKey, "asr");
        byte[] signingKey = hmac(serviceKey, "tc3_request");
        return "TC3-HMAC-SHA256 Credential=" + auth.secretId + "/" + scope
                + ", SignedHeaders=content-type;host, Signature=" + hex(hmac(signingKey, toSign));
    }

    private static byte[] hmac(byte[] key, String value) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String hex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte value : bytes) result.append(String.format(Locale.US, "%02x", value & 0xff));
        return result.toString();
    }

    private static String request(String method, String url, String body, Auth auth,
            String authorization, long timestamp, boolean asr) throws CloudException {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setRequestMethod(method);
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(20000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            if (asr) {
                connection.setRequestProperty("X-TC-Action", "SentenceRecognition");
                connection.setRequestProperty("X-TC-Version", "2019-06-14");
                connection.setRequestProperty("X-TC-Timestamp", String.valueOf(timestamp));
                connection.setRequestProperty("Authorization", authorization);
                if (!auth.token.isEmpty()) connection.setRequestProperty("X-TC-Token", auth.token);
            }
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            connection.setFixedLengthStreamingMode(bytes.length);
            OutputStream output = connection.getOutputStream();
            output.write(bytes);
            output.close();
            int status = connection.getResponseCode();
            InputStream input = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
            String response = readLimited(input);
            if (status == 401 || status == 403) throw new CloudException(ERROR_AUTH, "authorization rejected");
            if (status == 429) throw new CloudException(ERROR_QUOTA, "authorization rate limited");
            if (status >= 500) throw new CloudException(ERROR_NETWORK, "temporary service error");
            if (status >= 400) throw new CloudException(ERROR_FAILED, "request rejected");
            return response;
        } catch (CloudException error) {
            throw error;
        } catch (IOException error) {
            throw new CloudException(ERROR_NETWORK, "network unavailable");
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static String readLimited(InputStream input) throws IOException {
        if (input == null) return "";
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int count;
        while ((count = input.read(buffer)) >= 0) {
            if (count == 0) continue;
            output.write(buffer, 0, count);
            if (output.size() > 1024 * 1024) throw new IOException("response too large");
        }
        input.close();
        return new String(output.toByteArray(), StandardCharsets.UTF_8);
    }

    private static boolean isLocalEndpoint(String endpoint) {
        return endpoint.startsWith("http://10.0.2.2:") || endpoint.startsWith("http://127.0.0.1:")
                || endpoint.startsWith("http://localhost:");
    }

    private static String errorCode(String response) {
        int error = response.indexOf("\"Error\"");
        return error < 0 ? "" : stringField(response.substring(error), "Code");
    }

    private static String stringField(String json, String name) {
        String marker = "\"" + name + "\"";
        int start = json.indexOf(marker);
        if (start < 0) return "";
        start = json.indexOf(':', start + marker.length());
        if (start < 0) return "";
        start++;
        while (start < json.length() && Character.isWhitespace(json.charAt(start))) start++;
        if (start >= json.length() || json.charAt(start) != '"') return "";
        StringBuilder result = new StringBuilder();
        boolean escaped = false;
        for (int i = start + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (escaped) {
                if (c == 'n') result.append('\n');
                else if (c == 'r') result.append('\r');
                else if (c == 't') result.append('\t');
                else result.append(c);
                escaped = false;
            } else if (c == '\\') {
                escaped = true;
            } else if (c == '"') {
                return result.toString();
            } else {
                result.append(c);
            }
        }
        return "";
    }

    private static long longField(String json, String name) {
        String marker = "\"" + name + "\"";
        int start = json.indexOf(marker);
        if (start < 0) return 0L;
        start = json.indexOf(':', start + marker.length());
        if (start < 0) return 0L;
        start++;
        while (start < json.length() && Character.isWhitespace(json.charAt(start))) start++;
        int end = start;
        while (end < json.length() && Character.isDigit(json.charAt(end))) end++;
        if (end == start) return 0L;
        try {
            return Long.parseLong(json.substring(start, end));
        } catch (NumberFormatException error) {
            return 0L;
        }
    }

    private static String json(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
