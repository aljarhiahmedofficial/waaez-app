package com.waaez;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * What has been downloaded and what is still queued, kept as one JSON list in the app's own preferences.
 * The audio itself lives under files/quran/<set>/, so no storage permission is needed anywhere.
 */
final class QuranDl {
    static final class E {
        String setKey = "", reciter = "", title = "", label = "", url = "", path = "";
        int n;
        long size = -1, bytes;
        String state = "queued";   // queued | downloading | paused | done | error
        String kind = "audio";     // audio | image
        String mime = "audio/mpeg";
        String device = "";        // the copy in Music/واعظ or Pictures/واعظ, when one was made

        boolean image() { return "image".equals(kind); }

        boolean done() { return "done".equals(state) && path.length() > 0 && new File(path).isFile(); }
    }

    private QuranDl() { }

    static File dir(Context c) {
        File d = new File(c.getFilesDir(), "quran");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    static String safe(String s) {
        String out = s == null ? "" : s.replaceAll("[^A-Za-z0-9._-]", "_");
        return out.length() == 0 ? "set" : out;
    }

    static File dirFor(Context c, String setKey) {
        File d = new File(dir(c), safe(setKey));
        if (!d.exists()) d.mkdirs();
        return d;
    }

    static synchronized List<E> all(Context c) {
        List<E> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(Store.s(c, "qdl", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                E e = new E();
                e.setKey = o.optString("setKey", "");
                e.reciter = o.optString("reciter", "");
                e.title = o.optString("title", "");
                e.label = o.optString("label", "");
                e.url = o.optString("url", "");
                e.path = o.optString("path", "");
                e.n = o.optInt("n", 0);
                e.size = o.optLong("size", -1);
                e.bytes = o.optLong("bytes", 0);
                e.state = o.optString("state", "queued");
                e.kind = o.optString("kind", "audio");
                e.mime = o.optString("mime", "audio/mpeg");
                e.device = o.optString("device", "");
                out.add(e);
            }
        } catch (Throwable e) { }
        return out;
    }

    static synchronized void save(Context c, List<E> list) {
        JSONArray a = new JSONArray();
        for (E e : list) {
            try {
                JSONObject o = new JSONObject();
                o.put("setKey", e.setKey);
                o.put("reciter", e.reciter);
                o.put("title", e.title);
                o.put("label", e.label);
                o.put("url", e.url);
                o.put("path", e.path);
                o.put("n", e.n);
                o.put("size", e.size);
                o.put("bytes", e.bytes);
                o.put("state", e.state);
                o.put("kind", e.kind);
                o.put("mime", e.mime);
                o.put("device", e.device);
                a.put(o);
            } catch (Throwable t) { }
        }
        Store.put(c, "qdl", a.toString());
    }

    /** The file name used for the copy the phone's own apps see. */
    static String exportName(E e) {
        return Device.nameFor(e.reciter, e.label, e.mime);
    }

    /** Records the copy made in Music/واعظ or Pictures/واعظ. */
    static synchronized void setDevice(Context c, String setKey, int n, String uri) {
        List<E> list = all(c);
        E e = find(list, setKey, n);
        if (e == null) return;
        e.device = uri == null ? "" : uri;
        save(c, list);
    }

    /** Puts an image the person picked into the library, and returns its entry. */
    static E addImage(Context c, java.io.InputStream in, String mime, String label) throws Exception {
        File d = new File(dir(c), "images");
        if (!d.exists()) d.mkdirs();
        String ext = Device.ext(mime);
        String name = "img-" + System.currentTimeMillis() + ext;
        File out = new File(d, name);
        java.io.OutputStream os = new java.io.FileOutputStream(out);
        try {
            byte[] b = new byte[32768];
            int r;
            while ((r = in.read(b)) > 0) os.write(b, 0, r);
            os.flush();
        } finally {
            try { os.close(); } catch (Throwable t) { }
        }
        E e = new E();
        e.setKey = "images";
        e.reciter = Lang.t("qdl_images");
        e.label = label == null || label.length() == 0 ? name : label;
        e.kind = "image";
        e.mime = mime == null || mime.length() == 0 ? "image/jpeg" : mime;
        e.path = out.getAbsolutePath();
        e.size = out.length();
        e.state = "done";
        e.n = (int) (System.currentTimeMillis() % 100000);
        put(c, e);
        return e;
    }

    static synchronized E find(List<E> list, String setKey, int n) {
        for (E e : list) if (e.n == n && e.setKey.equals(setKey)) return e;
        return null;
    }

    static synchronized void put(Context c, E item) {
        List<E> list = all(c);
        E old = find(list, item.setKey, item.n);
        if (old != null) list.remove(old);
        list.add(item);
        save(c, list);
    }

    static synchronized void setState(Context c, String setKey, int n, String state, long bytes) {
        List<E> list = all(c);
        E e = find(list, setKey, n);
        if (e == null) return;
        e.state = state;
        if (bytes >= 0) e.bytes = bytes;
        save(c, list);
    }

    static synchronized List<E> done(Context c) {
        List<E> out = new ArrayList<>();
        for (E e : all(c)) if (e.done()) out.add(e);
        return out;
    }

    static synchronized List<E> pending(Context c) {
        List<E> out = new ArrayList<>();
        for (E e : all(c)) if ("queued".equals(e.state) || "error".equals(e.state) || "downloading".equals(e.state)) out.add(e);
        return out;
    }

    static synchronized void delete(Context c, String setKey, int n) {
        List<E> list = all(c);
        E e = find(list, setKey, n);
        if (e != null) {
            try { new File(e.path).delete(); } catch (Throwable t) { }
            list.remove(e);
            save(c, list);
        }
    }

    static synchronized void deleteSet(Context c, String setKey) {
        List<E> list = all(c);
        List<E> keep = new ArrayList<>();
        for (E e : list) {
            if (e.setKey.equals(setKey)) { try { new File(e.path).delete(); } catch (Throwable t) { } }
            else keep.add(e);
        }
        save(c, keep);
        try {
            File d = dirFor(c, setKey);
            File[] fs = d.listFiles();
            if (fs != null) for (File f : fs) f.delete();
        } catch (Throwable t) { }
    }

    static synchronized long used(Context c) {
        long total = 0;
        for (E e : all(c)) if (e.done()) total += new File(e.path).length();
        return total;
    }

    /** Human size, in Arabic digits when the app is in Arabic. */
    static String size(long bytes) {
        if (bytes < 0) return "";
        if (bytes < 1024) return Lang.num(bytes) + " " + Lang.t("unit_b");
        if (bytes < 1024L * 1024) return Lang.num(Math.round(bytes / 1024f)) + " " + Lang.t("unit_kb");
        if (bytes < 1024L * 1024 * 1024) return Lang.num(Math.round(bytes / (1024f * 1024))) + " " + Lang.t("unit_mb");
        return Lang.num(Math.round(bytes / (1024.0 * 1024 * 1024) * 10) / 10) + " " + Lang.t("unit_gb");
    }
}
