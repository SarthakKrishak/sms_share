package com.otpshare.app;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.format.DateUtils;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private static final int SHORT_LOG = 4;

    /** One permission or setting he has to give, with the button that leads there. */
    private static final class Step {
        final int title;
        final int why;
        final int button;
        final boolean done;
        final Runnable action;

        Step(int title, int why, int button, boolean done, Runnable action) {
            this.title = title;
            this.why = why;
            this.button = button;
            this.done = done;
            this.action = action;
        }
    }

    private Store store;
    private boolean updating;
    private boolean showAllLog;
    private AlertDialog groupDialog;
    private final SharedPreferences.OnSharedPreferenceChangeListener onChange = (p, k) -> render();

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Lang.wrap(base));
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);
        store = new Store(this);

        addMode(Mode.AUTO, R.drawable.ic_send, R.string.mode_auto, R.string.mode_auto_detail);
        addMode(Mode.COPY, R.drawable.ic_copy, R.string.mode_copy, R.string.mode_copy_detail);
        addMode(Mode.STOPPED, R.drawable.ic_pause, R.string.mode_stopped, R.string.mode_stopped_detail);
        setUpExpander(R.id.help, R.string.help_title);
        setUpExpander(R.id.permissions, R.string.permissions_done);
        fillHelp();

        findViewById(R.id.language).setOnClickListener(v -> {
            Lang.toggle(this);
            Notifications.refreshStatus(this);
            recreate();
        });
        findViewById(R.id.choose).setOnClickListener(v -> chooseGroup());
        findViewById(R.id.test).setOnClickListener(v -> confirmTest());
        findViewById(R.id.skip_group).setOnClickListener(v -> ModeReceiver.apply(this, Mode.COPY));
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
        Store.screen = this::render;
        Notifications.refreshStatus(this);
        render();
    }

    @Override
    protected void onPause() {
        store.prefs().unregisterOnSharedPreferenceChangeListener(onChange);
        Store.screen = null;
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (groupDialog != null) groupDialog.dismiss();
        super.onDestroy();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        // After a second refusal Android stops showing the question, so go to settings instead.
        if (names.length > 0 && results[0] != PackageManager.PERMISSION_GRANTED
                && !shouldShowRequestPermissionRationale(names[0])) {
            openAppSettings();
        }
    }

    // ---- Drawing the screen ----

    private void render() {
        Mode mode = store.mode();
        Chat group = store.group();
        List<Step> steps = steps();
        Step missing = firstMissing(mode);
        HomeState state = HomeState.of(store.setupDone(), mode, missing == null, group != null,
                GroupLink.get(this) != null);
        boolean first = state == HomeState.FIRST_RUN;

        findViewById(R.id.first_run).setVisibility(first ? View.VISIBLE : View.GONE);
        findViewById(R.id.controls).setVisibility(first ? View.GONE : View.VISIBLE);
        if (first) {
            fillSteps(findViewById(R.id.first_steps), steps, true);
        } else {
            LinearLayout list = findViewById(R.id.permissions).findViewById(R.id.content);
            List<Step> permissions = steps.subList(0, steps.size() - 1);
            fillSteps(list, permissions, false);
            int left = 0;
            for (Step s : permissions) if (!s.done) left++;
            ((TextView) findViewById(R.id.permissions).findViewById(R.id.header).findViewById(R.id.title))
                    .setText(left == 0 ? getString(R.string.permissions_done) : getString(R.string.permissions_left, left));
        }

        renderUpdate();
        renderHero(state, group, steps, missing);
        renderModes(mode);
        renderGroup(group);
        renderLog();
        renderGroupDialog();
    }

    private void renderHero(HomeState state, Chat group, List<Step> steps, Step missing) {
        String name = group == null ? "" : group.name;
        switch (state) {
            case FIRST_RUN:
                hero(R.drawable.ic_send, R.color.ok_bg, R.color.ok_ink, R.string.hero_first,
                        getString(R.string.hero_first_detail, nextStep(steps) + 1, steps.size()), 0, null);
                break;
            case READY:
                hero(R.drawable.ic_check, R.color.ok_bg, R.color.ok_ink, R.string.hero_ready,
                        getString(R.string.hero_ready_detail, name), 0, null);
                break;
            case COPY:
                hero(R.drawable.ic_copy, R.color.ok_bg, R.color.ok_ink, R.string.hero_copy,
                        getString(R.string.hero_copy_detail), 0, null);
                break;
            case STOPPED:
                hero(R.drawable.ic_pause, R.color.off_bg, R.color.off_ink, R.string.hero_stopped,
                        getString(R.string.hero_stopped_detail), R.string.btn_start_auto,
                        () -> ModeReceiver.apply(this, Mode.AUTO));
                break;
            case WAITING:
                hero(R.drawable.ic_wait, R.color.warn_bg, R.color.warn_ink, R.string.hero_waiting,
                        getString(R.string.hero_waiting_detail, name), 0, null);
                break;
            case NEEDS_GROUP:
                hero(R.drawable.ic_alert, R.color.warn_bg, R.color.warn_ink, R.string.hero_group,
                        getString(R.string.hero_group_detail), R.string.btn_choose, this::chooseGroup);
                break;
            case NEEDS_PERMISSION:
                hero(R.drawable.ic_alert, R.color.warn_bg, R.color.warn_ink, R.string.hero_permission,
                        getString(missing.title) + ": " + getString(missing.why), missing.button, missing.action);
                break;
        }
    }

    private void hero(int icon, int background, int ink, int title, String detail, int button, Runnable action) {
        findViewById(R.id.hero).setBackgroundTintList(tint(background));
        ImageView i = findViewById(R.id.hero_icon);
        i.setImageResource(icon);
        i.setBackgroundTintList(tint(ink));
        i.setImageTintList(tint(background));
        TextView t = findViewById(R.id.hero_title);
        if (!getString(title).contentEquals(t.getText())) t.setText(title);
        t.setTextColor(getColor(ink));
        TextView d = findViewById(R.id.hero_detail);
        d.setText(detail);
        d.setTextColor(getColor(ink));
        Button b = findViewById(R.id.hero_action);
        b.setVisibility(action == null ? View.GONE : View.VISIBLE);
        if (action == null) return;
        b.setText(button);
        b.setBackgroundTintList(tint(ink));
        b.setTextColor(getColor(background));
        b.setOnClickListener(v -> action.run());
    }

    private void addMode(Mode mode, int icon, int title, int detail) {
        LinearLayout modes = findViewById(R.id.modes);
        if (modes.getChildCount() > 0) addDivider(modes);
        View row = getLayoutInflater().inflate(R.layout.row_mode, modes, false);
        row.setTag(mode);
        ((ImageView) row.findViewById(R.id.icon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.title)).setText(title);
        ((TextView) row.findViewById(R.id.detail)).setText(detail);
        row.setOnClickListener(v -> ModeReceiver.apply(this, mode));
        row.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName(RadioButton.class.getName());
                info.setCheckable(true);
                info.setChecked(store.mode() == mode);
            }
        });
        modes.addView(row);
    }

    private void renderModes(Mode mode) {
        LinearLayout modes = findViewById(R.id.modes);
        for (int i = 0; i < modes.getChildCount(); i++) {
            View row = modes.getChildAt(i);
            if (row.getTag() == null) continue;
            boolean on = row.getTag() == mode;
            ((RadioButton) row.findViewById(R.id.radio)).setChecked(on);
            ImageView icon = row.findViewById(R.id.icon);
            icon.setBackgroundTintList(tint(on ? R.color.accent : R.color.selected));
            icon.setImageTintList(tint(on ? R.color.on_accent : R.color.accent));
        }
        findViewById(R.id.own_login_tip).setVisibility(mode == Mode.AUTO ? View.VISIBLE : View.GONE);
    }

    private void renderGroup(Chat group) {
        ((TextView) findViewById(R.id.group_name))
                .setText(group == null ? getString(R.string.group_none) : group.name);
        ((Button) findViewById(R.id.choose))
                .setText(group == null ? R.string.btn_choose : R.string.btn_change);
        findViewById(R.id.test).setVisibility(group == null ? View.GONE : View.VISIBLE);
    }

    /** In the first setup only the next step has a button, so there is never a choice to make. */
    private void fillSteps(LinearLayout box, List<Step> steps, boolean oneAtATime) {
        box.removeAllViews();
        int next = nextStep(steps);
        for (int i = 0; i < steps.size(); i++) {
            Step s = steps.get(i);
            boolean active = !s.done && (!oneAtATime || i == next);
            View row = getLayoutInflater().inflate(R.layout.row_step, box, false);
            TextView number = row.findViewById(R.id.number);
            number.setText(String.valueOf(i + 1));
            number.setBackgroundTintList(tint(active ? R.color.accent : R.color.off_bg));
            number.setTextColor(getColor(active ? R.color.on_accent : R.color.off_ink));
            row.findViewById(R.id.tick).setVisibility(s.done ? View.VISIBLE : View.GONE);
            TextView title = row.findViewById(R.id.title);
            title.setText(s.title);
            if (s.done) title.setContentDescription(getString(s.title) + ", " + getString(R.string.step_done));
            title.setTextColor(getColor(active ? R.color.ink : R.color.muted));
            TextView detail = row.findViewById(R.id.detail);
            detail.setText(s.why);
            detail.setVisibility(active ? View.VISIBLE : View.GONE);
            Button action = row.findViewById(R.id.action);
            action.setText(s.button);
            action.setContentDescription(getString(s.button) + ": " + getString(s.title));
            action.setVisibility(active ? View.VISIBLE : View.GONE);
            action.setOnClickListener(v -> s.action.run());
            box.addView(row);
        }
    }

    private void renderLog() {
        LinearLayout box = findViewById(R.id.log);
        box.removeAllViews();
        List<LogEntry> all = store.log();
        if (all.isEmpty()) {
            TextView t = new TextView(this, null, 0, R.style.Body);
            t.setText(R.string.log_empty);
            t.setPadding(dp(16), dp(14), dp(16), dp(14));
            box.addView(t);
            return;
        }
        int count = showAllLog ? all.size() : Math.min(SHORT_LOG, all.size());
        for (int i = 0; i < count; i++) box.addView(logRow(box, all.get(i)));
        if (all.size() > SHORT_LOG) {
            Button more = new Button(this, null, 0, R.style.Button_Text);
            more.setText(showAllLog ? R.string.btn_show_less : R.string.btn_show_all);
            more.setOnClickListener(v -> {
                showAllLog = !showAllLog;
                renderLog();
            });
            box.addView(more, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    private View logRow(LinearLayout box, LogEntry e) {
        int icon = R.drawable.ic_alert;
        int background = R.color.warn_bg;
        int ink = R.color.warn_ink;
        String title = getString(R.string.log_code, e.detail);
        int detail = 0;
        switch (e.type) {
            case SENT:
            case SENT_LATE:
                icon = R.drawable.ic_check;
                background = R.color.ok_bg;
                ink = R.color.ok_ink;
                detail = e.type == LogEntry.Type.SENT ? R.string.log_sent : R.string.log_sent_late;
                break;
            case COPIED:
                icon = R.drawable.ic_copy;
                background = R.color.off_bg;
                ink = R.color.off_ink;
                detail = R.string.log_copied;
                break;
            case NOT_SENT:
                detail = R.string.log_not_sent;
                break;
            case OTHER_SBM:
                title = getString(R.string.log_other_sbm);
                detail = R.string.log_other_sbm_detail;
                break;
            case LOOKALIKE:
                title = getString(R.string.log_lookalike, e.detail);
                detail = R.string.log_lookalike_detail;
                break;
            case UPDATE_BLOCKED:
                title = getString(R.string.log_update_blocked);
                detail = R.string.log_update_blocked_detail;
                break;
            case UPDATE_FAILED:
                title = getString(R.string.log_update_blocked);
                detail = R.string.log_update_failed_detail;
                break;
            case TEXT:
                icon = R.drawable.ic_wait;
                background = R.color.off_bg;
                ink = R.color.off_ink;
                title = e.detail;
                break;
        }
        View row = getLayoutInflater().inflate(R.layout.row_log, box, false);
        ImageView i = row.findViewById(R.id.icon);
        i.setImageResource(icon);
        i.setBackgroundTintList(tint(background));
        i.setImageTintList(tint(ink));
        ((TextView) row.findViewById(R.id.title)).setText(title);
        String when = DateUtils.formatDateTime(this, e.time, DateUtils.FORMAT_SHOW_TIME
                | (DateUtils.isToday(e.time) ? 0 : DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_ABBREV_ALL));
        ((TextView) row.findViewById(R.id.detail))
                .setText(detail == 0 ? when : getString(detail) + " \u00b7 " + when);
        return row;
    }

    private void fillHelp() {
        LinearLayout box = findViewById(R.id.help).findViewById(R.id.content);
        int[] lines = {R.string.help_1, R.string.help_2, R.string.help_3, R.string.help_4};
        for (int i = 0; i < lines.length; i++) {
            View row = getLayoutInflater().inflate(R.layout.row_step, box, false);
            TextView number = row.findViewById(R.id.number);
            number.setText(String.valueOf(i + 1));
            number.setBackgroundTintList(tint(R.color.off_bg));
            number.setTextColor(getColor(R.color.off_ink));
            row.findViewById(R.id.tick).setVisibility(View.GONE);
            row.findViewById(R.id.title).setVisibility(View.GONE);
            row.findViewById(R.id.action).setVisibility(View.GONE);
            TextView text = row.findViewById(R.id.detail);
            text.setText(lines[i]);
            text.setTextColor(getColor(R.color.ink));
            box.addView(row);
        }
    }

    private void setUpExpander(int id, int title) {
        View card = findViewById(id);
        View header = card.findViewById(R.id.header);
        View content = card.findViewById(R.id.content);
        ((TextView) card.findViewById(R.id.title)).setText(title);
        if (Build.VERSION.SDK_INT >= 30) header.setStateDescription(getString(R.string.collapsed));
        header.setOnClickListener(v -> {
            boolean open = content.getVisibility() != View.VISIBLE;
            content.setVisibility(open ? View.VISIBLE : View.GONE);
            card.findViewById(R.id.arrow).animate().rotation(open ? 180 : 0).setDuration(150);
            if (Build.VERSION.SDK_INT >= 30) {
                header.setStateDescription(getString(open ? R.string.expanded : R.string.collapsed));
            }
            // Bring what was just opened into view instead of leaving it below the edge.
            if (open) card.post(() -> card.requestRectangleOnScreen(
                    new android.graphics.Rect(0, 0, card.getWidth(), card.getHeight())));
        });
    }

    private void addDivider(LinearLayout box) {
        View line = new View(this);
        line.setBackgroundColor(getColor(R.color.line));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        lp.setMarginStart(dp(74));
        box.addView(line, lp);
    }

    // ---- Setup steps ----

    private Step smsStep() {
        return new Step(R.string.step_sms, R.string.step_sms_why, R.string.btn_allow,
                has(Manifest.permission.RECEIVE_SMS),
                () -> requestPermissions(new String[]{Manifest.permission.RECEIVE_SMS}, 1));
    }

    private Step notifyStep() {
        return new Step(R.string.step_notify, R.string.step_notify_why, R.string.btn_allow, canNotify(),
                () -> requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 2));
    }

    private Step listenerStep() {
        return new Step(R.string.step_listener, R.string.step_listener_why, R.string.btn_open_settings, canListen(),
                () -> open(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
    }

    /** All steps in order; choosing the group is always the last one. */
    private List<Step> steps() {
        List<Step> s = new ArrayList<>();
        s.add(smsStep());
        if (Build.VERSION.SDK_INT >= 33) s.add(notifyStep());
        s.add(listenerStep());
        s.add(new Step(R.string.step_battery, R.string.step_battery_why, R.string.btn_allow,
                ignoresBattery(), this::askBattery));
        // Android cannot tell us whether Autostart is on, so having opened the screen counts as done.
        s.add(new Step(R.string.step_autostart, R.string.step_autostart_why, R.string.btn_open_settings,
                store.autostartSeen(), () -> {
                    store.setAutostartSeen();
                    openAppSettings();
                }));
        s.add(new Step(R.string.step_group, R.string.step_group_why, R.string.btn_choose,
                store.group() != null, this::chooseGroup));
        return s;
    }

    private static int nextStep(List<Step> steps) {
        for (int i = 0; i < steps.size(); i++) if (!steps.get(i).done) return i;
        return steps.size() - 1;
    }

    /** The first permission without which this mode cannot work. */
    private Step firstMissing(Mode mode) {
        List<Step> needed = new ArrayList<>();
        needed.add(smsStep());
        needed.add(notifyStep());
        if (mode == Mode.AUTO) needed.add(listenerStep());
        for (Step s : needed) if (!s.done) return s;
        return null;
    }

    // ---- Group ----

    private void chooseGroup() {
        if (groupDialog != null) groupDialog.dismiss();
        groupDialog = new AlertDialog.Builder(this)
                .setTitle(R.string.btn_choose)
                .setView(R.layout.choose_group)
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
        renderGroupDialog();
    }

    /**
     * Groups are added while the window is open, so nobody has to settle for the wrong one.
     * New ones go to the bottom: a row must never move just as he taps it.
     */
    private void renderGroupDialog() {
        if (groupDialog == null || !groupDialog.isShowing()) return;
        List<Chat> groups = GroupLink.seenGroups();
        LinearLayout box = groupDialog.findViewById(R.id.groups);
        for (Chat g : groups) {
            boolean shown = false;
            for (int i = 0; i < box.getChildCount(); i++) shown |= g.sameAs((Chat) box.getChildAt(i).getTag());
            if (shown) continue;
            TextView row = (TextView) getLayoutInflater().inflate(R.layout.row_group, box, false);
            row.setText(g.name);
            row.setTag(g);
            row.setOnClickListener(v -> {
                groupDialog.dismiss();
                store.takeWaiting();
                store.setGroup(g);
                Notifications.refreshStatus(this);
                findViewById(R.id.scroll).scrollTo(0, 0);
                render();
            });
            box.addView(row);
        }
        ((TextView) groupDialog.findViewById(R.id.hint)).setText(!canListen() ? R.string.groups_need_access
                : groups.isEmpty() ? R.string.groups_empty : R.string.groups_missing);
    }

    private void confirmTest() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.test_title)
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

    // ---- Updates ----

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

    // ---- What the phone allows ----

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

    private ColorStateList tint(int color) {
        return ColorStateList.valueOf(getColor(color));
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
