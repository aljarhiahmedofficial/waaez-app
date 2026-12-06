package com.waaez;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

public class SettingsActivity extends BaseActivity {
    private TextView locV, methV, hijV;

    private TextView section(String t) {
        TextView s = U.tv(this, t, 15, U.GOLD, U.plexMed(this));
        s.setPadding(U.dp(this, 6), U.dp(this, 18), 0, U.dp(this, 4));
        return s;
    }
    private AlertDialog.Builder dlg() { return new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("settings"));

        col.addView(section(Lang.t("set_time")));
        locV = U.tv(this, "", 14, U.MINT, U.plex(this));
        LinearLayout r1 = U.row(this, Lang.t("set_location"), locV);
        r1.setOnClickListener(v -> startActivity(new Intent(this, LocationActivity.class)));
        col.addView(r1);

        methV = U.tv(this, "", 13, U.MINT, U.plex(this));
        methV.setMaxWidth(U.dp(this, 170));
        LinearLayout r2 = U.row(this, Lang.t("set_method"), methV);
        r2.setOnClickListener(v -> {
            String[] n = new String[Astro.METHODS.length];
            for (int i = 0; i < n.length; i++) n[i] = Astro.METHOD_NAMES[i][Lang.ar() ? 0 : 1];
            dlg().setTitle(Lang.t("set_method")).setItems(n, (d, w) -> {
                Store.put(this, "method", w); refresh(); reschedule();
            }).show();
        });
        col.addView(r2);

        Switch dst = new Switch(this);
        dst.setChecked(Store.b(this, "dst", true));
        dst.setOnCheckedChangeListener((v, c) -> { Store.put(this, "dst", c); reschedule(); });
        col.addView(U.row(this, Lang.t("set_dst"), dst));
        TextView note = U.tv(this, Lang.t("set_dst_note"), 12, U.GRAY, U.plex(this));
        note.setPadding(U.dp(this, 8), 0, U.dp(this, 8), 0);
        col.addView(note);

        hijV = U.tv(this, "", 15, U.MINT, U.plex(this));
        LinearLayout r3 = U.row(this, Lang.t("set_hijri"), hijV);
        r3.setOnClickListener(v -> {
            String[] n = {Lang.num(-1), Lang.num(0), "+" + Lang.num(1), "+" + Lang.num(2)};
            final int[] vals = {-1, 0, 1, 2};
            dlg().setTitle(Lang.t("set_hijri")).setItems(n, (d, w) -> { Store.put(this, "hadj", vals[w]); refresh(); }).show();
        });
        col.addView(r3);

        LinearLayout rFast = U.row(this, Lang.t("fast_settings"), null);
        rFast.setOnClickListener(v -> startActivity(new Intent(this, FastingActivity.class)));
        col.addView(rFast);

        col.addView(section(Lang.t("set_adhan")));
        for (int i = 0; i < 6; i++) {
            final int idx = i;
            TextView tm = U.tv(this, PrayerCalc.clock(this, PrayerCalc.timesFor(this, 0)[i]), 15, U.GRAY, U.plex(this));
            LinearLayout r = U.row(this, Lang.t(PrayerCalc.KEYS[i]), tm);
            r.setOnClickListener(v -> startActivity(new Intent(this, PrayerSettingsActivity.class).putExtra("idx", idx)));
            col.addView(r);
        }

        Switch flip = new Switch(this);
        flip.setChecked(Store.b(this, "flip_mute", true));
        flip.setOnCheckedChangeListener((v, c) -> Store.put(this, "flip_mute", c));
        col.addView(U.row(this, Lang.t("set_flip"), flip));
        TextView flipNote = U.tv(this, Lang.t("set_flip_note"), 12, U.GRAY, U.plex(this));
        flipNote.setPadding(U.dp(this, 8), 0, U.dp(this, 8), U.dp(this, 4));
        col.addView(flipNote);

        Switch volStop = new Switch(this);
        volStop.setChecked(Store.b(this, "vol_stop", true));
        volStop.setOnCheckedChangeListener((v, c) -> Store.put(this, "vol_stop", c));
        col.addView(U.row(this, Lang.t("set_vol_stop"), volStop));
        TextView volNote = U.tv(this, Lang.t("set_vol_stop_note"), 12, U.GRAY, U.plex(this));
        volNote.setPadding(U.dp(this, 8), 0, U.dp(this, 8), U.dp(this, 4));
        col.addView(volNote);

        col.addView(section(Lang.t("tile_adhkar")));
        LinearLayout rAdh = U.row(this, Lang.t("adhkar_settings"), null);
        rAdh.setOnClickListener(v -> startActivity(new Intent(this, AdhkarSettingsActivity.class)));
        col.addView(rAdh);

        col.addView(section(Lang.t("set_general")));
        TextView lv = U.tv(this, Lang.t(Lang.ar() ? "lang_ar" : "lang_en"), 15, U.MINT, U.plex(this));
        LinearLayout r4 = U.row(this, Lang.t("set_lang"), lv);
        r4.setOnClickListener(v -> {
            String[] n = {"العربية", "English"};
            dlg().setTitle(Lang.t("set_lang")).setItems(n, (d, w) -> {
                Store.put(this, "lang", w == 0 ? "ar" : "en");
                reschedule();
                Intent in = new Intent(this, MainActivity.class);
                in.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(in);
                finish();
            }).show();
        });
        col.addView(r4);
        LinearLayout r5 = U.row(this, Lang.t("set_share"), null);
        r5.setOnClickListener(v -> {
            Intent s = new Intent(Intent.ACTION_SEND);
            s.setType("text/plain");
            s.putExtra(Intent.EXTRA_TEXT, Lang.t("share_text"));
            startActivity(Intent.createChooser(s, Lang.t("share_via")));
        });
        col.addView(r5);

        col.addView(section(Lang.t("set_update")));
        TextView ver = U.tv(this, Lang.t("set_version") + " " + Update.ownName(this), 13, U.GRAY, U.plex(this));
        LinearLayout r6 = U.row(this, Lang.t("upd_check"), ver);
        r6.setOnClickListener(v -> Update.check(this, true));
        col.addView(r6);
        LinearLayout r7 = U.row(this, Lang.t("rel_title"), null);
        r7.setOnClickListener(v -> startActivity(new Intent(this, ReliabilityActivity.class)));
        col.addView(r7);
        refresh();
    }

    private void reschedule() { try { Scheduler.scheduleAll(this); } catch (Throwable e) { } }

    private void refresh() {
        locV.setText(Store.locName(this));
        methV.setText(Astro.METHOD_NAMES[Math.max(0, Math.min(Astro.METHODS.length - 1, Store.i(this, "method", 0)))][Lang.ar() ? 0 : 1]);
        int a = Store.i(this, "hadj", 0);
        hijV.setText((a > 0 ? "+" : "") + Lang.num(a));
    }

    @Override protected void onResume() { super.onResume(); refresh(); }
}
