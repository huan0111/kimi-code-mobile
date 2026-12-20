package com.kimirc.shell;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends ThemedActivity {

    static final String ACTION_OPEN_NOTIFICATION = "com.ka01.remote.action.OPEN_NOTIFICATION";
    static final String EXTRA_INTERNAL_TOKEN = "com.ka01.remote.extra.INTERNAL_TOKEN";
    private static final int CONFIRM_LOCK = 901;
    private static final int REMOTE_REQUEST_BASE = 1000;
    private static final int REMOTE_REQUEST_LIMIT = 60000;
    private static final String STATE_RETAINED_SLOT = "retained_slot";
    private static final String STATE_RETAINED_KEY = "retained_key";
    private static final String STATE_RETAINED_REQUEST = "retained_request";
    private static final String STATE_NEXT_REQUEST = "next_request";

    private static final long SPLASH_MIN_MS = 700;
    private static final long SPLASH_FADE_IN_MS = 240;

    private boolean unlocked;
    private boolean resumeDevice;
    private boolean openingRemote;
    private boolean resumed;
    private boolean splashPending;
    private boolean internalNavigation;
    private boolean switchAuthPending;
    private Runnable pendingAction;
    private DeviceAdapter adapter;
    private TextView deviceCountView;
    private AlertDialog accountDialog;
    private AccountStore.Account activeAccount;
    private View splashOverlay;
    private View updateBadge;
    private TextView updateNotice;
    private UpdatePrompt updatePrompt;
    private int retainedSlot = -1;
    private int retainedRequestCode = -1;
    private int nextRemoteRequestCode = REMOTE_REQUEST_BASE;
    private String retainedKey = "";
    private Intent pendingNotificationIntent;

    private final AutoUpdateChecker.Listener autoUpdateListener = new AutoUpdateChecker.Listener() {
        @Override
        public void onUpdateState() {
            if (!isFinishing() && !isDestroyed()) {
                refreshUpdateBadge();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        StartupStore.initialize(this);
        resumeDevice = savedInstanceState == null && Intent.ACTION_MAIN.equals(getIntent().getAction());
        updatePrompt = new UpdatePrompt(this, new Runnable() {
            @Override
            public void run() {
                refreshUpdateBadge();
            }
        });
        if (savedInstanceState != null) {
            unlocked = !StartupStore.locked(this) && savedInstanceState.getBoolean("unlocked", false);
            retainedSlot = savedInstanceState.getInt(STATE_RETAINED_SLOT, -1);
            retainedRequestCode = savedInstanceState.getInt(STATE_RETAINED_REQUEST, -1);
            nextRemoteRequestCode = savedInstanceState.getInt(STATE_NEXT_REQUEST, REMOTE_REQUEST_BASE);
            retainedKey = savedInstanceState.getString(STATE_RETAINED_KEY, "");
        }
        if (isNotificationIntent(getIntent())) {
            resumeDevice = false;
            pendingNotificationIntent = getIntent();
        }
        initMainUi();
        if (unlocked) {
            hideSplash();
        } else {
            showSplash();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        if (openingRemote) {
            openingRemote = false;
            hideSplash();
        }
        // 开屏动画期间不弹验证：等动画结束、首页已经就绪再唤醒指纹。
        if (splashPending) {
            return;
        }
        if (!unlocked) {
            authenticate();
        } else if (adapter != null) {
            refresh();
            AutoUpdateChecker.check(this, autoUpdateListener);
        }
        // 刚从系统设置里授权过「安装未知应用」回来，接着把更新装完（待装版本存在 UpdatePrompt 里）。
        // 门禁：只有通过应用锁之后才转发，否则用户切后台回来、指纹还没过就会开始处理本地升级包。
        if (unlocked) {
            updatePrompt.onResume();
            dispatchStartup();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (!Intent.ACTION_MAIN.equals(intent.getAction())) resumeDevice = false;
        if (isNotificationIntent(intent)) {
            pendingNotificationIntent = intent;
            if (unlocked) {
                dispatchPendingNotification();
            }
        }
    }

    @Override
    protected void onPause() {
        resumed = false;
        super.onPause();
    }

    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        if (internalNavigation) {
            internalNavigation = false;
            return;
        }
        resumeDevice = true;
        unlocked = false;
    }

    private void showSplash() {
        splashOverlay = findViewById(R.id.splash_overlay);
        View content = findViewById(R.id.splash_content);
        content.setAlpha(0f);
        content.animate()
                .alpha(1f)
                .setDuration(SPLASH_FADE_IN_MS)
                .setInterpolator(new DecelerateInterpolator())
                .start();
        splashPending = true;
        splashOverlay.postDelayed(splashDone, SPLASH_MIN_MS);
    }

    private final Runnable splashDone = new Runnable() {
        @Override
        public void run() {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            splashPending = false;
            // Keep the splash over the device list until the destination is known.
            if (resumed && !unlocked) authenticate();
        }
    };

    private void hideSplash() {
        if (splashOverlay != null) {
            splashOverlay.setVisibility(View.GONE);
        }
    }

    @Override
    protected void onDestroy() {
        if (splashOverlay != null) {
            splashOverlay.removeCallbacks(splashDone);
        }
        updatePrompt.destroy();
        super.onDestroy();
    }

    @Override
    protected void onStop() {
        internalNavigation = false;
        super.onStop();
        if (accountDialog != null) {
            accountDialog.dismiss();
            accountDialog = null;
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean("unlocked", unlocked);
        outState.putInt(STATE_RETAINED_SLOT, retainedSlot);
        outState.putInt(STATE_RETAINED_REQUEST, retainedRequestCode);
        outState.putInt(STATE_NEXT_REQUEST, nextRemoteRequestCode);
        outState.putString(STATE_RETAINED_KEY, retainedKey);
    }

    private void authenticate() {
        pendingAction = null;
        switchAuthPending = false;
        startAuthentication();
    }

    private void authenticateThen(Runnable action) {
        pendingAction = action;
        switchAuthPending = true;
        startAuthentication();
    }

    private void startAuthentication() {
        KeyguardManager keyguard = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
        if (StartupStore.locked(this) && keyguard != null && keyguard.isDeviceSecure()) {
            // Android 9 does not have BiometricPrompt.Builder.setDeviceCredentialAllowed.
            if (Build.VERSION.SDK_INT < 29) {
                Intent confirm = keyguard.createConfirmDeviceCredentialIntent(
                        getString(R.string.lock_title), getString(R.string.lock_desc));
                if (confirm == null) {
                    cancelAuthentication();
                } else {
                    internalNavigation = true;
                    startActivityForResult(confirm, CONFIRM_LOCK);
                }
                return;
            }
            showBiometricPrompt();
            return;
        }
        if (switchAuthPending) {
            switchAuthPending = false;
            runPendingAction();
        } else {
            onUnlocked();
            if (StartupStore.locked(this) && !openingRemote) showNoLockscreenHint();
        }
    }

    @SuppressLint("MissingPermission")
    private void showBiometricPrompt() {
        BiometricPrompt.Builder builder = new BiometricPrompt.Builder(this)
                .setTitle(getString(R.string.lock_title))
                .setDescription(getString(R.string.lock_desc));
        if (Build.VERSION.SDK_INT >= 30) {
            builder.setAllowedAuthenticators(
                    android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK
                            | android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL);
        } else {
            builder.setDeviceCredentialAllowed(true);
        }
        builder.build().authenticate(new CancellationSignal(), getMainExecutor(),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                        if (switchAuthPending) {
                            switchAuthPending = false;
                            runPendingAction();
                        } else {
                            onUnlocked();
                        }
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, CharSequence errString) {
                        cancelAuthentication();
                    }
                });
    }

    private void cancelAuthentication() {
        switchAuthPending = false;
        pendingAction = null;
        if (!unlocked) finish();
    }

    private void runPendingAction() {
        Runnable action = pendingAction;
        pendingAction = null;
        if (action != null) {
            action.run();
        }
    }

    private void onUnlocked() {
        unlocked = true;
        if (adapter == null) {
            initMainUi();
        } else {
            refresh();
        }
        // 去系统设置里授权「安装未知应用」会让主页走 onUserLeaveHint 重新锁上，回到前台时
        // onResume 里 unlocked 还是 false；这里补一次转发，解锁后才接得上刚才那次下载安装。
        updatePrompt.onResume();
        AutoUpdateChecker.check(this, autoUpdateListener);
        dispatchStartup();
    }

    private void dispatchStartup() {
        if (!resumed || openingRemote || isFinishing()) return;
        boolean restore = resumeDevice;
        resumeDevice = false;
        if (pendingNotificationIntent != null) {
            dispatchPendingNotification();
        } else if (restore && (!StartupStore.locked(this) || StartupStore.secure(this))) {
            DeviceStore.Device device = StartupStore.last(this, activeAccount.id);
            if (device != null) {
                openRemote(activeAccount.slot, activeAccount.id, activeAccount.name,
                        device.name, device.url, null);
            }
        }
        if (!openingRemote) hideSplash();
    }

    private void refreshUpdateBadge() {
        boolean available = UpdateChecker.hasSources(this) && UpdateStore.hasAvailable(this);
        if (updateBadge != null) {
            updateBadge.setVisibility(available ? View.VISIBLE : View.GONE);
        }
        if (updateNotice != null) {
            updateNotice.setVisibility(available && UpdateStore.autoCheckEnabled(this)
                    ? View.VISIBLE : View.GONE);
        }
    }

    private void showNoLockscreenHint() {
        new SecureAlertDialog.Builder(this, R.style.Theme_KimiRC_Dialog_Alert)
                .setTitle(R.string.lock_title)
                .setMessage(R.string.lock_hint)
                .setPositiveButton(R.string.ok, null)
                .show();
    }

    private boolean isNotificationIntent(Intent intent) {
        return intent != null && ACTION_OPEN_NOTIFICATION.equals(intent.getAction())
                && NotificationCredentials.consume(intent.getStringExtra(EXTRA_INTERNAL_TOKEN));
    }

    private void dispatchPendingNotification() {
        if (pendingNotificationIntent == null) {
            return;
        }
        Intent intent = pendingNotificationIntent;
        pendingNotificationIntent = null;
        int slot = intent.getIntExtra(WebActivity.EXTRA_SLOT, -1);
        String accountId = intent.getStringExtra(WebActivity.EXTRA_ACCOUNT_ID);
        String url = intent.getStringExtra(WebActivity.EXTRA_URL);
        if (accountId == null || url == null || WebActivity.activityForSlot(slot) == null) {
            return;
        }
        AccountStore.Account account = AccountStore.byId(this, accountId);
        if (account == null || account.slot != slot) {
            return;
        }
        DeviceStore.Device matched = null;
        for (DeviceStore.Device device : DeviceStore.load(this, accountId)) {
            if (url.equals(device.url)) {
                matched = device;
                break;
            }
        }
        if (matched == null) {
            return;
        }
        openRemote(slot, account.id, account.name, matched.name, matched.url,
                intent.getStringExtra(WebActivity.EXTRA_NOTIFY_TAG));
    }

    private void openRemote(int slot, String accountId, String accountName,
            String deviceName, String url, String notifyTag) {
        String key = WebActivity.connectionKey(accountId, url);
        boolean reuse = retainedSlot == slot && key.equals(retainedKey);
        if (!reuse) {
            closeRetainedRemote();
        }
        Intent intent = WebActivity.createIntent(this, slot, accountId, accountName, deviceName, url);
        if (intent == null) {
            return;
        }
        openingRemote = true;
        if (notifyTag == null) StartupStore.remember(this, accountId, key);
        if (notifyTag != null) {
            intent.putExtra(WebActivity.EXTRA_NOTIFY_TAG, notifyTag);
        }
        if (reuse) {
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            internalNavigation = true;
            startActivity(intent);
            return;
        }
        int requestCode = nextRemoteRequestCode();
        internalNavigation = true;
        startActivityForResult(intent, requestCode);
        retainedSlot = slot;
        retainedRequestCode = requestCode;
        retainedKey = key;
    }

    private int nextRemoteRequestCode() {
        int value = nextRemoteRequestCode;
        nextRemoteRequestCode++;
        if (nextRemoteRequestCode >= REMOTE_REQUEST_LIMIT) {
            nextRemoteRequestCode = REMOTE_REQUEST_BASE;
        }
        return value;
    }

    private void closeRetainedRemote() {
        if (retainedSlot >= 0 && retainedRequestCode >= 0) {
            finishActivity(retainedRequestCode);
        }
        retainedSlot = -1;
        retainedRequestCode = -1;
        retainedKey = "";
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == CONFIRM_LOCK) {
            if (resultCode != RESULT_OK) {
                cancelAuthentication();
            } else if (switchAuthPending) {
                switchAuthPending = false;
                runPendingAction();
            } else {
                onUnlocked();
            }
            return;
        }
        if (requestCode == retainedRequestCode && requestCode >= 0) {
            retainedSlot = -1;
            retainedRequestCode = -1;
            retainedKey = "";
        }
    }

    @Override
    public void onBackPressed() {
        if (!moveTaskToBack(true)) {
            super.onBackPressed();
        }
    }

    private void initMainUi() {
        setContentView(R.layout.activity_main);
        ListView listView = findViewById(R.id.device_list);
        View emptyView = findViewById(R.id.empty_view);
        deviceCountView = findViewById(R.id.device_count);
        View addButton = findViewById(R.id.add_button);
        // 遮罩在布局里默认可见，必须在这里就取到：unlocked 为 true 时不走 showSplash()，
        // 只在 showSplash 里赋值的话 hideSplash() 就成了空操作，遮罩会一直盖着吃掉所有点击。
        splashOverlay = findViewById(R.id.splash_overlay);
        updateBadge = findViewById(R.id.update_badge);
        updateNotice = findViewById(R.id.update_notice);
        updateNotice.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                updatePrompt.showAvailable();
            }
        });

        activeAccount = AccountStore.active(this);
        adapter = new DeviceAdapter(this);
        listView.setEmptyView(emptyView);
        listView.setAdapter(adapter);

        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                DeviceStore.Device device = adapter.getItem(position);
                internalNavigation = true;
                openRemote(activeAccount.slot, activeAccount.id,
                        activeAccount.name, device.name, device.url, null);
            }
        });
        listView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                confirmDelete(adapter.getItem(position));
                return true;
            }
        });

        findViewById(R.id.account_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAccountDialog();
            }
        });
        findViewById(R.id.settings_button).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                internalNavigation = true;
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
        addButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                internalNavigation = true;
                startActivity(AddDeviceActivity.createIntent(MainActivity.this));
            }
        });
        refresh();
    }

    private void refresh() {
        if (activeAccount == null) {
            activeAccount = AccountStore.active(this);
        }
        List<DeviceStore.Device> devices = DeviceStore.load(this, activeAccount.id);
        Map<String, String> infoMap = new HashMap<>();
        for (DeviceStore.Device device : devices) {
            if (!infoMap.containsKey(device.accountId)) {
                infoMap.put(device.accountId, deviceInfo(device.accountId));
            }
        }
        adapter.refresh(devices, infoMap);
        deviceCountView.setText(getString(R.string.device_count, devices.size()));
        refreshUpdateBadge();
    }

    private String deviceInfo(String accountId) {
        String nickname = AccountStore.nickname(this, accountId);
        if (!nickname.isEmpty()) {
            return nickname;
        }
        AccountStore.Account account = AccountStore.byId(this, accountId);
        return account != null ? account.name : accountId;
    }

    private void switchAccount(final AccountStore.Account account) {
        if (account.id.equals(activeAccount.id)) {
            return;
        }
        authenticateThen(new Runnable() {
            @Override
            public void run() {
                closeRetainedRemote();
                AccountStore.setActive(MainActivity.this, account.id);
                activeAccount = account;
                refresh();
                showAccountDialog();
            }
        });
    }

    private void showAccountDialog() {
        if (accountDialog != null) {
            accountDialog.dismiss();
            accountDialog = null;
        }
        View content = getLayoutInflater().inflate(R.layout.dialog_account_list, null);
        LinearLayout list = content.findViewById(R.id.account_list);
        for (final AccountStore.Account account : AccountStore.load(this)) {
            View row = getLayoutInflater().inflate(R.layout.item_account, list, false);
            TextView nameView = row.findViewById(R.id.account_name);
            TextView countView = row.findViewById(R.id.account_device_count);
            TextView currentView = row.findViewById(R.id.account_current);
            nameView.setText(account.name);
            countView.setText(getString(R.string.device_count, DeviceStore.count(this, account.id)));
            currentView.setVisibility(
                    account.id.equals(activeAccount.id) ? View.VISIBLE : View.GONE);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    switchAccount(account);
                }
            });
            row.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    showAccountActions(account);
                    return true;
                }
            });
            list.addView(row);
        }

        accountDialog = new SecureAlertDialog.Builder(this, R.style.Theme_KimiRC_Dialog_Alert)
                .setTitle(R.string.account_switch_title)
                .setView(content)
                .setPositiveButton(R.string.account_add, null)
                .setNegativeButton(R.string.account_close, null)
                .create();
        accountDialog.show();
        accountDialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                .setTextColor(getColor(R.color.text_secondary));
        accountDialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showCreateAccountDialog();
                    }
                });
    }

    private void showAccountActions(final AccountStore.Account account) {
        new SecureAlertDialog.Builder(this, R.style.Theme_KimiRC_Dialog_Alert)
                .setTitle(account.name)
                .setItems(new CharSequence[]{
                        getString(R.string.account_rename),
                        getString(R.string.account_delete)},
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                if (which == 0) {
                                    showRenameAccountDialog(account);
                                } else {
                                    confirmDeleteAccount(account);
                                }
                            }
                        })
                .show();
    }

    private void showCreateAccountDialog() {
        View form = getLayoutInflater().inflate(R.layout.dialog_account_name, null);
        final EditText nameInput = form.findViewById(R.id.account_name_input);
        final AlertDialog dialog = new SecureAlertDialog.Builder(this, R.style.Theme_KimiRC_Dialog_Alert)
                .setTitle(R.string.account_add)
                .setView(form)
                .setPositiveButton(R.string.save, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(getColor(R.color.text_secondary));
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String name = nameInput.getText().toString().trim();
                        if (name.isEmpty()) {
                            nameInput.setError(getString(R.string.account_name_required));
                            nameInput.requestFocus();
                            return;
                        }
                        AccountStore.Account created = AccountStore.create(MainActivity.this, name);
                        if (created == null) {
                            nameInput.setError(
                                    getString(R.string.account_limit, WebActivity.SLOT_COUNT));
                            nameInput.requestFocus();
                            return;
                        }
                        closeRetainedRemote();
                        AccountStore.setActive(MainActivity.this, created.id);
                        activeAccount = created;
                        refresh();
                        dialog.dismiss();
                        showAccountDialog();
                    }
                });
    }

    private void showRenameAccountDialog(final AccountStore.Account account) {
        View form = getLayoutInflater().inflate(R.layout.dialog_account_name, null);
        final EditText nameInput = form.findViewById(R.id.account_name_input);
        nameInput.setText(account.name);
        nameInput.setSelection(account.name.length());
        final AlertDialog dialog = new SecureAlertDialog.Builder(this, R.style.Theme_KimiRC_Dialog_Alert)
                .setTitle(R.string.account_rename_title)
                .setView(form)
                .setPositiveButton(R.string.save, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(getColor(R.color.text_secondary));
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String name = nameInput.getText().toString().trim();
                        if (name.isEmpty()) {
                            nameInput.setError(getString(R.string.account_name_required));
                            nameInput.requestFocus();
                            return;
                        }
                        AccountStore.rename(MainActivity.this, account.id, name);
                        if (account.id.equals(activeAccount.id)) {
                            activeAccount = AccountStore.byId(MainActivity.this, account.id);
                            refresh();
                        }
                        dialog.dismiss();
                        showAccountDialog();
                    }
                });
    }

    private void confirmDeleteAccount(final AccountStore.Account account) {
        final AlertDialog dialog = new SecureAlertDialog.Builder(this, R.style.Theme_KimiRC_Dialog_Alert)
                .setTitle(R.string.account_delete)
                .setMessage(getString(R.string.account_delete_confirm, account.name))
                .setPositiveButton(R.string.delete, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        closeRetainedRemote();
                        StartupStore.forget(MainActivity.this, account.id, null);
                        AccountStore.remove(MainActivity.this, account.id);
                        DeviceStore.removeAll(MainActivity.this, account.id);
                        if (account.id.equals(activeAccount.id)) {
                            activeAccount = AccountStore.active(MainActivity.this);
                            refresh();
                        }
                        showAccountDialog();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(getColor(R.color.danger));
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(getColor(R.color.text_secondary));
    }

    private void confirmDelete(final DeviceStore.Device device) {
        final AlertDialog dialog = new SecureAlertDialog.Builder(this, R.style.Theme_KimiRC_Dialog_Alert)
                .setTitle(R.string.delete_title)
                .setMessage(getString(R.string.delete_confirm, device.name))
                .setPositiveButton(R.string.delete, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        closeRetainedRemote();
                        StartupStore.forget(MainActivity.this, device.accountId, device.url);
                        DeviceStore.remove(MainActivity.this, device);
                        refresh();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(getColor(R.color.danger));
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(getColor(R.color.text_secondary));
    }

    private static class DeviceAdapter extends BaseAdapter {
        private final LayoutInflater inflater;
        private List<DeviceStore.Device> devices = new ArrayList<>();
        private Map<String, String> infoMap = new HashMap<>();

        DeviceAdapter(Context context) {
            inflater = LayoutInflater.from(context);
        }

        void refresh(List<DeviceStore.Device> data, Map<String, String> info) {
            devices = new ArrayList<>(data);
            infoMap = new HashMap<>(info);
            notifyDataSetChanged();
        }

        @Override
        public int getCount() {
            return devices.size();
        }

        @Override
        public DeviceStore.Device getItem(int position) {
            return devices.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ViewHolder holder;
            if (convertView == null) {
                convertView = inflater.inflate(R.layout.item_device, parent, false);
                holder = new ViewHolder(convertView);
                convertView.setTag(holder);
            } else {
                holder = (ViewHolder) convertView.getTag();
            }
            DeviceStore.Device device = getItem(position);
            holder.nameView.setText(device.name);
            String info = infoMap.get(device.accountId);
            holder.infoView.setText(info != null ? info : device.accountId);
            return convertView;
        }

        private static class ViewHolder {
            final TextView nameView;
            final TextView infoView;

            ViewHolder(View view) {
                nameView = view.findViewById(R.id.device_name);
                infoView = view.findViewById(R.id.device_info);
            }
        }
    }
}
