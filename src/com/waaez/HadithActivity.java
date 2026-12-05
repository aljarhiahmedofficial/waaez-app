package com.waaez;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** One hadith: the text, its grade, attribution and reference, the explanation, copy and share. */
public class HadithActivity extends BaseActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        final String chId = getIntent().getStringExtra("ch");
        final String id = getIntent().getStringExtra("id");
        Hadiths.Item it = Hadiths.item(this, chId, id);
        if (it == null) {
            for (Hadiths.Chapter ch : Hadiths.all(this))
                for (Hadiths.Item x : ch.items) if (x.id.equals(id)) it = x;
        }
        LinearLayout col = page(true);
        header(col, it != null && it.chapter.length() > 0 ? it.chapter : Lang.t("hd_title"));
        if (it == null) return;
        final Hadiths.Item item = it;

        TextView title = U.tv(this, item.r.length() > 0 ? item.r : item.book, 15, U.GOLD, U.plexMed(this));
        col.addView(title, U.lpm(this, U.MATCH, U.WRAP, 0, 4, 0, 10));

        LinearLayout meta = new LinearLayout(this);
        meta.setOrientation(LinearLayout.VERTICAL);
        meta.setBackground(U.shape(this, U.CARD, 16, 0x22D4AF67, 1));
        meta.setPadding(U.dp(this, 14), U.dp(this, 10), U.dp(this, 14), U.dp(this, 10));
        if (item.g.length() > 0) meta.addView(U.tv(this, Lang.t("hd_grade") + ": " + item.g, 14, U.MINT, U.plexMed(this)));
        if (item.a.length() > 0) meta.addView(U.tv(this, item.a, 14, U.CREAM, U.plex(this)));
        if (item.r.length() > 0) meta.addView(U.tv(this, Lang.t("hd_ref") + ": " + item.r, 12, U.GRAY, U.plex(this)));
        col.addView(meta, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 12));
        meta.setVisibility(Store.b(this, "hd_expl", true) ? android.view.View.VISIBLE : android.view.View.GONE);

        int sp = Hadiths.fontSp(Store.i(this, "hd_font", 1));
        TextView body = U.tv(this, item.t.length() > 0 ? item.t : item.h, sp, U.CREAM, U.amiri(this));
        body.setLineSpacing(U.dp(this, 6), 1f);
        col.addView(body, U.lpm(this, U.MATCH, U.WRAP, 2, 6, 2, 14));

        if (Store.b(this, "hd_expl", true) && item.e.length() > 0) {
            TextView h = U.tv(this, Lang.t("hd_expl"), 16, U.GOLD, U.plexMed(this));
            col.addView(h, U.lpm(this, U.MATCH, U.WRAP, 4, 6, 4, 4));
            TextView ex = U.tv(this, item.e, Math.max(16, sp - 5), 0xFFD9D2C2, U.plex(this));
            ex.setLineSpacing(U.dp(this, 4), 1f);
            col.addView(ex, U.lpm(this, U.MATCH, U.WRAP, 2, 0, 2, 14));
        }

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        TextView cp = U.tv(this, Lang.t("hd_copy"), 16, 0xFF090B10, U.plexBold(this));
        cp.setGravity(Gravity.CENTER);
        cp.setBackground(U.shape(this, U.GOLD, 22, 0, 0));
        cp.setPadding(0, U.dp(this, 13), 0, U.dp(this, 13));
        cp.setOnClickListener(v -> {
            try {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("hadith", Hadiths.text(item)));
                Toast.makeText(this, Lang.t("hd_copied"), Toast.LENGTH_SHORT).show();
            } catch (Throwable e) { }
        });
        btns.addView(cp, new LinearLayout.LayoutParams(0, U.WRAP, 1f));

        TextView sh = U.tv(this, Lang.t("hd_share"), 16, U.GOLD, U.plexBold(this));
        sh.setGravity(Gravity.CENTER);
        sh.setBackground(U.shape(this, 0x00000000, 22, 0x88D4AF67, 1));
        sh.setPadding(0, U.dp(this, 12), 0, U.dp(this, 12));
        sh.setOnClickListener(v -> {
            try {
                Intent s = new Intent(Intent.ACTION_SEND);
                s.setType("text/plain");
                s.putExtra(Intent.EXTRA_TEXT, Hadiths.text(item));
                startActivity(Intent.createChooser(s, Lang.t("hd_share")));
            } catch (Throwable e) { }
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, U.WRAP, 1f);
        slp.leftMargin = U.dp(this, 10);
        btns.addView(sh, slp);
        col.addView(btns, U.lpm(this, U.MATCH, U.WRAP, 0, 6, 0, 0));
    }
}
