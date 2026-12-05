package com.waaez;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/** Search: bundled written exhortations + sermons on archive.org (needs internet). */
public class MawaizSearchActivity extends BaseActivity {
    private EditText q;
    private LinearLayout box;
    private TextView status;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("mw_search"));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);

        q = new EditText(this);
        q.setHint(Lang.t("mw_search_hint"));
        q.setHintTextColor(U.GRAY);
        q.setTextColor(U.CREAM);
        q.setTextSize(15);
        q.setSingleLine(true);
        q.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        q.setBackground(U.shape(this, U.CARD, 16, U.WHITE_LINE, 1));
        q.setPadding(U.dp(this, 14), U.dp(this, 10), U.dp(this, 14), U.dp(this, 10));
        bar.addView(q, new LinearLayout.LayoutParams(0, U.WRAP, 1f));

        TextView go = U.tv(this, Lang.t("mw_search"), 14, 0xFF090B10, U.plexMed(this));
        go.setGravity(Gravity.CENTER);
        go.setPadding(U.dp(this, 16), U.dp(this, 10), U.dp(this, 16), U.dp(this, 10));
        go.setBackground(U.shape(this, U.GOLD, 18, 0, 0));
        go.setOnClickListener(v -> run());
        bar.addView(go, U.lpm(this, U.WRAP, U.WRAP, 8, 0, 0, 0));
        col.addView(bar, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 10));

        q.setOnEditorActionListener((v, action, ev) -> { if (action == EditorInfo.IME_ACTION_SEARCH) { run(); return true; } return false; });

        status = U.tv(this, "", 12, U.GRAY, U.plex(this));
        col.addView(status, U.lpm(this, U.MATCH, U.WRAP, 4, 0, 4, 8));

        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        col.addView(box, U.lp(U.MATCH, U.WRAP));

        String pre = getIntent() == null ? null : getIntent().getStringExtra("q");
        if (pre != null && pre.trim().length() > 0) {
            q.setText(pre.trim());
            q.post(this::run);
        }
    }

    private void run() {
        final String text = q.getText().toString().trim();
        if (text.length() == 0) return;
        box.removeAllViews();
        status.setText(Lang.t("mw_searching"));
        final boolean withText = Store.b(this, "mw_src_text", true);
        final boolean withAudio = Store.b(this, "mw_src_audio", true);
        new Thread(() -> {
            final List<Mawaiz.Item> written = withText ? Mawaiz.search(this, text) : null;
            List<Archive.Hit> hits = null;
            String err = null;
            if (withAudio) {
                try { hits = Archive.search(text, 12); } catch (Throwable e) { err = e.getClass().getSimpleName(); }
            }
            final List<Archive.Hit> fh = hits;
            final String ferr = err;
            runOnUiThread(() -> show(written, fh, ferr));
        }).start();
    }

    private void show(List<Mawaiz.Item> written, List<Archive.Hit> hits, String err) {
        if (isFinishing()) return;
        status.setText("");
        int n = 0;
        if (written != null) {
            if (!written.isEmpty()) {
                box.addView(section(Lang.t("mw_from_bundle")));
                for (final Mawaiz.Item it : written) {
                    box.addView(row(it.title, it.cat, v -> startActivity(
                        new Intent(this, MawaizReadActivity.class).putExtra("id", it.id))));
                    n++;
                }
            }
        }
        if (hits != null) {
            if (!hits.isEmpty()) {
                box.addView(section(Lang.t("mw_from_archive")));
                for (final Archive.Hit h : hits) {
                    box.addView(row(h.title, h.media, v -> startActivity(
                        new Intent(this, MawaizItemActivity.class).putExtra("id", h.id).putExtra("title", h.title))));
                    n++;
                }
            }
        }
        if (n == 0) {
            String msg = err != null ? Lang.t("mw_search_offline") : Lang.t("mw_no_results");
            box.addView(U.tv(this, msg, 14, U.GRAY, U.plex(this)), U.lpm(this, U.MATCH, U.WRAP, 4, 10, 4, 0));
        }
    }

    private TextView section(String label) {
        TextView t = U.tv(this, label, 14, U.GOLD, U.plexMed(this));
        t.setPadding(U.dp(this, 4), U.dp(this, 12), U.dp(this, 4), U.dp(this, 6));
        return t;
    }

    private View row(String title, String sub, View.OnClickListener click) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setBackground(U.shape(this, U.CARD, 14, U.WHITE_LINE, 1));
        r.setPadding(U.dp(this, 12), U.dp(this, 9), U.dp(this, 12), U.dp(this, 9));
        TextView t = U.tv(this, title, 16, U.CREAM, U.amiri(this));
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        r.addView(t, U.lp(U.MATCH, U.WRAP));
        if (sub != null && sub.length() > 0) {
            TextView s = U.tv(this, sub, 11, U.GRAY, U.plex(this));
            r.addView(s, U.lpm(this, U.MATCH, U.WRAP, 0, 2, 0, 0));
        }
        r.setOnClickListener(click);
        r.setLayoutParams(U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 6));
        return r;
    }
}
