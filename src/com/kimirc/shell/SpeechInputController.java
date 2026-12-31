package com.kimirc.shell;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class SpeechInputController {
    public static final int STATE_IDLE = 0;
    public static final int STATE_RECORDING = 1;
    public static final int STATE_RECOGNIZING = 2;
    public static final int STATE_CANCELLED = 3;

    public static final int ERROR_NONE = 0;
    public static final int ERROR_UNAVAILABLE = 1;
    public static final int ERROR_TIMEOUT = 2;
    public static final int ERROR_EMPTY = 3;
    public static final int ERROR_FAILED = 4;
    public static final int ERROR_PAUSED_FINAL = 5;
    public static final int ERROR_RECOVERABLE = 6;

    static final long SILENCE_TIMEOUT_MS = 15000L;
    static final long MAX_RECORD_TIMEOUT_MS = 60000L;
    static final long RESULT_TIMEOUT_MS = 3000L;
    static final long ENDPOINT_RESTART_MS = 1200L;
    static final long RECOVERY_RESTART_MS = 400L;
    static final int MAX_RECOVERY_ATTEMPTS = 2;

    public interface Engine {
        void start(Listener listener);
        void stop();
        void cancel();
        void destroy();
    }

    public interface Listener {
        void onActivity();
        void onEndpoint();
        void onLevel(float level);
        void onPartial(String text);
        void onFinal(String text);
        void onError(int error);
    }

    public interface Scheduler {
        void post(Runnable runnable, long delayMs);
        void remove(Runnable runnable);
    }

    public interface Callback {
        void onState(int state, int error);
        void onTranscript(long generation, String owner, String text);
        void onLevel(float level);
    }

    private final Engine engine;
    private final Scheduler scheduler;
    private final Callback callback;
    private int state = STATE_IDLE;
    private int generation;
    private int engineSequence;
    private int recoveryAttempts;
    private int partialEngineId = -1;
    private String owner = "";
    private String partial = "";
    private String earlyFinal = "";
    private final List<String> segments = new ArrayList<>();
    private final Set<Integer> seenPartialIds = new HashSet<>();
    private final Set<Integer> confirmedPartialIds = new HashSet<>();
    private boolean confirmRequested;
    private boolean unconfirmedPartial;

    private final Runnable silenceTimeout = new Runnable() {
        @Override public void run() { expireRecording(); }
    };
    private final Runnable maxRecordTimeout = new Runnable() {
        @Override public void run() { expireRecording(); }
    };
    private final Runnable endpointRestart = new Runnable() {
        @Override public void run() {
            if (state != STATE_RECORDING || confirmRequested) return;
            capturePartial();
            try {
                startEngine(generation);
            } catch (RuntimeException error) {
                fail(ERROR_FAILED);
            }
        }
    };
    private final Runnable recoveryRestart = new Runnable() {
        @Override public void run() {
            if (state != STATE_RECORDING || confirmRequested || recoveryAttempts > MAX_RECOVERY_ATTEMPTS) return;
            try {
                startEngine(generation);
            } catch (RuntimeException error) {
                fail(ERROR_FAILED);
            }
        }
    };
    private final Runnable resultTimeout = new Runnable() {
        @Override public void run() {
            if (state == STATE_RECOGNIZING && (!partial.isEmpty() || !earlyFinal.isEmpty())) {
                callback.onState(state, ERROR_TIMEOUT);
            } else {
                fail(ERROR_TIMEOUT);
            }
        }
    };

    public SpeechInputController(Engine engine, Scheduler scheduler, Callback callback) {
        this.engine = engine;
        this.scheduler = scheduler;
        this.callback = callback;
    }

    public synchronized long start(String pageOwner) {
        if (state != STATE_IDLE || pageOwner == null || pageOwner.isEmpty()) return -1L;
        generation++;
        final int ticket = generation;
        owner = pageOwner;
        partial = "";
        earlyFinal = "";
        segments.clear();
        confirmRequested = false;
        unconfirmedPartial = false;
        seenPartialIds.clear();
        confirmedPartialIds.clear();
        partialEngineId = -1;
        recoveryAttempts = 0;
        state = STATE_RECORDING;
        callback.onState(state, ERROR_NONE);
        scheduler.post(silenceTimeout, SILENCE_TIMEOUT_MS);
        scheduler.post(maxRecordTimeout, MAX_RECORD_TIMEOUT_MS);
        try {
            startEngine(ticket);
        } catch (RuntimeException error) {
            fail(ticket, ERROR_FAILED);
            return -1L;
        }
        return ticket;
    }

    private void startEngine(final int ticket) {
        final int engineId = ++engineSequence;
        engine.start(new Listener() {
            @Override public void onActivity() {
                synchronized (SpeechInputController.this) {
                    if (ticket == generation && engineId == engineSequence && state == STATE_RECORDING) {
                        scheduler.remove(silenceTimeout);
                        scheduler.post(silenceTimeout, SILENCE_TIMEOUT_MS);
                    }
                }
            }

            @Override public void onEndpoint() {
                synchronized (SpeechInputController.this) {
                    if (ticket == generation && engineId == engineSequence
                            && state == STATE_RECORDING && !confirmRequested) {
                        scheduler.remove(endpointRestart);
                        scheduler.post(endpointRestart, ENDPOINT_RESTART_MS);
                    }
                }
            }

            @Override public void onLevel(float level) {
                synchronized (SpeechInputController.this) {
                    if (ticket == generation && engineId == engineSequence && state == STATE_RECORDING) {
                        callback.onLevel(level);
                        if (level > 0.03f) onActivity();
                    }
                }
            }

            @Override public void onPartial(String text) {
                synchronized (SpeechInputController.this) {
                    if (ticket == generation && engineId == engineSequence && state == STATE_RECORDING && text != null) {
                        partial = text;
                        partialEngineId = engineId;
                        seenPartialIds.add(engineId);
                        unconfirmedPartial = true;
                        onActivity();
                    }
                }
            }

            @Override public void onFinal(String text) {
                synchronized (SpeechInputController.this) {
                    if (ticket != generation || engineId != engineSequence
                            || state == STATE_IDLE || state == STATE_CANCELLED) return;
                    scheduler.remove(endpointRestart);
                    scheduler.remove(recoveryRestart);
                    String cleaned = text == null ? "" : text.trim();
                    if (!cleaned.isEmpty()) recoveryAttempts = 0;
                    if (state == STATE_RECORDING && !confirmRequested) {
                        if (cleaned.isEmpty()) {
                            onActivity();
                            return;
                        }
                        segments.add(cleaned);
                        updatePartialConfirmation(engineId, cleaned);
                        partial = "";
                        earlyFinal = recognizedText();
                        callback.onState(state, ERROR_PAUSED_FINAL);
                        try {
                            startEngine(ticket);
                        } catch (RuntimeException error) {
                            fail(ticket, ERROR_FAILED);
                        }
                        return;
                    }
                    if (!cleaned.isEmpty() && (segments.isEmpty()
                            || !segments.get(segments.size() - 1).equals(cleaned))) {
                        segments.add(cleaned);
                    }
                    updatePartialConfirmation(engineId, cleaned);
                    partial = "";
                    earlyFinal = recognizedText();
                    if (!confirmRequested) {
                        callback.onState(state, ERROR_PAUSED_FINAL);
                        return;
                    }
                    finish(ticket, earlyFinal);
                }
            }

            @Override public void onError(int error) {
                engineError(ticket, engineId, error);
            }
        });
    }

    private void updatePartialConfirmation(int engineId, String finalText) {
        if (partialEngineId == engineId && !finalText.isEmpty()
                && (partial.isEmpty() || finalText.contains(partial))) {
            confirmedPartialIds.add(engineId);
        }
        unconfirmedPartial = !confirmedPartialIds.containsAll(seenPartialIds);
    }

    private void capturePartial() {
        if (partial.isEmpty()) return;
        if (segments.isEmpty() || !segments.get(segments.size() - 1).equals(partial)) {
            segments.add(partial);
        }
        partial = "";
        earlyFinal = recognizedText();
        unconfirmedPartial = true;
    }

    public synchronized boolean sendAllowed() {
        return !unconfirmedPartial && !earlyFinal.isEmpty();
    }

    private String recognizedText() {
        StringBuilder result = new StringBuilder();
        for (String segment : segments) {
            if (result.length() > 0) result.append(' ');
            result.append(segment);
        }
        if (!partial.isEmpty() && !partial.equals(segments.isEmpty() ? "" : segments.get(segments.size() - 1))) {
            if (result.length() > 0) result.append(' ');
            result.append(partial);
        }
        return result.toString().trim();
    }

    public synchronized void release() {
        confirmRequested = true;
        if (state == STATE_RECOGNIZING) {
            String recognized = recognizedText();
            if (!recognized.isEmpty()) finish(generation, recognized);
            else fail(ERROR_TIMEOUT);
            return;
        }
        if (state != STATE_RECORDING) return;
        state = STATE_RECOGNIZING;
        callback.onState(state, ERROR_NONE);
        final int ticket = generation;
        scheduler.remove(silenceTimeout);
        scheduler.remove(maxRecordTimeout);
        scheduler.remove(endpointRestart);
        scheduler.remove(recoveryRestart);
        try {
            engine.stop();
        } catch (RuntimeException error) {
            fail(ERROR_FAILED);
            return;
        }
        if (ticket != generation || state != STATE_RECOGNIZING) return;
        if (!earlyFinal.isEmpty() && partial.isEmpty()) {
            finish(ticket, earlyFinal);
            return;
        }
        if (ticket == generation && state == STATE_RECOGNIZING) {
            scheduler.post(resultTimeout, RESULT_TIMEOUT_MS);
        }
    }

    public synchronized void cancel() {
        if (state == STATE_IDLE) return;
        generation++;
        state = STATE_CANCELLED;
        scheduler.remove(silenceTimeout);
        scheduler.remove(maxRecordTimeout);
        scheduler.remove(endpointRestart);
        scheduler.remove(recoveryRestart);
        scheduler.remove(resultTimeout);
        owner = "";
        partial = "";
        earlyFinal = "";
        segments.clear();
        confirmRequested = false;
        unconfirmedPartial = false;
        seenPartialIds.clear();
        confirmedPartialIds.clear();
        partialEngineId = -1;
        recoveryAttempts = 0;
        try {
            engine.cancel();
        } catch (RuntimeException ignored) {
        }
        callback.onState(STATE_CANCELLED, ERROR_NONE);
        state = STATE_IDLE;
    }

    public synchronized void destroy() {
        cancel();
        try {
            engine.destroy();
        } catch (RuntimeException ignored) {
        }
    }

    public synchronized boolean isActive() {
        return state != STATE_IDLE;
    }

    public synchronized boolean isRecording() {
        return state == STATE_RECORDING;
    }

    public synchronized String owner() {
        return owner;
    }

    private void engineError(int ticket, int engineId, int error) {
        if (ticket != generation || engineId != engineSequence || state == STATE_IDLE || state == STATE_CANCELLED) return;
        if (error == ERROR_RECOVERABLE && state == STATE_RECORDING && !confirmRequested
                && recoveryAttempts < MAX_RECOVERY_ATTEMPTS) {
            capturePartial();
            recoveryAttempts++;
            scheduler.remove(endpointRestart);
            scheduler.remove(recoveryRestart);
            scheduler.post(recoveryRestart, RECOVERY_RESTART_MS);
            callback.onState(STATE_RECORDING, ERROR_NONE);
            return;
        }
        capturePartial();
        if (earlyFinal.isEmpty()) {
            fail(ticket, error);
            return;
        }
        engineSequence++;
        state = STATE_RECOGNIZING;
        scheduler.remove(silenceTimeout);
        scheduler.remove(maxRecordTimeout);
        scheduler.remove(endpointRestart);
        scheduler.remove(recoveryRestart);
        scheduler.remove(resultTimeout);
        try {
            engine.cancel();
        } catch (RuntimeException ignored) {
        }
        callback.onState(state, error);
    }

    private void expireRecording() {
        if (state != STATE_RECORDING) return;
        state = STATE_RECOGNIZING;
        callback.onState(state, ERROR_NONE);
        scheduler.remove(silenceTimeout);
        scheduler.remove(maxRecordTimeout);
        final int ticket = generation;
        try {
            engine.stop();
        } catch (RuntimeException error) {
            fail(ERROR_FAILED);
            return;
        }
        if (ticket != generation || state != STATE_RECOGNIZING) return;
        if (!earlyFinal.isEmpty()) callback.onState(state, ERROR_PAUSED_FINAL);
        else if (!partial.isEmpty()) callback.onState(state, ERROR_TIMEOUT);
        else fail(ERROR_TIMEOUT);
    }

    private void finish(int ticket, String text) {
        if (ticket != generation || state != STATE_RECOGNIZING || !confirmRequested) return;
        String cleaned = text == null ? "" : text.trim();
        if (cleaned.isEmpty()) {
            fail(ticket, ERROR_EMPTY);
            return;
        }
        scheduler.remove(silenceTimeout);
        scheduler.remove(maxRecordTimeout);
        scheduler.remove(endpointRestart);
        scheduler.remove(recoveryRestart);
        scheduler.remove(resultTimeout);
        callback.onTranscript(ticket, owner, cleaned);
        generation++;
        owner = "";
        partial = "";
        earlyFinal = "";
        segments.clear();
        confirmRequested = false;
        unconfirmedPartial = false;
        seenPartialIds.clear();
        confirmedPartialIds.clear();
        partialEngineId = -1;
        recoveryAttempts = 0;
        state = STATE_IDLE;
        callback.onState(state, ERROR_NONE);
    }

    private void fail(int error) {
        fail(generation, error);
    }

    private void fail(int ticket, int error) {
        if (ticket != generation || state == STATE_IDLE || state == STATE_CANCELLED) return;
        generation++;
        scheduler.remove(silenceTimeout);
        scheduler.remove(maxRecordTimeout);
        scheduler.remove(endpointRestart);
        scheduler.remove(recoveryRestart);
        scheduler.remove(resultTimeout);
        owner = "";
        partial = "";
        earlyFinal = "";
        segments.clear();
        confirmRequested = false;
        unconfirmedPartial = false;
        seenPartialIds.clear();
        confirmedPartialIds.clear();
        partialEngineId = -1;
        recoveryAttempts = 0;
        state = STATE_IDLE;
        try {
            engine.cancel();
        } catch (RuntimeException ignored) {
        }
        callback.onState(state, error);
    }
}
