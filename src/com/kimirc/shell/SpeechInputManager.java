package com.kimirc.shell;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.ArrayList;

public final class SpeechInputManager implements SpeechInputController.Callback {
    static final int REQUEST_AUDIO_PERMISSION = 44;
    private static final long LONG_PRESS_MS = 350L;
    private static final long STATUS_HIDE_MS = 3200L;

    public interface Host {
        boolean speechPageAllowed();
        void evaluateSpeech(String script);
        void validateSpeechAnchor(SpeechOwnerCallback onValid);
        void insertSpeech(long generation, String owner, String text, SpeechInsertCallback onResult);
        void sendSpeech(String owner, Runnable onSent, Runnable onUnavailable);
        void requestSpeechPermission();
    }

    public interface SpeechInsertCallback {
        void onResult(boolean inserted);
    }

    public interface SpeechOwnerCallback {
        void onValid(String owner);
    }

    private final Activity activity;
    private final Host host;
    private final FrameLayout container;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SpeechInputController controller;
    private final SpeechInputController cloudController;
    private final CloudSpeechEngine cloudEngine;
    private boolean cloudMode;
    private final ImageButton microphone;
    private final TextView status;
    private LinearLayout recoveryBar;
    private TextView recoveryText;
    private final LinearLayout speechBar;
    private final SpeechWaveView wave;
    private final float density;
    private AlertDialog consentDialog;
    private float startY;
    private boolean longPressed;
    private boolean cancelGesture;
    private boolean resumed = true;
    private boolean anchorVisible;
    private boolean sendRequested;
    private boolean sendBlocked;
    private long activeGeneration;
    private boolean pendingSpeechStart;
    private String pendingSpeechOwner;

    private final Runnable longPress = new Runnable() {
        @Override public void run() {
            if (cancelGesture || !resumed) return;
            longPressed = true;
            beginWhenReady();
        }
    };
    private final Runnable hideStatus = new Runnable() {
        @Override public void run() { status.setVisibility(View.GONE); }
    };

