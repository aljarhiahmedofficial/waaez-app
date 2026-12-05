package com.waaez;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** القبلة: bearing and distance to the Kaaba, with a compass rose driven by the phone's sensors. */
public class QiblaActivity extends BaseActivity implements SensorEventListener {
    private static final double KA_LAT = 21.4225, KA_LON = 39.8262;

    private TextView degTx, distTx, stateTx, accTx, locTx;
    private Rose rose;
    private SensorManager sm;
    private float azimuth = Float.NaN;
    private float[] rot = new float[9], orient = new float[3];
    private float[] grav, mag;
    private boolean hasRotation, hasMag;
    private double bearing, distanceKm;
    private boolean aligned;

    static double bearingTo(double lat, double lon) {
        double p1 = Math.toRadians(lat), p2 = Math.toRadians(KA_LAT), dl = Math.toRadians(KA_LON - lon);
        double y = Math.sin(dl) * Math.cos(p2);
        double x = Math.cos(p1) * Math.sin(p2) - Math.sin(p1) * Math.cos(p2) * Math.cos(dl);
        return (Math.toDegrees(Math.atan2(y, x)) + 360) % 360;
    }

    static double distanceKmTo(double lat, double lon) {
        double R = 6371.0088;
        double p1 = Math.toRadians(lat), p2 = Math.toRadians(KA_LAT);
        double dp = p2 - p1, dl = Math.toRadians(KA_LON - lon);
        double a = Math.sin(dp / 2) * Math.sin(dp / 2) + Math.cos(p1) * Math.cos(p2) * Math.sin(dl / 2) * Math.sin(dl / 2);
        return 2 * R * Math.asin(Math.min(1, Math.sqrt(a)));
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("qb_title"));

        boolean hasLoc = Store.hasLocation(this);
        if (hasLoc) {
            bearing = bearingTo(Store.lat(this), Store.lon(this));
            distanceKm = distanceKmTo(Store.lat(this), Store.lon(this));
        }

