package com.waaez;

import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** الراديو: the station list, the player card, the sleep timer and the favourites. */
public class RadioActivity extends BaseActivity {
    private LinearLayout list;
    private TextView stateTx, nameTx, sleepVal, netMsg, pauseBtn;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final BroadcastReceiver rx = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { refresh(); }
    };
    private boolean listening;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("rd_title"));

        TextView gear = U.tv(this, Lang.ar() ? "⚙  إعدادات الراديو" : "⚙  Radio settings", 16, U.GOLD, U.plexMed(this));
        gear.setGravity(Gravity.CENTER);
        gear.setBackground(U.shape(this, 0x00000000, 22, 0x66D4AF67, 1));
        gear.setPadding(U.dp(this, 16), U.dp(this, 10), U.dp(this, 16), U.dp(this, 10));
        gear.setOnClickListener(v -> startActivity(new Intent(this, RadioSettingsActivity.class)));
        col.addView(gear, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 12));

        netMsg = U.tv(this, Lang.t("rd_no_net"), 15, 0xFFE8A0A0, U.plexMed(this));
        netMsg.setGravity(Gravity.CENTER);
        netMsg.setBackground(U.shape(this, 0x22FF6B6B, 16, 0x55FF6B6B, 1));
        netMsg.setPadding(U.dp(this, 14), U.dp(this, 12), U.dp(this, 14), U.dp(this, 12));
        col.addView(netMsg, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 10));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(U.shape(this, U.CARD, 22, 0x44D4AF67, 1));
        card.setPadding(U.dp(this, 16), U.dp(this, 16), U.dp(this, 16), U.dp(this, 16));
        nameTx = U.tv(this, Lang.t("rd_none_playing"), 24, U.CREAM, U.amiriBold(this));
        nameTx.setGravity(Gravity.CENTER);
        card.addView(nameTx, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 6));
        stateTx = U.tv(this, "", 15, U.MINT, U.plex(this));
        stateTx.setGravity(Gravity.CENTER);
        card.addView(stateTx, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 10));

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        pauseBtn = U.tv(this, Lang.t("pause"), 17, U.GOLD, U.plexBold(this));
        pauseBtn.setGravity(Gravity.CENTER);
        pauseBtn.setBackground(U.shape(this, 0x00000000, 22, 0x88D4AF67, 1));
        pauseBtn.setPadding(0, U.dp(this, 12), 0, U.dp(this, 12));
        pauseBtn.setVisibility(android.view.View.GONE);
        pauseBtn.setOnClickListener(v -> toggleRadio());
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, U.WRAP, 1f);
        plp.rightMargin = U.dp(this, 10);
        btns.addView(pauseBtn, plp);

        TextView stop = U.tv(this, Lang.t("rd_stop"), 17, 0xFF090B10, U.plexBold(this));
        stop.setGravity(Gravity.CENTER);
        stop.setBackground(U.shape(this, U.GOLD, 22, 0, 0));
        stop.setPadding(0, U.dp(this, 12), 0, U.dp(this, 12));
        stop.setOnClickListener(v -> stopRadio());
        btns.addView(stop, new LinearLayout.LayoutParams(0, U.WRAP, 1f));

        sleepVal = U.tv(this, Radio.sleepLabel(0), 15, U.MINT, U.plex(this));
        LinearLayout sleepBox = new LinearLayout(this);
        sleepBox.setOrientation(LinearLayout.VERTICAL);
        sleepBox.setGravity(Gravity.CENTER);
        sleepBox.setBackground(U.shape(this, 0x00000000, 22, 0x55D4AF67, 1));
        sleepBox.setPadding(U.dp(this, 10), U.dp(this, 8), U.dp(this, 10), U.dp(this, 8));
        sleepBox.addView(U.tv(this, Lang.t("rd_sleep"), 13, U.GRAY, U.plex(this)));
        sleepBox.addView(sleepVal);
        sleepBox.setOnClickListener(v -> chooseSleep());
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, U.WRAP, 1f);
        slp.leftMargin = U.dp(this, 10);
        btns.addView(sleepBox, slp);
        card.addView(btns, U.lp(U.MATCH, U.WRAP));
        col.addView(card, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 14));

        TextView sec = U.tv(this, Lang.t("rd_stations"), 15, U.GRAY, U.plex(this));
        col.addView(sec, U.lpm(this, U.MATCH, U.WRAP, 8, 0, 8, 6));
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        col.addView(list, U.lp(U.MATCH, U.WRAP));

        refresh();
        maybeAutoplay();
    }

    private void maybeAutoplay() {
        try {
            if (!Store.b(this, "rd_auto", false)) return;
            if (RadioService.PLAYING.equals(RadioService.state) || RadioService.BUFFERING.equals(RadioService.state)) return;
            Radio.St d = Radio.byId(Store.s(this, "rd_default", "cairo"));
            if (d == null || !online()) return;
            h.postDelayed(() -> play(d), 600);
        } catch (Throwable e) { }
    }

    private void chooseSleep() {
        if (!RadioService.PLAYING.equals(RadioService.state) && !RadioService.BUFFERING.equals(RadioService.state)) {
            toast(Lang.t("rd_sleep_need"));
            return;
        }
        final int[] mins = {15, 30, 45, 60};
        String[] items = new String[mins.length + 1];
        for (int i = 0; i < mins.length; i++) items[i] = Radio.sleepLabel(mins[i]);
        items[mins.length] = Lang.t("rd_sleep_off");
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle(Lang.t("rd_sleep")).setItems(items, (d, w) -> {
                int m = w < mins.length ? mins[w] : 0;
                Intent i = new Intent(this, RadioService.class).setAction(RadioService.ACT_SLEEP).putExtra("min", m);
                try { startService(i); } catch (Throwable e) { }
                if (m == 0) RadioService.sleepAt = 0;
                else RadioService.sleepAt = System.currentTimeMillis() + m * 60000L;
                refresh();
            }).show();
    }

    private void toast(String s) {
        android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_SHORT).show();
    }

    private void play(Radio.St s) {
        if (!online()) { refresh(); toast(Lang.t("rd_no_net")); return; }
        if (Store.b(this, "rd_mobile", true) && onMobile()) {
            new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setMessage(Lang.t("rd_mobile_msg"))
                .setPositiveButton(Lang.t("rd_continue"), (d, w) -> startStation(s))
                .setNegativeButton(Lang.t("cancel"), null).show();
            return;
        }
        startStation(s);
    }

    private void startStation(Radio.St s) {
        Store.put(this, "rd_last", s.id);
        Intent i = new Intent(this, RadioService.class).setAction(RadioService.ACT_PLAY)
            .putExtra("id", s.id).putExtra("name", s.name())
            .putExtra("url", s.stream(this)).putExtra("alt", s.alt);
        try {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
        } catch (Throwable e) { toast(Lang.t("rd_error")); }
        h.postDelayed(this::refresh, 400);
    }

    private void stopRadio() {
        try {
            startService(new Intent(this, RadioService.class).setAction(RadioService.ACT_STOP));
        } catch (Throwable e) { }
        h.postDelayed(this::refresh, 400);
    }

    private void toggleRadio() {
        try {
            startService(new Intent(this, RadioService.class).setAction(RadioService.ACT_TOGGLE));
        } catch (Throwable e) { }
        h.postDelayed(this::refresh, 300);
    }

    private boolean online() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkInfo n = cm == null ? null : cm.getActiveNetworkInfo();
            return n != null && n.isConnected();
        } catch (Throwable e) { return true; }
    }

    private boolean onMobile() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkInfo n = cm == null ? null : cm.getActiveNetworkInfo();
            return n != null && n.getType() == ConnectivityManager.TYPE_MOBILE;
        } catch (Throwable e) { return false; }
    }

    private void refresh() {
        if (list == null) return;
        boolean net = online();
        netMsg.setVisibility(net ? android.view.View.GONE : android.view.View.VISIBLE);

        String st = RadioService.state;
        boolean playing = RadioService.PLAYING.equals(st) || RadioService.BUFFERING.equals(st);
        boolean paused = RadioService.PAUSED.equals(st);
        boolean active = playing || paused;
        nameTx.setText(active ? RadioService.curName : Lang.t("rd_none_playing"));
        if (pauseBtn != null) {
            pauseBtn.setVisibility(active ? android.view.View.VISIBLE : android.view.View.GONE);
            pauseBtn.setText(Lang.t(paused ? "resume" : "pause"));
        }
        if (RadioService.ERROR.equals(st)) {
            stateTx.setText(Lang.t("rd_error"));
            stateTx.setTextColor(0xFFE8A0A0);
        } else if (RadioService.BUFFERING.equals(st)) {
            stateTx.setText(Lang.t("rd_buffering"));
            stateTx.setTextColor(U.MINT);
        } else if (paused) {
            stateTx.setText(Lang.t("paused"));
            stateTx.setTextColor(U.GOLD);
        } else if (RadioService.PLAYING.equals(st)) {
            stateTx.setText(Lang.t("rd_now"));
            stateTx.setTextColor(U.MINT);
        } else {
            stateTx.setText(Lang.t("rd_stopped"));
            stateTx.setTextColor(U.GRAY);
        }
        sleepVal.setText(RadioService.sleepAt > System.currentTimeMillis()
            ? Radio.sleepLabel((int) Math.max(1, (RadioService.sleepAt - System.currentTimeMillis()) / 60000L))
            : Radio.sleepLabel(0));

        list.removeAllViews();
        for (Radio.St s : Radio.ordered(this)) {
            boolean cur = s.id.equals(RadioService.curId) && active;
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setBackground(U.shape(this, cur ? 0x226DE1C4 : U.CARD, 18, cur ? 0x556DE1C4 : 0x22D4AF67, 1));
            r.setPadding(U.dp(this, 14), U.dp(this, 12), U.dp(this, 6), U.dp(this, 12));
            TextView n = U.tv(this, s.name(), 20, cur ? U.MINT : U.CREAM, U.amiri(this));
            r.addView(n, new LinearLayout.LayoutParams(0, U.WRAP, 1f));
            TextView star = U.tv(this, Radio.isFav(this, s.id) ? "★" : "☆", 22, U.GOLD, U.plex(this));
            star.setGravity(Gravity.CENTER);
            star.setPadding(U.dp(this, 12), U.dp(this, 6), U.dp(this, 12), U.dp(this, 6));
            star.setOnClickListener(v -> { Radio.toggleFav(this, s.id); refresh(); });
            r.addView(star);
            r.setOnClickListener(v -> play(s));
            list.addView(r, U.lpm(this, U.MATCH, U.WRAP, 0, 3, 0, 3));
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (!listening) {
            IntentFilter f = new IntentFilter(RadioService.EV);
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(rx, f, Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(rx, f);
            listening = true;
        }
        refresh();
        h.postDelayed(this::refresh, 1200);
    }

    @Override protected void onPause() {
        super.onPause();
        if (listening) { try { unregisterReceiver(rx); } catch (Throwable e) { } listening = false; }
    }
}
