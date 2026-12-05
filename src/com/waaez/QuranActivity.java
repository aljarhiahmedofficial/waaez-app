package com.waaez;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** Quran section: choose a narration, then a surah. Text only, works offline. */
public class QuranActivity extends BaseActivity {
    private String key;
    private LinearLayout col;
    private TextView loading;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        key = Quran.key(this);
        col = page(true);
        header(col, Lang.t("quran_title"));

        TextView note = U.tv(this, Lang.t("quran_note"), 12, U.GRAY, U.plex(this));
        note.setLineSpacing(0, 1.25f);
        col.addView(note, U.lpm(this, U.MATCH, U.WRAP, 4, 0, 4, 10));

        col.addView(U.tv(this, Lang.t("quran_riwaya"), 13, U.GOLD, U.plexMed(this)),
            U.lpm(this, U.MATCH, U.WRAP, 2, 0, 2, 6));

        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        for (final String k : Quran.KEYS) {
            boolean on = k.equals(key);
            TextView chip = U.tv(this, Quran.name(k), 14, on ? 0xFF090B10 : U.CREAM, U.plexMed(this));
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(U.dp(this, 14), U.dp(this, 8), U.dp(this, 14), U.dp(this, 8));
            chip.setBackground(on ? U.shape(this, U.GOLD, 18, 0, 0) : U.shape(this, U.CARD, 18, U.HAIR, 1));
            chip.setOnClickListener(v -> {
                Store.put(this, "quran_riwaya", k);
                recreate();
            });
            chips.addView(chip, U.lpm(this, U.WRAP, U.WRAP, 4, 0, 4, 0));
        }
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(chips);
        col.addView(hs, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 10));

        loading = U.tv(this, Lang.t("quran_loading"), 14, U.GRAY, U.plex(this));
        col.addView(loading, U.lpm(this, U.MATCH, U.WRAP, 4, 10, 4, 10));

        new Thread(() -> {
            final List<Quran.Surah> list = Quran.load(this, key);
            runOnUiThread(() -> fill(list));
        }).start();
    }

    private void fill(List<Quran.Surah> list) {
        if (isFinishing()) return;
        if (loading != null) loading.setVisibility(View.GONE);
        if (list.isEmpty()) {
            col.addView(U.tv(this, Lang.t("quran_failed"), 14, U.GRAY, U.plex(this)), U.lpm(this, U.MATCH, U.WRAP, 4, 8, 4, 8));
            return;
        }
        String[] p = Store.s(this, "quran_last", "").split("\\|");
        if (p.length == 3 && p[0].equals(key)) {
            int si = toInt(p[1]), pg = toInt(p[2]);
            if (si >= 0 && si < list.size()) {
                TextView rs = U.tv(this, Lang.t("quran_resume") + " · " + list.get(si).name + " · "
                    + Lang.t("quran_page") + " " + Lang.num(pg + 1), 13, 0xFF090B10, U.plexMed(this));
                rs.setGravity(Gravity.CENTER);
                rs.setPadding(U.dp(this, 14), U.dp(this, 10), U.dp(this, 14), U.dp(this, 10));
                rs.setBackground(U.shape(this, U.MINT, 18, 0, 0));
                final int fsi = si, fpg = pg;
                rs.setOnClickListener(v -> open(fsi, fpg));
                col.addView(rs, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 10));
            }
        }
        for (int i = 0; i < list.size(); i++) {
            col.addView(row(list.get(i), i), U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 6));
        }
    }

    private View row(Quran.Surah s, final int idx) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setBackground(U.shape(this, U.CARD, 16, U.WHITE_LINE, 1));
        r.setPadding(U.dp(this, 12), U.dp(this, 10), U.dp(this, 12), U.dp(this, 10));

        TextView num = U.tv(this, Lang.num(s.n), 13, U.GOLD, U.plexMed(this));
        num.setGravity(Gravity.CENTER);
        num.setBackground(U.shape(this, 0x00000000, 16, U.HAIR, 1));
        num.setPadding(U.dp(this, 8), U.dp(this, 4), U.dp(this, 8), U.dp(this, 4));
        r.addView(num, U.lpm(this, U.WRAP, U.WRAP, 0, 0, 12, 0));

        TextView name = U.tv(this, Lang.ar() ? s.name : s.en, 22, U.CREAM, U.amiri(this));
        name.setTextDirection(View.TEXT_DIRECTION_RTL);
        r.addView(name, new LinearLayout.LayoutParams(0, U.WRAP, 1f));

        TextView cnt = U.tv(this, Lang.num(s.count()) + " " + Lang.t("quran_ayat"), 11, U.GRAY, U.plex(this));
        r.addView(cnt, U.lpm(this, U.WRAP, U.WRAP, 8, 0, 0, 0));

        r.setOnClickListener(v -> open(idx, 0));
        return r;
    }

    private void open(int si, int page) {
        startActivity(new Intent(this, QuranReadActivity.class)
            .putExtra("key", key).putExtra("surah", si).putExtra("page", page));
    }

    private static int toInt(String s) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return -1; }
    }
}
