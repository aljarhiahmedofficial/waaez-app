package com.waaez;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** One written exhortation: the hadith, its grade and source, and the explanation. */
public class MawaizReadActivity extends BaseActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        String id = getIntent() == null ? "" : getIntent().getStringExtra("id");
        Mawaiz.Item it = Mawaiz.byId(this, id);
        header(col, Lang.t("mw_title"));
        if (it == null) { finish(); return; }

        col.addView(U.tv(this, it.cat, 12, U.GRAY, U.plex(this)), U.lpm(this, U.MATCH, U.WRAP, 4, 0, 4, 4));
        TextView t = U.tv(this, it.title, 24, U.GOLD, U.amiriBold(this));
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        col.addView(t, U.lpm(this, U.MATCH, U.WRAP, 4, 0, 4, 10));

        TextView h = U.tv(this, it.hadith, 21, U.CREAM, U.amiri(this));
        h.setTextDirection(View.TEXT_DIRECTION_RTL);
        h.setLineSpacing(U.dp(this, 6), 1.45f);
        h.setBackground(U.shape(this, U.CARD, 16, U.WHITE_LINE, 1));
        h.setPadding(U.dp(this, 14), U.dp(this, 12), U.dp(this, 14), U.dp(this, 12));
        col.addView(h, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 8));

        StringBuilder src = new StringBuilder();
        if (it.attribution.length() > 0) src.append(it.attribution);
        if (it.grade.length() > 0) src.append(src.length() > 0 ? " · " : "").append(it.grade);
        if (it.ref.length() > 0) src.append("\n").append(it.ref);
        if (src.length() > 0) {
            TextView s = U.tv(this, src.toString(), 12, U.MINT, U.plex(this));
            s.setLineSpacing(0, 1.3f);
            col.addView(s, U.lpm(this, U.MATCH, U.WRAP, 4, 0, 4, 10));
        }

        if (it.expl.length() > 0) {
            TextView lab = U.tv(this, Lang.t("mw_expl"), 14, U.GOLD, U.plexMed(this));
            col.addView(lab, U.lpm(this, U.MATCH, U.WRAP, 4, 0, 4, 4));
            TextView e = U.tv(this, it.expl, 17, U.CREAM, U.plex(this));
            e.setTextDirection(View.TEXT_DIRECTION_RTL);
            e.setGravity(Gravity.START);
            e.setLineSpacing(0, 1.6f);
            col.addView(e, U.lpm(this, U.MATCH, U.WRAP, 4, 0, 4, 8));
        }
    }
}
