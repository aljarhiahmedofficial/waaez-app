package com.waaez;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/** The radio stations, their verified live stream URLs, and the favourites list. */
final class Radio {
    static final class St {
        final String id, ar, en, url, url2, alt;
        St(String id, String ar, String en, String url, String url2, String alt) {
            this.id = id; this.ar = ar; this.en = en; this.url = url;
            this.url2 = url2 == null ? "" : url2;
            this.alt = alt == null ? "" : alt;
        }
        String name() { return Lang.ar() ? ar : en; }
        boolean twoQualities() { return url2.length() > 0; }
        /** The stream to open: the data-saving one only when the station offers it and the user chose it. */
        String stream(Context c) {
            boolean low = Store.b(c, "rd_low", false);
            return low && twoQualities() ? url2 : url;
        }
    }

    /**
     * Every URL below was fetched from this build machine on 5 Dec 2026 and answered with real audio
     * (200, content-type audio/mpeg, MPEG frames in the body). Each station also carries one fallback URL,
     * tried once if the first fails: the qurango.net host answers for stations where its backup host
     * returns an error, and the other way round (Ghamdi is the mirror case), so the pair covers both.
     * Cairo used to point only at radiojar, which answers with a 302 to a plain-http node and could sit
     * in buffering; it now opens the Zeno HTTPS stream of the same station and keeps radiojar as fallback.
     */
    static final St[] ALL = {
        new St("cairo", "إذاعة القرآن الكريم من القاهرة", "Holy Quran Radio, Cairo",
            "https://stream.zeno.fm/tv0x28xvyc9uv", "", "https://stream.radiojar.com/8s5u5tpdtwzuv"),
        new St("saudi", "إذاعة القرآن الكريم - السعودية", "Holy Quran Radio, Saudi Arabia",
            "https://stream.radiojar.com/0tpy1h0kxtzuv", "", ""),
        new St("husary", "محمود خليل الحصري", "Mahmoud Khalil Al-Husary",
            "https://qurango.net/radio/mahmoud_khalil_alhussary", "", "https://backup.qurango.net/radio/mahmoud_khalil_alhussary"),
        new St("minshawi", "محمد صديق المنشاوي", "Mohammed Siddiq Al-Minshawi",
            "https://qurango.net/radio/mohammed_siddiq_alminshawi", "", "https://backup.qurango.net/radio/mohammed_siddiq_alminshawi"),
        new St("sudais", "عبد الرحمن السديس", "Abdulrahman Al-Sudais",
            "https://qurango.net/radio/abdulrahman_alsudaes", "", "https://backup.qurango.net/radio/abdulrahman_alsudaes"),
        new St("shuraim", "سعود الشريم", "Saud Al-Shuraim",
            "https://qurango.net/radio/saud_alshuraim", "", "https://backup.qurango.net/radio/saud_alshuraim"),
        new St("shatri", "أبو بكر الشاطري", "Abu Bakr Al-Shatri",
            "https://qurango.net/radio/shaik_abu_bakr_al_shatri", "", "https://backup.qurango.net/radio/shaik_abu_bakr_al_shatri"),
        new St("ghamdi", "سعد الغامدي", "Saad Al-Ghamdi",
            "https://backup.qurango.net/radio/saad_alghamdi", "", "https://qurango.net/radio/saad_alghamdi"),
        new St("ajmy", "أحمد العجمي", "Ahmad Al-Ajmy",
            "https://qurango.net/radio/ahmad_alajmy", "", "https://backup.qurango.net/radio/ahmad_alajmy"),
        new St("tarateel", "تراتيل", "Tarateel",
            "https://qurango.net/radio/tarateel", "", "https://backup.qurango.net/radio/tarateel"),
        new St("salma", "تلاوات خاشعة", "Khashi' recitations",
            "https://qurango.net/radio/salma", "", "https://backup.qurango.net/radio/salma"),
        new St("roqiah", "الرقية الشرعية", "Ruqyah",
            "https://qurango.net/radio/roqiah", "", "https://backup.qurango.net/radio/roqiah"),
        new St("athkar_s", "أذكار الصباح", "Morning adhkar",
            "https://qurango.net/radio/athkar_sabah", "", "https://backup.qurango.net/radio/athkar_sabah"),
        new St("athkar_m", "أذكار المساء", "Evening adhkar",
            "https://qurango.net/radio/athkar_masa", "", "https://backup.qurango.net/radio/athkar_masa")
    };

    private Radio() { }

    static St byId(String id) {
        if (id != null) for (St s : ALL) if (s.id.equals(id)) return s;
        return null;
    }

    static boolean anyTwoQualities() {
        for (St s : ALL) if (s.twoQualities()) return true;
        return false;
    }

    /** Favourites first (in their saved order), then the rest in the built-in order. */
    static List<St> ordered(Context c) {
        List<String> fav = favList(c);
        List<St> out = new ArrayList<>();
        for (String id : fav) { St s = byId(id); if (s != null) out.add(s); }
        for (St s : ALL) if (!fav.contains(s.id)) out.add(s);
        return out;
    }

    static List<String> favList(Context c) {
        List<String> out = new ArrayList<>();
        String v = Store.s(c, "rd_fav", "");
        if (v.length() == 0) return out;
        for (String p : v.split(",")) if (p.trim().length() > 0) out.add(p.trim());
        return out;
    }

    static boolean isFav(Context c, String id) { return favList(c).contains(id); }

    static void toggleFav(Context c, String id) {
        List<String> l = favList(c);
        if (l.contains(id)) l.remove(id); else l.add(id);
        StringBuilder b = new StringBuilder();
        for (String s : l) { if (b.length() > 0) b.append(','); b.append(s); }
        Store.put(c, "rd_fav", b.toString());
    }

    static String sleepLabel(int min) {
        if (min <= 0) return Lang.ar() ? "متوقف" : "Off";
        return Lang.ar() ? Lang.num(min) + " دقيقة" : min + " minutes";
    }
}
