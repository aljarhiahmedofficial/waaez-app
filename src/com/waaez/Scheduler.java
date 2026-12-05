package com.waaez;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;
import java.util.List;

/** Schedules prayer alarms (2 days rolling window), salawat reminders and adhkar set times. */
final class Scheduler {
    static final long IQAMA_MS = 10 * 60000L;

    private static PendingIntent pi(Context c, int type, int idx, int day) {
        Intent in = new Intent(c, AlarmReceiver.class);
        in.setAction("com.waaez.PRAYER");
        in.putExtra("type", type);
        in.putExtra("idx", idx);
        int f = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        return PendingIntent.getBroadcast(c, type * 1000 + day * 10 + idx + 1, in, f);
    }

    private static void set(Context c, AlarmManager am, long at, PendingIntent p) {
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
            } else if (Build.VERSION.SDK_INT >= 23) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, at, p);
            }
        } catch (SecurityException e) {
            try {
                if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
                else am.set(AlarmManager.RTC_WAKEUP, at, p);
            } catch (Throwable e2) { }
        }
    }

    static void scheduleAll(Context c) {
        Lang.init(c);
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        for (int d = 0; d < 3; d++) for (int t = 0; t < 3; t++) for (int i = 0; i < 6; i++) {
            try { am.cancel(pi(c, t, i, d)); } catch (Throwable e) { }
        }
        if (!Store.b(c, "onboarded", false) || !Store.hasLocation(c)) return;
        long now = System.currentTimeMillis();
        for (int d = 0; d < 2; d++) {
            long[] t = PrayerCalc.timesFor(c, d);
            for (int i = 0; i < 6; i++) {
                if (t[i] <= 0 || !Store.prayerOn(c, i)) continue;
                if (t[i] > now) set(c, am, t[i], pi(c, 0, i, d));
                long preMs = Store.preMin(c, i) * 60000L;
                if (i != 1 && Store.pre(c, i) && t[i] - preMs > now) set(c, am, t[i] - preMs, pi(c, 1, i, d));
                if (i != 1 && Store.iqama(c, i) && t[i] + IQAMA_MS > now) set(c, am, t[i] + IQAMA_MS, pi(c, 2, i, d));
            }
        }
    }

    private static PendingIntent salPi(Context c) {
        Intent in = new Intent(c, SalawatReceiver.class);
        in.setAction("com.waaez.SALAWAT");
        int f = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        return PendingIntent.getBroadcast(c, 9000, in, f);
    }

    static void scheduleSalawat(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent p = salPi(c);
        am.cancel(p);
        if (!Store.b(c, "sal_on", false)) return;
        long at = System.currentTimeMillis() + Store.i(c, "sal_min", 60) * 60000L;
        try {
            if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
            else am.set(AlarmManager.RTC_WAKEUP, at, p);
        } catch (Throwable e) { }
    }

    // ---- adhkar sets ----

    private static PendingIntent adhkarPi(Context c, String catId) {
        Intent in = new Intent(c, AdhkarReceiver.class);
        in.setAction("com.waaez.ADHKAR");
        in.putExtra("cat", catId);
        int f = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        return PendingIntent.getBroadcast(c, 12000 + Math.abs(catId.hashCode() % 4000), in, f);
    }

    /** Next run of one set, in epoch millis. mode 0 = fixed clock time, 1..6 = prayer index + 1. */
    static long adhkarNext(Context c, String catId) {
        int mode = Store.i(c, "adh_mode_" + catId, Adhkar.defaultMode(catId));
        long now = System.currentTimeMillis();
        if (mode == 0) {
            int min = Store.i(c, "adh_min_" + catId, 7 * 60);
            if (min < 0 || min > 1439) min = 7 * 60;
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(now);
            cal.set(Calendar.HOUR_OF_DAY, min / 60);
            cal.set(Calendar.MINUTE, min % 60);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            long t = cal.getTimeInMillis();
            if (t <= now) t += 86400000L;
            return t;
        }
        int pi = Math.max(0, Math.min(5, mode - 1));
        int off = Store.i(c, "adh_off_" + catId, 20);
        long t = PrayerCalc.timesFor(c, 0)[pi];
        if (t > 0) t += off * 60000L;
        if (t <= now) {
            long t2 = PrayerCalc.timesFor(c, 1)[pi];
            if (t2 > 0) t = t2 + off * 60000L;
        }
        return t > now ? t : now + 60000L;
    }

    static void scheduleAdhkar(Context c, String catId) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null || catId == null || catId.length() == 0) return;
        PendingIntent p = adhkarPi(c, catId);
        try { am.cancel(p); } catch (Throwable e) { }
        if (!Adhkar.isScheduledSet(catId)) return;
        if (!Store.b(c, "adh_on_" + catId, false)) return;
        set(c, am, adhkarNext(c, catId), p);
    }

    static void scheduleAllAdhkar(Context c) {
        Lang.init(c);
        List<Adhkar.Cat> all = Adhkar.all(c);
        for (Adhkar.Cat cat : all) {
            try { scheduleAdhkar(c, cat.id); } catch (Throwable e) { }
        }
    }

    private static PendingIntent mawaizPi(Context c) {
        Intent in = new Intent(c, MawaizReceiver.class);
        in.setAction("com.waaez.MAWAIZ");
        int f = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        return PendingIntent.getBroadcast(c, 14000, in, f);
    }

    static void scheduleMawaiz(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent p = mawaizPi(c);
        try { am.cancel(p); } catch (Throwable e) { }
        if (!Store.b(c, "mw_on", false)) return;
        int min = Store.i(c, "mw_min", 180);
        if (min < 5) min = 5;
        set(c, am, System.currentTimeMillis() + min * 60000L, p);
    }
}
