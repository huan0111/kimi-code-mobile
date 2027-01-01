package com.kimirc.shell;

import android.content.Context;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.UUID;

final class CloudSpeechConfig {
    static final String MODE_UNSET = "";
    static final String MODE_SYSTEM = "system";
    static final String MODE_CLOUD = "cloud";
    static final String MODE_OFF = "off";

    final String endpoint;
    final boolean mock;
    final boolean testAudio;
    final boolean realtime;

    private CloudSpeechConfig(String endpoint, boolean mock, boolean testAudio, boolean realtime) {
        this.endpoint = endpoint;
        this.mock = mock;
        this.testAudio = testAudio;
        this.realtime = realtime;
    }

    static CloudSpeechConfig load(Context context) {
        Properties properties = new Properties();
        try (InputStream input = context.getResources().openRawResource(R.raw.cloud_speech_config)) {
            properties.load(input);
        } catch (Exception ignored) {
        }
        boolean mock = Boolean.parseBoolean(properties.getProperty("test_mode", "false"));
        return new CloudSpeechConfig(properties.getProperty("authorization_endpoint", "").trim(), mock,
                Boolean.parseBoolean(properties.getProperty("test_audio", "false")),
                Boolean.parseBoolean(properties.getProperty("test_realtime", "false")));
    }

    static String mode(Context context) {
        return read(context, "cloud_speech_mode");
    }

    static void setMode(Context context, String mode) {
        write(context, "cloud_speech_mode", mode);
    }

    static File storeDirectory(Context context) {
        return new File(context.getNoBackupFilesDir(), "cloud-speech");
    }

    static String installationId(Context context) {
        File file = new File(context.getNoBackupFilesDir(), "cloud_speech_installation");
        String existing = read(context, file.getName());
        if (!existing.isEmpty()) return existing;
        String value = UUID.randomUUID().toString();
        write(context, file.getName(), value);
        return value;
    }

    private static String read(Context context, String name) {
        File file = new File(context.getNoBackupFilesDir(), name);
        if (!file.exists()) return "";
        try (FileInputStream input = new FileInputStream(file)) {
            byte[] bytes = new byte[(int) Math.min(file.length(), 256)];
            int count = input.read(bytes);
            return count <= 0 ? "" : new String(bytes, 0, count, StandardCharsets.UTF_8).trim();
        } catch (IOException error) {
            return "";
        }
    }

    private static void write(Context context, String name, String value) {
        File file = new File(context.getNoBackupFilesDir(), name);
        try (FileOutputStream output = new FileOutputStream(file)) {
            output.write(value.getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignored) {
        }
    }
}
