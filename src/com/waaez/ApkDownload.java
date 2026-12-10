package com.waaez;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.Context;
import android.content.DialogInterface;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.io.File;

/**
 * In-app update download.
 *
 * The app fetches the release APK itself with DownloadManager into the phone's Downloads folder and shows
 * the progress inside the app. When the download finishes, DownloadManager's own "download complete"
 * notification is the way in: tapping it hands the file to the system installer, which asks the user to
 * confirm. Nothing is installed silently, and the app never launches an installer itself.
 *
 * The app deliberately does not ask for REQUEST_INSTALL_PACKAGES. On Android 8 and newer that permission is
 * what lets an app start the package installer on its own, and it is one of the signals behind the Play
 * Protect warning for apps installed outside Play. It was dropped in 1.5 for that reason and stays out.
 */
final class ApkDownload {
    /** The one file name this feature writes, so a retry replaces the previous attempt instead of piling up. */
    static final String NAME = "waaez-update.apk";
    private static final String REPO = "https://github.com/aljarhiahmedofficial/waaez-app/releases";
    private static final String K_ID = "upd_dl_id";

    private ApkDownload() { }

    /** The APK of the release the check just found; the plain latest link if the tag is not usable. */
    static String urlFor(Update.Info inf) {
        String tag = inf == null ? "" : inf.tag;
        if (tag.length() > 1 && (tag.charAt(0) == 'v' || tag.charAt(0) == 'V')) {
            String n = tag.substring(1);
            boolean digits = n.length() > 0;
            for (int i = 0; i < n.length(); i++) if (!Character.isDigit(n.charAt(i))) digits = false;
            if (digits) return REPO + "/download/" + tag + "/waaez.apk";
        }
        return REPO + "/latest/download/waaez.apk";
    }

    private static DownloadManager dm(Context c) {
        try { return (DownloadManager) c.getApplicationContext().getSystemService(Context.DOWNLOAD_SERVICE); }
        catch (Throwable e) { return null; }
    }

    private static DownloadManager.Request request(Context c, String url) {
        DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
        r.setTitle(Lang.t("upd_dl_notif_title"));
        r.setDescription(Lang.t("upd_dl_notif_desc"));
        r.setMimeType("application/vnd.android.package-archive");
        // The system notification stays in the shade when the download finishes: that tap is the install.
        r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
        r.setAllowedOverMetered(true);
        r.setAllowedOverRoaming(false);
        return r;
    }