    public SpeechInputManager(Activity activity, Host host, FrameLayout container) {
        this.activity = activity;
        this.host = host;
        this.container = container;
        density = activity.getResources().getDisplayMetrics().density;
        controller = new SpeechInputController(new SegmentedSpeechEngine(activity,
                new RecognizerEngine(activity)), new HandlerScheduler(handler), this);
        cloudEngine = new CloudSpeechEngine(activity);
        cloudController = new SpeechInputController(cloudEngine, new HandlerScheduler(handler), this);
        microphone = new ImageButton(activity);
        microphone.setImageResource(R.drawable.ic_speech_mic);
        microphone.setBackgroundResource(android.R.color.transparent);
        microphone.setContentDescription(activity.getString(R.string.speech_mic_description));
        microphone.setVisibility(View.GONE);
        microphone.setOnTouchListener(new View.OnTouchListener() {
            @Override public boolean onTouch(View view, MotionEvent event) {
                return handleTouch(event);
            }
        });
        container.addView(microphone);
        status = new TextView(activity);
        status.setBackgroundResource(R.drawable.bg_speech_status);
        status.setTextColor(Color.WHITE);
        status.setTextSize(13f);
        status.setGravity(Gravity.CENTER);
        status.setPadding(dp(12), dp(7), dp(12), dp(7));
        status.setMaxLines(3);
        status.setVisibility(View.GONE);
        FrameLayout.LayoutParams statusParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        statusParams.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        statusParams.topMargin = dp(58);
        statusParams.leftMargin = dp(16);
        statusParams.rightMargin = dp(16);
        container.addView(status, statusParams);

        recoveryBar = new LinearLayout(activity);
        recoveryBar.setOrientation(LinearLayout.HORIZONTAL);
        recoveryBar.setGravity(Gravity.CENTER);
        recoveryBar.setPadding(dp(8), dp(5), dp(8), dp(5));
        recoveryBar.setBackgroundResource(R.drawable.bg_speech_status);
        recoveryText = new TextView(activity);
        recoveryText.setTextColor(Color.WHITE);
        recoveryText.setTextSize(13f);
        recoveryText.setMaxLines(2);
        recoveryBar.addView(recoveryText, new LinearLayout.LayoutParams(0, -2, 1f));
        Button retry = new Button(activity);
        retry.setText(R.string.speech_cloud_retry);
        retry.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { retryPending(); }
        });
        recoveryBar.addView(retry);
        Button discard = new Button(activity);
        discard.setText(R.string.speech_cloud_discard);
        discard.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                cloudEngine.discard();
                hideRecovery();
                restoreMicrophone();
            }
        });
        recoveryBar.addView(discard);
        FrameLayout.LayoutParams recoveryParams = new FrameLayout.LayoutParams(-2, -2);
        recoveryParams.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        recoveryParams.topMargin = dp(108);
        recoveryParams.leftMargin = dp(16);
        recoveryParams.rightMargin = dp(16);
        recoveryBar.setVisibility(View.GONE);
        container.addView(recoveryBar, recoveryParams);

        speechBar = new LinearLayout(activity);
        speechBar.setOrientation(LinearLayout.HORIZONTAL);
        speechBar.setGravity(Gravity.CENTER_VERTICAL);
        speechBar.setPadding(dp(6), dp(4), dp(6), dp(4));
        speechBar.setBackgroundResource(R.drawable.bg_speech_bar);
        speechBar.setVisibility(View.GONE);
        ImageButton cancel = createBarButton(R.drawable.ic_close, R.string.speech_cancel);
        cancel.setColorFilter(activity.getResources().getColor(R.color.text_primary));
        cancel.setBackgroundResource(R.drawable.bg_speech_circle_gray);
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                restoreMicrophone();
                activeController().cancel();
                host.evaluateSpeech("window.__ka01Speech&&window.__ka01Speech.cancel()");
            }
        });
        speechBar.addView(cancel);
        wave = new SpeechWaveView(activity);
        LinearLayout.LayoutParams waveParams = new LinearLayout.LayoutParams(0, dp(36), 1f);
        speechBar.addView(wave, waveParams);
        ImageButton stop = createBarButton(R.drawable.ic_speech_stop, R.string.speech_stop_draft);
        stop.setBackgroundResource(R.drawable.bg_speech_circle_gray);
        stop.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (activeController().isActive()) {
                    sendRequested = false;
                    restoreMicrophone();
                    activeController().release();
                }
            }
        });
        speechBar.addView(stop);
        ImageButton send = createBarButton(R.drawable.ic_speech_send, R.string.speech_send);
        send.setBackgroundResource(R.drawable.bg_speech_circle_blue);
        send.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (sendBlocked) {
                    showStatus(activity.getString(R.string.speech_send_unavailable));
                    return;
                }
                if (!sendRequested && activeController().isActive()) {
                    sendRequested = true;
                    restoreMicrophone();
                    activeController().release();
                }
            }
        });
        speechBar.addView(send);
        container.addView(speechBar);
    }

    private SpeechInputController activeController() {
        return cloudMode ? cloudController : controller;
    }

    private void showRecovery(String message) {
        recoveryText.setText(message);
        recoveryBar.setVisibility(View.VISIBLE);
    }

    private void hideRecovery() {
        recoveryBar.setVisibility(View.GONE);
    }

    private void retryPending() {
        if (CloudSpeechConfig.MODE_OFF.equals(CloudSpeechConfig.mode(activity))) {
            showStatus(activity.getString(R.string.speech_consent_disabled));
            return;
        }
        hideRecovery();
        host.validateSpeechAnchor(new SpeechOwnerCallback() {
            @Override public void onValid(String owner) {
                if (!cloudEngine.canResume(owner)) {
                    showRecovery(activity.getString(R.string.speech_cloud_wrong_session));
                    return;
                }
                cloudMode = true;
                activeGeneration = activeController().start(owner);
                if (activeGeneration < 0) {
                    showRecovery(activity.getString(R.string.speech_cloud_retry_failed));
                    return;
                }
                host.evaluateSpeech("window.__ka01Speech&&window.__ka01Speech.begin(" + activeGeneration
                        + "," + JSONObject.quote(owner) + ")");
                activeController().release();
            }
        });
    }

    private void restoreMicrophone() {
        speechBar.setVisibility(View.GONE);
        wave.setRunning(false);
        if (anchorVisible && host.speechPageAllowed()) microphone.setVisibility(View.VISIBLE);
    }

    private ImageButton createBarButton(int icon, int description) {
        ImageButton button = new ImageButton(activity);
        button.setImageResource(icon);
        button.setBackgroundResource(android.R.color.transparent);
        button.setContentDescription(activity.getString(description));
        button.setPadding(dp(8), dp(8), dp(8), dp(8));
        button.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
        return button;
    }

    static boolean consentEnabled(Context context) {
        return SpeechConsentStore.enabled(context);
    }

    static void setConsentEnabled(Context context, boolean enabled) {
        SpeechConsentStore.set(context, enabled);
    }

    private int dp(int value) {
        return (int) (value * density + 0.5f);
    }

    void runOnUiThread(Runnable runnable) {
        activity.runOnUiThread(runnable);
    }

    void setAnchor(float x, float y, float width, float height) {
        if (!resumed || !host.speechPageAllowed() || !Float.isFinite(x) || !Float.isFinite(y)
                || !Float.isFinite(width) || !Float.isFinite(height) || width < 24f || height < 24f
                || width > 64f || height > 64f) {
            anchorVisible = false;
            microphone.setVisibility(View.GONE);
            return;
        }
        anchorVisible = true;
        int size = dp(40);
        int left = (int) ((x + width / 2f) * density - size / 2f);
        int top = (int) ((y + height / 2f) * density - size / 2f);
        left = Math.max(0, Math.min(left, container.getWidth() - size));
        top = Math.max(0, Math.min(top, container.getHeight() - size));
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) microphone.getLayoutParams();
        params.width = size;
        params.height = size;
        params.leftMargin = left;
        params.topMargin = top;
        microphone.setLayoutParams(params);
        FrameLayout.LayoutParams barParams = (FrameLayout.LayoutParams) speechBar.getLayoutParams();
        barParams.height = dp(48);
        barParams.gravity = Gravity.TOP | Gravity.LEFT;
        barParams.leftMargin = dp(12);
        barParams.rightMargin = 0;
        barParams.topMargin = Math.max(0, (int) ((y + height / 2f) * density) - dp(24));
        barParams.bottomMargin = 0;
        int right = container.getWidth() - dp(12);
        barParams.width = Math.min(container.getWidth() - barParams.leftMargin,
                Math.max(dp(120), right - barParams.leftMargin));
        speechBar.setLayoutParams(barParams);
        microphone.setVisibility(View.VISIBLE);
    }

    void clearAnchor() {
        anchorVisible = false;
        microphone.setVisibility(View.GONE);
        speechBar.setVisibility(View.GONE);
        status.setVisibility(View.GONE);
        if (!cloudEngine.hasPending()) hideRecovery();
        cancel();
    }

    void cancel() {
        pendingSpeechStart = false;
        pendingSpeechOwner = null;
        sendRequested = false;
        sendBlocked = false;
        handler.removeCallbacks(longPress);
        restoreMicrophone();
        activeController().cancel();
        host.evaluateSpeech("window.__ka01Speech&&window.__ka01Speech.cancel()");
    }

    void onResume() {
        resumed = true;
        if (CloudSpeechConfig.MODE_SYSTEM.equals(CloudSpeechConfig.mode(activity))
                && !consentEnabled(activity) && !pendingSpeechStart) cancel();
        if (CloudSpeechConfig.MODE_OFF.equals(CloudSpeechConfig.mode(activity))
                && activeController().isActive()) activeController().destroy();
        if (cloudEngine.hasPending() && !activeController().isActive()) {
            showRecovery(activity.getString(R.string.speech_cloud_pending));
        }
        schedulePendingSpeechStart();
    }

    void onPause() {
        resumed = false;
        cancelGesture = true;
        handler.removeCallbacks(longPress);
        dismissConsent();
        activeController().destroy();
    }

    void onBack() {
        handler.removeCallbacks(longPress);
        cancel();
    }

    void onPopup(boolean opening) {
        if (opening) {
            anchorVisible = false;
            microphone.setVisibility(View.GONE);
            speechBar.setVisibility(View.GONE);
            cancel();
        }
    }

    void onPermissionResult(boolean granted) {
        if (!granted) {
            pendingSpeechStart = false;
            pendingSpeechOwner = null;
            showStatus(activity.getString(R.string.speech_permission_denied));
            return;
        }
        pendingSpeechStart = true;
        schedulePendingSpeechStart();
    }

    private void schedulePendingSpeechStart() {
        handler.post(new Runnable() {
            @Override public void run() {
                if (!pendingSpeechStart || !resumed || pendingSpeechOwner == null
                        || activity.checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                        != PackageManager.PERMISSION_GRANTED) return;
                final String expectedOwner = pendingSpeechOwner;
                host.validateSpeechAnchor(new SpeechOwnerCallback() {
                    @Override public void onValid(String owner) {
                        if (!expectedOwner.equals(owner)) return;
                        pendingSpeechStart = false;
                        pendingSpeechOwner = null;
                        beginWhenReady();
                    }
                });
            }
        });
    }

    void destroy() {
        sendRequested = false;
        sendBlocked = false;
        dismissConsent();
        handler.removeCallbacksAndMessages(null);
        activeController().destroy();
        if (cloudMode) controller.destroy();
        else cloudController.destroy();
        hideRecovery();
        microphone.setVisibility(View.GONE);
        speechBar.setVisibility(View.GONE);
        status.setVisibility(View.GONE);
    }

    private boolean handleTouch(MotionEvent event) {
        if (!resumed || !host.speechPageAllowed()) return false;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                startY = event.getRawY();
                longPressed = false;
                cancelGesture = false;
                handler.removeCallbacks(longPress);
                handler.postDelayed(longPress, LONG_PRESS_MS);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (event.getRawY() < startY - dp(60)) {
                    cancelGesture = true;
                    handler.removeCallbacks(longPress);
                    if (activeController().isActive()) {
                        showStatus(activity.getString(R.string.speech_cancelled));
                        activeController().cancel();
                        host.evaluateSpeech("window.__ka01Speech&&window.__ka01Speech.cancel()");
                    }
                }
                return true;
            case MotionEvent.ACTION_UP:
                handler.removeCallbacks(longPress);
                if (cancelGesture && activeController().isActive()) {
                    activeController().cancel();
                    host.evaluateSpeech("window.__ka01Speech&&window.__ka01Speech.cancel()");
                } else if (!cancelGesture && !longPressed && !activeController().isActive()) {
                    beginWhenReady();
                }
                longPressed = false;
                return true;
            case MotionEvent.ACTION_CANCEL:
                handler.removeCallbacks(longPress);
                cancelGesture = true;
                activeController().cancel();
                host.evaluateSpeech("window.__ka01Speech&&window.__ka01Speech.cancel()");
                return true;
            default:
                return true;
        }
    }

    private void beginWhenReady() {
        sendRequested = false;
        sendBlocked = false;
        if (!host.speechPageAllowed() || activeController().isActive()) return;
        String mode = CloudSpeechConfig.mode(activity);
        if (CloudSpeechConfig.MODE_OFF.equals(mode)) {
            showStatus(activity.getString(R.string.speech_consent_disabled));
            return;
        }
        if (mode.isEmpty() && CloudSpeechConfig.load(activity).endpoint.isEmpty()) {
            CloudSpeechConfig.setMode(activity, CloudSpeechConfig.MODE_SYSTEM);
            mode = CloudSpeechConfig.MODE_SYSTEM;
        }
        if (mode.isEmpty()) {
            showCloudConsent();
            return;
        }
        cloudMode = CloudSpeechConfig.MODE_CLOUD.equals(mode);
        if (cloudMode && cloudEngine.hasPending()) {
            showRecovery(activity.getString(R.string.speech_cloud_pending));
            return;
        }
        if (!cloudMode && !consentEnabled(activity)) {
            showConsent();
            return;
        }
        if (activity.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            showStatus(activity.getString(R.string.speech_permission_request));
            pendingSpeechStart = true;
            host.validateSpeechAnchor(new SpeechOwnerCallback() {
                @Override public void onValid(String owner) {
                    pendingSpeechOwner = owner;
                    host.requestSpeechPermission();
                }
            });
            return;
        }
        if (!cloudMode && !SpeechRecognizer.isRecognitionAvailable(activity)) {
            showStatus(activity.getString(R.string.speech_unavailable));
            return;
        }
        host.validateSpeechAnchor(new SpeechOwnerCallback() {
            @Override public void onValid(String owner) {
                if (!host.speechPageAllowed() || activeController().isActive()) return;
                activeGeneration = activeController().start(owner);
                if (activeGeneration < 0) {
                    showStatus(activity.getString(R.string.speech_start_failed));
                    return;
                }
                host.evaluateSpeech("window.__ka01Speech&&window.__ka01Speech.begin(" + activeGeneration
                        + "," + JSONObject.quote(owner) + ")");
            }
        });
    }

    private void showCloudConsent() {
        dismissConsent();
        consentDialog = new SecureAlertDialog.Builder(activity, R.style.Theme_KimiRC_Dialog_Alert)
                .setTitle(R.string.speech_cloud_consent_title)
                .setMessage(R.string.speech_cloud_consent_message)
                .setPositiveButton(R.string.speech_cloud_consent_allow, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        CloudSpeechConfig.setMode(activity, CloudSpeechConfig.MODE_CLOUD);
                        cloudMode = true;
                        beginWhenReady();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .setCancelable(false)
                .show();
    }

    private void showConsent() {
        if (SpeechConsentStore.asked(activity)) {
            showStatus(activity.getString(R.string.speech_consent_disabled));
            return;
        }
        dismissConsent();
        consentDialog = new SecureAlertDialog.Builder(activity, R.style.Theme_KimiRC_Dialog_Alert)
                .setTitle(R.string.speech_consent_title)
                .setMessage(R.string.speech_consent_message)
                .setPositiveButton(R.string.speech_consent_allow, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        setConsentEnabled(activity, true);
                        showStatus(activity.getString(R.string.speech_consent_repress));
                    }
                })
                .setNegativeButton(R.string.cancel, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        setConsentEnabled(activity, false);
                        showStatus(activity.getString(R.string.speech_consent_disabled));
                    }
                })
                .setCancelable(false)
                .show();
    }

    private void dismissConsent() {
        if (consentDialog != null) {
            consentDialog.dismiss();
            consentDialog = null;
        }
    }

    private void showStatus(String message) {
        handler.removeCallbacks(hideStatus);
        status.setText(message);
        status.setVisibility(View.VISIBLE);
        handler.postDelayed(hideStatus, STATUS_HIDE_MS);
    }

    @Override public void onState(int state, int error) {
        if (error != SpeechInputController.ERROR_NONE && error != SpeechInputController.ERROR_PAUSED_FINAL) {
            sendRequested = false;
            sendBlocked = true;
        }
        if (state == SpeechInputController.STATE_RECORDING) {
            microphone.setSelected(true);
            microphone.setVisibility(View.GONE);
            speechBar.setVisibility(View.VISIBLE);
            wave.setRunning(true);
            status.setVisibility(View.GONE);
            return;
        }
        microphone.setSelected(false);
        speechBar.setVisibility(View.GONE);
        wave.setRunning(false);
        if (state == SpeechInputController.STATE_RECOGNIZING) {
            handler.removeCallbacks(hideStatus);
            if (error != SpeechInputController.ERROR_NONE && error != SpeechInputController.ERROR_PAUSED_FINAL) {
                speechBar.setVisibility(View.VISIBLE);
                showStatus(activity.getString(error == SpeechInputController.ERROR_TIMEOUT
                        ? R.string.speech_paused : R.string.speech_error_failed));
                return;
            }
            if (error == SpeechInputController.ERROR_TIMEOUT || error == SpeechInputController.ERROR_PAUSED_FINAL) {
                speechBar.setVisibility(View.VISIBLE);
                showStatus(activity.getString(R.string.speech_paused));
            } else {
                status.setText(R.string.speech_recognizing);
                status.setVisibility(View.VISIBLE);
            }
            return;
        }
        if (state == SpeechInputController.STATE_CANCELLED) {
            if (anchorVisible && host.speechPageAllowed()) microphone.setVisibility(View.VISIBLE);
            status.setVisibility(View.GONE);
            return;
        }
        if (anchorVisible && host.speechPageAllowed()) microphone.setVisibility(View.VISIBLE);
        if (error == SpeechInputController.ERROR_NETWORK_TIMEOUT) {
            showStatus(activity.getString(R.string.speech_error_network_timeout));
        } else if (error == SpeechInputController.ERROR_NETWORK_TIMEOUT_EMPTY) {
            showStatus(activity.getString(R.string.speech_error_network_timeout_empty));
        } else if (error == SpeechInputController.ERROR_TIMEOUT) {
            showStatus(activity.getString(R.string.speech_error_timeout));
        } else if (error == SpeechInputController.ERROR_EMPTY) {
            showStatus(activity.getString(R.string.speech_error_empty));
        } else if (error == SpeechInputController.ERROR_UNAVAILABLE) {
            showStatus(activity.getString(R.string.speech_unavailable));
        } else if (error == SpeechInputController.ERROR_FAILED) {
            showStatus(activity.getString(R.string.speech_error_failed));
        }
        if (error == SpeechInputController.ERROR_FAILED && cloudMode && cloudEngine.hasPending()) {
            showRecovery(activity.getString(R.string.speech_cloud_retry_failed));
        }
    }

    @Override public void onStatus(String status) {
        if ("waiting_network".equals(status)) {
            showStatus(activity.getString(R.string.speech_cloud_waiting_network));
        } else if ("quota".equals(status) && cloudEngine.hasPending()) {
            showRecovery(activity.getString(R.string.speech_cloud_quota));
        } else if ("recoverable".equals(status) && cloudEngine.hasPending()) {
            showRecovery(activity.getString(R.string.speech_cloud_retry_failed));
        }
    }

    @Override public void onTranscript(long generation, String owner, String text) {
        if (generation != activeGeneration) return;
        final boolean wantedSend = sendRequested;
        final boolean send = wantedSend && activeController().sendAllowed();
        final boolean unrecognizedSpeech = activeController().hasUnrecognizedSpeech();
        sendRequested = false;
        host.insertSpeech(generation, owner, text, new SpeechInsertCallback() {
            @Override public void onResult(boolean inserted) {
                if (!inserted) {
                    if (cloudMode && cloudEngine.hasPending()) {
                        showRecovery(activity.getString(R.string.speech_cloud_insert_failed));
                    } else {
                        showStatus(activity.getString(send ? R.string.speech_send_unavailable : R.string.speech_error_failed));
                    }
                    return;
                }
                if (cloudMode) {
                    cloudEngine.delivered();
                    hideRecovery();
                }
                if (unrecognizedSpeech) {
                    showStatus(activity.getString(R.string.speech_partial_unrecognized));
                    return;
                }
                if (wantedSend && !send) {
                    showStatus(activity.getString(R.string.speech_send_unavailable));
                    return;
                }
                if (!send) {
                    showStatus(activity.getString(R.string.speech_added));
                    return;
                }
                host.sendSpeech(owner, new Runnable() {
                    @Override public void run() {
                        showStatus(activity.getString(R.string.speech_sent));
                    }
                }, new Runnable() {
                    @Override public void run() {
                        showStatus(activity.getString(R.string.speech_send_unavailable));
                    }
                });
            }
        });
    }

    @Override public void onLevel(float level) {
        wave.setLevel(level);
    }

    private static final class HandlerScheduler implements SpeechInputController.Scheduler {
        private final Handler handler;

        HandlerScheduler(Handler handler) {
            this.handler = handler;
        }

        @Override public void post(Runnable runnable, long delayMs) {
            handler.postDelayed(runnable, delayMs);
        }

        @Override public void remove(Runnable runnable) {
            handler.removeCallbacks(runnable);
        }
    }

    static final class RecognizerEngine implements SpeechInputController.Engine {
        private final Activity activity;
        private SpeechRecognizer recognizer;

        RecognizerEngine(Activity activity) {
            this.activity = activity;
        }

        @Override public void start(final SpeechInputController.Listener listener) {
            if (recognizer == null) recognizer = SpeechRecognizer.createSpeechRecognizer(activity);
            else recognizer.cancel();
            recognizer.setRecognitionListener(new RecognitionListener() {
                @Override public void onReadyForSpeech(Bundle params) { }

                @Override public void onBeginningOfSpeech() {
                    listener.onSpeechStart();
                }

                @Override public void onRmsChanged(float rmsdB) {
                    listener.onLevel(rmsdB);
                }

                @Override public void onBufferReceived(byte[] buffer) { }

                @Override public void onEndOfSpeech() {
                    listener.onEndpoint();
                }

                @Override public void onError(int error) {
                    if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                        listener.onError(SpeechInputController.ERROR_RECOVERABLE);
                    } else if (error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT) {
                        listener.onError(SpeechInputController.ERROR_NETWORK_TIMEOUT);
                    } else if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                        listener.onError(SpeechInputController.ERROR_UNAVAILABLE);
                    } else {
                        listener.onError(SpeechInputController.ERROR_FAILED);
                    }
                }

                @Override public void onResults(Bundle results) {
                    listener.onFinal(bestText(results));
                }

                @Override public void onPartialResults(Bundle partialResults) {
                    listener.onPartial(bestText(partialResults));
                }

                @Override public void onEvent(int eventType, Bundle params) { }
            });
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN");
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
            intent.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, activity.getPackageName());
            recognizer.startListening(intent);
        }

        private static String bestText(Bundle results) {
            if (results == null) return "";
            ArrayList<String> values = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            return values == null || values.isEmpty() || values.get(0) == null ? "" : values.get(0);
        }

        @Override public void stop() {
            if (recognizer != null) recognizer.stopListening();
        }

        @Override public void cancel() {
            if (recognizer != null) recognizer.cancel();
        }

        @Override public void destroy() {
            if (recognizer != null) {
                recognizer.destroy();
                recognizer = null;
            }
        }
    }
}
