package com.waaez;

import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.util.List;

/** قصص الصحابة: search at the top, the stored stories, and online recordings to listen to or download. */
public class StoriesActivity extends BaseActivity {
    private LinearLayout list;
    private EditText q;
    private TextView head;
    private MediaPlayer mp;
    private final Handler h = new Handler(Looper.getMainLooper());
    private String playingId = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("st_title"));

        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        tools.setGravity(Gravity.CENTER_VERTICAL);
        head = U.tv(this, Lang.t("st_bundled"), 15, U.GRAY, U.plex(this));
        tools.addView(head, new LinearLayout.LayoutParams(0, U.WRAP, 1f));
        TextView gear = U.tv(this, "\u2699", 20, U.GOLD, U.plex(this));
        gear.setGravity(Gravity.CENTER);
        gear.setBackground(U.shape(this, 0x00000000, 22, 0x66D4AF67, 1));
        gear.setPadding(U.dp(this, 14), U.dp(this, 8), U.dp(this, 14), U.dp(this, 8));
        gear.setOnClickListener(v -> startActivity(new Intent(this, StoriesSettingsActivity.class)));
        tools.addView(gear);
        col.addView(tools, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 8));

        LinearLayout srow = new LinearLayout(this);
        srow.setOrientation(LinearLayout.HORIZONTAL);
        srow.setGravity(Gravity.CENTER_VERTICAL);
        q = new EditText(this);
        q.setHint(Lang.t("st_search_hint"));
        q.setHintTextColor(0xFF7A756B);
        q.setTextColor(U.CREAM);
        q.setSingleLine(true);
        q.setInputType(InputType.TYPE_CLASS_TEXT);
        q.setTextSize(15);
        q.setBackground(U.shape(this, U.CARD, 18, 0x33D4AF67, 1));
        q.setPadding(U.dp(this, 14), U.dp(this, 10), U.dp(this, 14), U.dp(this, 10));
        srow.addView(q, new LinearLayout.LayoutParams(0, U.WRAP, 1f));
        TextView go = U.tv(this, Lang.t("mw_search"), 15, 0xFF090B10, U.plexBold(this));
        go.setGravity(Gravity.CENTER);
        go.setBackground(U.shape(this, U.GOLD, 18, 0, 0));
        go.setPadding(U.dp(this, 14), U.dp(this, 12), U.dp(this, 14), U.dp(this, 12));
        go.setOnClickListener(v -> runSearch());
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(U.WRAP, U.WRAP);
        glp.leftMargin = U.dp(this, 8);
        srow.addView(go, glp);
        col.addView(srow, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 10));

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        col.addView(list, U.lp(U.MATCH, U.WRAP));

        showLocal("");
        if (Stories.mode(this) != 2) h.postDelayed(() -> online(""), 300);
    }

    private void showLocal(String term) {
        List<Stories.S> hits = Stories.search(this, term);
        if (hits.isEmpty()) {
            TextView t = U.tv(this, Lang.t("st_no_results"), 15, U.GRAY, U.plex(this));
            t.setGravity(Gravity.CENTER);
            list.addView(t, U.lpm(this, U.MATCH, U.WRAP, 0, 10, 0, 10));
            return;
        }
        for (final Stories.S s : hits) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.VERTICAL);
            r.setBackground(U.shape(this, U.CARD, 18, 0x33D4AF67, 1));
            r.setPadding(U.dp(this, 16), U.dp(this, 12), U.dp(this, 16), U.dp(this, 12));
            TextView n = U.tv(this, s.n, 19, U.CREAM, U.amiriBold(this));
            n.setMaxLines(2);
            n.setEllipsize(android.text.TextUtils.TruncateAt.END);
            r.addView(n, U.lp(U.MATCH, U.WRAP));
            TextView f = U.tv(this, s.first(), 13, 0xFFD9D2C2, U.plex(this));
            f.setMaxLines(2);
            f.setEllipsize(android.text.TextUtils.TruncateAt.END);
            r.addView(f, U.lpm(this, U.MATCH, U.WRAP, 0, 6, 0, 4));
            TextView src = U.tv(this, Lang.t("st_source") + ": " + s.s, 12, U.MINT, U.plex(this));
            r.addView(src, U.lp(U.MATCH, U.WRAP));
            r.setOnClickListener(v -> {
                Intent in = new Intent(this, StoryActivity.class);
                in.putExtra("i", Stories.all(this).indexOf(s));
                startActivity(in);
            });
            list.addView(r, U.lpm(this, U.MATCH, U.WRAP, 0, 4, 0, 4));
        }
    }

    private void runSearch() {
        String term = q.getText().toString().trim();
        list.removeAllViews();
        head.setText(Lang.t("st_bundled"));
        if (Stories.mode(this) != 2) showLocal(term);
        if (Stories.mode(this) != 1) online(term);
    }

    private void online(final String term) {
        if (!netOk()) {
            TextView t = U.tv(this, Lang.t("st_no_net"), 13, 0xFFE8C07A, U.plex(this));
            list.addView(t, U.lpm(this, U.MATCH, U.WRAP, 0, 10, 0, 4));
            return;
        }
        final TextView loading = U.tv(this, Lang.t("st_searching"), 13, U.GRAY, U.plex(this));
        loading.setTag("loading");
        list.addView(loading, U.lpm(this, U.MATCH, U.WRAP, 0, 10, 0, 4));
        new Thread(new Runnable() {
            @Override public void run() {
                final List<WebSearch.R> hits;
                try {
                    hits = WebSearch.search(term, 36);
                } catch (Throwable e) {
                    h.post(() -> { list.removeView(loading); addNote(Lang.t("st_no_net")); });
                    return;
                }
                h.post(() -> {
                    list.removeView(loading);
                    if (hits.isEmpty()) { addNote(Lang.t("st_no_results")); return; }
                    addNote(Lang.t("st_multi") + " \u00b7 " + Lang.num(hits.size()));
                    for (WebSearch.R hit : hits) addResult(hit);
                });
            }
        }).start();
    }

    private void addNote(String s) {
        TextView t = U.tv(this, s, 14, U.MINT, U.plexMed(this));
        t.setPadding(0, U.dp(this, 12), 0, U.dp(this, 4));
        list.addView(t, U.lp(U.MATCH, U.WRAP));
    }

    private void addResult(final WebSearch.R hit) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(U.shape(this, U.CARD, 16, 0x22D4AF67, 1));
        card.setPadding(U.dp(this, 14), U.dp(this, 10), U.dp(this, 10), U.dp(this, 10));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView n = U.tv(this, hit.title, 16, U.CREAM, U.plex(this));
        n.setMaxLines(2);
        n.setEllipsize(android.text.TextUtils.TruncateAt.END);
        top.addView(n, new LinearLayout.LayoutParams(0, U.WRAP, 1f));
        if (hit.audio) {
            TextView play = U.tv(this, "\u25B6", 18, U.GOLD, U.plex(this));
            play.setGravity(Gravity.CENTER);
            play.setPadding(U.dp(this, 12), U.dp(this, 6), U.dp(this, 12), U.dp(this, 6));
            play.setOnClickListener(v -> playResult(hit));
            top.addView(play);
            TextView dl = U.tv(this, "\u2913", 18, U.MINT, U.plex(this));
            dl.setGravity(Gravity.CENTER);
            dl.setPadding(U.dp(this, 12), U.dp(this, 6), U.dp(this, 12), U.dp(this, 6));
            dl.setOnClickListener(v -> downloadResult(hit, dl));
            top.addView(dl);
        } else {
            TextView open = U.tv(this, "\u2197", 18, U.GOLD, U.plex(this));
            open.setGravity(Gravity.CENTER);
            open.setPadding(U.dp(this, 12), U.dp(this, 6), U.dp(this, 12), U.dp(this, 6));
            open.setOnClickListener(v -> openUrl(hit.url));
            top.addView(open);
        }
        card.addView(top, U.lp(U.MATCH, U.WRAP));

        String meta = hit.source + " \u00b7 " + hit.kind();
        if (!hit.audio && hit.len > 0) meta = meta + " \u00b7 " + Lang.num(hit.len) + " " + Lang.t("st_chars");
        TextView m = U.tv(this, meta, 12, U.MINT, U.plex(this));
        card.addView(m, U.lpm(this, U.MATCH, U.WRAP, 0, 4, 0, 0));
        if (hit.snippet.length() > 0) {
            TextView sn = U.tv(this, hit.snippet, 13, 0xFFD9D2C2, U.plex(this));
            sn.setMaxLines(2);
            sn.setEllipsize(android.text.TextUtils.TruncateAt.END);
            card.addView(sn, U.lpm(this, U.MATCH, U.WRAP, 0, 4, 0, 0));
        }
        card.setOnClickListener(v -> {
            if (hit.audio) playResult(hit); else openUrl(hit.url);
        });
        list.addView(card, U.lpm(this, U.MATCH, U.WRAP, 0, 3, 0, 3));
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)));
        } catch (Throwable e) { toast(Lang.t("st_no_net")); }
    }

    private void playResult(final WebSearch.R hit) {
        Archive.Hit a = new Archive.Hit();
        a.id = hit.id;
        a.title = hit.title;
        playOnline(a);
    }

    private void downloadResult(final WebSearch.R hit, final TextView label) {
        Archive.Hit a = new Archive.Hit();
        a.id = hit.id;
        a.title = hit.title;
        download(a, label);
    }

    private void playOnline(final Archive.Hit hit) {
        if (hit.id.equals(playingId)) { stopAudio(); return; }
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    File f = new File(AdhkarAudio.dir(StoriesActivity.this), "story_" + hit.id + ".mp3");
                    final String url;
                    if (f.exists() && f.length() > 50000) url = f.getAbsolutePath();
                    else {
                        List<Archive.Media> files = Archive.files(hit.id);
                        if (files.isEmpty()) { h.post(() -> toast(Lang.t("st_play_failed"))); return; }
                        Archive.Media pick = files.get(0);
                        for (Archive.Media m : files) if (m.bytes > pick.bytes) pick = m;
                        url = pick.url();
                    }
                    h.post(() -> startAudio(url, hit.id));
                } catch (Throwable e) {
                    h.post(() -> toast(Lang.t("st_play_failed")));
                }
            }
        }).start();
    }

    private void startAudio(String url, String id) {
        stopAudio();
        try {
            mp = new MediaPlayer();
            mp.setDataSource(url);
            mp.setOnPreparedListener(m -> { m.start(); toast(Lang.t("st_playing")); });
            mp.setOnErrorListener((m, w, e) -> { toast(Lang.t("st_play_failed")); stopAudio(); return true; });
            mp.setOnCompletionListener(m -> stopAudio());
            mp.prepareAsync();
            playingId = id;
        } catch (Throwable e) {
            toast(Lang.t("st_play_failed"));
        }
    }

    private void stopAudio() {
        try { if (mp != null) { mp.reset(); mp.release(); } } catch (Throwable e) { }
        mp = null;
        playingId = "";
    }

    private void download(final Archive.Hit hit, final TextView label) {
        label.setText("…");
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    List<Archive.Media> files = Archive.files(hit.id);
                    if (files.isEmpty()) { h.post(() -> { label.setText("\u2913"); toast(Lang.t("st_play_failed")); }); return; }
                    Archive.Media pick = files.get(0);
                    int q = Store.i(StoriesActivity.this, "st_q", 1);
                    if (q == 0) { for (Archive.Media m : files) if (m.bytes > pick.bytes) pick = m; }
                    else if (q == 2) { for (Archive.Media m : files) if (m.bytes < pick.bytes) pick = m; }
                    AdhkarAudio.download(StoriesActivity.this, "story_" + hit.id, pick.url(), ok ->
                        label.setText(ok ? "✓" : "\u2913"));
                } catch (Throwable e) {
                    h.post(() -> { label.setText("\u2913"); toast(Lang.t("st_play_failed")); });
                }
            }
        }).start();
    }

    private void toast(String s) {
        android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_SHORT).show();
    }

    private boolean netOk() {
        try {
            android.net.ConnectivityManager cm = (android.net.ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
            android.net.NetworkInfo n = cm == null ? null : cm.getActiveNetworkInfo();
            return n != null && n.isConnected();
        } catch (Throwable e) { return true; }
    }

    @Override protected void onPause() { super.onPause(); stopAudio(); }
}
