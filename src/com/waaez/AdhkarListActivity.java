package com.waaez;

import android.content.Intent;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.List;

/** One adhkar category: read the text, or listen to the recording of this set. */
public class AdhkarListActivity extends BaseActivity {
    private MediaPlayer mp;
    private TextView listenBtn;
    private boolean preparing;
    private Adhkar.Cat cat;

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
            listenBtn.setOnClickListener(v -> toggleAudio());
        } else {
            listenBtn.setVisibility(android.view.View.GONE);
        }
        bar.addView(listenBtn);
        col.addView(bar, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 6));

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
                    LinearLayout.LayoutParams sp = U.lpm(this, 0, U.WRAP, 8, 0, 0, 0);
                    sp.weight = 1f;
                    foot.addView(s, sp);
                }
                card.addView(foot, U.lpm(this, U.MATCH, U.WRAP, 0, 10, 0, 0));
            }
            col.addView(card, U.lpm(this, U.MATCH, U.WRAP, 0, 5, 0, 5));
        }
    }

    private void toggleAudio() {
        if (mp != null) { stop(); return; }
        if (!cat.hasAudio()) return;
        try {
            mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
            File f = AdhkarAudio.file(this, cat.id);
            if (f.exists() && f.length() > 50000) {
                mp.setDataSource(f.getAbsolutePath());
            } else {
                mp.setDataSource(cat.audio);
                preparing = true;
                listenBtn.setText(Lang.t("loading"));
            }
            mp.setOnPreparedListener(p -> {
                preparing = false;
                if (mp != null) mp.start();
                if (listenBtn != null) listenBtn.setText(Lang.t("stop"));
            });
            mp.setOnCompletionListener(p -> stop());
            mp.setOnErrorListener((p, w, e) -> {
                stop();
                Toast.makeText(this, Lang.t("sound_failed"), Toast.LENGTH_SHORT).show();
                return true;
            });
            mp.prepareAsync();
            if (!preparing) listenBtn.setText(Lang.t("stop"));
        } catch (Throwable e) {
            stop();
            Toast.makeText(this, Lang.t("sound_failed"), Toast.LENGTH_SHORT).show();
        }
    }

    private void stop() {
        preparing = false;
        try { if (mp != null) mp.release(); } catch (Throwable e) { }
        mp = null;
        if (listenBtn != null) listenBtn.setText(Lang.t("listen"));
    }

    @Override protected void onPause() { super.onPause(); stop(); }
    @Override protected void onDestroy() { stop(); super.onDestroy(); }
}
