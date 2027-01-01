package com.kimirc.shell;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

final class CloudSpeechStore {
    static final int SAMPLE_RATE = 16000;
    static final int MAX_CHUNK_BYTES = 3 * 1024 * 1024;
    static final long MAX_CHUNK_MS = 60000L;
    static final long MAX_SESSION_BYTES = 48 * 1024 * 1024;
    private static final long MAX_TOTAL_BYTES = 96 * 1024 * 1024;
    private static final long MAX_AGE_MS = 24 * 60 * 60 * 1000L;
    private static final int MAX_SESSIONS = 3;

    static final class Chunk {
        final int index;
        final File file;
        long bytes;
        long durationMs;
        boolean transcribed;
        String text = "";

        Chunk(int index, File file) {
            this.index = index;
            this.file = file;
        }
    }

    static final class Session {
        final String id;
        final String owner;
        final long createdAt;
        final File metadata;
        final List<Chunk> chunks = new ArrayList<>();
        boolean stopped;
        long bytes;

        Session(String id, String owner, long createdAt, File metadata) {
            this.id = id;
            this.owner = owner;
            this.createdAt = createdAt;
            this.metadata = metadata;
        }

        boolean completeTranscription() {
            if (chunks.isEmpty()) return false;
            for (Chunk chunk : chunks) {
                if (!chunk.transcribed) return false;
            }
            return true;
        }

        String transcript() {
            StringBuilder result = new StringBuilder();
            for (Chunk chunk : chunks) {
                if (!chunk.transcribed || chunk.text.trim().isEmpty()) continue;
                if (result.length() > 0) result.append(' ');
                result.append(chunk.text.trim());
            }
            return result.toString().trim();
        }
    }

    private final File directory;
    private final long now;

    CloudSpeechStore(File directory) {
        this(directory, System.currentTimeMillis());
    }

    CloudSpeechStore(File directory, long now) {
        this.directory = directory;
        this.now = now;
        directory.mkdirs();
        cleanup();
    }

    synchronized Session create(String owner) throws IOException {
        if (owner == null || owner.isEmpty()) throw new IOException("missing owner");
        if (allSessions().size() >= MAX_SESSIONS || totalBytes() >= MAX_TOTAL_BYTES) {
            throw new IOException("speech storage full");
        }
        String id = UUID.randomUUID().toString();
        File metadata = new File(directory, id + ".properties");
        Session session = new Session(id, owner, now, metadata);
        persist(session);
        return session;
    }

    synchronized Chunk append(Session session, byte[] data, int count, int samples) throws IOException {
        if (session == null || session.stopped || !session.metadata.exists()
                || count <= 0 || samples <= 0 || (count & 1) != 0) {
            throw new IOException("invalid audio append");
        }
        if (session.bytes + count > MAX_SESSION_BYTES) throw new IOException("speech session full");
        Chunk chunk = session.chunks.isEmpty() ? null : session.chunks.get(session.chunks.size() - 1);
        long duration = samples * 1000L / SAMPLE_RATE;
        if (chunk == null || chunk.bytes + count > MAX_CHUNK_BYTES
                || chunk.durationMs + duration > MAX_CHUNK_MS) {
            int index = session.chunks.size();
            chunk = new Chunk(index, new File(directory, session.id + "-" + index + ".pcm"));
            session.chunks.add(chunk);
        }
        FileOutputStream output = new FileOutputStream(chunk.file, true);
        try {
            output.write(data, 0, count);
        } finally {
            output.close();
        }
        chunk.bytes += count;
        chunk.durationMs += duration;
        session.bytes += count;
        persist(session);
        return chunk;
    }

    synchronized void stop(Session session) throws IOException {
        if (session == null || !session.metadata.exists()) return;
        session.stopped = true;
        persist(session);
    }

    static final int TAIL_BORROW_BYTES = 5000 * SAMPLE_RATE * 2 / 1000;

    synchronized void markTranscribed(Chunk chunk, String text) throws IOException {
        if (chunk == null) throw new IOException("missing chunk");
        String cleaned = text == null ? "" : text.trim();
        if (cleaned.isEmpty()) throw new IOException("empty recognition");
        Session owner = findSession(chunk.file.getName().substring(0, chunk.file.getName().lastIndexOf('-')));
        if (owner == null) throw new IOException("missing session metadata");
        owner.chunks.get(chunk.index).transcribed = true;
        owner.chunks.get(chunk.index).text = cleaned;
        chunk.transcribed = true;
        chunk.text = cleaned;
        persist(owner);
    }

