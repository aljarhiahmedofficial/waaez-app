package com.waaez;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** UI helpers and design tokens. */
final class U {
    static final int BG1 = 0xFF090B10, BG2 = 0xFF0B0E14, GOLD = 0xFFD4AF67, MINT = 0xFF6DE1C4;
    static final int CREAM = 0xFFF1E9D8, GRAY = 0xFF9AA0AD, CARD = 0xFF12161F, HAIR = 0x40D4AF67, WHITE_LINE = 0x22FFFFFF;

    private static Typeface amiri, amiriBold, plex, plexMed, plexBold;
    private static Typeface load(Context c, String f, Typeface fb) {
        try { return Typeface.createFromAsset(c.getAssets(), "fonts/" + f); } catch (Throwable e) { return fb; }
    }
    static synchronized void fonts(Context c) {
        if (amiri != null) return;
        amiri = load(c, "Amiri-Regular.ttf", Typeface.SERIF);
        amiriBold = load(c, "Amiri-Bold.ttf", Typeface.create(Typeface.SERIF, Typeface.BOLD));
        plex = load(c, "IBMPlexSansArabic-Regular.ttf", Typeface.DEFAULT);
        plexMed = load(c, "IBMPlexSansArabic-Medium.ttf", Typeface.DEFAULT);
        plexBold = load(c, "IBMPlexSansArabic-Bold.ttf", Typeface.DEFAULT_BOLD);
    }
    static Typeface amiri(Context c) { fonts(c); return amiri; }
    static Typeface amiriBold(Context c) { fonts(c); return amiriBold; }
    static Typeface plex(Context c) { fonts(c); return plex; }
    static Typeface plexMed(Context c) { fonts(c); return plexMed; }
    static Typeface plexBold(Context c) { fonts(c); return plexBold; }

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static TextView tv(Context c, String s, float sp, int color, Typeface tf) {
        TextView t = new TextView(c);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        if (tf != null) t.setTypeface(tf);
        return t;
    }

    static GradientDrawable shape(Context c, int fill, float radiusDp, int stroke, float strokeDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, radiusDp));
        if (stroke != 0) g.setStroke(Math.max(1, dp(c, strokeDp)), stroke);
        return g;
    }

    static LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    static LinearLayout.LayoutParams lpm(Context c, int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        return p;
    }
    static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    /** A card-like horizontal row: label (start) + trailing view (end). */
    static LinearLayout row(Context c, String label, View trailing) {
        LinearLayout r = new LinearLayout(c);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setBackground(shape(c, CARD, 16, WHITE_LINE, 1));
        int p = dp(c, 16);
        r.setPadding(p, dp(c, 14), p, dp(c, 14));
        TextView l = tv(c, label, 17, CREAM, plex(c));
        r.addView(l, new LinearLayout.LayoutParams(0, WRAP, 1f));
        if (trailing != null) r.addView(trailing);
        r.setLayoutParams(lpm(c, MATCH, WRAP, 0, 5, 0, 5));
        return r;
    }
}
