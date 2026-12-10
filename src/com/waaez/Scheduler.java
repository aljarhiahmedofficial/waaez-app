package com.waaez;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;
import java.util.List;

/**
 * Every timed reminder goes through an exact alarm: AlarmManager.setExactAndAllowWhileIdle, the only
 * scheduling API that still fires in Doze and while the app is closed.
 *
 * Why not the alternatives: WorkManager's shortest repeating interval is 15 minutes and it runs inside
 * a deferred window, so it cannot deliver a 2-minute salawat reminder or an adhan at a fixed second. A
 * permanent foreground service would keep a notification on screen all day and drain the battery for
 * something needed a few times a day. So the chain is: exact alarm -> receiver posts the notification ->
 * receiver schedules the next exact alarm, with the boot receiver rebuilding everything after a reboot
 * or an app update, and a 6-hour watchdog that re-registers the chain if a vendor ROM dropped one.
 */
final class Scheduler {
    static final long IQAMA_MS = 10 * 60000L;
    /** Re-registers every reminder this often in case a vendor ROM dropped an alarm. */
    static final long WATCHDOG_MS = 6 * 3600 * 1000L;
    /** One background update check a day. */
    static final long UPDATE_EVERY_MS = 24 * 3600 * 1000L;
    static final int PREP_TIMEOUT_MS = 20000;
    /** The evening fasting reminder fires this long after Maghrib. It is fixed: the feature has no settings. */
    static final long FAST_AFTER_MAGHRIB_MS = 5 * 60000L;

    private static int flags() {
        return PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
    }