    synchronized Session pending() {
        Session latest = null;
        for (Session session : allSessions()) {
            if (!session.stopped || session.bytes == 0) continue;
            if (latest == null || session.createdAt > latest.createdAt) latest = session;
        }
        return latest;
    }

    synchronized void delete(Session session) {
        if (session == null) return;
        for (Chunk chunk : session.chunks) chunk.file.delete();
        session.metadata.delete();
    }

    synchronized byte[] read(Chunk chunk) throws IOException {
        if (chunk == null || chunk.bytes > MAX_CHUNK_BYTES) throw new IOException("invalid chunk");
        byte[] data = new byte[(int) chunk.bytes];
        FileInputStream input = new FileInputStream(chunk.file);
        int offset = 0;
        try {
            while (offset < data.length) {
                int count = input.read(data, offset, data.length - offset);
                if (count < 0) throw new IOException("truncated chunk");
                offset += count;
            }
        } finally {
            input.close();
        }
        return data;
    }

    private Session findSession(String id) {
        File metadata = new File(directory, id + ".properties");
        return metadata.exists() ? readSession(metadata) : null;
    }

    private List<Session> allSessions() {
        List<Session> result = new ArrayList<>();
        File[] files = directory.listFiles();
        if (files == null) return result;
        for (File file : files) {
            if (!file.getName().endsWith(".properties")) continue;
            Session session = readSession(file);
            if (session != null) result.add(session);
        }
        return result;
    }

    private Session readSession(File metadata) {
        Properties properties = new Properties();
        FileInputStream input = null;
        try {
            input = new FileInputStream(metadata);
            properties.load(input);
            String id = metadata.getName().substring(0, metadata.getName().lastIndexOf('.'));
            Session session = new Session(id, properties.getProperty("owner", ""),
                    Long.parseLong(properties.getProperty("created", "0")), metadata);
            session.stopped = Boolean.parseBoolean(properties.getProperty("stopped", "false"));
            int count = Integer.parseInt(properties.getProperty("chunks", "0"));
            for (int i = 0; i < count; i++) {
                Chunk chunk = new Chunk(i, new File(directory, id + "-" + i + ".pcm"));
                chunk.bytes = Long.parseLong(properties.getProperty("chunk." + i + ".bytes", "0"));
                chunk.durationMs = Long.parseLong(properties.getProperty("chunk." + i + ".ms", "0"));
                chunk.transcribed = Boolean.parseBoolean(properties.getProperty("chunk." + i + ".done", "false"));
                chunk.text = properties.getProperty("chunk." + i + ".text", "");
                session.bytes += chunk.bytes;
                session.chunks.add(chunk);
            }
            return session;
        } catch (Exception error) {
            return null;
        } finally {
            if (input != null) {
                try { input.close(); } catch (IOException ignored) { }
            }
        }
    }

    private void persist(Session session) throws IOException {
        Properties properties = new Properties();
        properties.setProperty("owner", session.owner);
        properties.setProperty("created", String.valueOf(session.createdAt));
        properties.setProperty("stopped", String.valueOf(session.stopped));
        properties.setProperty("chunks", String.valueOf(session.chunks.size()));
        for (Chunk chunk : session.chunks) {
            properties.setProperty("chunk." + chunk.index + ".bytes", String.valueOf(chunk.bytes));
            properties.setProperty("chunk." + chunk.index + ".ms", String.valueOf(chunk.durationMs));
            properties.setProperty("chunk." + chunk.index + ".done", String.valueOf(chunk.transcribed));
            properties.setProperty("chunk." + chunk.index + ".text", chunk.text);
        }
        File temporary = new File(directory, session.id + ".tmp");
        FileOutputStream output = new FileOutputStream(temporary);
        try {
            properties.store(output, null);
            output.getFD().sync();
        } finally {
            output.close();
        }
        File target = new File(directory, session.id + ".properties");
        if (!temporary.renameTo(target)) throw new IOException("metadata commit failed");
    }

    private long totalBytes() {
        long total = 0;
        for (Session session : allSessions()) total += session.bytes;
        return total;
    }

    private void cleanup() {
        File[] files = directory.listFiles();
        if (files == null) return;
        for (File file : files) {
            if (file.getName().endsWith(".tmp") || now - file.lastModified() > MAX_AGE_MS) file.delete();
        }
    }
}
