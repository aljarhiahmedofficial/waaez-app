package com.waaez;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Vibrator;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

public class TasbeehActivity extends BaseActivity {
    private int count;
    private TextView num;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        count = Store.i(this, "tasbeeh", 0);
        LinearLayout col = page(false);
        header(col, Lang.t("tasbeeh_title"));
        col.setGravity(Gravity.CENTER_HORIZONTAL);

        FrameLayout mid = new FrameLayout(this);
        int size = U.dp(this, 250);
        FrameLayout btn = new FrameLayout(this);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFF1B222D, 0xFF0F131A});
        g.setShape(GradientDrawable.OVAL);
        g.setStroke(U.dp(this, 2), U.GOLD);
        btn.setBackground(g);
        num = U.tv(this, Lang.num(count), 78, U.CREAM, U.plexMed(this));
        num.setGravity(Gravity.CENTER);
        btn.addView(num, new FrameLayout.LayoutParams(U.MATCH, U.WRAP, Gravity.CENTER));
        TextView hint = U.tv(this, Lang.t("tap_hint"), 14, U.GRAY, U.plex(this));
        hint.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(U.MATCH, U.WRAP, Gravity.BOTTOM);
        hp.bottomMargin = U.dp(this, 34);
        btn.addView(hint, hp);
        btn.setOnClickListener(v -> {
            count++;
            Store.put(this, "tasbeeh", count);
            num.setText(Lang.num(count));
            try { ((Vibrator) getSystemService(Context.VIBRATOR_SERVICE)).vibrate(18); } catch (Throwable e) { }
        });
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(size, size, Gravity.CENTER);
        mid.addView(btn, bp);
        col.addView(mid, new LinearLayout.LayoutParams(U.MATCH, 0, 1f));

        TextView reset = U.tv(this, Lang.t("reset"), 17, U.GOLD, U.plexMed(this));
        reset.setGravity(Gravity.CENTER);
        reset.setBackground(U.shape(this, 0, 26, 0x66D4AF67, 1));
        reset.setPadding(U.dp(this, 36), U.dp(this, 13), U.dp(this, 36), U.dp(this, 13));
        reset.setOnClickListener(v -> {
            count = 0; Store.put(this, "tasbeeh", 0); num.setText(Lang.num(0));
        });
        col.addView(reset, U.lpm(this, U.WRAP, U.WRAP, 0, 10, 0, 10));
    }
}
