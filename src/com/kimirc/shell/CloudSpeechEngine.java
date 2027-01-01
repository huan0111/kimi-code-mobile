package com.kimirc.shell;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.Looper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

final class CloudSpeechEngine implements SpeechInputController.Engine {
    private final Activity activity;
    private final CloudSpeechConfig config;
    private final CloudSpeechStore store;
    private final CloudSpeechClient client;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private CloudSpeechStore.Session current;
    private SpeechInputController.Listener listener;
    private AudioRecord recorder;
    private Thread recordThread;
    private Thread transcriptionThread;
    private volatile boolean recording;
    private volatile boolean transcribing;
    private boolean resumeRequested;
    private int operation;

    CloudSpeechEngine(Activity activity) {
        this(activity, CloudSpeechConfig.load(activity));
    }

    CloudSpeechEngine(Activity activity, CloudSpeechConfig config) {
        this.activity = activity;
        this.config = config;
        store = new CloudSpeechStore(CloudSpeechConfig.storeDirectory(activity));
        client = new CloudSpeechClient(config.endpoint, config.mock,
                CloudSpeechConfig.installationId(activity));
    }

    @Override public long silenceTimeoutMs() {
        return 0L;
    }

    @Override public long maxRecordMs() {
        return CloudSpeechStore.MAX_SESSION_BYTES / 32L;
    }

    @Override public boolean waitForNetwork() {
        return true;
    }

    @Override public boolean awaitCompletion() {
        return current != null && (recording || transcribing);
    }

    boolean hasPending() {
        return store.pending() != null;
    }

    static String ownerKey(String owner) {
        if (owner == null || owner.isEmpty()) return "";
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(owner.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder();
            for (byte value : digest) result.append(String.format("%02x", value & 0xff));
            return result.toString();
        } catch (Exception error) {
            return "";
        }
    }

    boolean canResume(String owner) {
        CloudSpeechStore.Session pending = store.pending();
        String key = ownerKey(owner);
        resumeRequested = pending != null && !key.isEmpty() && pending.owner.equals(key)
                && !recording && !transcribing;
        return resumeRequested;
    }

    void delivered() {
        if (current != null) store.delete(current);
        current = null;
    }

    @Override public void start(SpeechInputController.Listener nextListener) {
        start("", nextListener);
    }

    @Override public void start(String owner, SpeechInputController.Listener nextListener) {
        boolean resume = resumeRequested;
        cancel();
        resumeRequested = resume;
        listener = nextListener;
        if (resumeRequested) {
            resumeRequested = false;
            current = store.pending();
            if (current == null || !current.owner.equals(ownerKey(owner))) {
                throw new IllegalStateException("missing pending speech");
            }
            beginTranscription();
            return;
        }
        try {
            current = store.create(ownerKey(owner));
            startRecording();
        } catch (IOException error) {
            throw new IllegalStateException(error);
        }
    }

