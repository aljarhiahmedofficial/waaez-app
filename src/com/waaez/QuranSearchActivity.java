package com.waaez;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** تحميل القرآن الكريم: type a reciter's name, get full-mushaf sets from more than one source. */
public class QuranSearchActivity extends BaseActivity {
    private EditText box;
    private LinearLayout list;
    private TextView status;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("qdl_title"));

        TextView note = U.tv(this, Lang.t("qdl_note"), 13, U.GRAY, U.plex(this));
        note.setLineSpacing(0, 1.35f);
        col.addView(note, U.lpm(this, U.MATCH, U.WRAP, 4, 2, 4, 12));

        box = new EditText(this);
        box.setHint(Lang.t("qdl_hint"));
        box.setTextSize(15);
        box.setTextColor(U.CREAM);
        box.setHintTextColor(U.GRAY);
        box.setSingleLine(true);
        box.setBackground(U.shape(this, U.CARD, 16, U.WHITE_LINE, 1));
        box.setPadding(U.dp(this, 14), U.dp(this, 12), U.dp(this, 14), U.dp(this, 12));
        col.addView(box, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 10));

        TextView go = U.tv(this, Lang.t("qdl_search"), 16, 0xFF090B10, U.plexMed(this));
        go.setGravity(Gravity.CENTER);
        go.setPadding(0, U.dp(this, 14), 0, U.dp(this, 14));
        go.setBackground(U.shape(this, U.MINT, 16, 0, 0));
        go.setOnClickListener(v -> search());
        col.addView(go, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 12));

        LinearLayout lib = U.row(this, Lang.t("qdl_library"), null);
        lib.setOnClickListener(v -> startActivity(new Intent(this, QuranLibraryActivity.class)));
        col.addView(lib);

        status = U.tv(this, "", 13, U.GRAY, U.plex(this));
        col.addView(status, U.lpm(this, U.MATCH, U.WRAP, 4, 10, 4, 6));

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        col.addView(list);
    }

    private void search() {
        final String q = box.getText().toString().trim();
        if (q.length() == 0) return;
        status.setText(Lang.t("qdl_searching"));
        list.removeAllViews();
        new Thread(() -> {
            List<QuranSources.Set> out = new ArrayList<>();
            boolean failed = false;
            try { out.addAll(QuranSources.searchMp3quran(q, 20)); } catch (Throwable e) { failed = true; }
            try { out.addAll(QuranSources.searchArchive(q, 10)); } catch (Throwable e) { }
            final List<QuranSources.Set> res = out;
            final boolean f = failed;
            runOnUiThread(() -> fill(res, f));
        }).start();
    }

    private void fill(List<QuranSources.Set> res, boolean failed) {
        if (isFinishing() || status == null) return;
        if (res.isEmpty()) status.setText(Lang.t(failed ? "qdl_failed" : "qdl_none"));
        else status.setText(Lang.num(res.size()) + " " + Lang.t("qdl_results"));
        for (QuranSources.Set s : res) list.addView(row(s), U.lpm(this, U.MATCH, U.WRAP, 0, 5, 0, 5));
    }

    private View row(final QuranSources.Set s) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setBackground(U.shape(this, U.CARD, 16, U.WHITE_LINE, 1));
        int p = U.dp(this, 14);
        r.setPadding(p, p, p, p);
        r.addView(U.tv(this, s.reciter, 16, U.CREAM, U.plexMed(this)));
        String meta = QuranSources.sourceName(s.source);
        if (s.surahCount > 0) meta = meta + " · " + Lang.num(s.surahCount) + " " + Lang.t("qdl_surahs");
        if (s.title.length() > 0) meta = meta + " · " + s.title;
        TextView m = U.tv(this, meta, 12, U.GRAY, U.plex(this));
        m.setPadding(0, U.dp(this, 6), 0, 0);
        r.addView(m);
        r.setOnClickListener(v -> {
            Intent i = new Intent(this, QuranSetActivity.class);
            i.putExtra("source", s.source).putExtra("id", s.id).putExtra("reciter", s.reciter)
                .putExtra("title", s.title).putExtra("server", s.server).putExtra("count", s.surahCount);
            startActivity(i);
        });
        return r;
    }
}
