package com.waaez;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** The "next prayer" card with countdown and progress line. */
final class NextCard extends FrameLayout {
    private final TextView name, time, pill;
    private final Views.Progress prog;

    NextCard(Context c) {
        super(c);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF182029, 0xFF0F131A});
        g.setCornerRadius(U.dp(c, 26));
        g.setStroke(U.dp(c, 1), 0x30FFFFFF);
        setBackground(g);
        Views.Star wm = new Views.Star(c, 120, U.GOLD, 40);
        LayoutParams wp = new LayoutParams(U.WRAP, U.WRAP);
        wp.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
        wp.setMargins(U.dp(c, 18), 0, U.dp(c, 18), 0);
        addView(wm, wp);

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        int p = U.dp(c, 22);
        col.setPadding(p, U.dp(c, 18), p, U.dp(c, 18));

        LinearLayout top = new LinearLayout(c);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(new Views.Dot(c, 7, U.MINT));
        TextView lab = U.tv(c, Lang.t("next_prayer"), 14, U.GRAY, U.plex(c));
        lab.setPadding(U.dp(c, 8), 0, 0, 0);
        top.addView(lab);
        col.addView(top);

        name = U.tv(c, "", 46, U.CREAM, U.amiriBold(c));
        col.addView(name, U.lpm(c, U.WRAP, U.WRAP, 0, 4, 0, 0));
        time = U.tv(c, "", 40, U.CREAM, U.plexMed(c));
        col.addView(time, U.lpm(c, U.WRAP, U.WRAP, 0, 0, 0, 8));

        pill = U.tv(c, "", 15, U.MINT, U.plexMed(c));
        pill.setBackground(U.shape(c, 0x226DE1C4, 20, 0x556DE1C4, 1));
        pill.setPadding(U.dp(c, 16), U.dp(c, 7), U.dp(c, 16), U.dp(c, 7));
        col.addView(pill, U.lpm(c, U.WRAP, U.WRAP, 0, 0, 0, 14));

        prog = new Views.Progress(c);
        col.addView(prog, U.lp(U.MATCH, U.WRAP));
        addView(col, new LayoutParams(U.MATCH, U.WRAP));
    }

    /** @return index of the next prayer. */
    int refresh() {
        Context c = getContext();
        long[] n = PrayerCalc.next(c);
        int idx = (int) n[0];
        long now = System.currentTimeMillis();
        name.setText(Lang.t(PrayerCalc.KEYS[idx]));
        time.setText(PrayerCalc.clock(c, n[1]));
        pill.setText(PrayerCalc.remaining(n[1] - now));
        long span = Math.max(1, n[1] - n[2]);
        prog.set((float) (now - n[2]) / span);
        return idx;
    }
}
