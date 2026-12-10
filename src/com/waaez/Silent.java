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
 * The phone's own ringer mode is saved first and put back exactly as it was when the window ends, so a
 * phone that was already silent stays silent and one on vibrate goes back to vibrate. Only the ringer
 * mode is touched: the alarm stream is separate, so alarms still sound, and the adhan plays on the media
 * stream, so silencing never cuts it off.
 *
 * The end of the window is its own exact alarm, so the phone comes back with the app closed or after the
 * process was killed. A reboot resets the ringer mode, so the boot path re-applies the window when it is
 * still running and clears the state when it is over.
 */
final class Silent {
    private static final String K_ON = "sil_on", K_MIN = "sil_min", K_ORIG = "sil_orig", K_END = "sil_end";
    /** A window that ended while the phone was off is still worth undoing inside this span. */
    private static final long RECOVER_MS = 6 * 3600 * 1000L;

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
        if (!on(c) || !allowed(c)) return false;
        AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        if (am == null) return false;
        // a second prayer inside a running window keeps the first window's original state
        if (!active(c)) {
            int orig = AudioManager.RINGER_MODE_NORMAL;
            try { orig = am.getRingerMode(); } catch (Throwable e) { }
            Store.put(c, K_ORIG, orig);
        }
        try {
            if (am.getRingerMode() != AudioManager.RINGER_MODE_SILENT) am.setRingerMode(AudioManager.RINGER_MODE_SILENT);
        } catch (Throwable e) {
            Store.putL(c, K_END, 0);
            return false;
        }
        scheduleEnd(c, System.currentTimeMillis() + minutes(c) * 60000L);
        return true;
    }

    /** The end alarm: puts the phone back the way it was, or re-arms itself if it fired early. */
    static void finish(Context c) {
        long end = Store.l(c, K_END, 0);
        if (end == 0) return;
        if (end > System.currentTimeMillis() + 2000L) { scheduleEnd(c, end); return; }
        restoreNow(c);
    }

    /** Puts the ringer mode back to what it was before the window, whatever that was. */
    static void restoreNow(Context c) {
        long end = Store.l(c, K_END, 0);
        cancelEnd(c);
        Store.putL(c, K_END, 0);
        if (end == 0) return;
        AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        if (am == null) return;
        int orig = Store.i(c, K_ORIG, AudioManager.RINGER_MODE_NORMAL);
        try { if (am.getRingerMode() != orig) am.setRingerMode(orig); } catch (Throwable e) { }
    }

    /**
     * After a reboot, an app update or the six-hour watchdog: a window that is still running is applied
     * again, and a window that is over is cleared. A phone left silent by a window whose end alarm was
     * dropped is put back, but only while the phone is actually silent, so the user's own choice is never
     * overridden after a normal boot.
     */
    static void onBoot(Context c) {
        long end = Store.l(c, K_END, 0);
        if (end == 0) return;
        long now = System.currentTimeMillis();
        AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        if (end > now && on(c) && allowed(c)) {
            try {
                if (am != null && am.getRingerMode() != AudioManager.RINGER_MODE_SILENT)
                    am.setRingerMode(AudioManager.RINGER_MODE_SILENT);
            } catch (Throwable e) { }
            scheduleEnd(c, end);
            return;
        }
        cancelEnd(c);
        Store.putL(c, K_END, 0);
        if (end <= now && now - end < RECOVER_MS && am != null) {
            int orig = Store.i(c, K_ORIG, AudioManager.RINGER_MODE_NORMAL);
            try {
                if (orig != AudioManager.RINGER_MODE_SILENT && am.getRingerMode() == AudioManager.RINGER_MODE_SILENT)
                    am.setRingerMode(orig);
            } catch (Throwable e) { }
        }
    }

    private static PendingIntent pi(Context c) {
        Intent in = new Intent(c, SilentReceiver.class).setAction("com.waaez.SILENT_END");
        int fl = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        return PendingIntent.getBroadcast(c, 18000, in, fl);
    }

    private static void scheduleEnd(Context c, long at) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent p = pi(c);
        try { am.cancel(p); } catch (Throwable e) { }
        Store.putL(c, K_END, at);
        try {
            if (Build.VERSION.SDK_INT >= 23) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
            else am.setExact(AlarmManager.RTC_WAKEUP, at, p);
        } catch (SecurityException e) {
            try { am.set(AlarmManager.RTC_WAKEUP, at, p); } catch (Throwable e2) { }
        } catch (Throwable e) {
            try { am.set(AlarmManager.RTC_WAKEUP, at, p); } catch (Throwable e2) { }
        }
    }

    private static void cancelEnd(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        try { am.cancel(pi(c)); } catch (Throwable e) { }
    }
}
