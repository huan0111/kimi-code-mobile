package com.kimirc.shell;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

public final class SpeechWaveView extends View {
    private static final int BAR_COUNT = 36;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean running;
    private boolean hasLevel;
    private float level;
    private long startedAt;

    public SpeechWaveView(Context context) {
        super(context);
        paint.setColor(0xff8a8f98);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(dp(1));
    }

    void setRunning(boolean running) {
        if (this.running == running) return;
        this.running = running;
        if (running) {
            hasLevel = false;
            startedAt = SystemClock.uptimeMillis();
        }
        invalidate();
    }

    void setLevel(float level) {
        hasLevel = true;
        this.level = Math.max(0f, Math.min(1f, level / 12f));
        invalidate();
    }

    private float dp(int value) {
        return value * getResources().getDisplayMetrics().density;
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float centerY = getHeight() / 2f;
        if (!running) {
            canvas.drawCircle(getWidth() / 2f, centerY, dp(2), paint);
        } else {
            float effectiveLevel = Math.max(hasLevel ? level : 0.32f, 0.28f);
            float padding = dp(3);
            float step = (getWidth() - padding * 2) / (BAR_COUNT - 1);
            float elapsed = (SystemClock.uptimeMillis() - startedAt) / 140f;
            float maxHalf = getHeight() * 0.36f;
            for (int i = 0; i < BAR_COUNT; i++) {
                float wave = (float) ((Math.sin(elapsed + i * 0.45) + 1.0) / 2.0);
                float half = dp(2) + maxHalf * effectiveLevel * (0.25f + wave * 0.75f);
                float x = padding + i * step;
                canvas.drawLine(x, centerY - half, x, centerY + half, paint);
            }
        }
        if (running) postInvalidateDelayed(80L);
    }

    @Override protected void onDetachedFromWindow() {
        running = false;
        super.onDetachedFromWindow();
    }
}
