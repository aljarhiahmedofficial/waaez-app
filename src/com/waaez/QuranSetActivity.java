package com.waaez;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** One reciter's set: the size of every file, a whole-mushaf button, and per-file download or play. */
public class QuranSetActivity extends BaseActivity {
    private final QuranSources.Set set = new QuranSources.Set();
    private final List<QuranSources.Item> items = new ArrayList<>();
    private LinearLayout list;
    private TextView meta;
    private TextView total;
    private long bytes = -1;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intent in = getIntent();
        set.source = in.getStringExtra("source");
        set.id = in.getStringExtra("id");
        set.reciter = in.getStringExtra("reciter");
        set.title = in.getStringExtra("title");
        set.server = in.getStringExtra("server");
        set.surahCount = in.getIntExtra("count", 0);

        LinearLayout col = page(true);
        header(col, set.reciter == null ? "" : set.reciter);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(U.shape(this, U.CARD, 16, U.WHITE_LINE, 1));
        int p = U.dp(this, 14);
        card.setPadding(p, p, p, p);
        meta = U.tv(this, Lang.t("qdl_loading"), 13, U.GRAY, U.plex(this));
        meta.setLineSpacing(0, 1.4f);
        card.addView(meta);
        total = U.tv(this, "", 15, U.GOLD, U.plexMed(this));
        total.setPadding(0, U.dp(this, 8), 0, 0);
        card.addView(total);
        col.addView(card, U.lpm(this, U.MATCH, U.WRAP, 0, 2, 0, 10));

