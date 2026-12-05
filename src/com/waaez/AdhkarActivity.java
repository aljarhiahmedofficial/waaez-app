package com.waaez;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** Adhkar index: one row per category, plus the adhkar settings entry. */
public class AdhkarActivity extends BaseActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("tile_adhkar"));

        LinearLayout setRow = U.row(this, Lang.t("adhkar_settings"), null);
        setRow.setOnClickListener(v -> startActivity(new Intent(this, AdhkarSettingsActivity.class)));
        col.addView(setRow, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 10));

        List<Adhkar.Cat> cats = Adhkar.all(this);
        if (cats.isEmpty()) {
            TextView e = U.tv(this, Lang.t("adhkar_missing"), 16, U.GRAY, U.plex(this));
            e.setGravity(Gravity.CENTER);
            col.addView(e, U.lpm(this, U.MATCH, U.WRAP, 12, 40, 12, 0));
            return;
        }
        for (int i = 0; i < cats.size(); i++) {
            final int idx = i;
            final Adhkar.Cat cat = cats.get(i);

            LinearLayout right = new LinearLayout(this);
            right.setOrientation(LinearLayout.VERTICAL);
            right.setGravity(Gravity.CENTER_VERTICAL | (Lang.ar() ? Gravity.LEFT : Gravity.RIGHT));
            TextView count = U.tv(this, Lang.num(cat.items.size()), 13, U.GRAY, U.plex(this));
            right.addView(count);
            if (Store.b(this, "adh_on_" + cat.id, false) && cat.hasAudio()) {
                int mode = Store.i(this, "adh_mode_" + cat.id, Adhkar.defaultMode(cat.id));
                String when = mode == 0
                    ? PrayerCalc.clock(this, Scheduler.adhkarNext(this, cat.id))
                    : Lang.t("adhkar_after") + " " + Lang.t(PrayerCalc.KEYS[Math.max(0, Math.min(5, mode - 1))]);
                TextView w = U.tv(this, when, 11, U.MINT, U.plex(this));
                right.addView(w);
            }
            LinearLayout r = U.row(this, cat.title(), right);
            r.setOnClickListener(v -> startActivity(new Intent(this, AdhkarListActivity.class).putExtra("idx", idx)));
            col.addView(r);
        }
        TextView note = U.tv(this, Lang.t("adhkar_note"), 12, U.GRAY, U.plex(this));
        note.setLineSpacing(0, 1.25f);
        note.setPadding(U.dp(this, 6), U.dp(this, 16), U.dp(this, 6), 0);
        col.addView(note, U.lp(U.MATCH, U.WRAP));
    }
}