    /** True when the system will honour an exact alarm (automatic on 13+, a user grant on 12). */
    static boolean canExact(Context c) {
        if (Build.VERSION.SDK_INT < 31) return true;
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            return am == null || am.canScheduleExactAlarms();
        } catch (Throwable e) { return true; }
    }

    /** Exact when allowed; otherwise the closest wake-up the system will still accept. */
    private static void set(Context c, AlarmManager am, long at, PendingIntent p) {
        try {
            if (Build.VERSION.SDK_INT >= 23) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
            else am.setExact(AlarmManager.RTC_WAKEUP, at, p);
        } catch (SecurityException e) {
            try {
                if (Build.VERSION.SDK_INT >= 23) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
                else am.set(AlarmManager.RTC_WAKEUP, at, p);
            } catch (Throwable e2) { }
        } catch (Throwable e) {
            try { am.set(AlarmManager.RTC_WAKEUP, at, p); } catch (Throwable e2) { }
        }
    }

    private static PendingIntent pi(Context c, int type, int idx, int day) {
        Intent in = new Intent(c, AlarmReceiver.class);
        in.setAction("com.waaez.PRAYER");
        in.putExtra("type", type);
        in.putExtra("idx", idx);
        return PendingIntent.getBroadcast(c, type * 1000 + day * 10 + idx + 1, in, flags());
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
            long[] t;
            try { t = PrayerCalc.timesFor(c, d); } catch (Throwable e) { continue; }
            if (t == null || t.length < 6) continue;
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
        return PendingIntent.getBroadcast(c, 9000, in, flags());
    }

    static void scheduleSalawat(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent p = salPi(c);
        try { am.cancel(p); } catch (Throwable e) { }
        if (!Store.b(c, "sal_on", false)) return;
        int min = Store.i(c, "sal_min", 60);
        if (min < 2) min = 2;
        long at = System.currentTimeMillis() + min * 60000L;
        set(c, am, at, p);
        Store.putL(c, "sal_next", at);
    }

    /** One test notification a minute from now, so the user can close the app and see it arrive. */
    static void testReminder(Context c, int seconds) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent in = new Intent(c, SalawatReceiver.class);
        in.setAction("com.waaez.TEST");
        PendingIntent p = PendingIntent.getBroadcast(c, 16000, in, flags());
        try { am.cancel(p); } catch (Throwable e) { }
        set(c, am, System.currentTimeMillis() + seconds * 1000L, p);
    }

    private static PendingIntent watchdogPi(Context c) {
        Intent in = new Intent(c, BootReceiver.class);
        in.setAction("com.waaez.WATCHDOG");
        return PendingIntent.getBroadcast(c, 15000, in, flags());
    }

    static void scheduleWatchdog(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent p = watchdogPi(c);
        try { am.cancel(p); } catch (Throwable e) { }
        set(c, am, System.currentTimeMillis() + WATCHDOG_MS, p);
    }

    private static PendingIntent updatePi(Context c) {
        Intent in = new Intent(c, UpdateReceiver.class);
        in.setAction("com.waaez.UPDATE_CHECK");
        return PendingIntent.getBroadcast(c, 16001, in, flags());
    }

    private static PendingIntent fastingPi(Context c) {
        Intent in = new Intent(c, FastingReceiver.class);
        in.setAction("com.waaez.FASTING");
        return PendingIntent.getBroadcast(c, 17000, in, flags());
    }

    /**
     * The next evening fasting reminder: shortly after Maghrib, from the Maghrib time the app already
     * computes. No setting changes it. Without a saved location there is no Maghrib time, so it falls
     * back to 20:00 local rather than firing at an arbitrary moment.
     */
    static long fastingAt(Context c) {
        long now = System.currentTimeMillis();
        long at = 0;
        try {
            long m = PrayerCalc.timesFor(c, 0)[4];
            if (m > 0) at = m + FAST_AFTER_MAGHRIB_MS;
            if (at <= now) {
                long m2 = PrayerCalc.timesFor(c, 1)[4];
                if (m2 > 0) at = m2 + FAST_AFTER_MAGHRIB_MS;
            }
        } catch (Throwable e) { at = 0; }
        if (at <= now) {
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.HOUR_OF_DAY, 20);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            at = cal.getTimeInMillis();
            if (at <= now) at += 86400000L;
        }
        return at;
    }

    static void scheduleFasting(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent p = fastingPi(c);
        try { am.cancel(p); } catch (Throwable e) { }
        set(c, am, fastingAt(c), p);
    }

    /**
     * The daily background update check. A launch keeps a check that is still ahead instead of pushing it
     * back 24 hours on every open, so opening the app every day cannot starve it.
     */
    static void scheduleUpdateCheck(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        long now = System.currentTimeMillis();
        if (Store.l(c, "upd_next", 0) > now + 60000L) return;
        PendingIntent p = updatePi(c);
        try { am.cancel(p); } catch (Throwable e) { }
        long at = now + UPDATE_EVERY_MS;
        set(c, am, at, p);
        Store.putL(c, "upd_next", at);
    }

    /** Everything, in the order a boot, an update or the watchdog needs it. */
    static void scheduleEverything(Context c) {
        Lang.init(c);
        try { Notif.ensureChannels(c); } catch (Throwable e) { }
        try { scheduleAll(c); } catch (Throwable e) { }
        try { scheduleSalawat(c); } catch (Throwable e) { }
        try { scheduleAllAdhkar(c); } catch (Throwable e) { }
        try { scheduleMawaiz(c); } catch (Throwable e) { }
        try { scheduleWatchdog(c); } catch (Throwable e) { }
        try { scheduleUpdateCheck(c); } catch (Throwable e) { }
        try { scheduleFasting(c); } catch (Throwable e) { }
        try { Silent.onBoot(c); } catch (Throwable e) { }
        Store.putL(c, "sched_at", System.currentTimeMillis());
    }

    // ---- adhkar sets ----

    private static PendingIntent adhkarPi(Context c, String catId) {
        Intent in = new Intent(c, AdhkarReceiver.class);
        in.setAction("com.waaez.ADHKAR");
        in.putExtra("cat", catId);
        return PendingIntent.getBroadcast(c, 12000 + Math.abs(catId.hashCode() % 4000), in, flags());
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
        return PendingIntent.getBroadcast(c, 14000, in, flags());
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
