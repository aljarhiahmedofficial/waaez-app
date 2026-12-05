package com.waaez;

import android.content.Intent;
import android.text.InputType;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** مواعظ: bundled written exhortations, a periodic reminder, and a search over the internet. */
public class MawaizActivity extends BaseActivity {
    private TextView getBtn;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("mw_title"));

        TextView note = U.tv(this, Lang.t("mw_note"), 12, U.GRAY, U.plex(this));
        note.setLineSpacing(0, 1.25f);
        col.addView(note, U.lpm(this, U.MATCH, U.WRAP, 4, 0, 4, 10));

        // controls sit at the top, above the list, so they are visible the moment the section opens
        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);

        final EditText q = new EditText(this);
        q.setHint(Lang.t("mw_search_hint"));
        q.setHintTextColor(U.GRAY);
        q.setTextColor(U.CREAM);
        q.setTextSize(14);
        q.setSingleLine(true);
        q.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        q.setInputType(InputType.TYPE_CLASS_TEXT);
        q.setBackground(U.shape(this, U.CARD, 16, U.HAIR, 1));
        q.setPadding(U.dp(this, 12), U.dp(this, 10), U.dp(this, 12), U.dp(this, 10));
        searchRow.addView(q, new LinearLayout.LayoutParams(0, U.WRAP, 1f));

        TextView go = U.tv(this, Lang.t("mw_search"), 14, 0xFF090B10, U.plexMed(this));
        go.setGravity(Gravity.CENTER);
        go.setPadding(U.dp(this, 18), U.dp(this, 11), U.dp(this, 18), U.dp(this, 11));
        go.setBackground(U.shape(this, U.GOLD, 18, 0, 0));
        go.setOnClickListener(v -> openSearch(q.getText().toString()));
        searchRow.addView(go, U.lpm(this, U.WRAP, U.WRAP, 8, 0, 0, 0));
        q.setOnEditorActionListener((v, action, ev) -> {
            if (action == EditorInfo.IME_ACTION_SEARCH) { openSearch(q.getText().toString()); return true; }
            return false;
        });
        col.addView(searchRow, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 8));

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        getBtn = pill("", v -> toggleGet());
        btnRow.addView(getBtn, weight(1f, 0, 0, 3, 0));
        btnRow.addView(pill(Lang.t("settings"), v -> startActivity(new Intent(this, MawaizSettingsActivity.class))),
            weight(1f, 3, 0, 0, 0));
        col.addView(btnRow, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 12));
        refreshGet();

        List<Mawaiz.Item> items = Mawaiz.all(this);
        if (items.isEmpty()) {
            col.addView(U.tv(this, Lang.t("mw_failed"), 14, U.GRAY, U.plex(this)), U.lpm(this, U.MATCH, U.WRAP, 4, 8, 4, 8));
            return;
        }
        for (final Mawaiz.Item it : items) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.VERTICAL);
            r.setBackground(U.shape(this, U.CARD, 16, U.WHITE_LINE, 1));
            r.setPadding(U.dp(this, 16), U.dp(this, 12), U.dp(this, 16), U.dp(this, 12));

            TextView cat = U.tv(this, it.cat, 11, U.GRAY, U.plex(this));
            r.addView(cat);
            TextView t = U.tv(this, it.title, 19, U.CREAM, U.amiriBold(this));
            t.setTextDirection(View.TEXT_DIRECTION_RTL);
            t.setLineSpacing(0, 1.2f);
            t.setMaxLines(3);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            r.addView(t, U.lpm(this, U.MATCH, U.WRAP, 0, 4, 0, 4));
            TextView p = U.tv(this, it.preview(), 13, U.GRAY, U.plex(this));
            p.setTextDirection(View.TEXT_DIRECTION_RTL);
            p.setLineSpacing(0, 1.3f);
            p.setMaxLines(2);
            p.setEllipsize(android.text.TextUtils.TruncateAt.END);
            r.addView(p, U.lpm(this, U.MATCH, U.WRAP, 0, 2, 0, 0));

            r.setOnClickListener(v -> startActivity(new Intent(this, MawaizReadActivity.class).putExtra("id", it.id)));
            col.addView(r, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 8));
        }
    }

    private LinearLayout.LayoutParams weight(float w, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, U.WRAP, w);
        p.setMargins(U.dp(this, l), U.dp(this, t), U.dp(this, r), U.dp(this, b));
        return p;
    }

    private void openSearch(String text) {
        Intent i = new Intent(this, MawaizSearchActivity.class);
        String s = text == null ? "" : text.trim();
        if (s.length() > 0) i.putExtra("q", s);
        startActivity(i);
    }

    private TextView pill(String label, View.OnClickListener click) {
        TextView t = U.tv(this, label, 14, U.CREAM, U.plexMed(this));
        t.setGravity(Gravity.CENTER);
        t.setPadding(U.dp(this, 10), U.dp(this, 9), U.dp(this, 10), U.dp(this, 9));
        t.setBackground(U.shape(this, U.CARD, 18, U.HAIR, 1));
        t.setOnClickListener(click);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, U.WRAP, 1f);
        t.setLayoutParams(lp);
        return t;
    }

    private void toggleGet() {
        boolean on = !Store.b(this, "mw_on", false);
        Store.put(this, "mw_on", on);
        try { Scheduler.scheduleMawaiz(this); } catch (Throwable e) { }
        refreshGet();
    }

    private void refreshGet() {
        if (getBtn == null) return;
        boolean on = Store.b(this, "mw_on", false);
        getBtn.setText(on ? Lang.t("mw_get_on") : Lang.t("mw_get"));
        getBtn.setBackground(on ? U.shape(this, U.MINT, 18, 0, 0) : U.shape(this, U.CARD, 18, U.HAIR, 1));
        getBtn.setTextColor(on ? 0xFF090B10 : U.CREAM);
    }

    @Override protected void onResume() { super.onResume(); refreshGet(); }
}
