package com.waaez;

import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** إعدادات الأحاديث: font size of the hadith text and whether the explanation shows with it. */
public class HadithsSettingsActivity extends BaseActivity {
    static String sizeLabel(int l) {
        if (Lang.ar()) return l == 0 ? "صغير" : (l == 2 ? "كبير" : "متوسط");
        return l == 0 ? "Small" : (l == 2 ? "Large" : "Medium");
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("hd_settings"));

        final TextView fv = U.tv(this, sizeLabel(Store.i(this, "hd_font", 1)), 15, U.MINT, U.plex(this));
        LinearLayout fr = U.row(this, Lang.t("hd_font"), fv);
        fr.setOnClickListener(v -> {
            new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(Lang.t("hd_font"))
                .setItems(new String[]{sizeLabel(0), sizeLabel(1), sizeLabel(2)}, (d, w) -> {
                    Store.put(this, "hd_font", w);
                    fv.setText(sizeLabel(w));
                }).show();
        });
        col.addView(fr);

        TextView preview = U.tv(this, Lang.t("hd_preview"), Hadiths.fontSp(Store.i(this, "hd_font", 1)), U.CREAM, U.amiri(this));
        preview.setLineSpacing(U.dp(this, 5), 1f);
        preview.setBackground(U.shape(this, U.CARD, 16, 0x22D4AF67, 1));
        preview.setPadding(U.dp(this, 14), U.dp(this, 12), U.dp(this, 14), U.dp(this, 12));
        col.addView(preview, U.lpm(this, U.MATCH, U.WRAP, 0, 8, 0, 12));
        fr.setOnClickListener(v -> {
            new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(Lang.t("hd_font"))
                .setItems(new String[]{sizeLabel(0), sizeLabel(1), sizeLabel(2)}, (d, w) -> {
                    Store.put(this, "hd_font", w);
                    fv.setText(sizeLabel(w));
                    preview.setTextSize(Hadiths.fontSp(w));
                }).show();
        });

        Switch ex = new Switch(this);
        ex.setChecked(Store.b(this, "hd_expl", true));
        ex.setOnCheckedChangeListener((v, c) -> Store.put(this, "hd_expl", c));
        col.addView(U.row(this, Lang.t("hd_show_expl"), ex));

        TextView note = U.tv(this, Lang.t("hd_settings_note") + " " + Lang.num(Hadiths.all(this).size()) + " / "
            + Lang.num(Hadiths.count(this)), 13, U.GRAY, U.plex(this));
        col.addView(note, U.lpm(this, U.MATCH, U.WRAP, 6, 14, 6, 0));
    }
}
