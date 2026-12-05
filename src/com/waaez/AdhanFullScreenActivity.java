package com.waaez;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Full-screen adhan: opens over the lock screen when a prayer arrives, with one button to stop it. */
public class AdhanFullScreenActivity extends Activity {
    private final Handler h = new Handler(Looper.getMainLooper());
    private int idx;
    private long openedAt;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            // give the player a few seconds to start before deciding the adhan is over
            if (!AdhanService.isPlaying()) {
                if (System.currentTimeMillis() - openedAt > 6000) { finish(); return; }
            }
            h.postDelayed(this, 800);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Lang.init(this);
        idx = Math.max(0, Math.min(5, getIntent() == null ? 0 : getIntent().getIntExtra("idx", 0)));
        openedAt = System.currentTimeMillis();
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
            | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);

        FrameLayout root = new FrameLayout(this);
        ImageView bg = new ImageView(this);
        bg.setImageResource(R.drawable.adhan_bg);
        bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(bg, new FrameLayout.LayoutParams(U.MATCH, U.MATCH));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setLayoutDirection(Lang.ar() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        int pad = U.dp(this, 26);
        col.setPadding(pad, U.dp(this, 52), pad, U.dp(this, 46));

        View top = new View(this);
        col.addView(top, new LinearLayout.LayoutParams(U.MATCH, 0, 1f));

        TextView name = U.tv(this, Lang.t(PrayerCalc.KEYS[idx]), 56, U.GOLD, U.amiriBold(this));
        name.setGravity(Gravity.CENTER);
        name.setTextDirection(View.TEXT_DIRECTION_RTL);
        col.addView(name, U.lp(U.MATCH, U.WRAP));

        TextView now = U.tv(this, Lang.t("fs_now"), 17, U.CREAM, U.plex(this));
        now.setGravity(Gravity.CENTER);
        now.setAlpha(0.85f);
        col.addView(now, U.lpm(this, U.MATCH, U.WRAP, 0, 6, 0, 0));

        TextView when = U.tv(this, PrayerCalc.clock(this, PrayerCalc.timesFor(this, 0)[idx]), 40, U.CREAM, U.plexMed(this));
        when.setGravity(Gravity.CENTER);
        // the time is digits plus ص/م, so it has to lay out right-to-left to read «٥:١٢ ص» properly
        when.setTextDirection(View.TEXT_DIRECTION_RTL);
        col.addView(when, U.lpm(this, U.MATCH, U.WRAP, 0, 10, 0, 0));

        View mid = new View(this);
        col.addView(mid, new LinearLayout.LayoutParams(U.MATCH, 0, 1.15f));

        TextView stop = U.tv(this, Lang.t("fs_stop"), 21, 0xFF090B10, U.plexBold(this));
        stop.setGravity(Gravity.CENTER);
        stop.setBackground(U.shape(this, U.GOLD, 32, 0, 0));
        stop.setPadding(0, U.dp(this, 20), 0, U.dp(this, 20));
        stop.setOnClickListener(v -> stopAdhan());
        col.addView(stop, U.lp(U.MATCH, U.WRAP));

        root.addView(col, new FrameLayout.LayoutParams(U.MATCH, U.MATCH));
        setContentView(root);
    }

    /** A volume key press stops the adhan while this screen is up (unless he turned that off). */
    @Override public boolean dispatchKeyEvent(KeyEvent ev) {
        int k = ev.getKeyCode();
        boolean vol = k == KeyEvent.KEYCODE_VOLUME_UP || k == KeyEvent.KEYCODE_VOLUME_DOWN
            || k == KeyEvent.KEYCODE_VOLUME_MUTE;
        if (vol && ev.getAction() == KeyEvent.ACTION_DOWN && Store.b(this, "vol_stop", true)) {
            stopAdhan();
            return true;
        }
        return super.dispatchKeyEvent(ev);
    }

    private void stopAdhan() {
        try {
            startService(new Intent(this, AdhanService.class).setAction("com.waaez.STOP"));
        } catch (Throwable e) { }
        h.removeCallbacks(tick);
        finish();
    }

    @Override protected void onResume() {
        super.onResume();
        h.removeCallbacks(tick);
        h.postDelayed(tick, 900);
    }

    @Override protected void onPause() {
        super.onPause();
        h.removeCallbacks(tick);
    }
}
