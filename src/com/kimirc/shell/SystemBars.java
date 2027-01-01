package com.kimirc.shell;

import android.app.Activity;
import android.graphics.Insets;
import android.os.Build;
import android.view.View;
import android.view.WindowInsets;

final class SystemBars {
    private SystemBars() {
    }

    static void apply(Activity activity) {
        if (Build.VERSION.SDK_INT < 30) return;
        activity.getWindow().setDecorFitsSystemWindows(false);
        View root = activity.findViewById(android.R.id.content);
        if (root == null) return;
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View view, WindowInsets insets) {
                Insets status = insets.getInsets(WindowInsets.Type.statusBars());
                Insets navigation = insets.getInsets(WindowInsets.Type.navigationBars());
                Insets cutout = insets.getInsets(WindowInsets.Type.displayCutout());
                Insets ime = insets.getInsets(WindowInsets.Type.ime());
                int left = Math.max(Math.max(status.left, navigation.left), cutout.left);
                int top = Math.max(status.top, cutout.top);
                int right = Math.max(Math.max(status.right, navigation.right), cutout.right);
                int bottom = Math.max(Math.max(navigation.bottom, ime.bottom), cutout.bottom);
                view.setPadding(left, top, right, bottom);
                return insets;
            }
        });
        root.requestApplyInsets();
    }
}
