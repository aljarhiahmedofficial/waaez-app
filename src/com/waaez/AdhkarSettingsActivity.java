package com.waaez;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import java.util.List;

/** إعدادات الأذكار: on/off and a time for every set. */
public class AdhkarSettingsActivity extends BaseActivity {
    private List<Adhkar.Cat> cats;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("adhkar_settings"));
        TextView note = U.tv(this, Lang.t("adhkar_settings_note"), 13, U.GRAY, U.plex(this));
        note.setLineSpacing(0, 1.25f);
        note.setPadding(U.dp(this, 6), 0, U.dp(this, 6), U.dp(this, 10));
        col.addView(note, U.lp(U.MATCH, U.WRAP));
        cats = new java.util.ArrayList<>();
        for (Adhkar.Cat c : Adhkar.all(this)) {
            if ("morning".equals(c.id) || "evening".equals(c.id) || "h28".equals(c.id)) cats.add(c);
            else if (Store.b(this, "adh_on_" + c.id, false)) {
                Store.put(this, "adh_on_" + c.id, false);
                Scheduler.scheduleAdhkar(this, c.id);
            }
        }
        for (Adhkar.Cat cat : cats) col.addView(row(cat), U.lpm(this, U.MATCH, U.WRAP, 0, 5, 0, 5));
    }

    private String summary(Adhkar.Cat cat) {
        if (!Store.b(this, "adh_on_" + cat.id, false)) return Lang.t("adhkar_off");
        int mode = Store.i(this, "adh_mode_" + cat.id, Adhkar.defaultMode(cat.id));
        String clock = PrayerCalc.clock(this, Scheduler.adhkarNext(this, cat.id));
        if (mode == 0) return clock;
        int pi = Math.max(0, Math.min(5, mode - 1));
        return Lang.t("adhkar_after") + " " + Lang.t(PrayerCalc.KEYS[pi]) + " \u00b7 " + clock;
    }

    private LinearLayout row(final Adhkar.Cat cat) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(U.shape(this, U.CARD, 16, U.WHITE_LINE, 1));
        box.setPadding(U.dp(this, 16), U.dp(this, 12), U.dp(this, 14), U.dp(this, 12));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = U.tv(this, cat.title(), 17, U.CREAM, U.amiri(this));
        name.setLineSpacing(0, 1.2f);
        top.addView(name, new LinearLayout.LayoutParams(0, U.WRAP, 1f));

        final boolean hasAudio = cat.hasAudio();
        final Switch sw = new Switch(this);
        sw.setChecked(hasAudio && Store.b(this, "adh_on_" + cat.id, false));
        if (!hasAudio) {
            sw.setEnabled(false);
            sw.setAlpha(0.35f);
        }
        top.addView(sw);
        box.addView(top);

        final TextView when = U.tv(this, summary(cat), 13, hasAudio ? U.MINT : U.GRAY, U.plex(this));
        when.setPadding(U.dp(this, 2), U.dp(this, 6), 0, 0);
        box.addView(when);

        if (!hasAudio) {
            TextView na = U.tv(this, Lang.t("adhkar_no_audio"), 11, U.GRAY, U.plex(this));
            na.setPadding(U.dp(this, 2), U.dp(this, 4), 0, 0);
            box.addView(na);
            return box;
        } else {
            when.setOnClickListener(v -> pickTime(cat, when));
            sw.setOnCheckedChangeListener((v, on) -> {
                Store.put(AdhkarSettingsActivity.this, "adh_on_" + cat.id, on);
                if (on) AdhkarAudio.download(AdhkarSettingsActivity.this, cat.id, cat.audio, null);
                Scheduler.scheduleAdhkar(AdhkarSettingsActivity.this, cat.id);
                when.setText(summary(cat));
            });
        }
        return box;
    }

    private void pickTime(final Adhkar.Cat cat, final TextView when) {
        final int[] prayers = {0, 2, 3, 4, 5};
        String[] items = new String[prayers.length + 1];
        for (int i = 0; i < prayers.length; i++) {
            items[i] = Lang.t("adhkar_after") + " " + Lang.t(PrayerCalc.KEYS[prayers[i]]);
        }
        items[prayers.length] = Lang.t("adhkar_fixed");
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle(Lang.t("adhkar_time_title"))
            .setItems(items, (d, w) -> {
                if (w < prayers.length) {
                    Store.put(this, "adh_mode_" + cat.id, prayers[w] + 1);
                    Scheduler.scheduleAdhkar(this, cat.id);
                    when.setText(summary(cat));
                } else {
                    int cur = Store.i(this, "adh_min_" + cat.id, 7 * 60);
                    new TimePickerDialog(this, (tp, hh, mm) -> {
                        Store.put(this, "adh_min_" + cat.id, hh * 60 + mm);
                        Store.put(this, "adh_mode_" + cat.id, 0);
                        Scheduler.scheduleAdhkar(this, cat.id);
                        when.setText(summary(cat));
                    }, Math.max(0, Math.min(23, cur / 60)), Math.max(0, cur % 60), false).show();
                }
            }).show();
    }
}
