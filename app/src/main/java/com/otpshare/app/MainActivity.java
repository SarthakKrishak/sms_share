package com.otpshare.app;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.format.DateUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.graphics.Typeface;
import android.graphics.drawable.InsetDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public class MainActivity extends Activity {
    private Store store;
    private boolean updating;
    private final SharedPreferences.OnSharedPreferenceChangeListener onChange = (p, k) -> render();

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);
        store = new Store(this);

        addMode(Mode.AUTO, R.string.mode_auto, R.string.mode_auto_detail);
        addMode(Mode.COPY, R.string.mode_copy, R.string.mode_copy_detail);
        addMode(Mode.STOPPED, R.string.mode_stopped, R.string.mode_stopped_detail);

        findViewById(R.id.choose).setOnClickListener(v -> chooseGroup());
        findViewById(R.id.test).setOnClickListener(v -> confirmTest());
        findViewById(R.id.app_settings).setOnClickListener(v -> openAppSettings());
        findViewById(R.id.update).setOnClickListener(v -> update());
        findViewById(R.id.check_update).setOnClickListener(v -> checkForUpdate(true));
        ((TextView) findViewById(R.id.version)).setText(getString(R.string.version, BuildConfig.VERSION_NAME));
        UpdateJob.schedule(this);
        checkForUpdate(false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        store.prefs().registerOnSharedPreferenceChangeListener(onChange);
        Notifications.refreshStatus(this);
        render();
    }

    @Override
    protected void onPause() {
        store.prefs().unregisterOnSharedPreferenceChangeListener(onChange);
        super.onPause();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        // After a second refusal Android stops showing the question, so go to settings instead.
        if (names.length > 0 && results[0] != PackageManager.PERMISSION_GRANTED
                && !shouldShowRequestPermissionRationale(names[0])) {
            openAppSettings();
        }
    }

    private void addMode(Mode mode, int title, int detail) {
        RadioGroup modes = findViewById(R.id.modes);
        RadioButton b = new RadioButton(this);
        b.setId(View.generateViewId());
        b.setTag(mode);
        String head = getString(title);
        SpannableString s = new SpannableString(head + "\n" + getString(detail));
        s.setSpan(new StyleSpan(Typeface.BOLD), 0, head.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        s.setSpan(new RelativeSizeSpan(1.25f), 0, head.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        s.setSpan(new ForegroundColorSpan(getColor(R.color.muted)), head.length(), s.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        b.setText(s);
        b.setTextSize(16);
        b.setTextColor(getColor(R.color.ink));
        b.setBackgroundResource(R.drawable.mode_bg);
        b.setButtonDrawable(new InsetDrawable(b.getButtonDrawable(), dp(8), 0, 0, 0));
        b.setPadding(dp(8), dp(14), dp(16), dp(14));
        RadioGroup.LayoutParams lp = new RadioGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        b.setOnClickListener(v -> ModeReceiver.apply(this, mode));
        modes.addView(b, lp);
    }

    private void render() {
        RadioGroup modes = findViewById(R.id.modes);
        Mode mode = store.mode();
        for (int i = 0; i < modes.getChildCount(); i++) {
            RadioButton b = (RadioButton) modes.getChildAt(i);
            b.setChecked(b.getTag() == mode);
        }

        Chat group = store.group();
        ((TextView) findViewById(R.id.group_name))
                .setText(group == null ? getString(R.string.group_none) : group.name);
        ((Button) findViewById(R.id.choose))
                .setText(group == null ? R.string.btn_choose : R.string.btn_change);
        findViewById(R.id.test).setVisibility(group == null ? View.GONE : View.VISIBLE);

        renderUpdate();
        renderStatus(mode, group);
        renderSetup();
        renderLog();
    }

    private void checkForUpdate(boolean tellResult) {
        Updater.check(this, message -> {
            if (tellResult && message != 0) Toast.makeText(this, message, Toast.LENGTH_LONG).show();
            render();
            if (tellResult && message == 0) findViewById(R.id.scroll).scrollTo(0, 0);
        });
    }

    private void renderUpdate() {
        Release r = Updater.available(this);
        findViewById(R.id.update_card).setVisibility(r == null ? View.GONE : View.VISIBLE);
        if (r == null) return;
        ((TextView) findViewById(R.id.update_title)).setText(getString(R.string.update_title, r.name));
        TextView notes = findViewById(R.id.update_notes);
        notes.setText(r.notes);
        notes.setVisibility(r.notes.isEmpty() ? View.GONE : View.VISIBLE);
        Button b = findViewById(R.id.update);
        b.setEnabled(!updating);
        b.setText(updating ? R.string.update_busy : R.string.btn_update);
    }

    private void update() {
        Release r = Updater.available(this);
        if (r == null) return;
        if (!getPackageManager().canRequestPackageInstalls()) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.update_allow_title)
                    .setMessage(R.string.update_allow)
                    .setPositiveButton(R.string.btn_open_settings, (d, w) -> open(new Intent(
                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()))))
                    .setNegativeButton(R.string.btn_cancel, null)
                    .show();
            return;
        }
        updating = true;
        renderUpdate();
        Updater.install(this, r, message -> {
            updating = false;
            if (message != 0) Toast.makeText(this, message, Toast.LENGTH_LONG).show();
            renderUpdate();
        });
    }

    private void renderStatus(Mode mode, Chat group) {
        int title;
        String detail;
        boolean ok = true;
        if (mode == Mode.STOPPED) {
            title = R.string.status_stopped;
            detail = getString(R.string.status_stopped_detail);
        } else {
            title = mode == Mode.AUTO ? R.string.status_auto : R.string.status_copy;
            boolean ready = has(Manifest.permission.RECEIVE_SMS) && canNotify()
                    && (mode == Mode.COPY || canListen());
            if (!ready) {
                ok = false;
                detail = getString(R.string.status_setup);
            } else if (mode == Mode.COPY) {
                detail = getString(R.string.status_copy_detail);
            } else if (group == null) {
                ok = false;
                detail = getString(R.string.status_no_group);
            } else if (GroupLink.get(this) == null) {
                ok = false;
                detail = getString(R.string.status_waiting, group.name);
            } else {
                detail = getString(R.string.status_ready, group.name);
            }
        }
        ((TextView) findViewById(R.id.status_title)).setText(title);
        TextView d = findViewById(R.id.status_detail);
        d.setText(detail);
        d.setTextColor(getColor(ok ? R.color.muted : R.color.warn));
    }

    private void renderSetup() {
        LinearLayout box = findViewById(R.id.setup);
        box.removeAllViews();
        addSetup(box, R.string.setup_sms, has(Manifest.permission.RECEIVE_SMS),
                () -> requestPermissions(new String[]{Manifest.permission.RECEIVE_SMS}, 1));
        if (Build.VERSION.SDK_INT >= 33) {
            addSetup(box, R.string.setup_notify, canNotify(),
                    () -> requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 2));
        }
        addSetup(box, R.string.setup_listener, canListen(),
                () -> open(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        addSetup(box, R.string.setup_battery, ignoresBattery(), this::askBattery);
    }

    private void addSetup(LinearLayout box, int label, boolean done, Runnable allow) {
        View row = getLayoutInflater().inflate(R.layout.setup_row, box, false);
        ((TextView) row.findViewById(R.id.label)).setText(label);
        row.findViewById(R.id.done).setVisibility(done ? View.VISIBLE : View.GONE);
        View button = row.findViewById(R.id.allow);
        button.setVisibility(done ? View.GONE : View.VISIBLE);
        button.setContentDescription(getString(R.string.btn_allow) + ": " + getString(label));
        button.setOnClickListener(v -> allow.run());
        box.addView(row);
    }

    private void renderLog() {
        StringBuilder s = new StringBuilder();
        for (String line : store.log()) {
            int bar = line.indexOf('|');
            if (s.length() > 0) s.append('\n');
            s.append(DateUtils.formatDateTime(this, Long.parseLong(line.substring(0, bar)),
                    DateUtils.FORMAT_SHOW_TIME | DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_ABBREV_ALL));
            s.append("  ").append(line.substring(bar + 1));
        }
        ((TextView) findViewById(R.id.log)).setText(s.length() == 0 ? getString(R.string.log_empty) : s);
    }

    private void chooseGroup() {
        List<Chat> groups = GroupLink.seenGroups();
        if (groups.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.groups_empty_title)
                    .setMessage(canListen() ? R.string.groups_empty : R.string.groups_need_access)
                    .setPositiveButton(R.string.btn_ok, null)
                    .show();
            return;
        }
        String[] names = new String[groups.size()];
        for (int i = 0; i < names.length; i++) names[i] = groups.get(i).name;
        new AlertDialog.Builder(this)
                .setTitle(R.string.btn_choose)
                .setItems(names, (d, i) -> {
                    store.takeWaiting();
                    store.setGroup(groups.get(i));
                    Notifications.refreshStatus(this);
                    render();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void confirmTest() {
        new AlertDialog.Builder(this)
                .setMessage(getString(R.string.test_confirm, store.group().name))
                .setPositiveButton(R.string.btn_send, (d, w) -> {
                    boolean sent = GroupLink.sendTest(this);
                    Toast.makeText(this, sent ? R.string.test_done : R.string.test_failed,
                            Toast.LENGTH_LONG).show();
                    render();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private boolean has(String permission) {
        return checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean canNotify() {
        return Build.VERSION.SDK_INT < 33 || has(Manifest.permission.POST_NOTIFICATIONS);
    }

    private boolean canListen() {
        String on = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return on != null && on.contains(new ComponentName(this, WhatsAppListener.class).flattenToString());
    }

    private boolean ignoresBattery() {
        return getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName());
    }

    @SuppressLint("BatteryLife")
    private void askBattery() {
        open(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:" + getPackageName())));
    }

    private void openAppSettings() {
        open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + getPackageName())));
    }

    private void open(Intent i) {
        try {
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