        TextView all = U.tv(this, Lang.t("qdl_dl_all"), 16, 0xFF090B10, U.plexMed(this));
        all.setGravity(Gravity.CENTER);
        all.setPadding(0, U.dp(this, 14), 0, U.dp(this, 14));
        all.setBackground(U.shape(this, U.MINT, 16, 0, 0));
        all.setOnClickListener(v -> downloadAll());
        col.addView(all, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 8));

        LinearLayout stop = U.row(this, Lang.t("qdl_pause"), null);
        stop.setOnClickListener(v -> {
            Intent i = new Intent(this, QuranDlService.class).setAction(QuranDlService.ACT_PAUSE);
            startService(i);
        });
        col.addView(stop);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        col.addView(list, U.lpm(this, U.MATCH, U.WRAP, 0, 10, 0, 0));

        load();
    }

    private void load() {
        new Thread(() -> {
            List<QuranSources.Item> got = new ArrayList<>();
            try { got.addAll(QuranSources.items(this, set)); } catch (Throwable e) { }
            final List<QuranSources.Item> fi = got;
            runOnUiThread(() -> {
                if (isFinishing()) return;
                items.clear();
                items.addAll(fi);
                if (items.isEmpty()) { meta.setText(Lang.t("qdl_failed")); return; }
                renderMeta();
                render();
                measure();
            });
        }).start();
    }

    /** Sizes and the real bitrate are read from the files themselves, in the background. */
    private void measure() {
        new Thread(() -> {
            int br = QuranSources.bitrate(items.get(0).url);
            set.bitrate = br;
            long sum = 0;
            boolean allKnown = true;
            for (QuranSources.Item it : items) {
                if (it.size <= 0) it.size = QuranSources.size(it.url);
                if (it.size > 0) sum += it.size; else allKnown = false;
                if (it.n % 12 == 0) {
                    final long s = sum;
                    runOnUiThread(() -> { if (!isFinishing()) { bytes = s; renderMeta(); } });
                }
            }
            final long s = allKnown ? sum : -1;
            runOnUiThread(() -> {
                if (isFinishing()) return;
                bytes = s;
                renderMeta();
                render();
            });
        }).start();
    }

    private void renderMeta() {
        if (meta == null) return;
        StringBuilder sb = new StringBuilder();
        sb.append(QuranSources.sourceName(set.source));
        if (set.surahCount > 0) sb.append(" · ").append(Lang.num(set.surahCount)).append(" ").append(Lang.t("qdl_surahs"));
        if (set.bitrate > 0) sb.append(" · ").append(Lang.num(set.bitrate)).append(" kbps");
        if (set.title != null && set.title.length() > 0 && !"archive.org".equals(set.title)) {
            sb.append("\n").append(set.title);
        }
        meta.setText(sb.toString());
        if (total == null) return;
        if (bytes > 0) total.setText(Lang.t("qdl_total") + " " + QuranDl.size(bytes));
        else total.setText(Lang.t("qdl_measuring"));
    }

    private void render() {
        if (list == null) return;
        list.removeAllViews();
        List<QuranDl.E> saved = QuranDl.all(this);
        for (QuranSources.Item it : items) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(U.shape(this, U.CARD, 14, U.WHITE_LINE, 1));
            int p = U.dp(this, 12);
            card.setPadding(p, p, p, p);

            LinearLayout top = new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);

            TextView num = U.tv(this, Lang.num(it.n), 12, U.GOLD, U.plexMed(this));
            num.setPadding(0, 0, U.dp(this, 8), 0);
            top.addView(num);

            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.addView(U.tv(this, it.label, 15, U.CREAM, U.plex(this)));
            QuranDl.E e = QuranDl.find(saved, set.key(), it.n);
            String sub = it.size > 0 ? QuranDl.size(it.size) : Lang.t("qdl_size_unknown");
            if (e != null && "done".equals(e.state)) sub = QuranDl.size(new File(e.path).length()) + " · " + Lang.t("qdl_saved");
            else if (e != null && "queued".equals(e.state)) sub = Lang.t("qdl_queued");
            else if (e != null && "downloading".equals(e.state)) sub = Lang.t("qdl_downloading");
            else if (e != null && "error".equals(e.state)) sub = Lang.t("qdl_error");
            TextView s2 = U.tv(this, sub, 12, U.GRAY, U.plex(this));
            s2.setPadding(0, U.dp(this, 4), 0, 0);
            texts.addView(s2);
            top.addView(texts, new LinearLayout.LayoutParams(0, U.WRAP, 1f));

            final QuranSources.Item fit = it;
            final QuranDl.E fe = e;
            boolean done = fe != null && "done".equals(fe.state);
            TextView act = U.tv(this, done ? Lang.t("play") : Lang.t("qdl_download"), 13,
                done ? U.MINT : U.GOLD, U.plexMed(this));
            act.setPadding(U.dp(this, 10), U.dp(this, 6), U.dp(this, 10), U.dp(this, 6));
            act.setOnClickListener(v -> {
                QuranDl.E now = QuranDl.find(QuranDl.all(this), set.key(), fit.n);
                if (now != null && "done".equals(now.state)) { QuranPlayService.play(this, now); return; }
                queue(fit);
            });
            top.addView(act);
            card.addView(top);

            if (done) {
                LinearLayout more = new LinearLayout(this);
                more.setOrientation(LinearLayout.HORIZONTAL);
                more.setPadding(0, U.dp(this, 8), 0, 0);
                TextView share = U.tv(this, Lang.t("qdl_share"), 12, U.GRAY, U.plexMed(this));
                share.setPadding(U.dp(this, 9), U.dp(this, 5), U.dp(this, 9), U.dp(this, 5));
                share.setOnClickListener(v -> {
                    Intent i = Device.share(this, new File(fe.path), fe.mime);
                    if (i == null) return;
                    try { startActivity(Intent.createChooser(i, Lang.t("qdl_share_title"))); } catch (Throwable t) { }
                });
                more.addView(share);
                card.addView(more);
            }

            list.addView(card, U.lpm(this, U.MATCH, U.WRAP, 0, 4, 0, 4));
        }
    }

    private QuranDl.E entry(QuranSources.Item it) {
        QuranDl.E e = new QuranDl.E();
        e.setKey = set.key();
        e.reciter = set.reciter;
        e.title = set.title == null ? "" : set.title;
        e.label = it.label;
        e.url = it.url;
        e.n = it.n;
        e.size = it.size;
        e.state = "queued";
        e.kind = "audio";
        e.mime = "audio/mpeg";
        return e;
    }

    private void queue(QuranSources.Item it) {
        QuranDl.put(this, entry(it));
        startDownloader();
        render();
    }

    private void downloadAll() {
        if (items.isEmpty()) return;
        List<QuranDl.E> saved = QuranDl.all(this);
        int added = 0;
        for (QuranSources.Item it : items) {
            QuranDl.E old = QuranDl.find(saved, set.key(), it.n);
            if (old != null && old.done()) continue;
            QuranDl.put(this, entry(it));
            added++;
        }
        startDownloader();
        render();
        try {
            android.widget.Toast.makeText(this, Lang.num(added) + " " + Lang.t("qdl_added"), android.widget.Toast.LENGTH_SHORT).show();
        } catch (Throwable e) { }
    }

    private void startDownloader() {
        Intent i = new Intent(this, QuranDlService.class).setAction(QuranDlService.ACT_START);
        try {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
        } catch (Throwable e) { }
    }

    @Override protected void onResume() { super.onResume(); if (!items.isEmpty()) render(); }
}
