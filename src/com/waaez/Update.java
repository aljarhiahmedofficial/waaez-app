package com.waaez;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;

import org.json.JSONObject;

/**
 * Update check: reads the public GitHub releases of this app's own repository.
 *
 * The download itself happens inside the app (ApkDownload): DownloadManager fetches the APK into the
 * phone's Downloads folder, the progress shows in the app, and DownloadManager's own notification hands
 * the finished file to the system installer. The app still never launches an installer itself and never
 * asks for the "install unknown apps" permission, because an app that fetches and launches installers is
 * exactly the pattern security scanners warn about.
 */
final class Update {
    static final String API = "https://api.github.com/repos/aljarhiahmedofficial/waaez-app/releases/latest";
    /** Permanent download page; also the fallback when the API does not name one. */
    static final String PAGE = "https://github.com/aljarhiahmedofficial/waaez-app/releases/latest";
    /** The launch check runs every time the app opens; this only stops a second check a few seconds later. */
    private static final long LAUNCH_GAP_MS = 60 * 1000L;

    static final class Info {
        int version;
        String tag = "", name = "", notes = "", page = "";
    }

    /** GitHub is rate limiting (403/429). */
    static final class Busy extends Exception { }
    /** No network, or the answer was unusable. */
    static final class Offline extends Exception { }

    private Update() { }

    static int ownVersion(Context c) {
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return Build.VERSION.SDK_INT >= 28 ? (int) pi.getLongVersionCode() : pi.versionCode;
        } catch (Throwable e) { return 0; }
    }

    static String ownName(Context c) {
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return pi.versionName == null ? "" : pi.versionName;
        } catch (Throwable e) { return ""; }
    }

    /** "v12", "v12.3" or "12.0" -> 12. */
    static int parseVersion(String tag) {
        if (tag == null) return 0;
        int i = 0;
        while (i < tag.length() && !Character.isDigit(tag.charAt(i))) i++;
        int j = i;
        while (j < tag.length() && Character.isDigit(tag.charAt(j))) j++;
        if (j <= i) return 0;
        try { return Integer.parseInt(tag.substring(i, j)); } catch (Throwable e) { return 0; }
    }

    static Info fetch() throws Busy, Offline {
        Net.Resp r;
        try {
            r = Net.getResp(API, "Accept", "application/vnd.github+json", "X-GitHub-Api-Version", "2022-11-28");
        } catch (Throwable e) {
            throw new Offline();
        }
        if (r.code == 403 || r.code == 429) throw new Busy();
        if (r.code != 200) throw new Offline();
        Info inf = new Info();
        try {
            JSONObject o = new JSONObject(r.body);
            inf.tag = o.optString("tag_name", "");
            inf.name = o.optString("name", inf.tag);
            inf.notes = o.optString("body", "");
            inf.page = o.optString("html_url", "");
            inf.version = parseVersion(inf.tag);
        } catch (Throwable e) {
            throw new Offline();
        }
        if (inf.version <= 0) throw new Offline();
        return inf;
    }

    private static AlertDialog.Builder dlg(Activity a) {
        return new AlertDialog.Builder(a, android.R.style.Theme_Material_Dialog_Alert);
    }

    private static void say(Activity a, String msg) {
        try { dlg(a).setTitle(Lang.t("upd_title")).setMessage(msg)
            .setPositiveButton(Lang.t("ok"), null).show(); } catch (Throwable e) { }
    }

    /** Called from the home screen on every launch: a newer release shows its dialog without opening Settings. */
    static void autoCheck(Activity a) {
        try {
            long last = Store.l(a, "upd_last", 0);
            if (System.currentTimeMillis() - last < LAUNCH_GAP_MS) return;
            check(a, false);
        } catch (Throwable e) { }
    }

    /**
     * The daily background check (UpdateReceiver). No activity, no dialog: one silent notification when a
     * newer release exists. Nothing is posted for a version the user already chose "later" on, and never
     * more than once a day for the same version.
     */
    static void checkInBackground(Context c) {
        Info inf;
        try {
            inf = fetch();
        } catch (Throwable e) {
            return;
        }
        if (inf == null) return;
        int own = ownVersion(c);
        if (inf.version <= own) return;
        if (Store.i(c, "upd_skip", 0) == inf.version) return;
        long now = System.currentTimeMillis();
        if (Store.i(c, "upd_notified", 0) == inf.version && now - Store.l(c, "upd_notified_at", 0) < 24 * 3600 * 1000L) return;
        Notif.updateReady(c, inf.version, inf.name.length() > 0 ? inf.name : inf.tag);
        Store.put(c, "upd_notified", inf.version);
        Store.putL(c, "upd_notified_at", now);
    }

    static void check(final Activity a, final boolean manual) {
        Store.putL(a, "upd_last", System.currentTimeMillis());
        new Thread(new Runnable() {
            @Override public void run() {
                Info inf = null;
                int err = 0;
                try {
                    inf = fetch();
                } catch (Busy e) {
                    err = 1;
                } catch (Throwable e) {
                    err = 2;
                }
                final Info fi = inf;
                final int fe = err;
                a.runOnUiThread(new Runnable() {
                    @Override public void run() {
                        try {
                            if (a.isFinishing()) return;
                            onFetched(a, fi, fe, manual);
                        } catch (Throwable e) { }
                    }
                });
            }
        }).start();
    }

    private static void onFetched(Activity a, Info inf, int err, boolean manual) {
        if (err == 1) {
            if (manual) say(a, Lang.t("upd_busy"));
            return;
        }
        if (err != 0 || inf == null) {
            if (manual) say(a, Lang.t("upd_no_net"));
            return;
        }
        int own = ownVersion(a);
        if (inf.version <= own) {
            if (manual) say(a, Lang.t("upd_none"));
            return;
        }
        if (!manual && Store.i(a, "upd_skip", 0) == inf.version) return;
        show(a, inf);
    }

    private static void show(final Activity a, final Info inf) {
        String notes = inf.notes == null ? "" : inf.notes.trim();
        if (notes.length() > 1200) notes = notes.substring(0, 1200) + "…";
        String msg = Lang.t("upd_new") + " " + (inf.name.length() > 0 ? inf.name : inf.tag);
        if (notes.length() > 0) msg = msg + "\n\n" + notes;
        msg = msg + "\n\n" + Lang.t("upd_dl_note");
        dlg(a).setTitle(Lang.t("upd_title")).setMessage(msg)
            .setPositiveButton(Lang.t("upd_dl_now"), new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) { ApkDownload.startFlow(a, inf); }
            })
            .setNegativeButton(Lang.t("upd_later"), new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) { Store.put(a, "upd_skip", inf.version); }
            })
            .show();
    }

    /** The browser fallback, used only when the in-app download cannot be queued at all. */
    static void openPage(Activity a, Info inf) {
        String page = inf == null || inf.page.length() == 0 ? PAGE : inf.page;
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(page));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(i);
        } catch (Throwable e) {
            say(a, Lang.t("upd_open_failed"));
        }
    }
}