        locTx = U.tv(this, Lang.t("qb_location") + ": " + Store.locName(this), 15, U.GRAY, U.plex(this));
        locTx.setGravity(Gravity.CENTER);
        col.addView(locTx, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 6));

        degTx = U.tv(this, hasLoc ? String.format(java.util.Locale.US, "%.1f", bearing) + "° " + Lang.t("qb_deg") : "—",
            30, U.GOLD, U.plexBold(this));
        degTx.setGravity(Gravity.CENTER);
        col.addView(degTx, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 2));

        distTx = U.tv(this, hasLoc ? Lang.t("qb_distance") + ": " + Lang.num((int) Math.round(distanceKm)) + " " + Lang.t("qb_km") : "",
            15, U.CREAM, U.plex(this));
        distTx.setGravity(Gravity.CENTER);
        col.addView(distTx, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 10));

        if (!hasLoc) {
            TextView ask = U.tv(this, Lang.t("qb_no_loc"), 16, 0xFF090B10, U.plexBold(this));
            ask.setGravity(Gravity.CENTER);
            ask.setBackground(U.shape(this, U.GOLD, 22, 0, 0));
            ask.setPadding(U.dp(this, 16), U.dp(this, 13), U.dp(this, 16), U.dp(this, 13));
            ask.setOnClickListener(v -> startActivity(new Intent(this, LocationActivity.class)));
            col.addView(ask, U.lpm(this, U.MATCH, U.WRAP, 0, 0, 0, 12));
        }

        rose = new Rose(this);
        col.addView(rose, U.lpm(this, U.MATCH, U.dp(this, 300), 0, 4, 0, 8));

        stateTx = U.tv(this, Lang.t("qb_hint"), 17, U.MINT, U.plexMed(this));
        stateTx.setGravity(Gravity.CENTER);
        col.addView(stateTx, U.lpm(this, U.MATCH, U.WRAP, 0, 4, 0, 4));

        accTx = U.tv(this, "", 14, 0xFFE8C07A, U.plex(this));
        accTx.setGravity(Gravity.CENTER);
        col.addView(accTx, U.lpm(this, U.MATCH, U.WRAP, 0, 4, 0, 0));

        sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        Sensor rv = sm == null ? null : sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        Sensor ac = sm == null ? null : sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        Sensor mg = sm == null ? null : sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        hasRotation = rv != null;
        hasMag = mg != null;
        if (sm == null || (!hasRotation && (ac == null || mg == null))) {
            accTx.setText(Lang.t("qb_no_compass"));
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (sm == null) return;
        try {
            Sensor rv = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
            if (rv != null) sm.registerListener(this, rv, SensorManager.SENSOR_DELAY_UI);
            else {
                Sensor ac = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
                Sensor mg = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
                if (ac != null) sm.registerListener(this, ac, SensorManager.SENSOR_DELAY_UI);
                if (mg != null) sm.registerListener(this, mg, SensorManager.SENSOR_DELAY_UI);
            }
        } catch (Throwable e) { }
    }

    @Override protected void onPause() {
        super.onPause();
        try { if (sm != null) sm.unregisterListener(this); } catch (Throwable e) { }
    }

    @Override public void onSensorChanged(SensorEvent ev) {
        try {
            if (ev.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
                SensorManager.getRotationMatrixFromVector(rot, ev.values);
                SensorManager.getOrientation(rot, orient);
                azimuth = (float) ((Math.toDegrees(orient[0]) + 360) % 360);
            } else if (ev.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
                grav = ev.values.clone();
                if (grav != null && mag != null && SensorManager.getRotationMatrix(rot, null, grav, mag)) {
                    SensorManager.getOrientation(rot, orient);
                    azimuth = (float) ((Math.toDegrees(orient[0]) + 360) % 360);
                }
            } else if (ev.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
                mag = ev.values.clone();
            }
            update();
        } catch (Throwable e) { }
    }

    @Override public void onAccuracyChanged(Sensor s, int acc) {
        try {
            if (s != null && (s.getType() == Sensor.TYPE_MAGNETIC_FIELD || s.getType() == Sensor.TYPE_ROTATION_VECTOR)) {
                if (acc == SensorManager.SENSOR_STATUS_UNRELIABLE || acc == SensorManager.SENSOR_STATUS_ACCURACY_LOW) {
                    accTx.setText(Lang.t("qb_calibrate"));
                } else {
                    accTx.setText("");
                }
            }
        } catch (Throwable e) { }
    }

    private void update() {
        if (rose == null) return;
        if (Float.isNaN(azimuth) || !Store.hasLocation(this)) {
            rose.set(0f, (float) bearing, false);
            rose.invalidate();
            return;
        }
        double diff = Math.abs(((bearing - azimuth) % 360 + 540) % 360 - 180);
        aligned = diff <= 5;
        rose.set(azimuth, (float) bearing, aligned);
        rose.invalidate();
        stateTx.setText(aligned ? Lang.t("qb_aligned") : Lang.t("qb_hint"));
        stateTx.setTextColor(aligned ? U.GOLD : U.MINT);
    }

    /** The compass rose: a dial that turns with the phone, a gold marker at the Qibla bearing. */
    static class Rose extends View {
        private float azimuth = 0f, bearing = 0f;
        private boolean aligned;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), t = new Paint(Paint.ANTI_ALIAS_FLAG);

        Rose(Context c) { super(c); t.setTypeface(U.plex(c)); t.setTextAlign(Paint.Align.CENTER); }

        void set(float az, float br, boolean al) { azimuth = az; bearing = br; aligned = al; }

        @Override protected void onDraw(Canvas cv) {
            int w = getWidth(), h = getHeight();
            float cx = w / 2f, cy = h / 2f, r = Math.min(w, h) / 2f - U.dp(getContext(), 12);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(U.dp(getContext(), 1.5f));
            p.setColor(0x55D4AF67);
            cv.drawCircle(cx, cy, r, p);
            cv.drawCircle(cx, cy, r * 0.72f, p);
            cv.save();
            cv.rotate(-azimuth, cx, cy);
            // ticks and cardinal points
            for (int i = 0; i < 36; i++) {
                float len = (i % 9 == 0) ? r * 0.12f : r * 0.05f;
                double a = Math.toRadians(i * 10 - 90);
                p.setColor(i % 9 == 0 ? 0xCCD4AF67 : 0x44FFFFFF);
                p.setStrokeWidth(U.dp(getContext(), i % 9 == 0 ? 2f : 1f));
                cv.drawLine(cx + (float) (Math.cos(a) * (r - len)), cy + (float) (Math.sin(a) * (r - len)),
                    cx + (float) (Math.cos(a) * r), cy + (float) (Math.sin(a) * r), p);
            }
            t.setColor(0xFFE8E2D2);
            t.setTextSize(U.dp(getContext(), 15));
            cv.drawText(Lang.t("qb_north"), cx, cy - r * 0.80f + U.dp(getContext(), 5), t);
            cv.drawText("ج", cx + r * 0.86f, cy + U.dp(getContext(), 5), t);
            cv.drawText("ق", cx - r * 0.86f, cy + U.dp(getContext(), 5), t);
            cv.drawText("ج", cx, cy + r * 0.86f, t);
            // qibla marker
            double ba = Math.toRadians(bearing - 90);
            float mx = cx + (float) (Math.cos(ba) * r * 0.72f), my = cy + (float) (Math.sin(ba) * r * 0.72f);
            p.setStyle(Paint.Style.FILL);
            p.setColor(aligned ? 0xFFFFD166 : 0xFFD4AF67);
            cv.drawCircle(mx, my, U.dp(getContext(), aligned ? 12 : 9), p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(U.dp(getContext(), 3));
            p.setColor(aligned ? 0xFFFFD166 : 0x99D4AF67);
            cv.drawLine(cx, cy, mx, my, p);
            cv.restore();
            // fixed pointer at the top of the phone
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF6DE1C4);
            android.graphics.Path path = new android.graphics.Path();
            path.moveTo(cx, cy - r - U.dp(getContext(), 2));
            path.lineTo(cx - U.dp(getContext(), 7), cy - r + U.dp(getContext(), 10));
            path.lineTo(cx + U.dp(getContext(), 7), cy - r + U.dp(getContext(), 10));
            path.close();
            cv.drawPath(path, p);
        }
    }
}
