package com.waaez;

import android.content.Context;
import java.util.Calendar;
import java.util.SimpleTimeZone;
import java.util.TimeZone;

/** Context-aware wrapper around Astro: times in epoch millis, DST toggle, next prayer. */
final class PrayerCalc {
    static final String[] KEYS = {"fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha"};
    static final int[] PRAYERS = {0, 2, 3, 4, 5};

    static TimeZone zone(Context c) {
        TimeZone tz;
        String id = Store.s(c, "tz", "");
        if (id.length() > 0) tz = TimeZone.getTimeZone(id); else tz = TimeZone.getDefault();
        if (Store.b(c, "dst", true)) return tz;
        return new SimpleTimeZone(tz.getRawOffset(), "STD");
    }

    /** Six prayer instants (millis, rounded to the minute) for today + dayOffset. 0 if undefined. */
    static long[] timesFor(Context c, int dayOffset) {
        TimeZone z = zone(c);
        Calendar cal = Calendar.getInstance(z);
        cal.setTimeInMillis(System.currentTimeMillis() + dayOffset * 86400000L);
        int y = cal.get(Calendar.YEAR), m = cal.get(Calendar.MONTH), d = cal.get(Calendar.DAY_OF_MONTH);
        cal.set(Calendar.HOUR_OF_DAY, 12); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0);
        double off = z.getOffset(cal.getTimeInMillis()) / 3600000.0;
        double[] h = Astro.times(Store.lat(c), Store.lon(c), y, m + 1, d, off, Store.i(c, "method", 0));
        Calendar u = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        u.clear(); u.set(y, m, d);
        long base = u.getTimeInMillis() - Math.round(off * 3600000.0);
        long[] r = new long[6];
        for (int i = 0; i < 6; i++) {
            if (Double.isNaN(h[i])) r[i] = 0; else r[i] = base + Math.round(h[i] * 60.0) * 60000L;
        }
        return r;
    }

    /** {index, nextMillis, prevMillis} of the next of the five prayers. */
    static long[] next(Context c) {
        long now = System.currentTimeMillis();
        long[] t = timesFor(c, 0);
        long prev = 0;
        for (int i : PRAYERS) {
            if (t[i] > now) {
                if (prev == 0) { long[] y = timesFor(c, -1); prev = y[5]; }
                return new long[]{i, t[i], prev};
            }
            prev = t[i];
        }
        long[] tm = timesFor(c, 1);
        return new long[]{0, tm[0], t[5]};
    }

    static String clock(Context c, long millis) {
        if (millis <= 0) return "--:--";
        Calendar cal = Calendar.getInstance(zone(c));
        cal.setTimeInMillis(millis);
        int h = cal.get(Calendar.HOUR_OF_DAY), mi = cal.get(Calendar.MINUTE);
        int h12 = h % 12 == 0 ? 12 : h % 12;
        String s = h12 + ":" + (mi < 10 ? "0" : "") + mi;
        return Lang.dig(s) + " " + Lang.t(h < 12 ? "am" : "pm");
    }

    static String remaining(long ms) {
        long mins = Math.max(0, (ms + 59000) / 60000);
        long h = mins / 60, m = mins % 60;
        if (Lang.ar()) {
            if (h > 0) return "باقي " + Lang.num(h) + " ساعة و" + Lang.num(m) + " دقيقة";
            return "باقي " + Lang.num(m) + " دقيقة";
        }
        if (h > 0) return h + " h " + m + " min left";
        return m + " min left";
    }

    static final String[] AR_DAYS = {"الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"};
    static final String[] EN_DAYS = {"Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"};
    static final String[] AR_M = {"يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"};
    static final String[] EN_M = {"January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"};
    static final String[] AR_H = {"محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"};
    static final String[] EN_H = {"Muharram", "Safar", "Rabi' al-awwal", "Rabi' al-thani", "Jumada al-awwal", "Jumada al-thani", "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"};

    /** Hijri line, e.g. "السبت ٢٥ جمادى الآخرة ١٤٤٨ هـ". */
    static String hijriLine(Context c) {
        Calendar cal = Calendar.getInstance(zone(c));
        Calendar u = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        u.clear(); u.set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        int[] h = Astro.hijri(u.getTimeInMillis() / 86400000L, Store.i(c, "hadj", 0));
        int wd = cal.get(Calendar.DAY_OF_WEEK) - 1;
        String mn = (Lang.ar() ? AR_H : EN_H)[Math.max(0, Math.min(11, h[1] - 1))];
        String day = (Lang.ar() ? AR_DAYS : EN_DAYS)[wd];
        return day + " " + Lang.num(h[2]) + " " + mn + " " + Lang.num(h[0]) + " " + Lang.t("hijri_suffix");
    }

    static String gregLine(Context c) {
        Calendar cal = Calendar.getInstance(zone(c));
        String mn = (Lang.ar() ? AR_M : EN_M)[cal.get(Calendar.MONTH)];
        return Lang.num(cal.get(Calendar.DAY_OF_MONTH)) + " " + mn + " " + Lang.num(cal.get(Calendar.YEAR));
    }
}
