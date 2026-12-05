package com.waaez;

import android.Manifest;
import android.content.Intent;
import android.app.AlertDialog;
import android.os.Build;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

public class SalawatActivity extends BaseActivity {
    /** Reminder intervals in minutes, starting at 2. */
    static final int[] MINS = {2, 5, 10, 15, 30, 60, 120, 180, 360, 720};

    static String label(int mins) {
        if (Lang.ar()) {
            switch (mins) {
                case 2: return "دقيقتان";
                case 5: return "٥ دقائق";
                case 10: return "١٠ دقائق";
                case 15: return "١٥ دقيقة";
                case 30: return "٣٠ دقيقة";
                case 60: return "ساعة";
                case 120: return "ساعتان";
                case 180: return "٣ ساعات";
                case 360: return "٦ ساعات";
                case 720: return "١٢ ساعة";
            }
            return Lang.num(mins) + " دقيقة";
        }
        if (mins == 60) return "1 hour";
        if (mins == 120) return "2 hours";
        if (mins == 180) return "3 hours";
        if (mins == 360) return "6 hours";
        if (mins == 720) return "12 hours";
        return mins + " minutes";
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("sal_title"));
        TextView txt = U.tv(this, Lang.t("sal_text"), 24, U.GOLD, U.amiri(this));
        txt.setLineSpacing(0, 1.3f);
        col.addView(txt, U.lpm(this, U.MATCH, U.WRAP, 8, 8, 8, 16));

        Switch s = new Switch(this);
        s.setChecked(Store.b(this, "sal_on", false));
        s.setOnCheckedChangeListener((v, c) -> {
            Store.put(this, "sal_on", c);
            if (c && Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 5);
            }
            try { Scheduler.scheduleSalawat(this); } catch (Throwable e) { }
        });
        col.addView(U.row(this, Lang.t("sal_on"), s));

        int cur = Store.i(this, "sal_min", 60);
        boolean known = false;
        for (int m : MINS) if (m == cur) known = true;
        if (!known) cur = 60;
        val = U.tv(this, label(cur), 15, U.MINT, U.plex(this));
        LinearLayout r = U.row(this, Lang.t("sal_interval"), val);
        r.setOnClickListener(v -> {
            String[] items = new String[MINS.length];
            for (int i = 0; i < items.length; i++) items[i] = label(MINS[i]);
            new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(Lang.t("sal_interval")).setItems(items, (d, w) -> {
                    Store.put(this, "sal_min", MINS[w]);
                    val.setText(label(MINS[w]));
                    try { Scheduler.scheduleSalawat(this); } catch (Throwable e) { }
                }).show();
        });
        col.addView(r);

        LinearLayout rel = U.row(this, Lang.t("rel_title"), null);
        rel.setOnClickListener(v -> startActivity(new Intent(this, ReliabilityActivity.class)));
        col.addView(rel);

        TextView note = U.tv(this, Lang.t("sal_note"), 12, U.GRAY, U.plex(this));
        note.setLineSpacing(0, 1.25f);
        note.setPadding(U.dp(this, 6), U.dp(this, 12), U.dp(this, 6), 0);
        col.addView(note, U.lp(U.MATCH, U.WRAP));
    }

    private TextView val;
}
