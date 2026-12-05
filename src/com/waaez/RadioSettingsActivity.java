package com.waaez;

import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** إعدادات الراديو: default station, autoplay on open, stream quality, mobile-data warning. */
public class RadioSettingsActivity extends BaseActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("rd_settings"));

        final TextView dv = U.tv(this, defaultName(), 15, U.MINT, U.plex(this));
        LinearLayout dr = U.row(this, Lang.t("rd_default"), dv);
        dr.setOnClickListener(v -> {
            final Radio.St[] all = Radio.ALL;
            String[] items = new String[all.length];
            for (int i = 0; i < all.length; i++) items[i] = all[i].name();
            new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(Lang.t("rd_default")).setItems(items, (d, w) -> {
                    Store.put(this, "rd_default", all[w].id);
                    dv.setText(all[w].name());
                }).show();
        });
        col.addView(dr);

        Switch au = new Switch(this);
        au.setChecked(Store.b(this, "rd_auto", false));
        au.setOnCheckedChangeListener((v, c) -> Store.put(this, "rd_auto", c));
        col.addView(U.row(this, Lang.t("rd_auto"), au));

        // stream quality: only meaningful for a station that publishes more than one stream
        if (Radio.anyTwoQualities()) {
            final TextView qv = U.tv(this, Store.b(this, "rd_low", false) ? Lang.t("rd_low") : Lang.t("rd_high"), 15, U.MINT, U.plex(this));
            LinearLayout qr = U.row(this, Lang.t("rd_quality"), qv);
            qr.setOnClickListener(v -> {
                new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                    .setTitle(Lang.t("rd_quality"))
                    .setItems(new String[]{Lang.t("rd_high"), Lang.t("rd_low")}, (d, w) -> {
                        Store.put(this, "rd_low", w == 1);
                        qv.setText(w == 1 ? Lang.t("rd_low") : Lang.t("rd_high"));
                    }).show();
            });
            col.addView(qr);
        } else {
            TextView qn = U.tv(this, Lang.t("rd_quality_one"), 14, U.GRAY, U.plex(this));
            col.addView(qn, U.lpm(this, U.MATCH, U.WRAP, 8, 10, 8, 6));
        }

        Switch mb = new Switch(this);
        mb.setChecked(Store.b(this, "rd_mobile", true));
        mb.setOnCheckedChangeListener((v, c) -> Store.put(this, "rd_mobile", c));
        col.addView(U.row(this, Lang.t("rd_mobile"), mb));

        TextView note = U.tv(this, Lang.t("rd_settings_note"), 14, U.GRAY, U.plex(this));
        col.addView(note, U.lpm(this, U.MATCH, U.WRAP, 8, 14, 8, 0));
    }

    private String defaultName() {
        Radio.St s = Radio.byId(Store.s(this, "rd_default", "cairo"));
        return s == null ? Lang.t("rd_none") : s.name();
    }
}
