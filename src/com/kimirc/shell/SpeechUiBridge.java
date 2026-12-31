package com.kimirc.shell;

import android.webkit.JavascriptInterface;

public final class SpeechUiBridge {
    private final SpeechInputManager manager;

    SpeechUiBridge(SpeechInputManager manager) {
        this.manager = manager;
    }

    @JavascriptInterface
    public void setAnchor(final float x, final float y, final float width, final float height) {
        manager.runOnUiThread(new Runnable() {
            @Override public void run() {
                manager.setAnchor(x, y, width, height);
            }
        });
    }

    @JavascriptInterface
    public void clear() {
        manager.runOnUiThread(new Runnable() {
            @Override public void run() {
                manager.clearAnchor();
            }
        });
    }
}
