package com.waaez;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/** Loads assets/adhkar.json (hisn al-muslim texts) once per process. */
final class Adhkar {

    static final class Item {
        String text = "";
        String source = "";
        int repeat = 1;
    }

    static final class Cat {
        String id = "", ar = "", en = "";
        String audio = "";
        final List<Item> items = new ArrayList<>();
        String title() { return Lang.ar() || en.length() == 0 ? ar : en; }
        boolean hasAudio() { return audio != null && audio.length() > 0; }
    }

    private static List<Cat> cache;

    static synchronized List<Cat> all(Context c) {
        if (cache != null) return cache;
        List<Cat> out = new ArrayList<>();
        try {
            java.io.InputStream in = c.getAssets().open("adhkar.json");
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) > 0) bo.write(buf, 0, r);
            in.close();
            org.json.JSONObject root = new org.json.JSONObject(new String(bo.toByteArray(), "UTF-8"));
            org.json.JSONArray cs = root.getJSONArray("categories");
            for (int i = 0; i < cs.length(); i++) {
                org.json.JSONObject o = cs.getJSONObject(i);
                Cat cat = new Cat();
                cat.id = o.optString("id");
                cat.ar = o.optString("ar");
                cat.en = o.optString("en");
                cat.audio = o.optString("a");
                org.json.JSONArray its = o.optJSONArray("items");
                if (its != null) for (int j = 0; j < its.length(); j++) {
                    org.json.JSONObject q = its.getJSONObject(j);
                    Item it = new Item();
                    it.text = q.optString("t");
                    it.source = q.optString("s");
                    it.repeat = q.optInt("n", 1);
                    if (it.text != null && it.text.trim().length() > 0) cat.items.add(it);
                }
                if (!cat.items.isEmpty()) out.add(cat);
            }
        } catch (Throwable e) {
            // leave the list empty; the screen shows a message instead of crashing
        }
        cache = out;
        return cache;
    }

    static Cat byId(Context c, String id) {
        for (Cat cat : all(c)) if (cat.id.equals(id)) return cat;
        return null;
    }

    /** Only these three sets carry a schedule; everything else is reading only. */
    static boolean isScheduledSet(String id) {
        return "morning".equals(id) || "evening".equals(id) || "h28".equals(id);
    }

    /** Sensible default schedule for a set: morning after Fajr, evening after Asr, sleep after Isha. */
    static int defaultMode(String catId) {
        if ("morning".equals(catId)) return 1;   // after fajr
        if ("evening".equals(catId)) return 4;   // after asr
        if ("h28".equals(catId)) return 6;       // after isha
        return 0;                                // fixed clock time
    }
}
