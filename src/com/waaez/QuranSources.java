package com.waaez;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * The Quran audio sources, behind one shape so a source can be added or dropped without touching the
 * screens. Every source answers two questions: what sets does a search find, and what files does a set
 * contain. Nothing here scrapes a page or rips a video: mp3quran's own API, archive.org's own search and
 * metadata, both of which are meant to be read this way.
 */
final class QuranSources {
    static final String MP3QURAN = "mp3quran", ARCHIVE = "archive";
    static final String API_RECITERS = "https://mp3quran.net/api/v3/reciters?language=ar";
    static final String API_ARCHIVE = "https://archive.org/advancedsearch.php";

    /** One downloadable set: a reciter's mushaf on one source. */
    static final class Set {
        String source = "", id = "", reciter = "", title = "", server = "";
        int surahCount;
        int bitrate;      // kbps, measured from the first file; 0 when not measured yet
        long size = -1;   // total bytes; -1 when not measured yet
        String key() { return source + ":" + id; }
        String quality() { return bitrate > 0 ? (bitrate + " kbps") : ""; }
    }

    /** One file inside a set: a surah, or an archive item's track. */
    static final class Item {
        int n;
        String label = "", url = "";
        long size = -1;
    }

    private static List<Set> reciterSets;

    private QuranSources() { }

    static String sourceName(String source) {
        return MP3QURAN.equals(source) ? "mp3quran.net" : (ARCHIVE.equals(source) ? "archive.org" : source);
    }

    /** The reciter list is one JSON document, fetched once per run of the app. */
    static synchronized List<Set> reciters() throws Exception {
        if (reciterSets != null) return reciterSets;
        List<Set> out = new ArrayList<>();
        JSONObject o = new JSONObject(Net.get(API_RECITERS));
        JSONArray rs = o.optJSONArray("reciters");
        if (rs != null) for (int i = 0; i < rs.length(); i++) {
            JSONObject r = rs.optJSONObject(i);
            if (r == null) continue;
            String name = r.optString("name", "");
            JSONArray ms = r.optJSONArray("moshaf");
            if (ms == null) continue;
            for (int j = 0; j < ms.length(); j++) {
                JSONObject m = ms.optJSONObject(j);
                if (m == null) continue;
                String server = m.optString("server", "");
                if (server.length() == 0) continue;
                Set s = new Set();
                s.source = MP3QURAN;
                s.id = String.valueOf(m.optInt("id", j));
                s.reciter = name;
                s.title = m.optString("name", "");
                s.server = server;
                s.surahCount = m.optInt("surah_total", 0);
                if (s.surahCount <= 0) s.surahCount = 114;
                out.add(s);
            }
        }
        reciterSets = out;
        return out;
    }

    static List<Set> searchMp3quran(String query, int limit) throws Exception {
        List<Set> all = reciters();
        String[] q = ArText.tokens(query);
        if (q.length == 0) return new ArrayList<>(all.subList(0, Math.min(limit, all.size())));
        final int need = Math.max(1, (q.length + 1) / 2);
        List<Set> out = new ArrayList<>();
        for (Set s : all) if (ArText.score(s.reciter + " " + s.title, q) >= need) out.add(s);
        Collections.sort(out, (a, b) -> ArText.score(b.reciter + " " + b.title, q) - ArText.score(a.reciter + " " + a.title, q));
        return out.size() > limit ? new ArrayList<>(out.subList(0, limit)) : out;
    }

    /**
     * archive.org search. Its own search does not fold Arabic well, so a broad query goes out and the
     * matching is done here with the same folding the reciter list uses.
     */
    static List<Set> searchArchive(String query, int limit) throws Exception {
        String[] q = ArText.tokens(query);
        if (q.length == 0) return new ArrayList<>();
        StringBuilder words = new StringBuilder();
        for (String t : q) { if (words.length() > 0) words.append(' '); words.append(t); }
        String url = API_ARCHIVE + "?q=" + Net.enc("mediatype:(audio) AND (quran OR قرآن OR القران) AND (" + words + ")")
            + "&fl%5B%5D=identifier&fl%5B%5D=title&fl%5B%5D=item_size&rows=40&page=1&output=json";
        List<Set> out = new ArrayList<>();
        JSONObject o = new JSONObject(Net.get(url));
        JSONObject resp = o.optJSONObject("response");
        JSONArray docs = resp == null ? null : resp.optJSONArray("docs");
        if (docs == null) return out;
        for (int i = 0; i < docs.length() && out.size() < limit; i++) {
            JSONObject d = docs.optJSONObject(i);
            if (d == null) continue;
            String title = d.optString("title", "");
            String id = d.optString("identifier", "");
            if (id.length() == 0) continue;
            if (ArText.score(title, q) < Math.max(1, (q.length + 1) / 2)) continue;
            Set s = new Set();
            s.source = ARCHIVE;
            s.id = id;
            s.reciter = title;
            s.title = "archive.org";
            out.add(s);
        }
        return out;
    }