    /** Forgets the previous attempt and removes its file, so the same name can be written again. */
    private static void forget(Context c, DownloadManager d) {
        try {
            long old = Store.l(c, K_ID, -1);
            if (old > 0 && d != null) d.remove(old);
        } catch (Throwable e) { }
        Store.putL(c, K_ID, -1);
        try {
            File f = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), NAME);
            if (f.exists()) f.delete();
        } catch (Throwable e) { }
    }

    /** Queues the download and returns its id, or -1 when DownloadManager could not take it. */
    static long start(Context c, String url) {
        DownloadManager d = dm(c);
        if (d == null) return -1;
        forget(c, d);
        try {
            DownloadManager.Request r = request(c, url);
            r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, NAME);
            return d.enqueue(r);
        } catch (Throwable e) { }
        // Older phones without storage permission for the public folder: the app's own Downloads folder.
        try {
            DownloadManager.Request r = request(c, url);
            r.setDestinationInExternalFilesDir(c, Environment.DIRECTORY_DOWNLOADS, NAME);
            return d.enqueue(r);
        } catch (Throwable e) { }
        return -1;
    }

    /** {status, bytes so far, total bytes or -1, failure reason}. */
    private static long[] state(Context c, long id) {
        long[] out = {DownloadManager.STATUS_PENDING, 0, -1, 0};
        DownloadManager d = dm(c);
        if (d == null) { out[0] = DownloadManager.STATUS_FAILED; return out; }
        Cursor cu = null;
        try {
            cu = d.query(new DownloadManager.Query().setFilterById(id));
            if (cu != null && cu.moveToFirst()) {
                out[0] = cu.getInt(cu.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                out[1] = cu.getLong(cu.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                out[2] = cu.getLong(cu.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                out[3] = cu.getInt(cu.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON));
            } else {
                out[0] = DownloadManager.STATUS_FAILED;
            }
        } catch (Throwable e) {
            out[0] = DownloadManager.STATUS_FAILED;
        } finally {
            if (cu != null) try { cu.close(); } catch (Throwable e) { }
        }
        return out;
    }

    private static boolean running(Context c, long id) {
        long[] st = state(c, id);
        return st[0] == DownloadManager.STATUS_PENDING || st[0] == DownloadManager.STATUS_RUNNING
            || st[0] == DownloadManager.STATUS_PAUSED;
    }

    /** Entry point from the update dialog: queue (or rejoin) the download and show its progress. */
    static void startFlow(Activity a, Update.Info inf) {
        try {
            long id = Store.l(a, K_ID, -1);
            if (id <= 0 || !running(a, id)) {
                id = start(a, urlFor(inf));
                Store.putL(a, K_ID, id);
            }
            if (id <= 0) {
                Update.openPage(a, inf);
                return;
            }
            poll(a, id, inf);
        } catch (Throwable e) {
            Update.openPage(a, inf);
        }
    }

    private static AlertDialog.Builder dlg(Activity a) {
        return new AlertDialog.Builder(a, android.R.style.Theme_Material_Dialog_Alert);
    }

    private static void poll(final Activity a, final long id, final Update.Info inf) {
        final float dp = a.getResources().getDisplayMetrics().density;
        final LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding((int) (20 * dp), (int) (14 * dp), (int) (20 * dp), (int) (6 * dp));
        final ProgressBar bar = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setIndeterminate(true);
        final TextView tv = new TextView(a);
        tv.setText(Lang.t("upd_dl_wait"));
        tv.setPadding(0, (int) (12 * dp), 0, 0);
        box.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT));
        box.addView(tv);

        final AlertDialog d = dlg(a).setTitle(Lang.t("upd_title")).setView(box)
            .setNegativeButton(Lang.t("upd_dl_stop"), new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface x, int w) { stop(a, id); }
            }).create();
        // Leaving the app does not stop the download: DownloadManager keeps it and its own notification
        // carries the progress, so dismissing this window only ends the in-app progress display.
        d.setCancelable(true);

        final Handler h = new Handler(Looper.getMainLooper());
        final Runnable[] tick = new Runnable[1];
        tick[0] = new Runnable() {
            @Override public void run() {
                if (a.isFinishing()) { dismiss(d); return; }
                long[] st = state(a, id);
                if (st[0] == DownloadManager.STATUS_SUCCESSFUL) {
                    dismiss(d);
                    done(a);
                    return;
                }
                if (st[0] == DownloadManager.STATUS_FAILED) {
                    dismiss(d);
                    failed(a, st[3], inf);
                    return;
                }
                if (st[2] > 0) {
                    int pct = (int) (st[1] * 100 / st[2]);
                    if (pct < 0) pct = 0;
                    if (pct > 100) pct = 100;
                    bar.setIndeterminate(false);
                    bar.setProgress(pct);
                    tv.setText(Lang.t("upd_dl_progress") + " " + Lang.num(pct) + "%");
                }
                h.postDelayed(tick[0], 400);
            }
        };
        d.setOnCancelListener(new DialogInterface.OnCancelListener() {
            @Override public void onCancel(DialogInterface x) { h.removeCallbacks(tick[0]); }
        });
        try {
            d.show();
            h.post(tick[0]);
        } catch (Throwable e) { }
    }

    private static void dismiss(AlertDialog d) {
        try { if (d != null && d.isShowing()) d.dismiss(); } catch (Throwable e) { }
    }

    private static void stop(Context c, long id) {
        try {
            DownloadManager d = dm(c);
            if (d != null && id > 0) d.remove(id);
        } catch (Throwable e) { }
        Store.putL(c, K_ID, -1);
    }

    private static void done(Activity a) {
        try {
            dlg(a).setTitle(Lang.t("upd_dl_done_title")).setMessage(Lang.t("upd_dl_done_body"))
                .setPositiveButton(Lang.t("ok"), null).show();
        } catch (Throwable e) { }
    }

    private static void failed(final Activity a, long reason, final Update.Info inf) {
        String msg = Lang.t("upd_dl_failed");
        if (reason == DownloadManager.ERROR_INSUFFICIENT_SPACE) msg = Lang.t("upd_dl_nospace");
        try {
            dlg(a).setTitle(Lang.t("upd_title")).setMessage(msg)
                .setPositiveButton(Lang.t("upd_dl_page"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface x, int w) { Update.openPage(a, inf); }
                })
                .setNegativeButton(Lang.t("upd_later"), null).show();
        } catch (Throwable e) { }
    }
}
