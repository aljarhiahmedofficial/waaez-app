package com.waaez;

import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Calendar;
import java.util.List;

/** تذكير الصيام: the switch, the three categories, the reminder time, and what tomorrow actually is. */
public class FastingActivity extends BaseActivity {
    private TextView timeVal, preview;

    private TextView section(String t) {
        TextView s = U.tv(this, t, 15, U.GOLD, U.plexMed(this));
        s.setPadding(U.dp(this, 6), U.dp(this, 18), 0, U.dp(this, 4));
        return s;
    }

    private AlertDialog.Builder dlg() { return new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert); }

    private String timeLabel(int mode) {
        switch (mode) {
            case Fasting.TIME_AFTER_MAGHRIB_30: return Lang.t("fast_time_1");
            case Fasting.TIME_20: return Lang.t("fast_time_2");
            case Fasting.TIME_21: return Lang.t("fast_time_3");
            case Fasting.TIME_22: return Lang.t("fast_time_4");
            default: return Lang.t("fast_time_0");
        }
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("fast_settings"));

        Switch on = new Switch(this);
        on.setChecked(Store.b(this, "fast_on", false));
        on.setOnCheckedChangeListener((v, c) -> {
            Store.put(this, "fast_on", c);
            resched();
            refresh();
        });
        col.addView(U.row(this, Lang.t("fast_on"), on));

        col.addView(section(Lang.t("fast_cats")));
        col.addView(cat(Lang.t("fast_cat_mon"), "fast_mon_thu"));
        col.addView(cat(Lang.t("fast_cat_white"), "fast_white"));
        col.addView(cat(Lang.t("fast_cat_other"), "fast_other"));

        col.addView(section(Lang.t("fast_when")));
        timeVal = U.tv(this, timeLabel(Store.i(this, "fast_time", Fasting.TIME_AFTER_MAGHRIB)), 15, U.MINT, U.plex(this));
        LinearLayout tr = U.row(this, Lang.t("fast_time"), timeVal);
        tr.setOnClickListener(v -> {
            String[] items = new String[Fasting.TIMES.length];
            for (int i = 0; i < items.length; i++) items[i] = timeLabel(Fasting.TIMES[i]);
            dlg().setTitle(Lang.t("fast_time")).setItems(items, (d, w) -> {
                Store.put(this, "fast_time", Fasting.TIMES[w]);
                if (timeVal != null) timeVal.setText(timeLabel(Fasting.TIMES[w]));
                resched();
            }).show();
        });
        col.addView(tr);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(U.shape(this, U.CARD, 16, U.WHITE_LINE, 1));
        card.setPadding(U.dp(this, 16), U.dp(this, 12), U.dp(this, 16), U.dp(this, 12));
        preview = U.tv(this, "", 15, U.CREAM, U.plexMed(this));
        preview.setLineSpacing(0, 1.25f);
        card.addView(preview, U.lp(U.MATCH, U.WRAP));
        col.addView(card, U.lpm(this, U.MATCH, U.WRAP, 0, 14, 0, 0));

        TextView note = U.tv(this, Lang.t("fast_note"), 12, U.GRAY, U.plex(this));
        note.setLineSpacing(0, 1.3f);
        note.setPadding(U.dp(this, 6), U.dp(this, 12), U.dp(this, 6), 0);
        col.addView(note, U.lp(U.MATCH, U.WRAP));

        refresh();
    }

    private LinearLayout cat(String label, final String key) {
        Switch s = new Switch(this);
        s.setChecked(Store.b(this, key, true));
        s.setOnCheckedChangeListener((v, c) -> { Store.put(this, key, c); resched(); refresh(); });
        return U.row(this, label, s);
    }

    private void resched() {
        try { Scheduler.scheduleFasting(this); } catch (Throwable e) { }
    }

    /** Shows today's Hijri date and what the next reminder will say, so the settings can be checked at a glance. */
    private void refresh() {
        if (preview == null) return;
        StringBuilder sb = new StringBuilder(PrayerCalc.hijriLine(this));
        try {
            Calendar cal = Calendar.getInstance();
            long today = Fasting.epochDay(cal);
            int dow = cal.get(Calendar.DAY_OF_WEEK);
            List<String> labels = Fasting.labels(this, today + 1, (dow % 7) + 1);
            sb.append("\n");
            sb.append(Lang.t("fast_preview"));
            sb.append(labels.isEmpty() ? Lang.t("fast_none") : join(labels));
        } catch (Throwable e) { }
        if (!Store.b(this, "fast_on", false)) sb.append("\n").append(Lang.t("fast_off_note"));
        preview.setText(sb.toString());
    }

    private String join(List<String> labels) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < labels.size(); i++) {
            if (i > 0) sb.append(Lang.t("fast_and"));
            sb.append(labels.get(i));
        }
        return sb.toString();
    }
}
