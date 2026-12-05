package com.waaez;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

public class AdhanActivity extends BaseActivity {
    private NextCard card;
    private TextView loc, d1, d2;
    private final LinearLayout[] rows = new LinearLayout[6];
    private final TextView[] names = new TextView[6], times = new TextView[6];
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() { update(); h.postDelayed(this, 20000); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("tile_adhan"));
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView word = U.tv(this, Lang.t("app"), 64, U.GOLD, U.amiriBold(this));
        col.addView(word);
        col.addView(U.tv(this, Lang.t("tagline"), 15, U.GRAY, U.plex(this)));
        loc = U.tv(this, "", 18, U.CREAM, U.plexMed(this));
        col.addView(loc, U.lpm(this, U.WRAP, U.WRAP, 0, 8, 0, 0));
        d1 = U.tv(this, "", 14, U.GRAY, U.plex(this));
        col.addView(d1);
        d2 = U.tv(this, "", 12, U.GRAY, U.plex(this));
        col.addView(d2, U.lpm(this, U.WRAP, U.WRAP, 0, 0, 0, 14));

        card = new NextCard(this);
        col.addView(card, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 16));

        TextView sec = U.tv(this, Lang.t("today_times"), 15, U.GRAY, U.plex(this));
        col.addView(sec, U.lpm(this, U.MATCH, U.WRAP, 8, 0, 8, 6));
        for (int i = 0; i < 6; i++) {
            final int idx = i;
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(U.dp(this, 18), U.dp(this, 13), U.dp(this, 18), U.dp(this, 13));
            TextView n = U.tv(this, Lang.t(PrayerCalc.KEYS[i]), 25, U.CREAM, U.amiri(this));
            TextView t = U.tv(this, "", 19, U.GRAY, U.plex(this));
            r.addView(n, new LinearLayout.LayoutParams(0, U.WRAP, 1f));
            r.addView(t);
            r.setOnClickListener(v -> {
                Intent in = new Intent(this, PrayerSettingsActivity.class);
                in.putExtra("idx", idx);
                startActivity(in);
            });
            rows[i] = r; names[i] = n; times[i] = t;
            col.addView(r, U.lpm(this, U.MATCH, U.WRAP, 0, 2, 0, 2));
        }
    }

    private void update() {
        loc.setText(Store.locName(this));
        d1.setText(PrayerCalc.hijriLine(this));
        d2.setText(PrayerCalc.gregLine(this));
        int next = 0;
        try { next = card.refresh(); } catch (Throwable e) { }
        long[] t = PrayerCalc.timesFor(this, 0);
        for (int i = 0; i < 6; i++) {
            times[i].setText(PrayerCalc.clock(this, t[i]));
            boolean on = i == next;
            rows[i].setBackground(on ? U.shape(this, 0x1F6DE1C4, 18, 0x556DE1C4, 1) : null);
            names[i].setTypeface(on ? U.amiriBold(this) : U.amiri(this));
            names[i].setTextColor(on ? U.CREAM : 0xFFD9D2C2);
            times[i].setTextColor(on ? U.MINT : U.GRAY);
        }
    }

    @Override protected void onResume() { super.onResume(); h.post(tick); }
    @Override protected void onPause() { super.onPause(); h.removeCallbacks(tick); }
}
