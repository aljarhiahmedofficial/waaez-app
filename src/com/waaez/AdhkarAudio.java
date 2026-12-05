package com.waaez;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Locates the audio recording of one adhkar set: bundled in the app, or downloaded. */
final class AdhkarAudio {

    /** The set whose recording ships inside the app (the others stream or download on demand). */
    static boolean isBundled(String catId) {
        return "evening".equals(catId);
    }

    static File dir(Context c) {
        File d = new File(c.getApplicationContext().getFilesDir(), "adhkar");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    /** Copies the bundled recording out of assets the first time it is needed. */
    private static File unpack(Context c, String catId) {
        File out = new File(dir(c), catId + ".m4a");
        if (out.exists() && out.length() > 50000) return out;
        File tmp = new File(dir(c), catId + ".part2");
        InputStream in = null;
        FileOutputStream fo = null;
        try {
            in = c.getAssets().open("adhkar_audio/" + catId + ".m4a");
            fo = new FileOutputStream(tmp);
            byte[] b = new byte[32768];
            int r;
            while ((r = in.read(b)) > 0) fo.write(b, 0, r);
            fo.close();
            fo = null;
            if (tmp.length() > 50000 && tmp.renameTo(out)) return out;
        } catch (Throwable e) {
        } finally {
            try { if (in != null) in.close(); } catch (Throwable e) { }
            try { if (fo != null) fo.close(); } catch (Throwable e) { }
            if (out.exists() && out.length() > 50000) tmp.delete();
        }
        return null;
    }

    /** The playable file for a set: bundled copy if we ship one, else the downloaded file. */
    static File file(Context c, String catId) {
        if (isBundled(catId)) {
            File b = unpack(c, catId);
            if (b != null) return b;
        }
        File mp3 = new File(dir(c), catId + ".mp3");
        if (mp3.exists() && mp3.length() > 50000) return mp3;
        File m4a = new File(dir(c), catId + ".m4a");
        if (m4a.exists() && m4a.length() > 50000) return m4a;
        return mp3;
    }

    static boolean isDownloaded(Context c, String catId) {
        File f = file(c, catId);
        return f != null && f.exists() && f.length() > 50000;
    }

    interface Done { void run(boolean ok); }

    /** Downloads a set recording in the background; calls back on the UI thread. */
    static void download(final Context ctx, final String catId, final String url, final Done done) {
        if (isBundled(catId)) {
            final boolean ok = unpack(ctx, catId) != null;
            if (done != null) {
                new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
                    @Override public void run() { done.run(ok); }
                });
            }
            return;
        }
        if (url == null || url.length() == 0 || url.startsWith("asset:")) { if (done != null) done.run(false); return; }
        if (isDownloaded(ctx, catId)) { if (done != null) done.run(true); return; }
        final Context app = ctx.getApplicationContext();
        new Thread(new Runnable() {
            @Override public void run() {
                HttpURLConnection cn = null;
                InputStream in = null;
                FileOutputStream out = null;
                File tmp = new File(dir(app), catId + ".part");
                boolean ok = false;
                try {
                    cn = (HttpURLConnection) new URL(url).openConnection();
                    cn.setConnectTimeout(20000);
                    cn.setReadTimeout(60000);
                    cn.setInstanceFollowRedirects(true);
                    cn.connect();
                    if (cn.getResponseCode() / 100 != 2) throw new java.io.IOException("http " + cn.getResponseCode());
                    in = cn.getInputStream();
                    out = new FileOutputStream(tmp);
                    byte[] buf = new byte[16384];
                    int r;
                    while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
                    out.close();
                    out = null;
                    if (tmp.length() < 50000) throw new java.io.IOException("short");
                    ok = tmp.renameTo(new File(dir(app), catId + ".mp3"));
                } catch (Throwable e) {
                    ok = false;
                } finally {
                    try { if (in != null) in.close(); } catch (Throwable e) { }
                    try { if (out != null) out.close(); } catch (Throwable e) { }
                    try { if (cn != null) cn.disconnect(); } catch (Throwable e) { }
                    if (!ok) tmp.delete();
                }
                final boolean good = ok;
                if (done != null) {
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
                        @Override public void run() { done.run(good); }
                    });
                }
            }
        }).start();
    }
}
