package com.kimirc.shell;

import android.webkit.JavascriptInterface;

// 网页侧的 window.AndroidNotify。远控网页的通知全部经这里转给原生。
// 只暴露「显示/关闭一条通知」这一个最小面：不接受标题、正文、链接、路径或其它原生参数。
public final class NotificationBridge {

    private final WebActivity host;

    NotificationBridge(WebActivity host) {
        this.host = host;
    }

    // JS 接口跑在 WebView 的 JavaBridge 线程上，这个方法只读系统权限状态，不碰 UI。
    @JavascriptInterface
    public String permission() {
        return NotifyCenter.permissionState(host);
    }

    @JavascriptInterface
    public void requestPermission(final String callbackId) {
        host.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                host.requestNotifyPermission(callbackId);
            }
        });
    }

    @JavascriptInterface
    public void show(final String tag, final boolean silent) {
        host.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                NotifyCenter.show(host, tag, silent);
            }
        });
    }

    @JavascriptInterface
    public void close(final String tag) {
        host.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                NotifyCenter.cancel(host, tag);
            }
        });
    }
}
