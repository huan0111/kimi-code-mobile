package com.kimirc.shell;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

public final class NotificationRouterActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent source = getIntent();
        Intent target = new Intent(this, MainActivity.class);
        target.setAction(MainActivity.ACTION_OPEN_NOTIFICATION);
        target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP
                | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        target.putExtras(source);
        target.putExtra(MainActivity.EXTRA_INTERNAL_TOKEN, NotificationCredentials.issue());
        startActivity(target);
        finish();
    }
}
