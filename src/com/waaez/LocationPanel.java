package com.waaez;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;

/** Reusable location chooser (automatic / manual country+governorate). */
final class LocationPanel {
    private final BaseActivity a;
    private final Runnable onDone;
    private final LinearLayout view;
    private final TextView status;
    private final Handler h = new Handler(Looper.getMainLooper());
    private LocationListener pending;
    private boolean finished;

    LocationPanel(BaseActivity act, Runnable done) {
        a = act; onDone = done;
        view = new LinearLayout(a);
        view.setOrientation(LinearLayout.VERTICAL);
        status = U.tv(a, "", 16, U.CREAM, U.plex(a));
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, U.dp(a, 8), 0, U.dp(a, 14));
        view.addView(status, U.lp(U.MATCH, U.WRAP));
        view.addView(button(Lang.t("loc_auto"), true, () -> auto()), U.lpm(a, U.MATCH, U.WRAP, 0, 4, 0, 4));
        view.addView(button(Lang.t("loc_manual"), false, () -> manual()), U.lpm(a, U.MATCH, U.WRAP, 0, 4, 0, 4));
        refreshStatus();
    }

    LinearLayout view() { return view; }

    private TextView button(String t, boolean primary, Runnable r) {
        TextView b = U.tv(a, t, 17, primary ? 0xFF090B10 : U.GOLD, U.plexMed(a));
        b.setGravity(Gravity.CENTER);
        b.setBackground(primary ? U.shape(a, U.GOLD, 26, 0, 0) : U.shape(a, 0, 26, 0x66D4AF67, 1));
        b.setPadding(0, U.dp(a, 14), 0, U.dp(a, 14));
        b.setOnClickListener(v -> r.run());
        return b;
    }

    void refreshStatus() {
        if (Store.hasLocation(a)) status.setText(Lang.t("loc_current") + Store.locName(a));
        else status.setText(Lang.t("loc_none"));
    }

    private AlertDialog.Builder dlg() { return new AlertDialog.Builder(a, android.R.style.Theme_Material_Dialog_Alert); }

    // ---- manual ----
    private void manual() {
        final List<Locations.Country> cs = Locations.all();
        String[] names = new String[cs.size()];
        for (int i = 0; i < names.length; i++) names[i] = Locations.name(cs.get(i));
        dlg().setTitle(Lang.t("pick_country")).setItems(names, (d, w) -> pickState(cs.get(w))).show();
    }

    private void pickState(final Locations.Country c) {
        String[] names = new String[c.places.size()];
        for (int i = 0; i < names.length; i++) names[i] = Locations.name(c.places.get(i));
        dlg().setTitle(Lang.t("pick_state")).setItems(names, (d, w) -> {
            Locations.Place p = c.places.get(w);
            Store.setLocation(a, p.lat, p.lon, p.ar + "|" + p.en, c.tz, false);
            Store.put(a, "country", c.code);
            finish();
        }).show();
    }

    // ---- automatic ----
    private boolean hasPerm() {
        if (Build.VERSION.SDK_INT < 23) return true;
        return a.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            || a.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void auto() {
        finished = false;
        if (!hasPerm()) {
            a.permCb = () -> { if (hasPerm()) fetch(); else status.setText(Lang.t("loc_failed")); };
            a.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 3);
            return;
        }
        fetch();
    }

    private void fetch() {
        status.setText(Lang.t("loc_finding"));
        try {
            final LocationManager lm = (LocationManager) a.getSystemService(Context.LOCATION_SERVICE);
            Location best = null;
            for (String p : lm.getProviders(true)) {
                Location l = null;
                try { l = lm.getLastKnownLocation(p); } catch (SecurityException e) { }
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            }
            if (best != null) { found(best); return; }
            String prov = null;
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) prov = LocationManager.NETWORK_PROVIDER;
            else if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) prov = LocationManager.GPS_PROVIDER;
            if (prov == null) { status.setText(Lang.t("loc_failed")); return; }
            pending = new LocationListener() {
                @Override public void onLocationChanged(Location l) { h.removeCallbacksAndMessages(null); pending = null; found(l); }
                @Override public void onStatusChanged(String p, int s, Bundle e) { }
                @Override public void onProviderEnabled(String p) { }
                @Override public void onProviderDisabled(String p) { }
            };
            lm.requestSingleUpdate(prov, pending, Looper.getMainLooper());
            h.postDelayed(() -> {
                if (pending != null) {
                    try { lm.removeUpdates(pending); } catch (Throwable e) { }
                    pending = null;
                    status.setText(Lang.t("loc_failed"));
                }
            }, 30000);
        } catch (Throwable e) {
            status.setText(Lang.t("loc_failed"));
        }
    }

    private void found(final Location l) {
        if (finished) return;
        final double lat = l.getLatitude(), lon = l.getLongitude();
        String near = Locations.nearest(lat, lon, 150);
        Store.setLocation(a, lat, lon, near == null ? "" : near, "", true);
        // better name from the geocoder (may need network); optional
        new Thread(() -> {
            try {
                if (Geocoder.isPresent()) {
                    List<Address> r = new Geocoder(a, Lang.locale()).getFromLocation(lat, lon, 1);
                    if (r != null && !r.isEmpty()) {
                        Address ad = r.get(0);
                        String n = ad.getLocality();
                        if (n == null) n = ad.getSubAdminArea();
                        if (n == null) n = ad.getAdminArea();
                        if (n != null && n.length() > 0) Store.put(a, "loc_name", n);
                    }
                }
            } catch (Throwable e) { }
        }).start();
        finish();
    }

    private void finish() {
        finished = true;
        refreshStatus();
        Toast.makeText(a, Lang.t("loc_saved"), Toast.LENGTH_SHORT).show();
        try { Scheduler.scheduleAll(a); } catch (Throwable e) { }
        if (onDone != null) onDone.run();
    }

    void destroy() {
        h.removeCallbacksAndMessages(null);
        try {
            if (pending != null) ((LocationManager) a.getSystemService(Context.LOCATION_SERVICE)).removeUpdates(pending);
        } catch (Throwable e) { }
        pending = null;
    }
}
