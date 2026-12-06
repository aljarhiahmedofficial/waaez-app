package com.waaez;

import android.content.Context;
import android.content.pm.PackageInfo;

import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * A single anonymous install ping, sent once for each visible version of the app.
 *
 * <p>It is one plain GET to a public counter and a second one for the day, so the total number of
 * installs and the number of installs per day can be read back. Nothing about the device is sent:
 * no install id, no device id, no location, no account, no personal data. The URL is the whole
 * message, and the only thing in it is the version number and the date.</p>
 *
 * <p>It runs off the main thread, gives up after five seconds, and fails completely silently: no
 * toast, no log, no retry loop. The "already counted" flag is written only after the counter
 * answered 200, so a failure or a rate limit simply lets the next launch try once more.</p>
 */
final class Ping {
    /** Counter namespace for the install count. Not shown to the user, and kept out of any screenshot. */
    private static final String NAMESPACE = "waed-installs-7k2q9x";
    private static final String HOST = "https://abacus.jasoncameron.dev/hit/";
    private static final int TIMEOUT_MS = 5000;

    /** Set once the version counter has answered, so a retry of the daily one does not count twice. */
    private static final String KEY_VERSION = "ping_v_";
    /** Set once both counters answered for this version. */
    private static final String KEY_DONE = "ping_";

    private static boolean running;

    private Ping() { }

    /** Call from the first screen the app opens. Cheap when the version was already counted. */
    static void once(final Context ctx) {
        try {
            final Context c = ctx.getApplicationContext() == null ? ctx : ctx.getApplicationContext();
            final String version = versionName(c);
            if (version.length() == 0) return;
            if (Store.b(c, KEY_DONE + version, false)) return;
            synchronized (Ping.class) {
                if (running) return;
                running = true;
            }
            Thread t = new Thread(() -> {
                try { send(c, version); } catch (Throwable e) {
                    // silent on purpose: this must never reach the user or a log
                } finally {
                    synchronized (Ping.class) { running = false; }
                }
            }, "install-ping");
            t.setDaemon(true);
            t.start();
        } catch (Throwable e) {
            // silent on purpose
        }
    }

    private static void send(Context c, String version) {
        boolean versionOk = Store.b(c, KEY_VERSION + version, false);
        if (!versionOk) {
            versionOk = hit(HOST + NAMESPACE + "/v" + version);
            if (!versionOk) return;
            Store.put(c, KEY_VERSION + version, true);
        }
        boolean dayOk = hit(HOST + NAMESPACE + "/d." + day() + ".v" + version);
        if (dayOk) Store.put(c, KEY_DONE + version, true);
    }

    /** One GET. True only on 200. Everything else, including 429 and any network error, is false. */
    private static boolean hit(String url) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setInstanceFollowRedirects(false);
            conn.setUseCaches(false);
            conn.setRequestProperty("User-Agent", "Waaez-Android");
            conn.setRequestProperty("Accept", "*/*");
            int code = conn.getResponseCode();
            // the body is a tiny JSON object and is not needed; drain it so the socket closes cleanly
            try {
                java.io.InputStream in = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
                if (in != null) {
                    byte[] b = new byte[512];
                    while (in.read(b) > 0) { }
                    in.close();
                }
            } catch (Throwable e) { }
            return code == 200;
        } catch (Throwable e) {
            return false;
        } finally {
            try { if (conn != null) conn.disconnect(); } catch (Throwable e) { }
        }
    }

    /** The device's own local date, the way the counter groups the days. */
    private static String day() {
        try {
            return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        } catch (Throwable e) {
            return "1970-01-01";
        }
    }

    /** The visible version, the same number the user sees in the settings. */
    private static String versionName(Context c) {
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            String v = pi == null ? "" : pi.versionName;
            if (v == null) return "";
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < v.length(); i++) {
                char ch = v.charAt(i);
                boolean ok = (ch >= '0' && ch <= '9') || (ch >= 'A' && ch <= 'Z')
                    || (ch >= 'a' && ch <= 'z') || ch == '.' || ch == '_' || ch == '-';
                if (ok) sb.append(ch);
            }
            return sb.toString();
        } catch (Throwable e) {
            return "";
        }
    }
}
