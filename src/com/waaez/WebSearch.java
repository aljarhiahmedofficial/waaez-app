package com.waaez;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/** Online search over several sources at once: ويكيبيديا, ويكي مصدر and archive.org audio. */
final class WebSearch {
    static final class R {
        String title = "", source = "", snippet = "", url = "", id = "";
        boolean audio = false;
        int len = 0;
        String kind() { return audio ? Lang.t("st_type_audio") : Lang.t("st_type_text"); }
    }

    private WebSearch() { }

    static List<R> search(String term, int max) {
        List<R> out = new ArrayList<>();
        String t = term == null ? "" : term.trim();
        String q = t.length() == 0 ? "الصحابة" : t;
        try { out.addAll(mediawiki("https://ar.wikipedia.org/w/api.php", q, Lang.t("st_src_wiki"), 14)); } catch (Throwable e) { }
        try { out.addAll(mediawiki("https://ar.wikisource.org/w/api.php", q, Lang.t("st_src_ws"), 12)); } catch (Throwable e) { }
        try {
            List<Archive.Hit> hs = Archive.search(t.length() == 0 ? "قصص الصحابة" : ("قصص الصحابة " + t), 14);
            for (Archive.Hit h : hs) {
                R r = new R();
                r.title = h.title;
                r.id = h.id;
                r.audio = true;
                r.source = Lang.t("st_src_ar");
                r.url = "https://archive.org/details/" + h.id;
                out.add(r);
            }
        } catch (Throwable e) { }
        LinkedHashMap<String, R> m = new LinkedHashMap<>();
        for (R r : out) {
            String k = norm(r.title);
            if (k.length() == 0) continue;
            if (!m.containsKey(k)) m.put(k, r);
        }
        List<R> res = new ArrayList<>(m.values());
        return res.size() > max ? new ArrayList<>(res.subList(0, max)) : res;
    }

    private static List<R> mediawiki(String api, String q, String source, int n) throws Exception {
        String u = api + "?action=query&list=search&srsearch=" + Net.enc(q)
            + "&srlimit=" + n + "&srprop=snippet&format=json";
        JSONObject o = new JSONObject(Net.get(u));
        JSONArray a = o.getJSONObject("query").getJSONArray("search");
        List<R> out = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) {
            JSONObject x = a.getJSONObject(i);
            R r = new R();
            r.title = x.optString("title", "");
            r.source = source;
            r.snippet = strip(x.optString("snippet", ""));
            r.len = r.snippet.length();
            String page = r.title.replace(' ', '_');
            r.url = (api.contains("wikisource") ? "https://ar.wikisource.org/wiki/" : "https://ar.wikipedia.org/wiki/") + Net.enc(page);
            if (r.title.length() > 0) out.add(r);
        }
        return out;
    }

    static String strip(String s) {
        return s.replaceAll("<[^>]*>", "").replace("&quot;", "\"").replace("&amp;", "&")
            .replace("&#039;", "'").replace("&lt;", "<").replace("&gt;", ">").trim();
    }

    static String norm(String s) {
        return s.replaceAll("[\\s_\\u200f\\u200e]+", "").replaceAll("[^\\p{L}\\p{N}]", "");
    }
}
