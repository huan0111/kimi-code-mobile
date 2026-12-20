package com.kimirc.shell;

import android.content.Context;
import android.content.SharedPreferences;
import java.net.URI;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Owned by the account WebView process. Store a sealed session identifier only. */
final class RemoteResume {
    private static final Pattern ROUTE = Pattern.compile(
            "^(?:/devices/([A-Za-z0-9_-]{1,180}))?(?:/sessions/([A-Za-z0-9_-]{1,180}))?/?$");
    private final String pairing;
    private final String key;
    private final SharedPreferences store;
    private String saved = "";

    RemoteResume(Context context, int slot, String account, String pairing) {
        this.pairing = pairing;
        key = WebActivity.connectionKey(account, pairing);
        store = context.getSharedPreferences("resume_" + slot, Context.MODE_PRIVATE);
        String sealed = store.getString(key, "");
        if (sealed.startsWith(DeviceLinkStore.PREFIX)) {
            try {
                String id = DeviceLinkStore.reveal(sealed);
                if (valid(id)) saved = id;
            } catch (IllegalStateException ignored) {
                store.edit().remove(key).apply();
            }
        }
    }

    private static boolean valid(String id) {
        return id.matches("[A-Za-z0-9_-]{1,180}");
    }

    static String session(String pairing, String document, String page) {
        if (page == null || !page.startsWith(WebActivity.REMOTE_URL_PREFIX)
                || document == null || !document.startsWith(WebActivity.REMOTE_URL_PREFIX)
                || !pairing.startsWith(WebActivity.REMOTE_URL_PREFIX)) return "";
        try {
            URI base = URI.create(pairing);
            Matcher a = ROUTE.matcher(base.getRawPath());
            Matcher b = ROUTE.matcher(URI.create(page).getRawPath());
            if (!a.matches() || !b.matches() || b.group(2) == null) return "";
            // The official router can push /sessions/... without the /devices/... prefix.
            // Accept that shortcut only inside the original device's document.
            Matcher doc = ROUTE.matcher(URI.create(document).getRawPath());
            if (!doc.matches() || !java.util.Objects.equals(a.group(1), doc.group(1))) return "";
            if (b.group(1) != null && !b.group(1).equals(a.group(1))) return "";
            if (a.group(1) == null) {
                String query = base.getRawQuery();
                if (query == null || !query.matches("(?:.*&)?rc=[^&]+(?:&.*)?")
                        || !query.equals(URI.create(document).getRawQuery())
                        || !query.equals(URI.create(page).getRawQuery())) return "";
            }
            return b.group(2);
        } catch (IllegalArgumentException ignored) { return ""; }
    }

    static String target(String pairing, String id) {
        if (!valid(id) || !pairing.startsWith(WebActivity.REMOTE_URL_PREFIX)) return pairing;
        try {
            URI base = URI.create(pairing);
            Matcher route = ROUTE.matcher(base.getRawPath());
            if (!route.matches()) return pairing;
            String prefix = route.group(1) == null ? "" : "devices/" + route.group(1) + "/";
            String result = WebActivity.REMOTE_URL_PREFIX + prefix + "sessions/" + id
                    + (base.getRawQuery() == null ? "" : "?" + base.getRawQuery())
                    + (base.getRawFragment() == null ? "" : "#" + base.getRawFragment());
            return id.equals(session(pairing, pairing, result)) ? result : pairing;
        } catch (IllegalArgumentException ignored) { return pairing; }
    }

    String url() { return target(pairing, saved); }
    String id() { return saved; }

    void save(String document, String page, boolean projects) {
        String id = projects ? "" : session(pairing, document, page);
        if (saved.equals(id)) return;
        try {
            if (id.isEmpty()) store.edit().remove(key).apply();
            else store.edit().putString(key, DeviceLinkStore.protect(id)).apply();
            saved = id;
        } catch (IllegalStateException ignored) {
            store.edit().remove(key).apply();
            saved = "";
        }
    }
}
