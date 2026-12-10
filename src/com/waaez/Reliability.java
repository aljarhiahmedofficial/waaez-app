package com.waaez;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;

/** Checks that let a reminder actually fire while the app is closed, and the one-tap paths to fix them. */
final class Reliability {
    private Reliability() { }

    static boolean notifOn(Context c) {
        try {
            if (Build.VERSION.SDK_INT >= 24) {
                NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
                return nm != null && nm.areNotificationsEnabled();
            }
            if (Build.VERSION.SDK_INT >= 19) {
                android.app.AppOpsManager ops =
                    (android.app.AppOpsManager) c.getSystemService(Context.APP_OPS_SERVICE);
                int mode = ops.checkOpNoThrow("android:post_notification", android.os.Process.myUid(), c.getPackageName());
                return mode == android.app.AppOpsManager.MODE_ALLOWED;
            }
        } catch (Throwable e) { }
        return true;
    }

    /** Exact alarms: automatic on 13+ (USE_EXACT_ALARM), a user grant on 12. */
    static boolean exactOk(Context c) {
        if (Build.VERSION.SDK_INT < 31) return true;
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            return am == null || am.canScheduleExactAlarms();
        } catch (Throwable e) { return true; }
    }

    static boolean batteryOk(Context c) {
        if (Build.VERSION.SDK_INT < 23) return true;
        try {
            PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
            return pm == null || pm.isIgnoringBatteryOptimizations(c.getPackageName());
        } catch (Throwable e) { return true; }
    }

    static boolean anyProblem(Context c) { return !notifOn(c) || !exactOk(c) || !batteryOk(c); }

    static void appDetails(Activity a) {
        try {
            a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + a.getPackageName())));
        } catch (Throwable e) { }
    }

    static void openNotif(Activity a) {
        try {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i.putExtra(Settings.EXTRA_APP_PACKAGE, a.getPackageName());
            i.putExtra("app_package", a.getPackageName());
            i.putExtra("app_uid", a.getApplicationInfo().uid);
            a.startActivity(i);
            return;
        } catch (Throwable e) { }
        appDetails(a);
    }

    static void askExact(Activity a) {
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                a.startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:" + a.getPackageName())));
                return;
            } catch (Throwable e) { }
        }
        appDetails(a);
    }

    /**
     * Opens the system's battery list so the user can exempt the app himself. The app no longer asks
     * for REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, so it cannot show its own "allow" prompt; the list is
     * the same screen without the permission.
     */
    static void askBattery(Activity a) {
        if (Build.VERSION.SDK_INT >= 23) {
            try {
                a.startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                return;
            } catch (Throwable e) { }
        }
        appDetails(a);
    }

    /** Phones whose ROMs stop background alarms unless the app is allowed to autostart. */
    static boolean oemStrict(Context c) {
        String m = "";
        try { m = (Build.MANUFACTURER == null ? "" : Build.MANUFACTURER).toLowerCase(java.util.Locale.US); } catch (Throwable e) { }
        String[] list = {"xiaomi", "redmi", "poco", "oppo", "realme", "vivo", "iqoo", "huawei", "honor",
            "oneplus", "infinix", "tecno", "itel", "meizu", "lenovo", "asus", "samsung"};
        for (String s : list) if (m.contains(s)) return true;
        return false;
    }

    static String maker(Context c) {
        try { return Build.MANUFACTURER == null ? "" : Build.MANUFACTURER; } catch (Throwable e) { return ""; }
    }

    /** Opens the ROM's autostart screen when the phone has one; falls back to the app's settings page. */
    static void openAutostart(Activity a) {
        String[][] list = {
            {"com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"},
            {"com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"},
            {"com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity"},
            {"com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"},
            {"com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"},
            {"com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"},
            {"com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"},
            {"com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"},
            {"com.oneplus.security", "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity"},
            {"com.transsion.phonemaster", "com.transsion.phonemaster.ui.purview.autoboot.AutoBootActivity"},
            {"com.letv.android.letvsafe", "com.letv.android.letvsafe.AutobootManageActivity"},
            {"com.meizu.safe", "com.meizu.safe.security.SHOW_APPSEC"}
        };
        for (String[] p : list) {
            try {
                Intent i = new Intent();
                i.setComponent(new ComponentName(p[0], p[1]));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(i);
                return;
            } catch (Throwable e) { }
        }
        appDetails(a);
    }
}
