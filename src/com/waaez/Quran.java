package com.waaez;

import android.content.Context;
import android.graphics.Typeface;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Bundled Quran text: one asset file per narration under assets/quran/. Text only, no audio. */
final class Quran {

    static final String[] KEYS = {"hafs", "warsh", "qalun", "shubah", "duri", "susi", "bazzi"};
    private static final String[] AR = {
        "حفص عن عاصم", "ورش عن نافع", "قالون عن نافع", "شعبة عن عاصم",
        "الدوري عن أبي عمرو", "السوسي عن أبي عمرو", "البزي عن ابن كثير"};
    private static final String[] EN = {
        "Hafs 'an 'Asim", "Warsh 'an Nafi'", "Qalun 'an Nafi'", "Shu'bah 'an 'Asim",
        "Al-Duri 'an Abi 'Amr", "Al-Susi 'an Abi 'Amr", "Al-Bazzi 'an Ibn Kathir"};

    static final class Surah {
        int n = 1;
        String name = "";
        String en = "";
        boolean basmala = true;
        boolean basmalaVerse = false;
        String[] v = new String[0];
        int count() { return v.length; }
    }

    private static final Map<String, List<Surah>> CACHE = new HashMap<>();
    private static final Map<String, Typeface> FACES = new HashMap<>();
    private static final Map<String, String> BASM = new HashMap<>();

    private Quran() { }

    static int indexOf(String key) {
        for (int i = 0; i < KEYS.length; i++) if (KEYS[i].equals(key)) return i;
        return 0;
    }

    /** The narration the reader last chose (Hafs by default). */
    static String key(Context c) { return KEYS[indexOf(Store.s(c, "quran_riwaya", "hafs"))]; }

    static String name(String key) {
        int i = indexOf(key);
        return Lang.ar() ? AR[i] : EN[i];
    }

    /** Parses a narration once, then serves it from memory. Empty list means the asset failed. */
    static synchronized List<Surah> load(Context c, String key) {
        String k = KEYS[indexOf(key)];
        List<Surah> hit = CACHE.get(k);
        if (hit != null) return hit;
        List<Surah> out = new ArrayList<>();
        try {
            InputStream in = c.getAssets().open("quran/" + k + ".json");
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int r;
            while ((r = in.read(buf)) > 0) bo.write(buf, 0, r);
            in.close();
            org.json.JSONObject root = new org.json.JSONObject(new String(bo.toByteArray(), "UTF-8"));
            BASM.put(k, root.optString("basm", ""));
            org.json.JSONArray ss = root.getJSONArray("surahs");
            for (int i = 0; i < ss.length(); i++) {
                org.json.JSONObject o = ss.getJSONObject(i);
                Surah s = new Surah();
                s.n = o.optInt("n", i + 1);
                s.name = o.optString("name");
                s.en = o.optString("en");
                s.basmala = o.optBoolean("b", true);
                s.basmalaVerse = o.optBoolean("bv", false);
                org.json.JSONArray vs = o.optJSONArray("v");
                if (vs != null) {
                    String[] arr = new String[vs.length()];
                    for (int j = 0; j < vs.length(); j++) arr[j] = vs.optString(j, "");
                    s.v = arr;
                }
                if (s.v.length > 0) out.add(s);
            }
        } catch (Throwable e) {
            out.clear();
        }
        CACHE.put(k, out);
        return out;
    }

    /** The basmala as this narration writes it (may differ in vowel marks between narrations). */
    static String basmala(Context c, String key) {
        load(c, key);
        String b = BASM.get(KEYS[indexOf(key)]);
        return b == null ? "" : b;
    }

    /** The narration's own Uthmanic font; falls back to Amiri if the asset is missing. */
    static synchronized Typeface face(Context c, String key) {
        String k = KEYS[indexOf(key)];
        Typeface t = FACES.get(k);
        if (t != null) return t;
        try {
            t = Typeface.createFromAsset(c.getAssets(), "quran/fonts/" + k + ".ttf");
        } catch (Throwable e) {
            t = U.amiri(c);
        }
        FACES.put(k, t);
        return t;
    }
}
