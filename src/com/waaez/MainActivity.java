package com.waaez;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends BaseActivity {
    private NextCard card;
    private TextView loc, d1, d2;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() { update(); h.postDelayed(this, 20000); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        // one anonymous count per version, in the background; silent and harmless if it fails
        try { Ping.once(this); } catch (Throwable e) { }
        if (!Store.b(this, "onboarded", false)) {
            startActivity(new Intent(this, OnboardingActivity.class));
            finish();
            return;
        }
        try { Store.migrateHijri(this); } catch (Throwable e) { }
        build();
        try { Notif.ensureChannels(this); } catch (Throwable e) { }
        try { Scheduler.scheduleEverything(this); } catch (Throwable e) { }
        try { Update.autoCheck(this); } catch (Throwable e) { }
        openUpdateIfAsked(getIntent());
    }

    /** Coming from the "new version" notification: check right now, whatever the launch gap is. */
    private void openUpdateIfAsked(Intent in) {
        try {
            if (in != null && in.getIntExtra("upd_open", 0) == 1) {
                in.removeExtra("upd_open");
                Update.check(this, false);
            }
        } catch (Throwable e) { }
    }

    @Override protected void onNewIntent(Intent in) {
        super.onNewIntent(in);
        setIntent(in);
        openUpdateIfAsked(in);
    }

    private View tile(String label, Class<?> target, int w) {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER);
        t.setBackground(U.shape(this, U.CARD, 22, 0x33D4AF67, 1));
        t.setPadding(U.dp(this, 10), U.dp(this, 18), U.dp(this, 10), U.dp(this, 18));
        t.addView(new Views.Star(this, 34, U.GOLD, 200));
        TextView tx = U.tv(this, label, 22, U.CREAM, U.amiri(this));
        tx.setGravity(Gravity.CENTER);
        t.addView(tx, U.lpm(this, U.WRAP, U.WRAP, 0, 8, 0, 0));
        t.setOnClickListener(v -> startActivity(new Intent(this, target)));
        t.setLayoutParams(w == 0 ? U.lpm(this, 0, U.WRAP, 6, 6, 6, 6) : U.lpm(this, U.MATCH, U.WRAP, 6, 6, 6, 6));
        if (w == 0) ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1f;
        return t;
    }

    private LinearLayout pair(View a, View b2) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.addView(a); r.addView(b2);
        return r;
    }

    private void build() {
        LinearLayout col = page(true);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        hint(col);
        col.addView(new Views.Ornament(this), U.lpm(this, U.dp(this, 200), U.WRAP, 0, 6, 0, 0));
        TextView word = U.tv(this, Lang.t("app"), 88, U.GOLD, U.amiriBold(this));
        word.setGravity(Gravity.CENTER);
        col.addView(word, U.lp(U.WRAP, U.WRAP));
        TextView tag = U.tv(this, Lang.t("tagline"), 16, U.GRAY, U.plex(this));
        col.addView(tag, U.lpm(this, U.WRAP, U.WRAP, 0, 0, 0, 8));
        loc = U.tv(this, "", 18, U.CREAM, U.plexMed(this));
        col.addView(loc);
        d1 = U.tv(this, "", 14, U.GRAY, U.plex(this));
        col.addView(d1);
        d2 = U.tv(this, "", 12, U.GRAY, U.plex(this));
        col.addView(d2, U.lpm(this, U.WRAP, U.WRAP, 0, 0, 0, 14));

        card = new NextCard(this);
        card.setOnClickListener(v -> startActivity(new Intent(this, AdhanActivity.class)));
        col.addView(card, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 14));

        // five sections
        LinearLayout r1 = new LinearLayout(this); r1.setOrientation(LinearLayout.HORIZONTAL);
        r1.addView(tile(Lang.t("tile_adhan"), AdhanActivity.class, 0));
        r1.addView(tile(Lang.t("tile_quran"), QuranActivity.class, 0));
        r1.addView(tile(Lang.t("tile_qdl"), QuranSearchActivity.class, 0));
        LinearLayout r2 = new LinearLayout(this); r2.setOrientation(LinearLayout.HORIZONTAL);
        r2.addView(tile(Lang.t("tile_adhkar"), AdhkarActivity.class, 0));
        r2.addView(tile(Lang.t("tile_tasbeeh"), TasbeehActivity.class, 0));
        LinearLayout r3 = new LinearLayout(this); r3.setOrientation(LinearLayout.HORIZONTAL);
        r3.addView(tile(Lang.t("tile_salawat"), SalawatActivity.class, 0));
        r3.addView(tile(Lang.t("tile_mawaiz"), MawaizActivity.class, 0));
        LinearLayout r4 = new LinearLayout(this); r4.setOrientation(LinearLayout.HORIZONTAL);
        r4.addView(tile(Lang.t("tile_hadiths"), HadithsActivity.class, 0));
        r4.addView(tile(Lang.t("tile_stories"), StoriesActivity.class, 0));
        LinearLayout r5 = new LinearLayout(this); r5.setOrientation(LinearLayout.HORIZONTAL);
        r5.addView(tile(Lang.t("tile_qibla"), QiblaActivity.class, 0));
        r5.addView(tile(Lang.t("tile_radio"), RadioActivity.class, 0));
        col.addView(r1, U.lp(U.MATCH, U.WRAP));
        col.addView(r2, U.lp(U.MATCH, U.WRAP));
        col.addView(r3, U.lp(U.MATCH, U.WRAP));
        col.addView(r4, U.lp(U.MATCH, U.WRAP));
        col.addView(r5, U.lp(U.MATCH, U.WRAP));

        TextView st = U.tv(this, Lang.t("settings"), 17, U.GOLD, U.plexMed(this));
        st.setGravity(Gravity.CENTER);
        st.setBackground(U.shape(this, 0x00000000, 26, 0x66D4AF67, 1));
        st.setPadding(U.dp(this, 20), U.dp(this, 13), U.dp(this, 20), U.dp(this, 13));
        st.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        col.addView(st, U.lpm(this, U.MATCH, U.WRAP, 6, 14, 6, 0));
    }

    /** Shown only while something actually stops the reminders from firing with the app closed. */
    private void hint(LinearLayout col) {
        try {
            if (!Reliability.anyProblem(this)) return;
            TextView t = U.tv(this, Lang.t("hint_rem"), 13, U.GOLD, U.plexMed(this));
            t.setGravity(Gravity.CENTER);
            t.setBackground(U.shape(this, 0x2AD4AF67, 14, 0x66D4AF67, 1));
            t.setPadding(U.dp(this, 14), U.dp(this, 10), U.dp(this, 14), U.dp(this, 10));
            t.setOnClickListener(v -> startActivity(new Intent(this, ReliabilityActivity.class)));
            col.addView(t, U.lpm(this, U.MATCH, U.WRAP, 4, 4, 4, 10));
        } catch (Throwable e) { }
    }

    private void update() {
        if (card == null) return;
        loc.setText(Store.locName(this));
        d1.setText(PrayerCalc.hijriLine(this));
        d2.setText(PrayerCalc.gregLine(this));
        try { card.refresh(); } catch (Throwable e) { }
    }

    @Override protected void onResume() { super.onResume(); h.post(tick); }
    @Override protected void onPause() { super.onPause(); h.removeCallbacks(tick); }
}
