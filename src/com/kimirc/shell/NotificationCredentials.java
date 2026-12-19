package com.kimirc.shell;

import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

final class NotificationCredentials {

    private static final long TTL_MS = 60000L;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Map<String, Long> ISSUED = new HashMap<String, Long>();

    private NotificationCredentials() {
    }

    static synchronized String issue() {
        long now = System.currentTimeMillis();
        Iterator<Long> expiry = ISSUED.values().iterator();
        while (expiry.hasNext()) {
            if (expiry.next() < now) {
                expiry.remove();
            }
        }
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        StringBuilder token = new StringBuilder(bytes.length * 2);
        for (byte item : bytes) {
            token.append(String.format("%02x", item & 0xff));
        }
        String value = token.toString();
        ISSUED.put(value, now + TTL_MS);
        return value;
    }

    static synchronized boolean consume(String token) {
        if (token == null) {
            return false;
        }
        Long expiry = ISSUED.remove(token);
        return expiry != null && expiry >= System.currentTimeMillis();
    }
}
