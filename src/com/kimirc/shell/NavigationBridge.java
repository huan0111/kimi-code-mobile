package com.kimirc.shell;

import android.webkit.JavascriptInterface;

public final class NavigationBridge {

    private final WebActivity host;

    NavigationBridge(WebActivity host) {
        this.host = host;
    }

    @JavascriptInterface
    public void setOpen(final boolean open) {
        host.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                host.setNavigationOpen(open);
            }
        });
    }

    @JavascriptInterface
    public void home() {
        host.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                host.navigateHomeFromProject();
            }
        });
    }

    @JavascriptInterface
    public void showMenu() {
        host.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                host.showNavigationMenu();
            }
        });
    }

    @JavascriptInterface
    public void offline(final boolean visible) {
        host.runOnUiThread(new Runnable() {
            @Override public void run() { host.onDeviceOffline(visible); }
        });
    }

    @JavascriptInterface
    public String projectTitle() {
        return host.projectTitle();
    }
}
