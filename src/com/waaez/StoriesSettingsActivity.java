package com.waaez;

import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

/** إعدادات القصص: download quality and which sources the search uses. */
public class StoriesSettingsActivity extends BaseActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("st_settings"));

        final TextView qv = U.tv(this, MawaizSettingsActivity.qualityLabel(Store.i(this, "st_q", 1)), 15, U.MINT, U.plex(this));
        LinearLayout qr = U.row(this, Lang.t("st_quality"), qv);
        qr.setOnClickListener(v -> {
            String[] items = {MawaizSettingsActivity.qualityLabel(0), MawaizSettingsActivity.qualityLabel(1),
                MawaizSettingsActivity.qualityLabel(2)};
            new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(Lang.t("st_quality")).setItems(items, (d, w) -> {
                    Store.put(this, "st_q", w);
                    qv.setText(MawaizSettingsActivity.qualityLabel(w));
                }).show();
        });
        col.addView(qr);

        final TextView mv = U.tv(this, Stories.modeLabel(Stories.mode(this)), 15, U.MINT, U.plex(this));
        LinearLayout mr = U.row(this, Lang.t("st_use"), mv);
        mr.setOnClickListener(v -> {
            new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(Lang.t("st_use"))
                .setItems(new String[]{Lang.t("st_use_all"), Lang.t("st_use_local"), Lang.t("st_use_online")}, (d, w) -> {
                    Store.put(this, "st_mode", w);
                    mv.setText(Stories.modeLabel(w));
                }).show();
        });
        col.addView(mr);

        TextView note = U.tv(this, Lang.t("st_settings_note"), 14, U.GRAY, U.plex(this));
        col.addView(note, U.lpm(this, U.MATCH, U.WRAP, 6, 14, 6, 0));
    }
}
