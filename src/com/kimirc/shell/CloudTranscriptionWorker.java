package com.kimirc.shell;

import java.io.IOException;
import java.util.Arrays;

final class CloudTranscriptionWorker {
    interface Transport {
        String recognize(byte[] audio) throws Exception;
    }

    private CloudTranscriptionWorker() {
    }

    static String transcribePending(CloudSpeechStore store, CloudSpeechStore.Session session,
            Transport transport) throws Exception {
        if (store == null || session == null || transport == null) {
            throw new IllegalArgumentException("missing transcription input");
        }
        for (int index = 0; index < session.chunks.size(); index++) {
            CloudSpeechStore.Chunk chunk = session.chunks.get(index);
            if (chunk.transcribed) continue;
            String text = transport.recognize(audioForChunk(store, session, index));
            store.markTranscribed(chunk, text == null ? "" : text);
        }
        return session.transcript();
    }

    private static byte[] audioForChunk(CloudSpeechStore store, CloudSpeechStore.Session session,
            int index) throws IOException {
        CloudSpeechStore.Chunk chunk = session.chunks.get(index);
        byte[] audio = store.read(chunk);
        if (session.chunks.size() < 2 || index < session.chunks.size() - 2
                || session.chunks.get(session.chunks.size() - 1).durationMs >= 5000L) return audio;

        CloudSpeechStore.Chunk previous = session.chunks.get(session.chunks.size() - 2);
        if (previous.durationMs <= 5000L) return audio;
        int borrowed = (int) Math.min(CloudSpeechStore.TAIL_BORROW_BYTES, previous.bytes);
        if (index == session.chunks.size() - 2 && borrowed < audio.length) {
            return Arrays.copyOf(audio, audio.length - borrowed);
        }
        if (index != session.chunks.size() - 1) return audio;
        byte[] previousAudio = store.read(previous);
        byte[] combined = new byte[borrowed + audio.length];
        System.arraycopy(previousAudio, previousAudio.length - borrowed, combined, 0, borrowed);
        System.arraycopy(audio, 0, combined, borrowed, audio.length);
        return combined;
    }
}
