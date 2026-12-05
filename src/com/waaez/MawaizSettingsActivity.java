package com.waaez;

import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** مواعظ settings: reminder on/off, interval, download quality, search sources. */
public class MawaizSettingsActivity extends BaseActivity {
    static final int[] MINS = {30, 60, 120, 180, 360, 720, 1440};

    static String intervalLabel(int m) {
        if (Lang.ar()) {
            switch (m) {
                case 30: return "نص ساعة";
                case 60: return "ساعة";
                case 120: return "ساعتان";
                case 180: return "٣ ساعات";
                case 360: return "٦ ساعات";
                case 720: return "١٢ ساعة";
                case 1440: return "يوم";
            }
            return Lang.num(m) + " دقيقة";
        }
        if (m == 1440) return "1 day";
        if (m % 60 == 0) return (m / 60) + (m == 60 ? " hour" : " hours");
        return m + " minutes";
    }

    static String qualityLabel(int q) {
        if (Lang.ar()) return q == 0 ? "عالية" : (q == 1 ? "متوسطة" : "منخفضة");
        return q == 0 ? "High" : (q == 1 ? "Medium" : "Low");
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("mw_settings"));

        Switch on = new Switch(this);
        on.setChecked(Store.b(this, "mw_on", false));
        on.setOnCheckedChangeListener((v, c) -> {
            Store.put(this, "mw_on", c);
            try { Scheduler.scheduleMawaiz(this); } catch (Throwable e) { }
        });
        col.addView(U.row(this, Lang.t("mw_get"), on));

        final int cur = Store.i(this, "mw_min", 180);
        final TextView iv = U.tv(this, intervalLabel(cur), 15, U.MINT, U.plex(this));
        LinearLayout ir = U.row(this, Lang.t("mw_interval"), iv);
        ir.setOnClickListener(v -> {
            String[] items = new String[MINS.length];
            for (int i = 0; i < MINS.length; i++) items[i] = intervalLabel(MINS[i]);
            new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(Lang.t("mw_interval")).setItems(items, (d, w) -> {
                    Store.put(this, "mw_min", MINS[w]);
                    iv.setText(intervalLabel(MINS[w]));
                    try { Scheduler.scheduleMawaiz(this); } catch (Throwable e) { }
                }).show();
        });
        col.addView(ir);

        final TextView qv = U.tv(this, qualityLabel(Store.i(this, "mw_q", 1)), 15, U.MINT, U.plex(this));
        LinearLayout qr = U.row(this, Lang.t("mw_quality"), qv);
        qr.setOnClickListener(v -> {
            String[] items = {qualityLabel(0), qualityLabel(1), qualityLabel(2)};
            new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(Lang.t("mw_quality")).setItems(items, (d, w) -> {
                    Store.put(this, "mw_q", w);
                    qv.setText(qualityLabel(w));
                }).show();
        });
        col.addView(qr);

        Switch sa = new Switch(this);
        sa.setChecked(Store.b(this, "mw_src_audio", true));
        sa.setOnCheckedChangeListener((v, c) -> Store.put(this, "mw_src_audio", c));
        col.addView(U.row(this, Lang.t("mw_src_audio"), sa));

        Switch st = new Switch(this);
        st.setChecked(Store.b(this, "mw_src_text", true));
        st.setOnCheckedChangeListener((v, c) -> Store.put(this, "mw_src_text", c));
        col.addView(U.row(this, Lang.t("mw_src_text"), st));

        TextView note = U.tv(this, Lang.t("mw_settings_note"), 12, U.GRAY, U.plex(this));
        note.setLineSpacing(0, 1.3f);
        note.setPadding(U.dp(this, 6), U.dp(this, 12), U.dp(this, 6), 0);
        col.addView(note, U.lp(U.MATCH, U.WRAP));
    }
}
