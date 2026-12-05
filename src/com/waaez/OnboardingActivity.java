package com.waaez;

import android.Manifest;
import android.app.AlarmManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class OnboardingActivity extends BaseActivity {
    private int step;
    private LinearLayout col;
    private LocationPanel panel;
    private TextView locBtn, notifBtn, overBtn, alarmBtn;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        step = Store.i(this, "ob_step", 0);
        render();
    }

    private void render() {
        col = page(true);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.addView(new Views.Ornament(this), U.lpm(this, U.dp(this, 200), U.WRAP, 0, 10, 0, 0));
        col.addView(U.tv(this, Lang.t("app"), 72, U.GOLD, U.amiriBold(this)));
        if (step == 0) permissions();
        else if (step == 1) language();
        else location();
    }

    private TextView primary(String t, Runnable r) {
        TextView b = U.tv(this, t, 18, 0xFF090B10, U.plexBold(this));
        b.setGravity(Gravity.CENTER);
        b.setBackground(U.shape(this, U.GOLD, 26, 0, 0));
        b.setPadding(0, U.dp(this, 14), 0, U.dp(this, 14));
        b.setOnClickListener(v -> r.run());
        return b;
    }

    private TextView small(String t, Runnable r) {
        TextView b = U.tv(this, t, 14, U.MINT, U.plexMed(this));
        b.setBackground(U.shape(this, 0x226DE1C4, 18, 0x556DE1C4, 1));
        b.setPadding(U.dp(this, 14), U.dp(this, 7), U.dp(this, 14), U.dp(this, 7));
        b.setOnClickListener(v -> r.run());
        return b;
    }

    private void title(String t) {
        TextView x = U.tv(this, t, 24, U.CREAM, U.amiri(this));
        x.setGravity(Gravity.CENTER);
        col.addView(x, U.lpm(this, U.MATCH, U.WRAP, 0, 4, 0, 8));
    }

    private void next() {
        step++;
        Store.put(this, "ob_step", step);
        render();
    }

    // ---- step 0: permissions ----
    private boolean has(String p) {
        return Build.VERSION.SDK_INT < 23 || checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED;
    }
    private boolean hasLoc() { return has(Manifest.permission.ACCESS_FINE_LOCATION) || has(Manifest.permission.ACCESS_COARSE_LOCATION); }
    private boolean hasNotif() { return Build.VERSION.SDK_INT < 33 || has(Manifest.permission.POST_NOTIFICATIONS); }
    private boolean hasOverlay() { try { return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this); } catch (Throwable e) { return false; } }
    private boolean needsAlarmRow() {
        if (Build.VERSION.SDK_INT < 31) return false;
        try { return !((AlarmManager) getSystemService(Context.ALARM_SERVICE)).canScheduleExactAlarms(); } catch (Throwable e) { return false; }
    }

    private void openSettings(String action) {
        try {
            startActivity(new Intent(action, Uri.parse("package:" + getPackageName())));
        } catch (Throwable e) {
            try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); }
            catch (Throwable e2) { Toast.makeText(this, "Settings", Toast.LENGTH_SHORT).show(); }
        }
    }

    private LinearLayout permRow(String label, TextView[] holder, int slot, boolean granted, Runnable ask) {
        TextView b = granted ? U.tv(this, Lang.t("allowed"), 14, U.MINT, U.plexMed(this)) : small(Lang.t("allow"), ask);
        holder[slot] = b;
        LinearLayout r = U.row(this, label, b);
        return r;
    }

    private void permissions() {
        title(Lang.t("ob_title_perm"));
        TextView n = U.tv(this, Lang.t("ob_perm_note"), 14, U.GRAY, U.plex(this));
        n.setGravity(Gravity.CENTER);
        col.addView(n, U.lpm(this, U.MATCH, U.WRAP, 8, 0, 8, 10));
        TextView[] h = new TextView[4];
        col.addView(permRow(Lang.t("perm_loc"), h, 0, hasLoc(), () -> {
            permCb = this::rerender;
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
        }));
        col.addView(permRow(Lang.t("perm_notif"), h, 1, hasNotif(), () -> {
            permCb = this::rerender;
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 2);
        }));
        col.addView(permRow(Lang.t("perm_overlay"), h, 2, hasOverlay(), () -> openSettings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)));
        if (needsAlarmRow()) {
            col.addView(permRow(Lang.t("perm_alarm"), h, 3, false, () -> openSettings(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)));
        }
        col.addView(primary(Lang.t("continue"), this::next), U.lpm(this, U.MATCH, U.WRAP, 0, 22, 0, 0));
    }

    private void rerender() { render(); }

    @Override protected void onResume() {
        super.onResume();
        if (step == 0 && col != null) render(); // refresh statuses after returning from system settings
    }

    // ---- step 1: language ----
    private void language() {
        title(Lang.t("ob_title_lang"));
        String cur = Store.s(this, "lang", "ar");
        col.addView(langRow("العربية", "ar", cur));
        col.addView(langRow("English", "en", cur));
        col.addView(primary(Lang.t("continue"), this::next), U.lpm(this, U.MATCH, U.WRAP, 0, 22, 0, 0));
    }

    private LinearLayout langRow(String label, final String code, String cur) {
        boolean sel = code.equals(cur);
        TextView mark = U.tv(this, sel ? "\u2713" : "", 20, U.MINT, U.plexBold(this));
        LinearLayout r = U.row(this, label, mark);
        if (sel) r.setBackground(U.shape(this, 0x1F6DE1C4, 16, 0x886DE1C4, 1));
        r.setOnClickListener(v -> {
            if (!code.equals(Store.s(this, "lang", "ar"))) {
                Store.put(this, "lang", code);
                recreate();
            }
        });
        return r;
    }

    // ---- step 2: location ----
    private void location() {
        title(Lang.t("ob_title_loc"));
        panel = new LocationPanel(this, this::finishOnboarding);
        col.addView(panel.view(), U.lp(U.MATCH, U.WRAP));
        if (Store.hasLocation(this)) {
            col.addView(primary(Lang.t("continue"), this::finishOnboarding), U.lpm(this, U.MATCH, U.WRAP, 0, 16, 0, 0));
        }
    }

    private void finishOnboarding() {
        if (!Store.hasLocation(this)) { Toast.makeText(this, Lang.t("need_loc"), Toast.LENGTH_SHORT).show(); return; }
        Store.put(this, "onboarded", true);
        Intent in = new Intent(this, MainActivity.class);
        in.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(in);
        finish();
    }

    @Override protected void onDestroy() { if (panel != null) panel.destroy(); super.onDestroy(); }
}