    @SuppressLint("MissingPermission")
    private void startRecording() {
        client.prefetch();
        if (config.testAudio) {
            recording = true;
            final int ticket = ++operation;
            recordThread = new Thread(new Runnable() {
                @Override public void run() { recordAsset(ticket); }
            }, "KA01CloudAsset");
            recordThread.start();
            return;
        }
        int minimum = AudioRecord.getMinBufferSize(CloudSpeechStore.SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        if (minimum <= 0) throw new IllegalStateException("audio buffer unavailable");
        recorder = new AudioRecord.Builder()
                .setAudioSource(MediaRecorder.AudioSource.MIC)
                .setAudioFormat(new AudioFormat.Builder()
                        .setSampleRate(CloudSpeechStore.SAMPLE_RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                        .build())
                .setBufferSizeInBytes(Math.max(minimum * 2, 6400))
                .build();
        if (recorder.getState() != AudioRecord.STATE_INITIALIZED) {
            throw new IllegalStateException("audio recorder unavailable");
        }
        recorder.startRecording();
        if (recorder.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) {
            throw new IllegalStateException("audio recorder did not start");
        }
        recording = true;
        final int ticket = ++operation;
        recordThread = new Thread(new Runnable() {
            @Override public void run() { record(ticket); }
        }, "KA01CloudRecord");
        recordThread.start();
    }

    private void recordAsset(int ticket) {
        try (InputStream input = activity.getResources().openRawResource(R.raw.cloud_speech_test)) {
            byte[] buffer = new byte[3200];
            while (recording && ticket == operation && current != null) {
                int count = input.read(buffer);
                if (count < 0) break;
                if (count == 0) continue;
                store.append(current, buffer, count, count / 2);
                postLevel(buffer, count, ticket);
                if (config.realtime) Thread.sleep(Math.max(1L, count * 1000L / 32000L));
            }
        } catch (Exception error) {
            if (ticket == operation) postStatus("recoverable");
        } finally {
            finishRecording(ticket);
        }
    }

    private void record(int ticket) {
        try {
            byte[] buffer = new byte[3200];
            while (recording && ticket == operation && current != null) {
                int count = recorder.read(buffer, 0, buffer.length);
                if (count == 0) continue;
                if (count < 0) throw new IOException("audio read failed");
                store.append(current, buffer, count, count / 2);
                postLevel(buffer, count, ticket);
            }
        } catch (Exception error) {
            if (ticket == operation) postStatus("recoverable");
        } finally {
            try {
                recorder.stop();
            } catch (RuntimeException ignored) {
            }
            recorder.release();
            finishRecording(ticket);
        }
    }

    private void postLevel(final byte[] buffer, final int count, final int ticket) {
        int samples = count / 2;
        if (samples == 0) return;
        double sum = 0;
        for (int i = 0; i < samples; i++) {
            int offset = i * 2;
            short value = (short) ((buffer[offset] & 0xff) | (buffer[offset + 1] << 8));
            sum += (double) value * value;
        }
        double rms = Math.sqrt(sum / samples) / 32768.0;
        final float level = (float) Math.max(0.0, Math.min(10.0,
                (20.0 * Math.log10(Math.max(rms, 0.000001)) + 60.0) / 6.0));
        handler.post(new Runnable() {
            @Override public void run() {
                if (!recording || ticket != operation || listener == null) return;
                listener.onLevel(level);
                if (level >= 3.0f) listener.onSpeechStart();
            }
        });
    }

    private void finishRecording(int ticket) {
        if (ticket != operation || current == null) return;
        recording = false;
        try {
            store.stop(current);
        } catch (IOException error) {
            postStatus("recoverable");
            return;
        }
        beginTranscription();
    }

    @Override public void stop() {
        recording = false;
        if (recorder != null) {
            try {
                recorder.stop();
            } catch (RuntimeException ignored) {
            }
        }
    }

    private void beginTranscription() {
        if (current == null || transcribing) return;
        transcribing = true;
        final int ticket = ++operation;
        transcriptionThread = new Thread(new Runnable() {
            @Override public void run() { transcribe(ticket); }
        }, "KA01CloudTranscription");
        transcriptionThread.start();
    }

    private void transcribe(int ticket) {
        CloudSpeechStore.Session session = current;
        if (session == null) return;
        while (ticket == operation && current == session) {
            if (CloudSpeechConfig.MODE_OFF.equals(CloudSpeechConfig.mode(activity))) {
                postStatus("recoverable");
                return;
            }
            try {
                CloudTranscriptionWorker.transcribePending(store, session,
                        new CloudTranscriptionWorker.Transport() {
                            @Override public String recognize(byte[] audio) throws Exception {
                                return client.recognize(audio);
                            }
                        });
                handler.post(new Runnable() {
                    @Override public void run() {
                        if (ticket != operation || current != session || listener == null) return;
                        transcribing = false;
                        for (CloudSpeechStore.Chunk chunk : session.chunks) {
                            if (chunk.transcribed && !chunk.text.trim().isEmpty()) {
                                listener.onSegment(chunk.text);
                            }
                        }
                        listener.onSessionEnd();
                    }
                });
                return;
            } catch (CloudSpeechClient.CloudException error) {
                if (error.kind != CloudSpeechClient.ERROR_NETWORK) {
                    postError(ticket, session, error.kind);
                    return;
                }
                postStatus("waiting_network");
                try {
                    Thread.sleep(10000L);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return;
                }
            } catch (Exception error) {
                postError(ticket, session, CloudSpeechClient.ERROR_FAILED);
                return;
            }
        }
    }

    private void postError(final int ticket, final CloudSpeechStore.Session session, final int kind) {
        handler.post(new Runnable() {
            @Override public void run() {
                if (ticket != operation || current != session || listener == null) return;
                transcribing = false;
                listener.onError(SpeechInputController.ERROR_FAILED);
                listener.onStatus(kind == CloudSpeechClient.ERROR_QUOTA ? "quota" : "recoverable");
            }
        });
    }

    private void postStatus(final String status) {
        handler.post(new Runnable() {
            @Override public void run() {
                if (listener != null) listener.onStatus(status);
            }
        });
    }

    @Override public void cancel() {
        operation++;
        recording = false;
        transcribing = false;
        resumeRequested = false;
        if (recorder != null) {
            try {
                recorder.stop();
            } catch (RuntimeException ignored) {
            }
            try {
                recorder.release();
            } catch (RuntimeException ignored) {
            }
            recorder = null;
        }
        if (recordThread != null) recordThread.interrupt();
        if (transcriptionThread != null) transcriptionThread.interrupt();
        current = null;
    }

    @Override public void discard() {
        CloudSpeechStore.Session session = current != null ? current : store.pending();
        cancel();
        if (session != null) store.delete(session);
    }

    @Override public void destroy() {
        cancel();
    }
}
