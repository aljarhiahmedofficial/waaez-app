package com.waaez;

import android.os.Bundle;
import android.widget.LinearLayout;

public class LocationActivity extends BaseActivity {
    private LocationPanel panel;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("set_location"));
        panel = new LocationPanel(this, null);
        col.addView(panel.view(), U.lp(U.MATCH, U.WRAP));
    }
    @Override protected void onDestroy() { if (panel != null) panel.destroy(); super.onDestroy(); }
}
