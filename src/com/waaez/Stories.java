package com.waaez;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** The bundled companion stories, each with the source it came from. */
final class Stories {
    static final class S {
        String n = "", t = "", s = "", u = "";
        String first() {
            String x = t.replace('\n', ' ').trim();
            return x.length() > 140 ? x.substring(0, 140) + "…" : x;
        }
    }

    private static List<S> cache;

    private Stories() { }

    static synchronized List<S> all(Context c) {
        if (cache != null) return cache;
        List<S> out = new ArrayList<>();
        try {
            InputStream in = c.getAssets().open("stories.json");
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int r;
            while ((r = in.read(b)) > 0) bo.write(b, 0, r);
            in.close();
            JSONObject o = new JSONObject(new String(bo.toByteArray(), "UTF-8"));
            JSONArray a = o.optJSONArray("stories");
            for (int i = 0; a != null && i < a.length(); i++) {
                JSONObject so = a.getJSONObject(i);
                S s = new S();
                s.n = so.optString("n", "");
                s.t = so.optString("t", "");
                s.s = so.optString("s", "");
                s.u = so.optString("u", "");
                if (s.t.length() > 0) out.add(s);
            }
        } catch (Throwable e) { }
        cache = out;
        return out;
    }

    static List<S> search(Context c, String q) {
        List<S> out = new ArrayList<>();
        if (q == null || q.trim().length() == 0) return all(c);
        String[] ws = q.trim().split("\\s+");
        for (S s : all(c)) {
            boolean ok = true;
            for (String w : ws) {
                if (w.length() == 0) continue;
                if (!(s.n.contains(w) || s.t.contains(w))) { ok = false; break; }
            }
            if (ok) out.add(s);
        }
        return out;
    }

    /** 0 = stored and online, 1 = stored only, 2 = online only. */
    static int mode(Context c) { return Store.i(c, "st_mode", 0); }

    static String modeLabel(int m) {
        if (m == 1) return Lang.t("st_use_local");
        if (m == 2) return Lang.t("st_use_online");
        return Lang.t("st_use_all");
    }
}
