package com.waaez;

import android.os.Build;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Why a reminder may not fire with the app closed, with a one-tap fix for each cause. */
public class ReliabilityActivity extends BaseActivity {
    private TextView nv, ev, bv;
    private static final int BAD = 0xFFE0857B, GOOD = U.MINT;

    private TextView status() {
        TextView t = U.tv(this, "", 13, U.GRAY, U.plex(this));
        t.setMaxWidth(U.dp(this, 190));
        return t;
    }

    private void mark(TextView t, boolean ok) {
        t.setText(Lang.t(ok ? "rel_on" : "rel_off"));
        t.setTextColor(ok ? GOOD : BAD);
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("rel_title"));

        TextView note = U.tv(this, Lang.t("rel_note"), 13, U.GRAY, U.plex(this));
        note.setLineSpacing(0, 1.35f);
        col.addView(note, U.lpm(this, U.MATCH, U.WRAP, 6, 2, 6, 14));

        nv = status();
        LinearLayout r1 = U.row(this, Lang.t("rel_notif"), nv);
        r1.setOnClickListener(v -> Reliability.openNotif(this));
        col.addView(r1);

        if (Build.VERSION.SDK_INT >= 31) {
            ev = status();
            LinearLayout r2 = U.row(this, Lang.t("rel_exact"), ev);
            r2.setOnClickListener(v -> Reliability.askExact(this));
            col.addView(r2);
        }

        if (Build.VERSION.SDK_INT >= 23) {
            bv = status();
            LinearLayout r3 = U.row(this, Lang.t("rel_batt"), bv);
            r3.setOnClickListener(v -> Reliability.askBattery(this));
            col.addView(r3);
        }

        if (Reliability.oemStrict(this)) {
            String mk = Reliability.maker(this);
            LinearLayout r4 = U.row(this, Lang.t("rel_auto") + (mk.length() > 0 ? " (" + mk + ")" : ""), null);
            r4.setOnClickListener(v -> Reliability.openAutostart(this));
            col.addView(r4);
            TextView an = U.tv(this, Lang.t("rel_auto_note"), 12, U.GRAY, U.plex(this));
            an.setLineSpacing(0, 1.3f);
            an.setPadding(U.dp(this, 8), 0, U.dp(this, 8), U.dp(this, 4));
            col.addView(an);
        }

        LinearLayout r5 = U.row(this, Lang.t("rel_test"), null);
        r5.setOnClickListener(v -> {
            try { Scheduler.testReminder(this, 60); } catch (Throwable e) { }
            Toast.makeText(this, Lang.t("rel_test_sent"), Toast.LENGTH_LONG).show();
        });
        col.addView(r5);

        TextView tn = U.tv(this, Lang.t("rel_test_note"), 12, U.GRAY, U.plex(this));
        tn.setLineSpacing(0, 1.3f);
        tn.setPadding(U.dp(this, 8), 0, U.dp(this, 8), U.dp(this, 10));
        col.addView(tn);

        TextView fn = U.tv(this, Lang.t("rel_force_note"), 12, U.GRAY, U.plex(this));
        fn.setLineSpacing(0, 1.3f);
        fn.setPadding(U.dp(this, 6), U.dp(this, 14), U.dp(this, 6), 0);
        col.addView(fn);

        refresh();
    }

    private void refresh() {
        if (nv != null) mark(nv, Reliability.notifOn(this));
        if (ev != null) mark(ev, Reliability.exactOk(this));
        if (bv != null) mark(bv, Reliability.batteryOk(this));
    }

    @Override protected void onResume() { super.onResume(); refresh(); }
}
