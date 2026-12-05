package com.waaez;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Bundled written exhortations (hadith with explanation), from hadeethenc.com. */
final class Mawaiz {

    static final class Item {
        String id = "", cat = "", title = "", hadith = "", attribution = "", grade = "", expl = "", ref = "";
        String preview() {
            String s = expl.length() > 0 ? expl : hadith;
            return s.length() > 120 ? s.substring(0, 120) + "…" : s;
        }
    }

    private static List<Item> cache;

    private Mawaiz() { }

    static synchronized List<Item> all(Context c) {
        if (cache != null) return cache;
        List<Item> out = new ArrayList<>();
        try {
            InputStream in = c.getAssets().open("mawaiz.json");
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) > 0) bo.write(buf, 0, r);
            in.close();
            org.json.JSONObject root = new org.json.JSONObject(new String(bo.toByteArray(), "UTF-8"));
            org.json.JSONArray arr = root.getJSONArray("items");
            for (int i = 0; i < arr.length(); i++) {
                org.json.JSONObject o = arr.getJSONObject(i);
                Item it = new Item();
                it.id = o.optString("id");
                it.cat = o.optString("c");
                it.title = o.optString("t");
                it.hadith = o.optString("h");
                it.attribution = o.optString("a");
                it.grade = o.optString("g");
                it.expl = o.optString("e");
                it.ref = o.optString("r");
                if (it.hadith.length() > 0) out.add(it);
            }
        } catch (Throwable e) { }
        cache = out;
        return cache;
    }

    static Item byId(Context c, String id) {
        for (Item it : all(c)) if (it.id.equals(id)) return it;
        return null;
    }

    /** Removes tashkeel and folds the letter shapes Arabic search trips over. */
    static String norm(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= 0x064B && ch <= 0x0652) continue;
            if (ch == 0x0640) continue;
            if (ch == '\u0623' || ch == '\u0625' || ch == '\u0622' || ch == '\u0671') ch = '\u0627';
            else if (ch == '\u0649') ch = '\u064A';
            else if (ch == '\u0629') ch = '\u0647';
            else if (ch == '\u0624') ch = '\u0648';
            else if (ch == '\u0626') ch = '\u064A';
            b.append(ch);
        }
        return b.toString().toLowerCase();
    }

    private static final String[] STOP = {
        "\u0639\u0646", "\u0641\u064A", "\u0645\u0646", "\u0639\u0644\u0649",
        "\u0627\u0644\u0649", "\u0627\u0646", "\u0645\u0639", "\u0647\u0630\u0627",
        "\u0647\u0630\u0647", "\u0630\u0644\u0643", "\u0627\u0644\u062A\u064A",
        "\u0627\u0644\u0630\u064A", "\u0645\u0648\u0639\u0638\u0647", "\u0645\u0648\u0627\u0639\u0638",
        "\u062E\u0637\u0628\u0647", "\u062E\u0637\u0628", "\u062F\u0631\u0633", "\u062F\u0631\u0648\u0633",
        "\u062D\u062F\u064A\u062B", "\u0627\u0644\u0644\u0647"
    };

    static String[] words(String q) {
        String n = norm(q).replaceAll("[^\\p{L}\\p{N} ]", " ");
        String[] parts = n.split("\\s+");
        List<String> out = new ArrayList<>();
        for (String w : parts) {
            if (w.length() < 3) continue;
            boolean stop = false;
            for (String t : STOP) if (t.equals(w)) { stop = true; break; }
            if (!stop) out.add(w);
        }
        return out.toArray(new String[0]);
    }

    static boolean hits(String text, String[] words) {
        if (words.length == 0) return true;
        String n = norm(text);
        for (String w : words) if (n.contains(w)) return true;
        return false;
    }

    static List<Item> search(Context c, String q) {
        List<Item> out = new ArrayList<>();
        String[] ws = words(q);
        String raw = norm(q == null ? "" : q.trim());
        if (ws.length == 0 && raw.length() == 0) return out;
        for (Item it : all(c)) {
            boolean ok = ws.length > 0
                ? (hits(it.title, ws) || hits(it.hadith, ws) || hits(it.expl, ws) || hits(it.cat, ws))
                : norm(it.title + " " + it.hadith).contains(raw);
            if (ok) out.add(it);
            if (out.size() >= 12) break;
        }
        return out;
    }
}
