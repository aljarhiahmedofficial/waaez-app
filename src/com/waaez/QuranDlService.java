package com.waaez;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.Build;
import android.os.IBinder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;

/**
 * Downloads Quran audio with the app closed or the screen off: one foreground service that walks the
 * queue in QuranDl, keeps a progress notification, and resumes a half-downloaded file with a Range
 * request instead of starting it again. Nothing downloads on mobile data unless the Wi-Fi-only setting
 * is turned off.
 */
public class QuranDlService extends Service {
    static final String ACT_START = "com.waaez.QDL_START";
    static final String ACT_PAUSE = "com.waaez.QDL_PAUSE";
    static final String ACT_CANCEL = "com.waaez.QDL_CANCEL";
    private static final int NID = 610;

    private volatile boolean paused, cancel;
    private Thread worker;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent in, int flags, int startId) {
        Lang.init(this);
        Notif.ensureChannels(this);
        String act = in == null || in.getAction() == null ? ACT_START : in.getAction();
        if (ACT_PAUSE.equals(act)) {
            paused = true;
            if (worker == null || !worker.isAlive()) { clearNotification(); stopSelf(); }
            else notify(Lang.t("qdl_paused"), null, 0);
            return START_NOT_STICKY;
        }
        if (ACT_CANCEL.equals(act)) {
            cancel = true;
            paused = true;
            try { if (worker != null) worker.interrupt(); } catch (Throwable e) { }
            clearNotification();
            stopSelf();
            return START_NOT_STICKY;
        }
        try {
            if (Build.VERSION.SDK_INT >= 29)
                startForeground(NID, notification(Lang.t("qdl_preparing"), null, 0), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
            else startForeground(NID, notification(Lang.t("qdl_preparing"), null, 0));
        } catch (Throwable e) {
            stopSelf();
            return START_NOT_STICKY;
        }
        paused = false;
        cancel = false;
        if (worker == null || !worker.isAlive()) {
            worker = new Thread(this::run, "quran-dl");
            worker.start();
        }
        return START_NOT_STICKY;
    }

    private void run() {
        try {
            while (!cancel) {
                if (paused) { sleep(400); continue; }
                List<QuranDl.E> queue = QuranDl.pending(this);
                if (queue.isEmpty()) break;
                QuranDl.E item = queue.get(0);
                if (!wifiOk()) {
                    notify(Lang.t("qdl_wait_wifi"), item, 0);
                    sleep(2000);
                    continue;
                }
                QuranDl.setState(this, item.setKey, item.n, "downloading", -1);
                boolean ok = fetch(item);
                // one silent retry, for the usual dropped connection; the setting turns it off
                if (!ok && !cancel && !paused && Store.b(this, "q_retry", true)) ok = fetch(item);
                if (cancel) break;
                if (ok) {
                    QuranDl.setState(this, item.setKey, item.n, "done", -1);
                } else if (!paused) {
                    QuranDl.setState(this, item.setKey, item.n, "error", -1);
                } else {
                    QuranDl.setState(this, item.setKey, item.n, "queued", -1);
                    break;
                }
            }
        } catch (Throwable e) {
            // anything unexpected stops the run instead of leaving a spinning service behind
        } finally {
            try { stopForeground(true); } catch (Throwable e) { }
            stopSelf();
        }
    }

    private void sleep(long ms) {
        try { Thread.sleep(ms); } catch (Throwable e) { }
    }

    private boolean wifiOk() {
        try {
            if (!Store.b(this, "q_wifi", true)) return true;
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return true;
            if (Build.VERSION.SDK_INT >= 23) {
                NetworkCapabilities nc = cm.getNetworkCapabilities(cm.getActiveNetwork());
                if (nc == null) return false;
                return nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                    || nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET);
            }
            NetworkInfo ni = cm.getActiveNetworkInfo();
            return ni != null && ni.getType() == ConnectivityManager.TYPE_WIFI;
        } catch (Throwable e) {
            return true;
        }
    }

    /** One file, resuming from whatever is already on disk. */
    private boolean fetch(QuranDl.E item) {
        File out = new File(QuranDl.dirFor(this, item.setKey), item.n + ".mp3");
        File part = new File(out.getAbsolutePath() + ".part");
        long have = part.isFile() ? part.length() : 0;
        HttpURLConnection c = null;
        InputStream in = null;
        FileOutputStream fo = null;
        try {
            c = (HttpURLConnection) new URL(item.url).openConnection();
            c.setConnectTimeout(20000);
            c.setReadTimeout(30000);
            c.setRequestProperty("User-Agent", Net.UA);
            if (have > 0) c.setRequestProperty("Range", "bytes=" + have + "-");
            int code = c.getResponseCode();
            if (code != 200 && code != 206) return false;
            if (code == 200) have = 0;
            long total = c.getContentLength() > 0 ? c.getContentLength() + have : -1;
            in = c.getInputStream();
            fo = new FileOutputStream(part, have > 0);
            byte[] b = new byte[32768];
            long done = have;
            long last = 0;
            int n;
            while ((n = in.read(b)) > 0) {
                if (cancel || paused) return false;
                fo.write(b, 0, n);
                done += n;
                long now = System.currentTimeMillis();
                if (now - last > 700) {
                    last = now;
                    int pct = total > 0 ? (int) (done * 100 / total) : 0;
                    notify(Lang.t("qdl_downloading"), item, pct);
                    QuranDl.setState(this, item.setKey, item.n, "downloading", done);
                }
            }
            fo.flush();
            fo.close();
            fo = null;
            in.close();
            in = null;
            if (total > 0 && part.length() < total) return false;
            if (out.exists()) out.delete();
            if (!part.renameTo(out)) return false;
            item.path = out.getAbsolutePath();
            item.size = out.length();
            item.state = "done";
            QuranDl.put(this, item);
            // the same file also lands where the phone's own apps can see it
            try {
                String copy = Device.export(this, out, QuranDl.exportName(item), item.mime);
                if (copy.length() > 0) { item.device = copy; QuranDl.put(this, item); }
            } catch (Throwable t) { }
            return true;
        } catch (Throwable e) {
            return false;
        } finally {
            try { if (fo != null) fo.close(); } catch (Throwable e) { }
            try { if (in != null) in.close(); } catch (Throwable e) { }
            try { if (c != null) c.disconnect(); } catch (Throwable e) { }
        }
    }

    private PendingIntent pi(String action, int code) {
        Intent i = new Intent(this, QuranDlService.class).setAction(action);
        int f = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        return PendingIntent.getService(this, code, i, f);
    }

    private Notification notification(String title, QuranDl.E item, int pct) {
        Notification.Builder b = Notif.builder(this, Notif.CH_UPD)
            .setContentTitle(title)
            .setContentText(item == null ? Lang.t("qdl_body") : (item.reciter + " · " + item.label))
            .setOngoing(true)
            .setOnlyAlertOnce(true);
        if (pct > 0) {
            b.setProgress(100, pct, false);
            b.setSubText(Lang.num(pct) + "٪");
        } else {
            b.setProgress(0, 0, true);
        }
        b.addAction(0, Lang.t("qdl_pause"), pi(ACT_PAUSE, 1));
        b.addAction(0, Lang.t("cancel"), pi(ACT_CANCEL, 2));
        return b.build();
    }

    private void clearNotification() {
        try {
            android.app.NotificationManager nm = (android.app.NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(NID);
        } catch (Throwable e) { }
        try { stopForeground(true); } catch (Throwable e) { }
    }

    private void notify(String title, QuranDl.E item, int pct) {
        try {
            android.app.NotificationManager nm = (android.app.NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.notify(NID, notification(title, item, pct));
        } catch (Throwable e) { }
    }
}
