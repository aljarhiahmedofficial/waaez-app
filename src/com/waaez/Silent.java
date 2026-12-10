package com.waaez;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.os.Build;
import android.provider.Settings;

/**
 * Silent for the iqama window that follows a prayer time.
 *
 * The rule this class is built around: never take the phone-wide ringer away unless the way back is
 * already armed. The end alarm is set before the ringer is touched, and if that alarm cannot be set the
 * phone is left alone. The saved state stays until a restore actually succeeded, so a failed restore is
 * retried instead of being forgotten. If the user changes the ringer mode during the window, that choice
 * wins and the app only drops its own state.
 */
final class Silent {
    private static final String K_ON = "sil_on", K_MIN = "sil_min", K_ORIG = "sil_orig",
        K_END = "sil_end", K_SET = "sil_set", K_TRIES = "sil_tries";
    /** The backup alarm fires this long after the window ends. */
    private static final long BACKUP_MS = 5 * 60000L;
    /** A window whose end was never reached is still worth undoing inside this span. */
    private static final long RECOVER_MS = 24 * 3600 * 1000L;
    private static final int RC_MAIN = 18000, RC_BACKUP = 18001;

    static boolean on(Context c) { return Store.b(c, K_ON, false); }

    static void setOn(Context c, boolean v) {
        Store.put(c, K_ON, v);
        if (!v) restoreNow(c);
    }

    static int minutes(Context c) { return Store.i(c, K_MIN, 15) == 30 ? 30 : 15; }

    static void setMinutes(Context c, int m) { Store.put(c, K_MIN, m == 30 ? 30 : 15); }

    static String minLabel(int m) { return Lang.t(m == 30 ? "sil_30" : "sil_15"); }

