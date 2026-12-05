package com.waaez;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** الأحاديث النبوية: chapters first, with a search over the bundled hadiths. */
public class HadithsActivity extends BaseActivity {
    private LinearLayout list;
    private EditText q;
    private TextView head;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("hd_title"));

        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        TextView gear = U.tv(this, Lang.ar() ? "\u2699" : "\u2699", 20, U.GOLD, U.plex(this));
        gear.setGravity(Gravity.CENTER);
        gear.setBackground(U.shape(this, 0x00000000, 22, 0x66D4AF67, 1));
        gear.setPadding(U.dp(this, 14), U.dp(this, 8), U.dp(this, 14), U.dp(this, 8));
        gear.setOnClickListener(v -> startActivity(new Intent(this, HadithsSettingsActivity.class)));
        head = U.tv(this, Lang.t("hd_chapters"), 15, U.GRAY, U.plex(this));
        head.setPadding(U.dp(this, 4), 0, 0, 0);
        tools.addView(head, new LinearLayout.LayoutParams(0, U.WRAP, 1f));
        tools.addView(gear);
        col.addView(tools, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 10));

        LinearLayout srow = new LinearLayout(this);
        srow.setOrientation(LinearLayout.HORIZONTAL);
        srow.setGravity(Gravity.CENTER_VERTICAL);
        q = new EditText(this);
        q.setHint(Lang.t("hd_search_hint"));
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

        chapters();
    }

    private void chapters() {
        head.setText(Lang.num(Hadiths.chapterCount(this)) + " " + Lang.t("hd_chapters")
                + " \u00b7 " + Lang.num(Hadiths.count(this)) + " " + Lang.t("hd_hadiths"));
        list.removeAllViews();
        for (Hadiths.Book bk : Hadiths.books(this)) {
            LinearLayout bh = new LinearLayout(this);
            bh.setOrientation(LinearLayout.HORIZONTAL);
            bh.setGravity(Gravity.CENTER_VERTICAL);
            TextView bt = U.tv(this, bk.t, 22, U.GOLD, U.amiriBold(this));
            bh.addView(bt, new LinearLayout.LayoutParams(0, U.WRAP, 1f));
            int nbk = 0;
            for (Hadiths.Chapter c2 : bk.chapters) nbk += c2.items.size();
            TextView bc = U.tv(this, Lang.num(nbk), 14, U.MINT, U.plex(this));
            bh.addView(bc);
            list.addView(bh, U.lpm(this, U.MATCH, U.WRAP, 4, 14, 4, 6));
            for (Hadiths.Chapter ch : bk.chapters) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setBackground(U.shape(this, U.CARD, 18, 0x33D4AF67, 1));
            r.setPadding(U.dp(this, 16), U.dp(this, 14), U.dp(this, 16), U.dp(this, 14));
            TextView n = U.tv(this, ch.t, 21, U.CREAM, U.amiri(this));
            r.addView(n, new LinearLayout.LayoutParams(0, U.WRAP, 1f));
            TextView c = U.tv(this, Lang.num(ch.items.size()), 15, U.MINT, U.plex(this));
            c.setPadding(U.dp(this, 8), 0, U.dp(this, 8), 0);
            r.addView(c);
            r.setOnClickListener(v -> {
                Intent in = new Intent(this, HadithChapterActivity.class);
                in.putExtra("ch", ch.id);
                startActivity(in);
            });
            list.addView(r, U.lpm(this, U.MATCH, U.WRAP, 0, 4, 0, 4));
            }
        }
        TextView foot = U.tv(this, Lang.t("hd_foot") + " " + Lang.num(Hadiths.count(this)), 13, U.GRAY, U.plex(this));
        foot.setGravity(Gravity.CENTER);
        list.addView(foot, U.lpm(this, U.MATCH, U.WRAP, 0, 14, 0, 0));
    }

    private void runSearch() {
        String s = q.getText().toString().trim();
        if (s.length() == 0) { chapters(); return; }
        java.util.List<Hadiths.Item> hits = Hadiths.search(this, s);
        list.removeAllViews();
        head.setText(Lang.t("mw_search") + ": " + Lang.num(hits.size()));
        if (hits.isEmpty()) {
            TextView t = U.tv(this, Lang.t("hd_no_results"), 16, U.GRAY, U.plex(this));
            t.setGravity(Gravity.CENTER);
            list.addView(t, U.lpm(this, U.MATCH, U.WRAP, 0, 20, 0, 0));
            return;
        }
        for (final Hadiths.Item it : hits) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.VERTICAL);
            r.setBackground(U.shape(this, U.CARD, 18, 0x33D4AF67, 1));
            r.setPadding(U.dp(this, 16), U.dp(this, 12), U.dp(this, 16), U.dp(this, 12));
            TextView t = U.tv(this, it.t.length() > 0 ? it.t : it.h, 19, U.CREAM, U.amiri(this));
            t.setMaxLines(2);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            r.addView(t, U.lp(U.MATCH, U.WRAP));
            TextView chn = U.tv(this, it.book + " \u00b7 " + it.chapter + " \u00b7 " + it.r, 13, U.MINT, U.plex(this));
            r.addView(chn, U.lpm(this, U.MATCH, U.WRAP, 0, 6, 0, 0));
            r.setOnClickListener(v -> {
                Intent in = new Intent(this, HadithActivity.class);
                in.putExtra("ch", it.chapter.equals("") ? "" : chapterIdOf(it));
                in.putExtra("id", it.id);
                startActivity(in);
            });
            list.addView(r, U.lpm(this, U.MATCH, U.WRAP, 0, 4, 0, 4));
        }
    }

    private String chapterIdOf(Hadiths.Item it) {
        for (Hadiths.Chapter ch : Hadiths.all(this)) for (Hadiths.Item x : ch.items) if (x.id.equals(it.id)) return ch.id;
        return "";
    }
}
