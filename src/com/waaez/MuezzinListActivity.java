package com.waaez;

import android.content.Intent;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** "Download more muezzin voices": listen first, then download one and choose it. */
public class MuezzinListActivity extends BaseActivity {
    private MediaPlayer mp;
    private String playing;
    private TextView playingBtn;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private String sel;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        sel = getIntent() == null ? null : getIntent().getStringExtra("sel");
        LinearLayout col = page(true);
        header(col, Lang.t("muez_list_title"));
        TextView note = U.tv(this, Lang.t("muez_more_note"), 13, U.GRAY, U.plex(this));
        note.setLineSpacing(0, 1.2f);
        note.setPadding(U.dp(this, 4), 0, U.dp(this, 4), U.dp(this, 10));
        col.addView(note, U.lp(U.MATCH, U.WRAP));
        for (final Muezzins.Remote m : Muezzins.REMOTE) col.addView(card(m), U.lpm(this, U.MATCH, U.WRAP, 0, 5, 0, 5));
    }

    private TextView chip(String label, int color, int stroke) {
        TextView t = U.tv(this, label, 14, color, U.plexMed(this));
        t.setGravity(Gravity.CENTER);
        t.setBackground(U.shape(this, stroke == 0 ? 0x00000000 : 0, 18, stroke, 1));
        t.setPadding(U.dp(this, 14), U.dp(this, 8), U.dp(this, 14), U.dp(this, 8));
        return t;
    }

    private LinearLayout card(final Muezzins.Remote m) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        boolean current = m.id.equals(sel);
        box.setBackground(U.shape(this, U.CARD, 16, current ? 0x886DE1C4 : U.WHITE_LINE, 1));
        box.setPadding(U.dp(this, 16), U.dp(this, 12), U.dp(this, 14), U.dp(this, 12));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = U.tv(this, Lang.ar() ? m.ar : m.en, 18, U.CREAM, U.amiri(this));
        name.setLineSpacing(0, 1.2f);
        top.addView(name, new LinearLayout.LayoutParams(0, U.WRAP, 1f));
        final TextView state = U.tv(this, Muezzins.isDownloaded(this, m.id) ? Lang.t("downloaded") : "",
            12, U.MINT, U.plex(this));
        top.addView(state);
        box.addView(top);

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.setGravity(Gravity.CENTER_VERTICAL);

        final TextView listen = chip(Lang.t("listen"), U.GOLD, 0x66D4AF67);
        final TextView dl = chip(Muezzins.isDownloaded(this, m.id) ? Lang.t("downloaded") : Lang.t("download"),
            U.MINT, 0x556DE1C4);
        final TextView pick = U.tv(this, Lang.t("choose"), 14, 0xFF090B10, U.plexMed(this));
        pick.setGravity(Gravity.CENTER);
        pick.setBackground(U.shape(this, U.MINT, 18, 0, 0));
        pick.setPadding(U.dp(this, 14), U.dp(this, 8), U.dp(this, 14), U.dp(this, 8));

        listen.setOnClickListener(v -> toggle(m, listen, dl));
        dl.setOnClickListener(v -> {
            if (Muezzins.isDownloaded(this, m.id)) { Toast.makeText(this, Lang.t("downloaded"), Toast.LENGTH_SHORT).show(); return; }
            download(m, dl, () -> {
                state.setText(Lang.t("downloaded"));
                Toast.makeText(this, Lang.t("downloaded"), Toast.LENGTH_SHORT).show();
            });
        });
        pick.setOnClickListener(v -> {
            if (Muezzins.isDownloaded(this, m.id)) {
                setResult(RESULT_OK, new Intent().putExtra("id", m.id));
                finish();
            } else {
                Toast.makeText(this, Lang.t("download_first"), Toast.LENGTH_SHORT).show();
                download(m, dl, () -> {
                    state.setText(Lang.t("downloaded"));
                    setResult(RESULT_OK, new Intent().putExtra("id", m.id));
                    finish();
                });
            }
        });

        btns.addView(listen);
        btns.addView(dl, U.lpm(this, U.WRAP, U.WRAP, 8, 0, 0, 0));
        btns.addView(pick, U.lpm(this, U.WRAP, U.WRAP, 8, 0, 0, 0));
        box.addView(btns, U.lpm(this, U.WRAP, U.WRAP, 0, 10, 0, 0));
        return box;
    }

    private void stop() {
        try { if (mp != null) { mp.release(); } } catch (Throwable e) { }
        mp = null;
        if (playingBtn != null) playingBtn.setText(Lang.t("listen"));
        playing = null; playingBtn = null;
    }

    private void toggle(final Muezzins.Remote m, final TextView btn, final TextView dlBtn) {
        boolean same = m.id.equals(playing);
        stop();
        if (same) return;
        try {
            mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            if (Muezzins.isDownloaded(this, m.id)) {
                mp.setDataSource(Muezzins.file(this, m.id).getAbsolutePath());
            } else {
                mp.setDataSource(m.url());
            }
            mp.setOnPreparedListener(p -> { if (mp != null) mp.start(); });
            mp.setOnCompletionListener(p -> stop());
            mp.setOnErrorListener((p, w, e) -> {
                stop();
                if (Muezzins.isDownloaded(MuezzinListActivity.this, m.id)) {
                    Toast.makeText(MuezzinListActivity.this, Lang.t("sound_failed"), Toast.LENGTH_SHORT).show();
                } else {
                    // streaming blocked or offline: download it, then play from the file
                    Toast.makeText(MuezzinListActivity.this, Lang.t("stream_fallback"), Toast.LENGTH_SHORT).show();
                    download(m, dlBtn, new Runnable() { @Override public void run() {
                        toggle(m, btn, dlBtn);
                    }});
                }
                return true;
            });
            mp.prepareAsync();
            playing = m.id; playingBtn = btn;
            btn.setText(Lang.t("loading"));
        } catch (Throwable e) {
            stop();
            Toast.makeText(this, Lang.t("sound_failed"), Toast.LENGTH_SHORT).show();
        }
    }

    private void download(final Muezzins.Remote m, final TextView label, final Runnable after) {
        if (Muezzins.isDownloaded(this, m.id)) { if (after != null) after.run(); return; }
        label.setText(Lang.t("downloading"));
        new Thread(new Runnable() {
            @Override public void run() {
                HttpURLConnection cn = null;
                InputStream in = null;
                FileOutputStream out = null;
                File tmp = new File(Muezzins.dir(MuezzinListActivity.this), m.id + ".part");
                boolean ok = false;
                try {
                    cn = (HttpURLConnection) new URL(m.url()).openConnection();
                    cn.setConnectTimeout(20000);
                    cn.setReadTimeout(40000);
                    cn.setInstanceFollowRedirects(true);
                    cn.connect();
                    int code = cn.getResponseCode();
                    if (code / 100 != 2) throw new java.io.IOException("http " + code);
                    long total = cn.getContentLength();
                    in = cn.getInputStream();
                    out = new FileOutputStream(tmp);
                    byte[] buf = new byte[16384];
                    long got = 0;
                    int r;
                    while ((r = in.read(buf)) > 0) {
                        out.write(buf, 0, r);
                        got += r;
                        if (total > 0) {
                            final int pct = (int) (got * 100 / total);
                            ui.post(new Runnable() { @Override public void run() {
                                label.setText(Lang.num(pct) + "%");
                            }});
                        }
                    }
                    out.close();
                    out = null;
                    if (tmp.length() < 100000) throw new java.io.IOException("short file");
                    ok = tmp.renameTo(Muezzins.file(MuezzinListActivity.this, m.id));
                } catch (Throwable e) {
                    ok = false;
                } finally {
                    try { if (in != null) in.close(); } catch (Throwable e) { }
                    try { if (out != null) out.close(); } catch (Throwable e) { }
                    try { if (cn != null) cn.disconnect(); } catch (Throwable e) { }
                    if (!ok) tmp.delete();
                }
                final boolean done = ok;
                ui.post(new Runnable() { @Override public void run() {
                    label.setText(done ? Lang.t("downloaded") : Lang.t("download"));
                    if (done) {
                        if (after != null) after.run();
                    } else {
                        Toast.makeText(MuezzinListActivity.this, Lang.t("download_failed"), Toast.LENGTH_LONG).show();
                    }
                }});
            }
        }).start();
    }

    @Override protected void onDestroy() { stop(); super.onDestroy(); }
    @Override protected void onPause() { super.onPause(); stop(); }
}
