package com.waaez;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * One adhkar category: read the text, or listen to the recording of this set. Playback runs in
 * AdhkarAudioService, so it keeps going with the screen off and can be paused or stopped here or from
 * the media notification.
 */
public class AdhkarListActivity extends BaseActivity {
    private TextView listenBtn, stateTx, toggleBtn, stopBtn;
    private LinearLayout ctrl;
    private Adhkar.Cat cat;
    private boolean listening;
    private final Handler h = new Handler(Looper.getMainLooper());

    private final BroadcastReceiver rx = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { refreshPlayer(); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        List<Adhkar.Cat> cats = Adhkar.all(this);
        int idx = getIntent() == null ? 0 : getIntent().getIntExtra("idx", 0);
        if (idx < 0 || idx >= cats.size()) { finish(); return; }
        cat = cats.get(idx);

        LinearLayout col = page(true);
        header(col, cat.title());

        // read / listen bar
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(U.shape(this, U.CARD, 16, U.WHITE_LINE, 1));
        bar.setPadding(U.dp(this, 16), U.dp(this, 12), U.dp(this, 12), U.dp(this, 12));
        TextView lab = U.tv(this, Lang.t("adhkar_read"), 15, U.CREAM, U.plexMed(this));
        bar.addView(lab, new LinearLayout.LayoutParams(0, U.WRAP, 1f));
        listenBtn = U.tv(this, Lang.t("listen"), 14, 0xFF090B10, U.plexMed(this));
        listenBtn.setGravity(Gravity.CENTER);
        listenBtn.setPadding(U.dp(this, 16), U.dp(this, 8), U.dp(this, 16), U.dp(this, 8));
        if (cat.hasAudio()) {
            listenBtn.setBackground(U.shape(this, U.MINT, 18, 0, 0));
            listenBtn.setOnClickListener(v -> {
                if (cat.id.equals(AdhkarAudioService.curId) && !AdhkarAudioService.IDLE.equals(AdhkarAudioService.state)) stopAudio();
                else startAudio();
            });
        } else {
            listenBtn.setVisibility(View.GONE);
        }
        bar.addView(listenBtn);
        col.addView(bar, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 6));