    /** True when the system lets the app change the ringer mode, which needs Do Not Disturb access. */
    static boolean allowed(Context c) {
        if (Build.VERSION.SDK_INT < 23) return true;
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            return nm != null && nm.isNotificationPolicyAccessGranted();
        } catch (Throwable e) { return false; }
    }

    /** True when both the access and a reliable end alarm are available, so silencing is safe. */
    static boolean canSilence(Context c) { return allowed(c) && Scheduler.canExact(c); }

    /** True while a silent window is running. */
    static boolean active(Context c) { return Store.l(c, K_END, 0) > System.currentTimeMillis(); }

    /** Says why the access is needed, then opens the system screen that grants it. */
    static void requestAccess(final Activity a) {
        try {
            new AlertDialog.Builder(a, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(Lang.t("sil_perm_title"))
                .setMessage(Lang.t("sil_perm_msg"))
                .setPositiveButton(Lang.t("sil_perm_open"), (d, w) -> {
                    try { a.startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)); }
                    catch (Throwable e) { }
                })
                .setNegativeButton(Lang.t("cancel"), null)
                .show();
        } catch (Throwable e) { }
    }

    /**
     * Silences the phone for this prayer's window. Sunrise (index 1) has no adhan, so it never silences.
     * Returns true when the phone is silent because of this call.
     */
    static boolean begin(Context c, int idx) {
        if (idx < 0 || idx > 5 || idx == 1) return false;
        if (!on(c)) return false;
        return startWindow(c, minutes(c));
    }

    /** The one-minute test from the settings: same path as a prayer, so it proves the real behaviour. */
    static boolean test(Context c) { return startWindow(c, 1); }

    private static boolean startWindow(Context c, int mins) {
        if (!canSilence(c)) return false;
        AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        if (am == null) return false;
        boolean running = active(c);
        int orig = AudioManager.RINGER_MODE_NORMAL;
        if (!running) {
            // reading the current mode has no side effect, so it is safe to do before arming
            try { orig = am.getRingerMode(); } catch (Throwable e) { return false; }
        }
        long end = System.currentTimeMillis() + mins * 60000L;
        if (running) end = Math.max(end, Store.l(c, K_END, 0));
        // arm first: no end alarm, no silencing
        if (!armEnd(c, end)) return false;
        if (!running) {
            Store.put(c, K_ORIG, orig);
            Store.put(c, K_SET, AudioManager.RINGER_MODE_SILENT);
            Store.put(c, K_TRIES, 0);
        }
        Store.putL(c, K_END, end);
        int set = Store.i(c, K_SET, AudioManager.RINGER_MODE_SILENT);
        try {
            if (am.getRingerMode() != set) am.setRingerMode(set);
        } catch (Throwable e) {
            // the ringer never changed, so drop the alarm and the state with it
            disarm(c);
            clearState(c);
            return false;
        }
        return true;
    }

    /** The end alarm: puts the phone back the way it was, or re-arms itself if it fired early. */
    static void finish(Context c) {
        long end = Store.l(c, K_END, 0);
        if (end == 0) return;
        if (end > System.currentTimeMillis() + 2000L) { armEnd(c, end); return; }
        restoreNow(c);
    }

    /**
     * Puts the ringer mode back to what it was before the window, but only when the phone is still in the
     * mode this class set. If the user changed it themselves, that choice stands and only our state goes.
     * The state is kept until a restore actually succeeded, so a failure is retried rather than lost.
     */
    static void restoreNow(Context c) {
        long end = Store.l(c, K_END, 0);
        if (end == 0) return;
        AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        if (am == null) { retryLater(c); return; }
        int set = Store.i(c, K_SET, AudioManager.RINGER_MODE_SILENT);
        int orig = Store.i(c, K_ORIG, AudioManager.RINGER_MODE_NORMAL);
        int cur;
        try { cur = am.getRingerMode(); } catch (Throwable e) { retryLater(c); return; }
        if (cur != set) {
            // the user picked a mode of their own during the window: leave it alone
            disarm(c);
            clearState(c);
            return;
        }
        boolean ok;
        try {
            if (cur != orig) am.setRingerMode(orig);
            ok = am.getRingerMode() == orig;
        } catch (Throwable e) { ok = false; }
        if (ok) {
            disarm(c);
            clearState(c);
        } else {
            retryLater(c);
        }
    }

    /**
     * After a reboot, an app update, the watchdog or a launch: a window that is still running is applied
     * again, and a window that is over is restored. When the end alarm can no longer be armed, the phone
     * is put back now instead of being left silent without a way out.
     */
    static void onBoot(Context c) {
        long end = Store.l(c, K_END, 0);
        if (end == 0) return;
        long now = System.currentTimeMillis();
        if (end > now) {
            if (on(c) && canSilence(c) && armEnd(c, end)) {
                AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
                int set = Store.i(c, K_SET, AudioManager.RINGER_MODE_SILENT);
                try {
                    if (am != null && am.getRingerMode() != set) am.setRingerMode(set);
                } catch (Throwable e) { }
            } else {
                restoreNow(c);
            }
            return;
        }
        if (now - end < RECOVER_MS) restoreNow(c);
        else { disarm(c); clearState(c); }
    }

    private static void retryLater(Context c) {
        int tries = Store.i(c, K_TRIES, 0) + 1;
        Store.put(c, K_TRIES, tries);
        long wait = Math.min(60000L * tries, 10 * 60000L);
        armEnd(c, System.currentTimeMillis() + wait);
    }

    private static void clearState(Context c) {
        Store.putL(c, K_END, 0);
        Store.put(c, K_TRIES, 0);
        try {
            Store.sp(c).edit().remove(K_ORIG).remove(K_SET).apply();
        } catch (Throwable e) { }
    }

    private static PendingIntent pi(Context c, int rc) {
        Intent in = new Intent(c, SilentReceiver.class).setAction("com.waaez.SILENT_END");
        int fl = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        return PendingIntent.getBroadcast(c, rc, in, fl);
    }

    /**
     * Arms the end of the window: an exact alarm, which must succeed, plus an inexact backup that survives
     * losing the exact-alarm permission mid-window. Returns false when the exact alarm cannot be set, and
     * then the caller must not silence the phone at all.
     */
    private static boolean armEnd(Context c, long end) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return false;
        PendingIntent main = pi(c, RC_MAIN), backup = pi(c, RC_BACKUP);
        try { am.cancel(main); } catch (Throwable e) { }
        try { am.cancel(backup); } catch (Throwable e) { }
        boolean exact;
        try {
            if (Build.VERSION.SDK_INT >= 23) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, main);
            else am.setExact(AlarmManager.RTC_WAKEUP, end, main);
            exact = true;
        } catch (Throwable e) {
            exact = false;
        }
        // even without the exact alarm, a late restore is better than none at all
        try { am.set(AlarmManager.RTC_WAKEUP, end + BACKUP_MS, backup); } catch (Throwable e) { }
        return exact;
    }

    private static void disarm(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        try { am.cancel(pi(c, RC_MAIN)); } catch (Throwable e) { }
        try { am.cancel(pi(c, RC_BACKUP)); } catch (Throwable e) { }
    }
}
