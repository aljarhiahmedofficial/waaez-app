package com.waaez;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** Custom-drawn decorative views. */
final class Views {
    static void star(Canvas c, float cx, float cy, float r, Paint p) {
        for (int k = 0; k < 2; k++) {
            Path path = new Path();
            for (int i = 0; i < 4; i++) {
                double a = Math.toRadians(90 * i + 45 * k);
                float x = cx + (float) (r * Math.cos(a)), y = cy + (float) (r * Math.sin(a));
                if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
            }
            path.close();
            c.drawPath(path, p);
        }
    }

    /** Low-opacity girih-like tiling of eight-pointed stars. */
    static final class Girih extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Girih(Context c) {
            super(c);
            p.setStyle(Paint.Style.STROKE); p.setColor(0xFFD4AF67); p.setAlpha(16);
            p.setStrokeWidth(Math.max(1f, U.dp(c, 0.8f)));
        }
        @Override protected void onDraw(Canvas c) {
            float cell = U.dp(getContext(), 84);
            int cols = (int) (getWidth() / cell) + 2, rows = (int) (getHeight() / cell) + 2;
            for (int r = 0; r < rows; r++) {
                for (int q = 0; q < cols; q++) {
                    float cx = q * cell, cy = r * cell;
                    star(c, cx, cy, cell * 0.38f, p);
                    c.drawCircle(cx, cy, cell * 0.2f, p);
                    star(c, cx + cell / 2, cy + cell / 2, cell * 0.16f, p);
                }
            }
        }
    }

    /** hairline - diamond - hairline */
    static final class Ornament extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Ornament(Context c) { super(c); p.setColor(U.GOLD); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1f, U.dp(c, 0.8f))); }
        @Override protected void onMeasure(int w, int h) {
            setMeasuredDimension(resolveSize(U.dp(getContext(), 200), w), U.dp(getContext(), 14));
        }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), cy = getHeight() / 2f, d = U.dp(getContext(), 4), gap = U.dp(getContext(), 10);
            p.setAlpha(110);
            c.drawLine(0, cy, w / 2 - gap, cy, p);
            c.drawLine(w / 2 + gap, cy, w, cy, p);
            p.setAlpha(255);
            Path path = new Path();
            path.moveTo(w / 2, cy - d); path.lineTo(w / 2 + d, cy); path.lineTo(w / 2, cy + d); path.lineTo(w / 2 - d, cy); path.close();
            c.drawPath(path, p);
        }
    }

    static final class Star extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int size;
        Star(Context c, int sizeDp, int color, int alpha) {
            super(c); size = U.dp(c, sizeDp);
            p.setStyle(Paint.Style.STROKE); p.setColor(color); p.setAlpha(alpha); p.setStrokeWidth(Math.max(1f, U.dp(c, 1f)));
        }
        @Override protected void onMeasure(int w, int h) { setMeasuredDimension(size, size); }
        @Override protected void onDraw(Canvas c) {
            float cx = size / 2f, r = size * 0.46f;
            star(c, cx, cx, r, p);
            c.drawCircle(cx, cx, r * 0.55f, p);
            star(c, cx, cx, r * 0.42f, p);
        }
    }

    static final class Dot extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int size;
        Dot(Context c, int sizeDp, int color) { super(c); size = U.dp(c, sizeDp); p.setColor(color); }
        @Override protected void onMeasure(int w, int h) { setMeasuredDimension(size, size); }
        @Override protected void onDraw(Canvas c) { c.drawCircle(size / 2f, size / 2f, size / 2f, p); }
    }

    static final class Progress extends View {
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG), fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        float frac = 0f;
        Progress(Context c) {
            super(c);
            track.setColor(0x33FFFFFF); fill.setColor(U.MINT);
        }
        void set(float f) { frac = Math.max(0f, Math.min(1f, f)); invalidate(); }
        @Override protected void onMeasure(int w, int h) { setMeasuredDimension(resolveSize(U.dp(getContext(), 100), w), U.dp(getContext(), 8)); }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), cy = getHeight() / 2f, th = U.dp(getContext(), 2);
            boolean rtl = getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
            c.drawRect(0, cy - th / 2, w, cy + th / 2, track);
            float x = frac * w;
            if (rtl) {
                c.drawRect(w - x, cy - th / 2, w, cy + th / 2, fill);
                c.drawCircle(w - x, cy, U.dp(getContext(), 3), fill);
            } else {
                c.drawRect(0, cy - th / 2, x, cy + th / 2, fill);
                c.drawCircle(x, cy, U.dp(getContext(), 3), fill);
            }
        }
    }
}
