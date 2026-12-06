package com.waaez;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

/** Minimal HTTP helper (no third-party libraries in this build). */
final class Net {
    private Net() { }

    static final String UA = "Waaez-Android/12 (+https://github.com/aljarhiahmedofficial/waaez-app)";

    /** Status code plus body, so callers can tell a rate limit from a network failure. */
    static final class Resp {
        int code;
        String body = "";
    }

    private static HttpURLConnection open(String url, String... headers) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(25000);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent", UA);
        c.setRequestProperty("Accept", "*/*");
        for (int i = 0; i + 1 < headers.length; i += 2) {
            try { c.setRequestProperty(headers[i], headers[i + 1]); } catch (Throwable e) { }
        }
        return c;
    }

    static String get(String url) throws Exception {
        Resp r = getResp(url);
        if (r.code < 200 || r.code >= 300) throw new Exception("http " + r.code);
        return r.body;
    }

    static Resp getResp(String url, String... headers) throws Exception {
        HttpURLConnection c = open(url, headers);
        Resp r = new Resp();
        try {
            r.code = c.getResponseCode();
            InputStream in = r.code >= 400 ? c.getErrorStream() : c.getInputStream();
            if (in == null) { r.body = ""; return r; }
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) bo.write(b, 0, n);
            in.close();
            r.body = new String(bo.toByteArray(), "UTF-8");
            return r;
        } finally {
            c.disconnect();
        }
    }

    interface Progress { void onProgress(int pct); }

    /**
     * Streams a URL to a file. Follows GitHub's redirect to its asset host. The streams are closed and a
     * half-written file is deleted on every failure, so a dropped connection can never leave a truncated
     * APK behind for the installer to pick up.
     */
    static void download(String url, File out, Progress p) throws Exception {
        HttpURLConnection c = open(url, "Accept", "application/octet-stream");
        InputStream in = null;
        FileOutputStream fo = null;
        boolean complete = false;
        try {
            int code = c.getResponseCode();
            if (code < 200 || code >= 300) throw new Exception("http " + code);
            long total = c.getContentLength();
            if (total > 300L * 1024 * 1024) throw new Exception("file too large");
            in = c.getInputStream();
            fo = new FileOutputStream(out);
            byte[] b = new byte[16384];
            long done = 0;
            int n;
            while ((n = in.read(b)) > 0) {
                fo.write(b, 0, n);
                done += n;
                if (p != null && total > 0) p.onProgress((int) (done * 100 / total));
            }
            fo.flush();
            complete = true;
        } finally {
            try { if (fo != null) fo.close(); } catch (Throwable e) { }
            try { if (in != null) in.close(); } catch (Throwable e) { }
            c.disconnect();
            if (!complete) { try { out.delete(); } catch (Throwable e) { } }
        }
    }

    static String enc(String s) {
        try { return URLEncoder.encode(s, "UTF-8"); } catch (Exception e) { return s; }
    }
}
