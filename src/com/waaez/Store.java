package com.waaez;

import android.content.Context;
import android.content.SharedPreferences;

/** All persisted settings. */
final class Store {
    static SharedPreferences sp(Context c) {
        Context a = c.getApplicationContext();
        if (a == null) a = c;
        return a.getSharedPreferences("waaez", 0);
    }
    static String s(Context c, String k, String d) { try { return sp(c).getString(k, d); } catch (Exception e) { return d; } }
    static int i(Context c, String k, int d) { try { return sp(c).getInt(k, d); } catch (Exception e) { return d; } }
    static boolean b(Context c, String k, boolean d) { try { return sp(c).getBoolean(k, d); } catch (Exception e) { return d; } }
    static double d(Context c, String k, double def) {
        try { return Double.parseDouble(sp(c).getString(k, String.valueOf(def))); } catch (Exception e) { return def; }
    }
    static long l(Context c, String k, long d) { try { return sp(c).getLong(k, d); } catch (Exception e) { return d; } }
    static void putL(Context c, String k, long v) { sp(c).edit().putLong(k, v).apply(); }
    static void put(Context c, String k, String v) { sp(c).edit().putString(k, v).apply(); }
    static void put(Context c, String k, int v) { sp(c).edit().putInt(k, v).apply(); }
    static void put(Context c, String k, boolean v) { sp(c).edit().putBoolean(k, v).apply(); }
    static void putD(Context c, String k, double v) { sp(c).edit().putString(k, String.valueOf(v)).apply(); }

    // location
    static boolean hasLocation(Context c) { return sp(c).contains("lat") && sp(c).contains("lon"); }
    static double lat(Context c) { return d(c, "lat", 30.04); }
    static double lon(Context c) { return d(c, "lon", 31.24); }
    static String locName(Context c) {
        String v = s(c, "loc_name", "");
        if (v.length() == 0) return Lang.t("my_location");
        int i = v.indexOf('|');
        if (i < 0) return v;
        return Lang.ar() ? v.substring(0, i) : v.substring(i + 1);
    }
    static void setLocation(Context c, double lat, double lon, String name, String tz, boolean auto) {
        sp(c).edit().putString("lat", String.valueOf(lat)).putString("lon", String.valueOf(lon))
            .putString("loc_name", name == null ? "" : name).putString("tz", tz == null ? "" : tz)
            .putBoolean("auto", auto).apply();
    }

    /**
     * The Hijri date now comes from the Umm al-Qura table, which was one day ahead of the old arithmetic
     * routine the app used, so the old built-in "+1" adjustment is turned off once for installs that still
     * carry it. A user who wants a manual day offset can still set one in the settings.
     */
    static void migrateHijri(Context c) {
        try {
            if (b(c, "hijri_uq", false)) return;
            if (i(c, "hadj", 1) == 1) put(c, "hadj", 0);
            put(c, "hijri_uq", true);
        } catch (Throwable e) { }
    }

    // per prayer settings (index 0..5, 1 = sunrise)
    static String k(int idx, String f) { return "p" + idx + "_" + f; }
    static boolean prayerOn(Context c, int i) { return b(c, k(i, "on"), i != 1); }
    static int vol(Context c, int i) { return i(c, k(i, "vol"), 80); }
    static boolean pre(Context c, int i) { return b(c, k(i, "pre"), false); }

    /** How long before the prayer the reminder fires. */
    static final int[] PRE_MINS = {5, 10, 15, 20, 30, 45, 60};

    static int preMin(Context c, int idx) {
        int v = i(c, k(idx, "pre_min"), 10);
        for (int m : PRE_MINS) if (m == v) return v;
        return 10;
    }

    /**
     * Per-prayer pre-prayer reminder clip. Index 1 is sunrise, which has no reminder, so it is null.
     * Every name is a raw resource bundled with the app, so the reminder works offline.
     */
    static final String[] PRE_SOUNDS = {"pre_fajr", null, "pre_dhuhr", "pre_asr", "pre_maghrib", "pre_isha"};
    /** The single clip every prayer used before, kept as a choice and as the fallback when one is missing. */
    static final String PRE_SOUND_OLD = "pre_reminder";

    static String preSound(Context c, int idx) {
        String def = idx >= 0 && idx < PRE_SOUNDS.length && PRE_SOUNDS[idx] != null ? PRE_SOUNDS[idx] : PRE_SOUND_OLD;
        String v = s(c, k(idx, "pre_sound"), def);
        return v == null || v.length() == 0 ? def : v;
    }

    static void setPreSound(Context c, int idx, String name) {
        if (name == null || name.length() == 0) sp(c).edit().remove(k(idx, "pre_sound")).apply();
        else put(c, k(idx, "pre_sound"), name);
    }

    static String preLabel(Context c, int m) {
        if (Lang.ar()) {
            switch (m) {
                case 5: return "٥ دقائق";
                case 10: return "١٠ دقائق";
                case 15: return "ربع ساعة";
                case 20: return "٢٠ دقيقة";
                case 30: return "نص ساعة";
                case 45: return "٤٥ دقيقة";
                case 60: return "ساعة";
            }
            return Lang.num(m) + " دقيقة";
        }
        if (m == 60) return "1 hour";
        return m + " minutes";
    }
    static String muez(Context c, int i) { return Muezzins.resolve(c, i); }

    /** How the adhan sounds for one prayer: full recording, two takbirs, or a silent notification. */
    static final String[] STYLES = {"full", "two", "notify"};

    static String style(Context c, int i) {
        String v = s(c, k(i, "style"), "full");
        for (String x : STYLES) if (x.equals(v)) return v;
        return "full";
    }
    static boolean dua(Context c, int i) { return b(c, k(i, "dua"), false); }
    static boolean iqama(Context c, int i) { return b(c, k(i, "iq"), false); }
}
