package com.waaez;

import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

/** TEMPORARY placeholder for Quran and Adhkar (phase 2/3). */
public class SoonActivity extends BaseActivity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(false);
        header(col, Lang.t("app"));
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setGravity(Gravity.CENTER);
        mid.addView(new Views.Star(this, 90, U.GOLD, 220));
        TextView t = U.tv(this, Lang.t("soon"), 48, U.GOLD, U.amiriBold(this));
        mid.addView(t, U.lpm(this, U.WRAP, U.WRAP, 0, 16, 0, 8));
        TextView n = U.tv(this, Lang.t("soon_note"), 16, U.GRAY, U.plex(this));
        n.setGravity(Gravity.CENTER);
        mid.addView(n, U.lpm(this, U.MATCH, U.WRAP, 20, 0, 20, 0));
        col.addView(mid, new LinearLayout.LayoutParams(U.MATCH, 0, 1f));
    }
}
