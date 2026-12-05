package com.waaez;

import android.media.MediaPlayer;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;

/** One archive.org item: its playable/downloadable files, with the format and size spelled out. */
public class MawaizItemActivity extends BaseActivity {
    private LinearLayout box;
    private TextView status;
    private MediaPlayer mp;
    private String id, title;

    static File dir(android.content.Context c) {
        File d = new File(c.getFilesDir(), "mawaiz");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        id = getIntent() == null ? "" : getIntent().getStringExtra("id");
        title = getIntent() == null ? "" : getIntent().getStringExtra("title");
        header(col, Lang.t("mw_title"));
        if (title != null && title.length() > 0) {
            TextView t = U.tv(this, title, 18, U.CREAM, U.amiri(this));
            t.setTextDirection(View.TEXT_DIRECTION_RTL);
            col.addView(t, U.lpm(this, U.MATCH, U.WRAP, 4, 0, 4, 8));
        }
        status = U.tv(this, Lang.t("mw_loading"), 12, U.GRAY, U.plex(this));
        col.addView(status, U.lpm(this, U.MATCH, U.WRAP, 4, 0, 4, 8));
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        col.addView(box, U.lp(U.MATCH, U.WRAP));

        new Thread(() -> {
            List<Archive.Media> files = null;
            String err = null;
            try { files = Archive.files(id); } catch (Throwable e) { err = e.getClass().getSimpleName(); }
            final List<Archive.Media> ff = files;
            final String fe = err;
            runOnUiThread(() -> show(ff, fe));
        }).start();
    }

    private void show(List<Archive.Media> files, String err) {
        if (isFinishing()) return;
        status.setText("");
        if (files == null || files.isEmpty()) {
            status.setText(err != null ? Lang.t("mw_search_offline") : Lang.t("mw_no_files"));
            return;
        }
        final int pref = Store.i(this, "mw_q", 1);
        java.util.Collections.sort(files, (x, y) -> band(x, pref) - band(y, pref));
        TextView note = U.tv(this, Lang.t("mw_q_note"), 11, U.GRAY, U.plex(this));
        note.setLineSpacing(0, 1.2f);
        box.addView(note, U.lpm(this, U.MATCH, U.WRAP, 4, 0, 4, 8));
        for (final Archive.Media m : files) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setBackground(U.shape(this, U.CARD, 14, U.WHITE_LINE, 1));
            r.setPadding(U.dp(this, 12), U.dp(this, 9), U.dp(this, 12), U.dp(this, 9));

            TextView lab = U.tv(this, m.label, 13, U.CREAM, U.plex(this));
            r.addView(lab, new LinearLayout.LayoutParams(0, U.WRAP, 1f));

            TextView play = small(Lang.t("listen"));
            play.setOnClickListener(v -> toggle(m));
            r.addView(play, U.lpm(this, U.WRAP, U.WRAP, 6, 0, 0, 0));

            TextView dl = small(Lang.t("mw_download"));
            dl.setOnClickListener(v -> download(m, dl));
            r.addView(dl, U.lpm(this, U.WRAP, U.WRAP, 6, 0, 0, 0));

            box.addView(r, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 6));
        }
    }

    /** Distance from the size band the user picked in settings: 0 high, 1 medium, 2 low. */
    private static int band(Archive.Media m, int pref) {
        int b = m.bytes >= 80L * 1024L * 1024L ? 2 : (m.bytes >= 15L * 1024L * 1024L ? 1 : 0);
        int target = pref == 0 ? 2 : (pref == 2 ? 0 : 1);
        return Math.abs(b - target);
    }

    private TextView small(String s) {
        TextView t = U.tv(this, s, 12, 0xFF090B10, U.plexMed(this));
        t.setGravity(Gravity.CENTER);
        t.setPadding(U.dp(this, 12), U.dp(this, 6), U.dp(this, 12), U.dp(this, 6));
        t.setBackground(U.shape(this, U.MINT, 14, 0, 0));
        return t;
    }

    private void toggle(Archive.Media m) {
        stop();
        try {
            File local = new File(dir(this), m.name);
            mp = new MediaPlayer();
            if (local.exists()) mp.setDataSource(local.getAbsolutePath());
            else mp.setDataSource(m.url());
            mp.setOnPreparedListener(MediaPlayer::start);
            mp.setOnCompletionListener(x -> stop());
            mp.prepareAsync();
            status.setText(Lang.t("mw_playing"));
        } catch (Throwable e) {
            status.setText(Lang.t("mw_play_failed"));
        }
    }

    private void stop() {
        try { if (mp != null) { mp.release(); } } catch (Throwable e) { }
        mp = null;
    }

    private void download(final Archive.Media m, final TextView btn) {
        final File out = new File(dir(this), m.name);
        if (out.exists()) {
            btn.setText(Lang.t("mw_saved"));
            return;
        }
        btn.setText("…");
        new Thread(() -> {
            boolean ok = false;
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(m.url()).openConnection();
                c.setConnectTimeout(15000);
                c.setReadTimeout(30000);
                c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) Waaez");
                InputStream in = c.getInputStream();
                long total = m.bytes > 0 ? m.bytes : c.getContentLength();
                FileOutputStream fo = new FileOutputStream(out);
                byte[] buf = new byte[16384];
                long done = 0;
                int r;
                int last = -1;
                while ((r = in.read(buf)) > 0) {
                    fo.write(buf, 0, r);
                    done += r;
                    if (total > 0) {
                        final int pct = (int) (done * 100 / total);
                        if (pct != last && pct % 5 == 0) {
                            last = pct;
                            runOnUiThread(() -> btn.setText(Lang.num(pct) + "%"));
                        }
                    }
                }
                fo.close();
                in.close();
                ok = true;
            } catch (Throwable e) {
                out.delete();
            }
            final boolean fok = ok;
            runOnUiThread(() -> btn.setText(fok ? Lang.t("mw_saved") : Lang.t("mw_failed_short")));
        }).start();
    }

    @Override protected void onPause() { super.onPause(); stop(); }
}
