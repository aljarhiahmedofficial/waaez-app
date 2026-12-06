package com.waaez;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * تحميل القرآن الكريم: type a reciter's name, get full-mushaf sets from more than one source.
 * Each result carries the reciter, the source, the number of surahs and, once measured, the quality
 * and the size.
 */
public class QuranSearchActivity extends BaseActivity {
    private EditText box;
    private LinearLayout list;
    private TextView status;
    private ProgressBar spinner;
    private final Map<QuranSources.Set, TextView> subs = new HashMap<>();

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
        box.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        box.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) { search(); return true; }
            return false;
        });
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

        LinearLayout load = new LinearLayout(this);
        load.setOrientation(LinearLayout.HORIZONTAL);
        load.setGravity(Gravity.CENTER_VERTICAL);
        spinner = new ProgressBar(this);
        spinner.setVisibility(View.GONE);
        spinner.setIndeterminate(true);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(U.dp(this, 18), U.dp(this, 18));
        sp.setMargins(0, 0, U.dp(this, 8), 0);
        load.addView(spinner, sp);
        status = U.tv(this, "", 13, U.GRAY, U.plex(this));
        load.addView(status, new LinearLayout.LayoutParams(0, U.WRAP, 1f));
        col.addView(load, U.lpm(this, U.MATCH, U.WRAP, 4, 12, 4, 8));

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        col.addView(list);
    }

    private void search() {
        final String q = box.getText().toString().trim();
        if (q.length() == 0) return;
        hideKeyboard();
        list.removeAllViews();
        subs.clear();
        status.setText(Lang.t("qdl_loading_results"));
        spinner.setVisibility(View.VISIBLE);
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
        spinner.setVisibility(View.GONE);
        if (res.isEmpty()) {
            status.setText("");
            list.addView(emptyState(failed ? Lang.t("qdl_failed") : Lang.t("qdl_none")));
            return;
        }
        status.setText(Lang.num(res.size()) + " " + Lang.t("qdl_results"));
        for (QuranSources.Set s : res) list.addView(row(s), U.lpm(this, U.MATCH, U.WRAP, 0, 5, 0, 5));
        enrich(res);
    }

    private View emptyState(String hint) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        c.setBackground(U.shape(this, U.CARD, 18, U.WHITE_LINE, 1));
        int p = U.dp(this, 22);
        c.setPadding(p, p, p, p);
        TextView t = U.tv(this, Lang.t("qdl_no_results_title"), 15, U.CREAM, U.plexMed(this));
        t.setGravity(Gravity.CENTER);
        c.addView(t);
        TextView h = U.tv(this, hint, 12, U.GRAY, U.plex(this));
        h.setGravity(Gravity.CENTER);
        h.setLineSpacing(0, 1.35f);
        h.setPadding(0, U.dp(this, 8), 0, 0);
        c.addView(h);
        c.setLayoutParams(U.lpm(this, U.MATCH, U.WRAP, 0, 6, 0, 6));
        return c;
    }

    /** Quality and size are measured from the files themselves, a few results at a time. */
    private void enrich(final List<QuranSources.Set> res) {
        new Thread(() -> {
            int done = 0;
            for (final QuranSources.Set s : res) {
                if (done >= 10 || isFinishing()) break;
                done++;
                try {
                    if (QuranSources.MP3QURAN.equals(s.source) && s.server != null && s.server.length() > 0) {
                        String first = s.server + String.format(java.util.Locale.US, "%03d", 1) + ".mp3";
                        s.bitrate = QuranSources.bitrate(first);
                        long one = QuranSources.size(first);
                        s.size = one > 0 && s.surahCount > 0 ? one * s.surahCount : -1;
                    } else {
                        List<QuranSources.Item> its = QuranSources.items(this, s);
                        long sum = 0;
                        for (QuranSources.Item it : its) if (it.size > 0) sum += it.size;
                        s.size = sum > 0 ? sum : -1;
                        if (its.size() > 0) s.bitrate = QuranSources.bitrate(its.get(0).url);
                    }
                } catch (Throwable e) { }
                runOnUiThread(() -> {
                    TextView t = subs.get(s);
                    if (t != null && !isFinishing()) t.setText(meta(s));
                });
            }
        }).start();
    }

    private String meta(QuranSources.Set s) {
        StringBuilder sb = new StringBuilder(QuranSources.sourceName(s.source));
        if (s.surahCount > 0) sb.append(" · ").append(Lang.num(s.surahCount)).append(" ").append(Lang.t("qdl_surahs"));
        if (s.bitrate > 0) sb.append(" · ").append(Lang.num(s.bitrate)).append(" kbps");
        if (s.size > 0) sb.append(" · ").append("≈ ").append(QuranDl.size(s.size));
        if (s.title != null && s.title.length() > 0 && !"archive.org".equals(s.title)) sb.append(" · ").append(s.title);
        return sb.toString();
    }

    private View row(final QuranSources.Set s) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(U.shape(this, U.CARD, 16, U.WHITE_LINE, 1));
        int p = U.dp(this, 14);
        card.setPadding(p, p, p, p);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(U.tv(this, s.reciter, 16, U.CREAM, U.plexMed(this)));
        TextView m = U.tv(this, meta(s), 12, U.GRAY, U.plex(this));
        m.setLineSpacing(0, 1.25f);
        m.setPadding(0, U.dp(this, 5), 0, 0);
        texts.addView(m);
        subs.put(s, m);
        card.addView(texts, new LinearLayout.LayoutParams(0, U.WRAP, 1f));

        TextView arrow = U.tv(this, Lang.ar() ? "\u2039" : "\u203A", 22, U.GOLD, U.plex(this));
        arrow.setPadding(U.dp(this, 8), 0, 0, 0);
        card.addView(arrow);

        card.setOnClickListener(v -> {
            Intent i = new Intent(this, QuranSetActivity.class);
            i.putExtra("source", s.source).putExtra("id", s.id).putExtra("reciter", s.reciter)
                .putExtra("title", s.title).putExtra("server", s.server).putExtra("count", s.surahCount);
            startActivity(i);
        });
        return card;
    }

    private void hideKeyboard() {
        try {
            InputMethodManager im = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (im != null) im.hideSoftInputFromWindow(box.getWindowToken(), 0);
        } catch (Throwable e) { }
    }
}
