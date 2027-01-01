package com.kimirc.shell;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public class SettingsActivity extends ThemedActivity {

    // 顺序与主题对话框的单选项一一对应。
    private static final String[] THEME_MODES = {
            ThemeStore.MODE_SYSTEM, ThemeStore.MODE_LIGHT, ThemeStore.MODE_DARK
    };

    private TextView themeValue;
    private static final int REQ_UNLOCK_SETTING = 610;
    private Switch appLockSwitch;
    private TextView speechValue;
    private TextView appLockHint;
    private TextView versionValue;
    private TextView autoUpdateHint;
    private View updateBadge;
    private UpdatePrompt updatePrompt;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        findViewById(R.id.settings_back).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBackPressed();
            }
        });

        themeValue = findViewById(R.id.theme_value);
        themeValue.setText(themeLabel(ThemeStore.mode(this)));

        appLockSwitch = findViewById(R.id.app_lock_switch);
        appLockSwitch.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { changeAppLock(); }
        });
        findViewById(R.id.app_lock_row).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { appLockSwitch.performClick(); }
        });
        appLockHint = findViewById(R.id.app_lock_hint);

        versionValue = findViewById(R.id.version_value);
        versionValue.setText(versionLabel());

        updateBadge = findViewById(R.id.update_badge);
        autoUpdateHint = findViewById(R.id.auto_update_hint);
        autoUpdateHint.setText(UpdateChecker.hasSources(this)
                ? R.string.settings_auto_update_hint : R.string.settings_update_no_source_hint);
        updatePrompt = new UpdatePrompt(this, new Runnable() {
            @Override
            public void run() {
                refreshUpdateBadge();
            }
        });
        findViewById(R.id.version_row).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                checkUpdate();
            }
        });

        Switch autoUpdateSwitch = findViewById(R.id.auto_update_switch);
        autoUpdateSwitch.setChecked(UpdateStore.autoCheckEnabled(this));
        autoUpdateSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                UpdateStore.setAutoCheckEnabled(SettingsActivity.this, isChecked);
            }
        });

        findViewById(R.id.local_update_row).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                updatePrompt.chooseLocalUpdate();
            }
        });

        Switch screenshotSwitch = findViewById(R.id.screenshot_switch);
        screenshotSwitch.setChecked(!PrivacyStore.allowScreenshots(this));
        screenshotSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                PrivacyStore.setAllowScreenshots(SettingsActivity.this, !isChecked);
                // 开关立即生效，不必重进页面。
                PrivacyStore.applyScreenshotPolicy(SettingsActivity.this);
            }
        });

        speechValue = findViewById(R.id.speech_value);
        speechValue.setText(speechLabel());
        findViewById(R.id.speech_row).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showSpeechDialog(); }
        });

        findViewById(R.id.theme_row).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showThemeDialog();
            }
        });

        findViewById(R.id.about_row).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAboutDialog();
            }
        });

        findViewById(R.id.cache_row).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmClearCache();
            }
        });
    }

    private String speechLabel() {
        String mode = CloudSpeechConfig.mode(this);
        if (CloudSpeechConfig.MODE_OFF.equals(mode)) return getString(R.string.settings_speech_off);
        if (CloudSpeechConfig.MODE_CLOUD.equals(mode)) return getString(R.string.settings_speech_cloud);
        return getString(R.string.settings_speech_system);
    }

    private void selectSpeechMode(final String mode) {
        if (CloudSpeechConfig.MODE_CLOUD.equals(mode)
                && !CloudSpeechConfig.MODE_CLOUD.equals(CloudSpeechConfig.mode(this))) {
            new SecureAlertDialog.Builder(this, R.style.Theme_KimiRC_Dialog_Alert)
                    .setTitle(R.string.speech_cloud_consent_title)
                    .setMessage(R.string.speech_cloud_consent_message)
                    .setPositiveButton(R.string.settings_speech_enable, new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface dialog, int which) {
                            CloudSpeechConfig.setMode(SettingsActivity.this, mode);
                            speechValue.setText(speechLabel());
                        }
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
            return;
        }
        CloudSpeechConfig.setMode(this, mode);
        speechValue.setText(speechLabel());
    }

    private void showSpeechDialog() {
        final boolean cloudAvailable = !CloudSpeechConfig.load(this).endpoint.isEmpty();
        final String[] labels = cloudAvailable
                ? new String[]{getString(R.string.settings_speech_cloud),
                        getString(R.string.settings_speech_system), getString(R.string.settings_speech_off)}
                : new String[]{getString(R.string.settings_speech_system), getString(R.string.settings_speech_off)};
        final String[] modes = cloudAvailable
                ? new String[]{CloudSpeechConfig.MODE_CLOUD, CloudSpeechConfig.MODE_SYSTEM, CloudSpeechConfig.MODE_OFF}
                : new String[]{CloudSpeechConfig.MODE_SYSTEM, CloudSpeechConfig.MODE_OFF};
        int checked = 0;
        String current = CloudSpeechConfig.mode(this);
        for (int i = 0; i < modes.length; i++) {
            if (modes[i].equals(current)) checked = i;
        }
        new SecureAlertDialog.Builder(this, R.style.Theme_KimiRC_Dialog_Alert)
                .setTitle(R.string.settings_speech)
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        selectSpeechMode(modes[which]);
                        dialog.dismiss();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // 用户可能刚去系统设置里加了锁屏，所以每次回到页面都重新判断一次。
    @Override
    protected void onResume() {
        super.onResume();
        speechValue.setText(speechLabel());
        refreshAppLock();
        refreshUpdateBadge();
        // 刚去系统设置里授权过「安装未知应用」的话，这里接着把更新装完。
        updatePrompt.onResume();
    }

    @Override
    protected void onDestroy() {
        updatePrompt.destroy();
        super.onDestroy();
    }

    // 手动检查在线元数据；本地升级保留在下面的独立入口。
    private void checkUpdate() {
        if (!UpdateChecker.hasSources(this)) {
            updatePrompt.checkManually(null);
            return;
        }
        versionValue.setText(R.string.settings_update_checking);
        updatePrompt.checkManually(new Runnable() {
            @Override
            public void run() {
                versionValue.setText(versionLabel());
            }
        });
    }

    private void refreshUpdateBadge() {
        if (updateBadge != null) {
            updateBadge.setVisibility(UpdateChecker.hasSources(this)
                    && UpdateStore.hasAvailable(this) ? View.VISIBLE : View.GONE);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_UNLOCK_SETTING) {
            if (resultCode == RESULT_OK) StartupStore.setLocked(this, false);
            refreshAppLock();
            return;
        }
        if (updatePrompt.onActivityResult(requestCode, resultCode, data)) {
            return;
        }
    }

    private void showThemeDialog() {
        final String current = ThemeStore.mode(this);
        String[] labels = {
                getString(R.string.theme_system),
                getString(R.string.theme_light),
                getString(R.string.theme_dark)
        };
        new SecureAlertDialog.Builder(this, R.style.Theme_KimiRC_Dialog_Alert)
                .setTitle(R.string.theme_dialog_title)
                .setSingleChoiceItems(labels, themeIndex(current), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                        String mode = THEME_MODES[which];
                        if (!mode.equals(current)) {
                            ThemeStore.setMode(SettingsActivity.this, mode);
                            recreate();
                        }
                    }
                })
                .show();
    }

    private String themeLabel(String mode) {
        if (ThemeStore.MODE_DARK.equals(mode)) {
            return getString(R.string.theme_dark);
        }
        if (ThemeStore.MODE_LIGHT.equals(mode)) {
            return getString(R.string.theme_light);
        }
        return getString(R.string.theme_system);
    }

    private static int themeIndex(String mode) {
        for (int i = 0; i < THEME_MODES.length; i++) {
            if (THEME_MODES[i].equals(mode)) {
                return i;
            }
        }
        return 0;
    }

    private void refreshAppLock() {
        boolean enabled = StartupStore.locked(this);
        appLockSwitch.setChecked(enabled);
        appLockHint.setText(enabled && !StartupStore.secure(this)
                ? R.string.settings_app_lock_unavailable : R.string.settings_app_lock_hint);
    }

    private void changeAppLock() {
        boolean enabled = appLockSwitch.isChecked();
        boolean secure = StartupStore.secure(this);
        if (enabled && !secure) {
            Toast.makeText(this, R.string.settings_app_lock_unavailable, Toast.LENGTH_LONG).show();
        } else if (!enabled && secure) {
            // Keep the switch on if confirmation is cancelled or unavailable.
            KeyguardManager manager = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
            Intent auth = manager.createConfirmDeviceCredentialIntent(
                    getString(R.string.settings_app_lock_disable), null);
            if (auth != null) startActivityForResult(auth, REQ_UNLOCK_SETTING);
        } else {
            StartupStore.setLocked(this, enabled);
        }
        refreshAppLock();
    }

    // 版本号由 build.sh 在链接时写入，manifest 里同名的两个属性会被它覆盖，所以这里读到的就是实际打进包的值。
    private String versionLabel() {
        try {
            PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            return getString(R.string.settings_version_value, info.versionName);
        } catch (PackageManager.NameNotFoundException e) {
            return getString(R.string.settings_version_unknown);
        }
    }

    private void showAboutDialog() {
        View content = getLayoutInflater().inflate(R.layout.dialog_about, null);
        new SecureAlertDialog.Builder(this, R.style.Theme_KimiRC_Dialog_Alert)
                .setTitle(R.string.settings_about)
                .setView(content)
                .setPositiveButton(R.string.about_close, null)
                .show();
    }

    // 网页缓存属于各账号进程自己的 WebView profile，主进程删文件会踩到正在运行的 WebView，
    // 所以这里只落标记，由对应账号进程在进入/回到远控页时清理（见 WebCacheStore）。
    private void confirmClearCache() {
        final List<AccountStore.Account> accounts = AccountStore.load(this);
        new SecureAlertDialog.Builder(this, R.style.Theme_KimiRC_Dialog_Alert)
                .setTitle(R.string.cache_clear_confirm_title)
                .setMessage(R.string.cache_clear_confirm_message)
                .setPositiveButton(R.string.cache_clear_confirm,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                for (AccountStore.Account account : accounts) {
                                    WebCacheStore.requestClear(SettingsActivity.this, account.slot);
                                }
                                Toast.makeText(SettingsActivity.this, R.string.cache_clear_toast,
                                        Toast.LENGTH_SHORT).show();
                            }
                        })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
