package com.waaez;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** archive.org open API: search sermons/lessons and list their playable files. */
final class Archive {
    static final class Hit {
        String id = "", title = "", media = "";
    }

    static final class Media {
        String name = "", format = "", label = "";
        long bytes = 0;
        String url() { return Archive.url(id, name); }
        String id = "";
    }

    private Archive() { }

    static List<Hit> search(String query, int rows) throws Exception {
        String q = query + " AND mediatype:(audio OR movies)";
        int fetch = Math.max(rows * 3, 20);
        String u = "https://archive.org/advancedsearch.php?q=" + Net.enc(q)
            + "&fl%5B%5D=identifier&fl%5B%5D=title&fl%5B%5D=mediatype&rows=" + fetch + "&page=1&output=json";
        JSONObject o = new JSONObject(Net.get(u));
        JSONArray docs = o.getJSONObject("response").getJSONArray("docs");
        String[] ws = Mawaiz.words(query);
        List<Hit> keep = new ArrayList<>(), all = new ArrayList<>();
        for (int i = 0; i < docs.length(); i++) {
            JSONObject d = docs.getJSONObject(i);
            Hit h = new Hit();
            h.id = d.optString("identifier", "");
            Object t = d.opt("title");
            h.title = t == null ? h.id : String.valueOf(t);
            h.media = d.optString("mediatype", "");
            if (h.id.length() == 0) continue;
            all.add(h);
            if (Mawaiz.hits(h.title, ws)) keep.add(h);
        }
        List<Hit> out = keep.isEmpty() ? all : keep;
        return out.size() > rows ? new ArrayList<>(out.subList(0, rows)) : out;
    }

    static List<Media> files(String id) throws Exception {
        String u = "https://archive.org/metadata/" + Net.enc(id);
        JSONObject o = new JSONObject(Net.get(u));
        JSONArray fs = o.optJSONArray("files");
        List<Media> out = new ArrayList<>();
        if (fs == null) return out;
        for (int i = 0; i < fs.length(); i++) {
            JSONObject f = fs.getJSONObject(i);
            String name = f.optString("name", "");
            String low = name.toLowerCase();
            if (!(low.endsWith(".mp3") || low.endsWith(".ogg") || low.endsWith(".m4a")
                || low.endsWith(".mp4") || low.endsWith(".webm"))) continue;
            Media m = new Media();
            m.id = id;
            m.name = name;
            m.format = f.optString("format", low.substring(low.lastIndexOf('.') + 1).toUpperCase());
            m.bytes = f.optLong("size", 0);
            String height = f.optString("height", "");
            m.label = m.format + (height.length() > 0 ? " · " + height + "p" : "") + (m.bytes > 0 ? " · " + mb(m.bytes) : "");
            out.add(m);
        }
        return out;
    }

    static String url(String id, String file) {
        return "https://archive.org/download/" + id + "/" + Net.enc(file).replace("+", "%20");
    }

    static String mb(long b) {
        if (b >= 1024L * 1024L) return String.format(java.util.Locale.US, "%.1f MB", b / 1048576.0);
        return (b / 1024L) + " KB";
    }
}
