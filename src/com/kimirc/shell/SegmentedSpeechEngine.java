package com.kimirc.shell;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import java.io.IOException;
import java.util.ArrayList;

final class SegmentedSpeechEngine implements SpeechInputController.Engine {
    private static final int SAMPLE_RATE = 16000;
    private static final int READ_BYTES = 3200;

    private final Activity activity;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SpeechInputController.Engine fallback;
    private boolean forceFallback;
    private Stream current;

    private static final class Stream {
        final SpeechInputController.Listener listener;
        SpeechRecognizer recognizer;
        AudioRecord recorder;
        ParcelFileDescriptor readFd;
        ParcelFileDescriptor writeFd;
        Thread feeder;
        volatile boolean capturing = true;
        volatile boolean stopping;
        volatile boolean closed;
        volatile boolean feedFinished;
        boolean heardAudio;
        boolean localSpeech;
        boolean hadSegment;
        String formalText = "";
        String lastSegment = "";

        Stream(SpeechInputController.Listener listener) {
            this.listener = listener;
        }
    }

    SegmentedSpeechEngine(Activity activity, SpeechInputController.Engine fallback) {
        this.activity = activity;
        this.fallback = fallback;
    }

    static boolean shouldUseSegmented(int sdkInt, boolean forceFallback) {
        return sdkInt >= 33 && !forceFallback;
    }

