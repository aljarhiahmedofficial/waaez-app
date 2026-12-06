package com.waaez;

import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What is already downloaded: play it, delete it, and the section's own settings. */
public class QuranLibraryActivity extends BaseActivity {
    private LinearLayout list;
    private TextView used;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("qdl_library"));

        used = U.tv(this, "", 13, U.GRAY, U.plex(this));
        col.addView(used, U.lpm(this, U.MATCH, U.WRAP, 4, 2, 4, 10));

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        col.addView(list);

        TextView sec = U.tv(this, Lang.t("qdl_settings"), 15, U.GOLD, U.plexMed(this));
        sec.setPadding(U.dp(this, 6), U.dp(this, 18), 0, U.dp(this, 4));
        col.addView(sec);

        Switch wifi = new Switch(this);
        wifi.setChecked(Store.b(this, "q_wifi", true));
        wifi.setOnCheckedChangeListener((v, c) -> Store.put(this, "q_wifi", c));
        col.addView(U.row(this, Lang.t("qdl_wifi"), wifi));

        Switch retry = new Switch(this);
        retry.setChecked(Store.b(this, "q_retry", true));
        retry.setOnCheckedChangeListener((v, c) -> Store.put(this, "q_retry", c));
        col.addView(U.row(this, Lang.t("qdl_retry"), retry));

        LinearLayout del = U.row(this, Lang.t("qdl_delete_all"), null);
        del.setOnClickListener(v -> { deleteAll(); refresh(); });
        col.addView(del);
    }

    private void deleteAll() {
        for (QuranDl.E e : QuranDl.all(this)) QuranDl.deleteSet(this, e.setKey);
    }

    @Override protected void onResume() { super.onResume(); refresh(); }

    private void refresh() {
        if (list == null) return;
        list.removeAllViews();
        List<QuranDl.E> done = QuranDl.done(this);
        used.setText(Lang.t("qdl_used") + " " + QuranDl.size(QuranDl.used(this)) + " · " + Lang.num(done.size()) + " " + Lang.t("qdl_files"));
        if (done.isEmpty()) {
            TextView empty = U.tv(this, Lang.t("qdl_empty"), 14, U.GRAY, U.plex(this));
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, U.dp(this, 24), 0, U.dp(this, 24));
            list.addView(empty);
            return;
        }
        Map<String, List<QuranDl.E>> bySet = new LinkedHashMap<>();
        for (QuranDl.E e : done) {
            List<QuranDl.E> l = bySet.get(e.setKey);
            if (l == null) { l = new ArrayList<>(); bySet.put(e.setKey, l); }
            l.add(e);
        }
        for (Map.Entry<String, List<QuranDl.E>> en : bySet.entrySet()) {
            final String key = en.getKey();
            final List<QuranDl.E> files = en.getValue();
            long size = 0;
            for (QuranDl.E e : files) size += new java.io.File(e.path).length();
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setBackground(U.shape(this, U.CARD, 16, U.WHITE_LINE, 1));
            int p = U.dp(this, 14);
            r.setPadding(p, p, p, p);
            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.addView(U.tv(this, files.get(0).reciter, 16, U.CREAM, U.plexMed(this)));
            TextView s2 = U.tv(this, Lang.num(files.size()) + " " + Lang.t("qdl_surahs") + " · " + QuranDl.size(size), 12, U.GRAY, U.plex(this));
            s2.setPadding(0, U.dp(this, 4), 0, 0);
            texts.addView(s2);
            r.addView(texts, new LinearLayout.LayoutParams(0, U.WRAP, 1f));
            TextView play = U.tv(this, Lang.t("play"), 13, U.MINT, U.plexMed(this));
            play.setPadding(U.dp(this, 10), U.dp(this, 6), U.dp(this, 10), U.dp(this, 6));
            play.setOnClickListener(v -> QuranPlayService.play(this, files.get(0)));
            r.addView(play);
            TextView del = U.tv(this, Lang.t("delete"), 13, 0xFFE0857B, U.plexMed(this));
            del.setPadding(U.dp(this, 10), U.dp(this, 6), U.dp(this, 10), U.dp(this, 6));
            del.setOnClickListener(v -> { QuranDl.deleteSet(this, key); refresh(); });
            r.addView(del);
            list.addView(r, U.lpm(this, U.MATCH, U.WRAP, 0, 5, 0, 5));
        }
    }
}
