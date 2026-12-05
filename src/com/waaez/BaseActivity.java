package com.waaez;

import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

abstract class BaseActivity extends Activity {
    Runnable permCb;
    FrameLayout root;

    @Override protected void attachBaseContext(Context b) { super.attachBaseContext(Lang.wrap(b)); }

    /** Builds the themed page and returns its vertical content column. */
    LinearLayout page(boolean scroll) {
        Lang.init(this);
        root = new FrameLayout(this);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{U.BG1, U.BG2});
        root.setBackground(bg);
        root.setLayoutDirection(Lang.ar() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        root.addView(new Views.Girih(this), new FrameLayout.LayoutParams(U.MATCH, U.MATCH));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        int pad = U.dp(this, 20);
        col.setPadding(pad, U.dp(this, 14), pad, U.dp(this, 28));
        if (scroll) {
            ScrollView s = new ScrollView(this);
            s.setFillViewport(true);
            s.addView(col, new FrameLayout.LayoutParams(U.MATCH, U.WRAP));
            root.addView(s, new FrameLayout.LayoutParams(U.MATCH, U.MATCH));
        } else {
            root.addView(col, new FrameLayout.LayoutParams(U.MATCH, U.MATCH));
        }
        setContentView(root);
        return col;
    }

    /** Back arrow + title row. */
    void header(LinearLayout col, String title) {
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.HORIZONTAL);
        h.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = U.tv(this, Lang.ar() ? "\u2192" : "\u2190", 28, U.GOLD, U.plex(this));
        back.setPadding(U.dp(this, 8), 0, U.dp(this, 16), 0);
        back.setOnClickListener(v -> finish());
        h.addView(back);
        TextView t = U.tv(this, title, 30, U.GOLD, U.amiriBold(this));
        h.addView(t, new LinearLayout.LayoutParams(0, U.WRAP, 1f));
        col.addView(h, U.lpm(this, U.MATCH, U.WRAP, 0, 4, 0, 10));
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        Runnable r = permCb; permCb = null;
        if (r != null) r.run();
    }
}