    /** Every file in a set, in order. */
    static List<Item> items(Context c, Set s) throws Exception {
        List<Item> out = new ArrayList<>();
        if (MP3QURAN.equals(s.source)) {
            List<Quran.Surah> names = null;
            try { names = Quran.load(c, "hafs"); } catch (Throwable e) { }
            for (int n = 1; n <= s.surahCount; n++) {
                Item it = new Item();
                it.n = n;
                it.url = s.server + String.format(Locale.US, "%03d", n) + ".mp3";
                it.label = names != null && names.size() >= n ? names.get(n - 1).name : (Lang.t("surah") + " " + Lang.num(n));
                out.add(it);
            }
            return out;
        }
        JSONObject o = new JSONObject(Net.get("https://archive.org/metadata/" + s.id));
        JSONArray fs = o.optJSONArray("files");
        if (fs == null) return out;
        List<Item> tracks = new ArrayList<>();
        for (int i = 0; i < fs.length(); i++) {
            JSONObject f = fs.optJSONObject(i);
            if (f == null) continue;
            String name = f.optString("name", "");
            if (!name.toLowerCase(Locale.US).endsWith(".mp3")) continue;
            Item it = new Item();
            it.url = "https://archive.org/download/" + s.id + "/" + name;
            it.label = name;
            it.size = f.optLong("size", -1);
            tracks.add(it);
        }
        Collections.sort(tracks, (a, b) -> a.label.compareToIgnoreCase(b.label));
        for (int i = 0; i < tracks.size(); i++) {
            tracks.get(i).n = i + 1;
            out.add(tracks.get(i));
        }
        s.surahCount = out.size();
        return out;
    }

    /** Bytes on the server, or -1. */
    static long size(String url) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setRequestMethod("HEAD");
            c.setConnectTimeout(15000);
            c.setReadTimeout(15000);
            c.setRequestProperty("User-Agent", Net.UA);
            long len = c.getContentLength();
            return len;
        } catch (Throwable e) {
            return -1;
        } finally {
            try { if (c != null) c.disconnect(); } catch (Throwable e) { }
        }
    }

    /**
     * The real bitrate of a file, read from its own MPEG frame header, so the number shown is the number
     * of the file and not a guess from a name.
     */
    static int bitrate(String url) {
        HttpURLConnection c = null;
        InputStream in = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(15000);
            c.setReadTimeout(15000);
            c.setRequestProperty("Range", "bytes=0-8191");
            c.setRequestProperty("User-Agent", Net.UA);
            in = c.getInputStream();
            byte[] b = new byte[8192];
            int n = in.read(b);
            return parseBitrate(b, n);
        } catch (Throwable e) {
            return 0;
        } finally {
            try { if (in != null) in.close(); } catch (Throwable e) { }
            try { if (c != null) c.disconnect(); } catch (Throwable e) { }
        }
    }

    private static final int[] BR_V1L3 = {0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320, 0};
    private static final int[] BR_V1L2 = {0, 32, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320, 384, 0};
    private static final int[] BR_V2L3 = {0, 8, 16, 24, 32, 40, 48, 56, 64, 80, 96, 112, 128, 144, 160, 0};

    static int parseBitrate(byte[] b, int len) {
        if (b == null || len < 4) return 0;
        for (int i = 0; i + 3 < len; i++) {
            if ((b[i] & 0xFF) != 0xFF || (b[i + 1] & 0xE0) != 0xE0) continue;
            int version = (b[i + 1] >> 3) & 0x03;   // 3 = MPEG1, 2 = MPEG2, 0 = MPEG2.5
            int layer = (b[i + 1] >> 1) & 0x03;     // 1 = layer III, 2 = layer II
            int idx = (b[i + 2] >> 4) & 0x0F;
            if (version == 1 || layer == 0 || idx == 0 || idx == 15) continue;
            if (version == 3) return layer == 1 ? BR_V1L3[idx] : BR_V1L2[idx];
            return BR_V2L3[idx];
        }
        return 0;
    }
}
