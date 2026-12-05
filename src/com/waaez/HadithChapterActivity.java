package com.waaez;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** One chapter: its hadiths, each opening the full hadith screen. */
public class HadithChapterActivity extends BaseActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        String chId = getIntent().getStringExtra("ch");
        Hadiths.Chapter ch = Hadiths.chapter(this, chId);
        LinearLayout col = page(true);
        header(col, ch == null ? Lang.t("hd_title") : ch.t);
        if (ch == null) return;

        TextView n = U.tv(this, Lang.num(ch.items.size()) + " " + Lang.t("hd_in_chapter"), 14, U.GRAY, U.plex(this));
        col.addView(n, U.lpm(this, U.MATCH, U.WRAP, 6, 0, 6, 10));

        for (final Hadiths.Item it : ch.items) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.VERTICAL);
            r.setBackground(U.shape(this, U.CARD, 18, 0x33D4AF67, 1));
            r.setPadding(U.dp(this, 16), U.dp(this, 14), U.dp(this, 16), U.dp(this, 14));
            TextView t = U.tv(this, it.t.length() > 0 ? it.t : it.h, 20, U.CREAM, U.amiri(this));
            t.setMaxLines(3);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            r.addView(t, U.lp(U.MATCH, U.WRAP));
            if (it.g.length() > 0) {
                TextView g = U.tv(this, it.g, 13, U.MINT, U.plex(this));
                g.setGravity(Gravity.START);
                r.addView(g, U.lpm(this, U.WRAP, U.WRAP, 0, 6, 0, 0));
            }
            r.setOnClickListener(v -> {
                Intent in = new Intent(this, HadithActivity.class);
                in.putExtra("ch", chId);
                in.putExtra("id", it.id);
                startActivity(in);
            });
            col.addView(r, U.lpm(this, U.MATCH, U.WRAP, 0, 4, 0, 4));
        }
    }
}
