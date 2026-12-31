package com.kimirc.shell;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public final class SpeechConsentStore {
    private static final String FILE_NAME = "speech_recognition_consent";

    private SpeechConsentStore() {
    }

    static boolean enabled(Context context) {
        return "1".equals(read(context));
    }

    static boolean asked(Context context) {
        return file(context).exists();
    }

    static void set(Context context, boolean enabled) {
        File file = file(context);
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write((enabled ? "1" : "0").getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignored) {
        }
    }

    private static String read(Context context) {
        File file = file(context);
        if (!file.exists()) return "";
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(file), StandardCharsets.UTF_8))) {
            String value = reader.readLine();
            return value == null ? "" : value.trim();
        } catch (IOException e) {
            return "";
        }
    }

    private static File file(Context context) {
        return new File(context.getApplicationContext().getFilesDir(), FILE_NAME);
    }
}
