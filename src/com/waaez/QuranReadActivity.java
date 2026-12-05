package com.waaez;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** One surah, page by page. Page = a group of verses, so a verse is never split. */
public class QuranReadActivity extends BaseActivity {
    private static final int PER_PAGE = 10;

    private String key;
    private int si, page;
    private LinearLayout col;
    private List<Quran.Surah> list;
    private Quran.Surah surah;
    private Typeface face;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        android.content.Intent in = getIntent();
        key = in == null ? "hafs" : in.getStringExtra("key");
        if (key == null) key = "hafs";
        si = in == null ? 0 : in.getIntExtra("surah", 0);
        page = in == null ? 0 : in.getIntExtra("page", 0);
        list = Quran.load(this, key);
        if (si < 0 || si >= list.size()) { finish(); return; }
        surah = list.get(si);
        face = Quran.face(this, key);
        if (page < 0) page = 0;
        if (page >= pages()) page = pages() - 1;
        col = page(true);
        render();
    }

    private int pages() { return Math.max(1, (surah.count() + PER_PAGE - 1) / PER_PAGE); }

    private void render() {
        col.removeAllViews();
        header(col, Lang.ar() ? surah.name : surah.en);

        TextView sub = U.tv(this, Quran.name(key) + " · " + Lang.t("quran_surah") + " " + Lang.num(surah.n),
            12, U.GRAY, U.plex(this));
        col.addView(sub, U.lpm(this, U.MATCH, U.WRAP, 4, 0, 4, 8));

        if (page == 0 && surah.basmala && !surah.basmalaVerse) {
            String b = Quran.basmala(this, key);
            if (b.length() > 0) {
                TextView bt = U.tv(this, b, 23, U.GOLD, face);
                bt.setTextDirection(View.TEXT_DIRECTION_RTL);
                bt.setGravity(Gravity.CENTER);
                col.addView(bt, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 10));
            }
        }

        int from = page * PER_PAGE, to = Math.min(surah.count(), from + PER_PAGE);
        for (int i = from; i < to; i++) col.addView(verse(i), U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 8));
        col.addView(pager(), U.lpm(this, U.MATCH, U.WRAP, 0, 8, 0, 0));

        Store.put(this, "quran_last", key + "|" + si + "|" + page);
        android.view.ViewParent p = col.getParent();
        if (p instanceof ScrollView) ((ScrollView) p).scrollTo(0, 0);
    }

    private View verse(int i) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(U.shape(this, U.CARD, 16, U.WHITE_LINE, 1));
        c.setPadding(U.dp(this, 14), U.dp(this, 10), U.dp(this, 14), U.dp(this, 12));

        TextView t = U.tv(this, surah.v[i], 23, U.CREAM, face);
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        t.setGravity(Gravity.START);
        t.setLineSpacing(U.dp(this, 6), 1.45f);
        c.addView(t, U.lp(U.MATCH, U.WRAP));

        TextView n = U.tv(this, Lang.num(i + 1), 12, U.GOLD, U.plexMed(this));
        n.setGravity(Gravity.CENTER);
        n.setBackground(U.shape(this, 0x00000000, 14, U.HAIR, 1));
        n.setPadding(U.dp(this, 8), U.dp(this, 2), U.dp(this, 8), U.dp(this, 2));
        c.addView(n, U.lpm(this, U.WRAP, U.WRAP, 0, 8, 0, 0));
        return c;
    }

    private View pager() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);

        TextView prev = pill(Lang.t("quran_prev"), page > 0);
        TextView next = pill(Lang.t("quran_next"), page < pages() - 1);
        TextView mid = U.tv(this, Lang.t("quran_page") + " " + Lang.num(page + 1) + " / " + Lang.num(pages()),
            13, U.CREAM, U.plexMed(this));
        mid.setGravity(Gravity.CENTER);

        prev.setOnClickListener(v -> { if (page > 0) { page--; render(); } });
        next.setOnClickListener(v -> { if (page < pages() - 1) { page++; render(); } });

        r.addView(prev);
        r.addView(mid, new LinearLayout.LayoutParams(0, U.WRAP, 1f));
        r.addView(next);
        return r;
    }

    private TextView pill(String s, boolean on) {
        TextView t = U.tv(this, s, 14, on ? 0xFF090B10 : 0xFF6B7280, U.plexMed(this));
        t.setGravity(Gravity.CENTER);
        t.setPadding(U.dp(this, 18), U.dp(this, 9), U.dp(this, 18), U.dp(this, 9));
        t.setBackground(on ? U.shape(this, U.GOLD, 18, 0, 0) : U.shape(this, 0x22FFFFFF, 18, 0x33FFFFFF, 1));
        return t;
    }
}
