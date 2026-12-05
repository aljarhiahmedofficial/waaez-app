package com.waaez;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * The bundled hadiths: رياض الصالحين as كتب (books) holding أبواب (chapters) holding hadiths.
 * Read once from assets/hadiths.json. Also accepts the older flat {"chapters":[...]} shape.
 */
final class Hadiths {
    static final class Item {
        String id = "", t = "", h = "", g = "", a = "", r = "", e = "", chapter = "", book = "";
    }

    static final class Chapter {
        String id = "", t = "", book = "";
        final List<Item> items = new ArrayList<>();
    }

    static final class Book {
        String t = "";
        final List<Chapter> chapters = new ArrayList<>();
    }

    private static List<Book> cache;

    private Hadiths() { }

    static synchronized List<Book> books(Context c) {
        if (cache != null) return cache;
        List<Book> out = new ArrayList<>();
        try {
            InputStream in = c.getAssets().open("hadiths.json");
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int r;
            while ((r = in.read(b)) > 0) bo.write(b, 0, r);
            in.close();
            JSONObject o = new JSONObject(new String(bo.toByteArray(), "UTF-8"));

            JSONArray bs = o.optJSONArray("books");
            if (bs != null) {
                for (int i = 0; i < bs.length(); i++) {
                    JSONObject bo2 = bs.getJSONObject(i);
                    Book bk = new Book();
                    bk.t = bo2.optString("t", "");
                    JSONArray cs = bo2.optJSONArray("chapters");
                    for (int j = 0; cs != null && j < cs.length(); j++) {
                        JSONObject co = cs.getJSONObject(j);
                        Chapter ch = new Chapter();
                        ch.book = bk.t;
                        ch.id = "b" + i + "c" + j;
                        ch.t = co.optString("t", "");
                        JSONArray is = co.optJSONArray("items");
                        for (int k = 0; is != null && k < is.length(); k++) {
                            JSONObject io = is.getJSONObject(k);
                            Item it = new Item();
                            it.id = io.optString("n", io.optString("id", ""));
                            it.t = io.optString("t", "");
                            it.h = io.optString("h", "");
                            it.g = io.optString("g", "");
                            it.a = io.optString("a", "");
                            it.r = io.optString("r", "");
                            it.e = io.optString("e", "");
                            it.chapter = ch.t;
                            it.book = bk.t;
                            ch.items.add(it);
                        }
                        bk.chapters.add(ch);
                    }
                    out.add(bk);
                }
            } else {
                // older flat shape: one implicit book
                Book bk = new Book();
                bk.t = Lang.t("hd_title");
                JSONArray cs = o.optJSONArray("chapters");
                for (int i = 0; cs != null && i < cs.length(); i++) {
                    JSONObject co = cs.getJSONObject(i);
                    Chapter ch = new Chapter();
                    ch.book = bk.t;
                    ch.id = co.optString("id", "c" + i);
                    ch.t = co.optString("t", "");
                    JSONArray is = co.optJSONArray("items");
                    for (int j = 0; is != null && j < is.length(); j++) {
                        JSONObject io = is.getJSONObject(j);
                        Item it = new Item();
                        it.id = io.optString("id", "");
                        it.t = io.optString("t", "");
                        it.h = io.optString("h", "");
                        it.g = io.optString("g", "");
                        it.a = io.optString("a", "");
                        it.r = io.optString("r", "");
                        it.e = io.optString("e", "");
                        it.chapter = ch.t;
                        it.book = bk.t;
                        ch.items.add(it);
                    }
                    bk.chapters.add(ch);
                }
                out.add(bk);
            }
        } catch (Throwable e) { }
        cache = out;
        return out;
    }

    /** Every chapter, in book order. */
    static List<Chapter> all(Context c) {
        List<Chapter> out = new ArrayList<>();
        for (Book b : books(c)) out.addAll(b.chapters);
        return out;
    }

    static int count(Context c) {
        int n = 0;
        for (Chapter ch : all(c)) n += ch.items.size();
        return n;
    }

    static int chapterCount(Context c) { return all(c).size(); }

    static Chapter chapter(Context c, String id) {
        if (id == null) return null;
        for (Chapter ch : all(c)) if (ch.id.equals(id)) return ch;
        return null;
    }

    static Item item(Context c, String chapterId, String itemId) {
        Chapter ch = chapter(c, chapterId);
        if (ch == null) return null;
        for (Item i : ch.items) if (i.id.equals(itemId)) return i;
        return null;
    }

    /** Every word must appear in the hadith text, its title, its takhrij or its explanation. */
    static List<Item> search(Context c, String q) {
        List<Item> out = new ArrayList<>();
        if (q == null || q.trim().length() == 0) return out;
        String[] ws = q.trim().split("\\s+");
        for (Chapter ch : all(c)) {
            for (Item it : ch.items) {
                boolean ok = true;
                for (String w : ws) {
                    if (w.length() == 0) continue;
                    if (!(it.t.contains(w) || it.h.contains(w) || it.g.contains(w) || it.e.contains(w))) { ok = false; break; }
                }
                if (ok) out.add(it);
            }
        }
        return out;
    }

    /** What the copy and share buttons hand out. */
    static String text(Item it) {
        StringBuilder b = new StringBuilder();
        b.append(it.t.length() > 0 ? it.t : it.h).append("\n\n");
        if (it.g.length() > 0) b.append(Lang.t("hd_grade")).append(": ").append(it.g).append("\n");
        if (it.a.length() > 0) b.append(it.a).append("\n");
        if (it.r.length() > 0) b.append(Lang.t("hd_ref")).append(": ").append(it.r).append("\n");
        b.append("\u2014 ").append(Lang.t("app"));
        return b.toString();
    }

    static int fontSp(int level) {
        switch (level) {
            case 0: return 20;
            case 2: return 28;
            default: return 24;
        }
    }
}