    static boolean shouldFallbackAfterError(int error, boolean heardAudio, boolean hadSegment) {
        if (error == SpeechRecognizer.ERROR_AUDIO || error == SpeechRecognizer.ERROR_CLIENT
                || error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) return true;
        return (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
                && heardAudio && !hadSegment;
    }

    static boolean shouldFallbackAfterEnd(boolean heardAudio, boolean hadSegment) {
        return heardAudio && !hadSegment;
    }

    static boolean shouldFallbackAfterCancel(boolean stopping, boolean feedFinished) {
        return stopping && !feedFinished;
    }

    static String finalSuffix(String formalText, String lastSegment, String finalText) {
        String cleaned = finalText == null ? "" : finalText.trim();
        if (cleaned.isEmpty()) return "";
        if (formalText.isEmpty()) return cleaned;
        if (cleaned.equals(formalText) || cleaned.equals(lastSegment)) return "";
        String prefix = formalText + " ";
        if (cleaned.startsWith(prefix)) return cleaned.substring(prefix.length()).trim();
        String compactFormal = formalText.replace(" ", "");
        if (cleaned.equals(compactFormal)) return "";
        if (cleaned.startsWith(compactFormal)) {
            return cleaned.substring(compactFormal.length()).trim();
        }
        return null;
    }

    @Override public void start(SpeechInputController.Listener listener) {
        if (!shouldUseSegmented(android.os.Build.VERSION.SDK_INT, forceFallback)) {
            current = null;
            fallback.start(listener);
            return;
        }
        closeCurrent(true);
        final Stream stream = new Stream(listener);
        current = stream;
        try {
            startStream(stream);
        } catch (Exception error) {
            forceFallback = true;
            closeCurrent(true);
            throw new RuntimeException(error);
        }
    }

    @Override public boolean awaitCompletion() {
        return current != null && !current.closed;
    }

    @Override public void stop() {
        Stream stream = current;
        if (stream == null) {
            fallback.stop();
            return;
        }
        stopCapture(stream);
    }

    @Override public void cancel() {
        closeCurrent(true);
        fallback.cancel();
    }

    @Override public void destroy() {
        closeCurrent(true);
        fallback.destroy();
    }

    @SuppressLint("MissingPermission")
    private void startStream(final Stream stream) throws IOException {
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createReliablePipe();
        stream.readFd = pipe[0];
        stream.writeFd = pipe[1];
        int minimum = AudioRecord.getMinBufferSize(SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        if (minimum <= 0) throw new IOException("audio buffer unavailable");
        stream.recorder = new AudioRecord.Builder()
                .setAudioSource(MediaRecorder.AudioSource.MIC)
                .setAudioFormat(new AudioFormat.Builder()
                        .setSampleRate(SAMPLE_RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                        .build())
                .setBufferSizeInBytes(Math.max(minimum * 2, READ_BYTES * 2))
                .build();
        if (stream.recorder.getState() != AudioRecord.STATE_INITIALIZED) {
            throw new IOException("audio recorder unavailable");
        }
        stream.recorder.startRecording();
        if (stream.recorder.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) {
            throw new IOException("audio recorder did not start");
        }

        stream.recognizer = SpeechRecognizer.createSpeechRecognizer(activity);
        stream.recognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle params) { }

            @Override public void onBeginningOfSpeech() {
                if (isOpen(stream)) stream.listener.onSpeechStart();
            }

            @Override public void onRmsChanged(float rmsdB) { }

            @Override public void onBufferReceived(byte[] buffer) { }

            @Override public void onEndOfSpeech() {
                if (isOpen(stream)) stream.listener.onEndpoint();
            }

            @Override public void onError(int error) {
                if (!isOpen(stream)) return;
                if (shouldFallbackAfterError(error, stream.heardAudio, stream.hadSegment)) {
                    forceFallback = true;
                }
                closeCurrent(true);
                stream.listener.onError(mapError(error));
            }

            @Override public void onResults(Bundle results) {
                if (!isOpen(stream)) return;
                String text = bestText(results);
                if (!stream.hadSegment) {
                    emitSegment(stream, text);
                } else {
                    String suffix = finalSuffix(stream.formalText, stream.lastSegment, text);
                    if (suffix == null) stream.listener.onSpeechStart();
                    else if (!suffix.isEmpty()) emitSegment(stream, suffix);
                }
                if (shouldFallbackAfterEnd(stream.heardAudio, stream.hadSegment)) {
                    forceFallback = true;
                }
                closeCurrent(false);
                stream.listener.onSessionEnd();
            }

            @Override public void onPartialResults(Bundle partialResults) {
                if (isOpen(stream)) stream.listener.onPartial(bestText(partialResults));
            }

            @Override public void onSegmentResults(Bundle segmentResults) {
                if (!isOpen(stream)) return;
                emitSegment(stream, bestText(segmentResults));
            }

            @Override public void onEndOfSegmentedSession() {
                if (!isOpen(stream)) return;
                if (shouldFallbackAfterEnd(stream.heardAudio, stream.hadSegment)) {
                    forceFallback = true;
                }
                closeCurrent(false);
                stream.listener.onSessionEnd();
            }

            @Override public void onEvent(int eventType, Bundle params) { }
        });

        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN");
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        intent.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, activity.getPackageName());
        intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, stream.readFd);
        intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, SAMPLE_RATE);
        intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1);
        intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT);
        intent.putExtra(RecognizerIntent.EXTRA_SEGMENTED_SESSION, RecognizerIntent.EXTRA_AUDIO_SOURCE);
        stream.recognizer.startListening(intent);
        stream.feeder = new Thread(new Runnable() {
            @Override public void run() { feed(stream); }
        }, "KA01SpeechPcm");
        stream.feeder.start();
    }

    private void emitSegment(Stream stream, String text) {
        String cleaned = text == null ? "" : text.trim();
        if (cleaned.isEmpty() || cleaned.equals(stream.lastSegment)) return;
        stream.hadSegment = true;
        stream.formalText = stream.formalText.isEmpty() ? cleaned : stream.formalText + " " + cleaned;
        stream.lastSegment = cleaned;
        stream.listener.onSegment(cleaned);
    }

    private void feed(Stream stream) {
        try (ParcelFileDescriptor.AutoCloseOutputStream output =
                     new ParcelFileDescriptor.AutoCloseOutputStream(stream.writeFd)) {
            byte[] buffer = new byte[READ_BYTES];
            while (stream.capturing && !stream.closed) {
                int count = stream.recorder.read(buffer, 0, buffer.length);
                if (count == 0) continue;
                if (count < 0) throw new IOException("audio read failed");
                output.write(buffer, 0, count);
                output.flush();
                postLevel(stream, buffer, count);
            }
        } catch (Exception error) {
            if (!stream.stopping && isOpen(stream)) {
                forceFallback = true;
                handler.post(new Runnable() {
                    @Override public void run() {
                        if (!isOpen(stream)) return;
                        closeCurrent(true);
                        stream.listener.onError(SpeechInputController.ERROR_FAILED);
                    }
                });
            }
        } finally {
            stream.feedFinished = true;
            try {
                stream.recorder.release();
            } catch (RuntimeException ignored) {
            }
        }
    }

    private void postLevel(final Stream stream, byte[] buffer, int count) {
        int samples = count / 2;
        if (samples == 0) return;
        double sum = 0;
        for (int i = 0; i < samples; i++) {
            int offset = i * 2;
            short value = (short) ((buffer[offset] & 0xff) | (buffer[offset + 1] << 8));
            sum += (double) value * value;
        }
        double rms = Math.sqrt(sum / samples) / 32768.0;
        double db = 20.0 * Math.log10(Math.max(rms, 0.000001));
        final float level = (float) Math.max(0.0, Math.min(10.0, (db + 60.0) / 6.0));
        handler.post(new Runnable() {
            @Override public void run() {
                if (!isOpen(stream) || !stream.capturing) return;
                stream.listener.onLevel(level);
                if (level >= 3.0f) {
                    stream.heardAudio = true;
                    if (!stream.localSpeech) {
                        stream.localSpeech = true;
                        stream.listener.onSpeechStart();
                    }
                }
            }
        });
    }

    private void stopCapture(Stream stream) {
        stream.stopping = true;
        stream.capturing = false;
        try {
            if (stream.recorder.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) {
                stream.recorder.stop();
            }
        } catch (RuntimeException ignored) {
        }
    }

    private boolean isOpen(Stream stream) {
        return current == stream && !stream.closed;
    }

    private void closeCurrent(boolean cancel) {
        Stream stream = current;
        if (stream == null) return;
        current = null;
        if (cancel && shouldFallbackAfterCancel(stream.stopping, stream.feedFinished)) {
            forceFallback = true;
        }
        stream.closed = true;
        stream.capturing = false;
        stream.stopping = true;
        if (stream.feeder != null) stream.feeder.interrupt();
        close(stream.readFd);
        close(stream.writeFd);
        if (stream.recorder != null) {
            try {
                stream.recorder.stop();
            } catch (RuntimeException ignored) {
            }
            try {
                stream.recorder.release();
            } catch (RuntimeException ignored) {
            }
        }
        if (stream.recognizer != null) {
            try {
                if (cancel) stream.recognizer.cancel();
                stream.recognizer.destroy();
            } catch (RuntimeException ignored) {
            }
        }
    }

    private static int mapError(int error) {
        if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
            return SpeechInputController.ERROR_RECOVERABLE;
        }
        if (error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT) {
            return SpeechInputController.ERROR_NETWORK_TIMEOUT;
        }
        if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
            return SpeechInputController.ERROR_UNAVAILABLE;
        }
        return SpeechInputController.ERROR_FAILED;
    }

    private static String bestText(Bundle results) {
        if (results == null) return "";
        ArrayList<String> values = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        return values == null || values.isEmpty() || values.get(0) == null ? "" : values.get(0);
    }

    private static void close(ParcelFileDescriptor descriptor) {
        if (descriptor == null) return;
        try {
            descriptor.close();
        } catch (IOException ignored) {
        }
    }
}
