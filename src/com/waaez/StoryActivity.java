package com.waaez;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** One companion story, read offline, with its source and a share button. */
public class StoryActivity extends BaseActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        List<Stories.S> all = Stories.all(this);
        int i = getIntent().getIntExtra("i", -1);
        LinearLayout col = page(true);
        header(col, Lang.t("st_title"));
        if (i < 0 || i >= all.size()) return;
        final Stories.S s = all.get(i);

        TextView n = U.tv(this, s.n, 24, U.GOLD, U.amiriBold(this));
        col.addView(n, U.lpm(this, U.MATCH, U.WRAP, 0, 4, 0, 8));

        TextView body = U.tv(this, s.t, 19, U.CREAM, U.amiri(this));
        body.setLineSpacing(U.dp(this, 6), 1f);
        col.addView(body, U.lpm(this, U.MATCH, U.WRAP, 2, 4, 2, 12));

        if (s.s.length() > 0) {
            TextView src = U.tv(this, Lang.t("st_source") + ": " + s.s, 13, U.MINT, U.plex(this));
            col.addView(src, U.lpm(this, U.MATCH, U.WRAP, 2, 0, 2, 12));
        }

        TextView sh = U.tv(this, Lang.t("hd_share"), 16, 0xFF090B10, U.plexBold(this));
        sh.setGravity(Gravity.CENTER);
        sh.setBackground(U.shape(this, U.GOLD, 22, 0, 0));
        sh.setPadding(0, U.dp(this, 13), 0, U.dp(this, 13));
        sh.setOnClickListener(v -> {
            try {
                Intent x = new Intent(Intent.ACTION_SEND);
                x.setType("text/plain");
                x.putExtra(Intent.EXTRA_TEXT, s.n + "\n\n" + s.t + "\n\n" + Lang.t("st_source") + ": " + s.s);
                startActivity(Intent.createChooser(x, Lang.t("hd_share")));
            } catch (Throwable e) { }
        });
        col.addView(sh, U.lpm(this, U.MATCH, U.WRAP, 0, 6, 0, 0));
    }
}