        // pause / stop bar, shown while this set is the one playing
        ctrl = new LinearLayout(this);
        ctrl.setOrientation(LinearLayout.HORIZONTAL);
        ctrl.setGravity(Gravity.CENTER_VERTICAL);
        ctrl.setBackground(U.shape(this, 0x1F6DE1C4, 16, 0x556DE1C4, 1));
        ctrl.setPadding(U.dp(this, 16), U.dp(this, 10), U.dp(this, 10), U.dp(this, 10));
        stateTx = U.tv(this, "", 14, U.MINT, U.plexMed(this));
        ctrl.addView(stateTx, new LinearLayout.LayoutParams(0, U.WRAP, 1f));
        toggleBtn = U.tv(this, Lang.t("pause"), 14, 0xFF090B10, U.plexMed(this));
        toggleBtn.setGravity(Gravity.CENTER);
        toggleBtn.setBackground(U.shape(this, U.MINT, 16, 0, 0));
        toggleBtn.setPadding(U.dp(this, 14), U.dp(this, 7), U.dp(this, 14), U.dp(this, 7));
        toggleBtn.setOnClickListener(v -> toggleAudio());
        ctrl.addView(toggleBtn);
        stopBtn = U.tv(this, Lang.t("stop"), 14, U.CREAM, U.plexMed(this));
        stopBtn.setGravity(Gravity.CENTER);
        stopBtn.setBackground(U.shape(this, 0x33E0857B, 16, 0x88E0857B, 1));
        stopBtn.setPadding(U.dp(this, 14), U.dp(this, 7), U.dp(this, 14), U.dp(this, 7));
        stopBtn.setOnClickListener(v -> stopAudio());
        LinearLayout.LayoutParams sp = U.lpm(this, U.WRAP, U.WRAP, 8, 0, 0, 0);
        ctrl.addView(stopBtn, sp);
        ctrl.setVisibility(View.GONE);
        col.addView(ctrl, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 6));

        TextView note = U.tv(this, Lang.t("adhkar_listen_note"),
            12, U.GRAY, U.plex(this));
        note.setLineSpacing(0, 1.2f);
        note.setPadding(U.dp(this, 6), 0, U.dp(this, 6), U.dp(this, 8));
        col.addView(note, U.lp(U.MATCH, U.WRAP));

        for (int i = 0; i < cat.items.size(); i++) {
            Adhkar.Item it = cat.items.get(i);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(U.shape(this, U.CARD, 16, U.WHITE_LINE, 1));
            card.setPadding(U.dp(this, 16), U.dp(this, 14), U.dp(this, 16), U.dp(this, 14));

            TextView t = U.tv(this, it.text, 21, U.CREAM, U.amiri(this));
            t.setLineSpacing(0, 1.45f);
            t.setTextDirection(TextView.TEXT_DIRECTION_RTL);
            card.addView(t, U.lp(U.MATCH, U.WRAP));

            if (it.repeat > 1 || it.source.length() > 0) {
                LinearLayout foot = new LinearLayout(this);
                foot.setOrientation(LinearLayout.HORIZONTAL);
                foot.setGravity(Gravity.CENTER_VERTICAL);
                if (it.repeat > 1) {
                    TextView rep = U.tv(this, Lang.t("adhkar_repeat") + " " + Lang.num(it.repeat), 12, U.MINT, U.plexMed(this));
                    rep.setBackground(U.shape(this, 0x1F6DE1C4, 12, 0x556DE1C4, 1));
                    rep.setPadding(U.dp(this, 10), U.dp(this, 3), U.dp(this, 10), U.dp(this, 3));
                    foot.addView(rep);
                }
                if (it.source.length() > 0) {
                    TextView s = U.tv(this, it.source, 11, U.GRAY, U.plex(this));
                    s.setLineSpacing(0, 1.2f);
                    LinearLayout.LayoutParams sp2 = U.lpm(this, 0, U.WRAP, 8, 0, 0, 0);
                    sp2.weight = 1f;
                    foot.addView(s, sp2);
                }
                card.addView(foot, U.lpm(this, U.MATCH, U.WRAP, 0, 10, 0, 0));
            }
            col.addView(card, U.lpm(this, U.MATCH, U.WRAP, 0, 5, 0, 5));
        }
        refreshPlayer();
    }

    private void startAudio() {
        if (!cat.hasAudio()) return;
        Intent i = new Intent(this, AdhkarAudioService.class)
            .setAction(AdhkarAudioService.ACT_PLAY).putExtra("cat", cat.id);
        try {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
        } catch (Throwable e) {
            Toast.makeText(this, Lang.t("sound_failed"), Toast.LENGTH_SHORT).show();
        }
        h.postDelayed(this::refreshPlayer, 400);
    }

    private void stopAudio() {
        try {
            startService(new Intent(this, AdhkarAudioService.class).setAction(AdhkarAudioService.ACT_STOP));
        } catch (Throwable e) { }
        h.postDelayed(this::refreshPlayer, 250);
    }

    private void toggleAudio() {
        try {
            startService(new Intent(this, AdhkarAudioService.class).setAction(AdhkarAudioService.ACT_TOGGLE));
        } catch (Throwable e) { }
        h.postDelayed(this::refreshPlayer, 250);
    }

    private void refreshPlayer() {
        if (ctrl == null) return;
        String st = AdhkarAudioService.state;
        boolean mine = cat.id.equals(AdhkarAudioService.curId) && !AdhkarAudioService.IDLE.equals(st);
        ctrl.setVisibility(mine ? View.VISIBLE : View.GONE);
        if (listenBtn != null && cat.hasAudio()) listenBtn.setText(Lang.t(mine ? "stop" : "listen"));
        if (!mine) return;
        boolean playing = AdhkarAudioService.PLAYING.equals(st) || AdhkarAudioService.BUFFERING.equals(st);
        stateTx.setText(Lang.t(AdhkarAudioService.BUFFERING.equals(st) ? "loading"
            : (playing ? "adhkar_playing" : "paused")));
        toggleBtn.setText(Lang.t(playing ? "pause" : "resume"));
    }

    @Override protected void onResume() {
        super.onResume();
        if (!listening) {
            IntentFilter f = new IntentFilter(AdhkarAudioService.EV);
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(rx, f, Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(rx, f);
            listening = true;
        }
        refreshPlayer();
    }

    @Override protected void onPause() {
        super.onPause();
        if (listening) { try { unregisterReceiver(rx); } catch (Throwable e) { } listening = false; }
    }
}
