package com.waaez;

import android.content.Context;
import java.io.File;

/**
 * Muezzin catalogue.
 * Two recordings are bundled in res/raw (adhan_default_1 / adhan_default_2).
 * The rest are real recordings hosted on archive.org; the app streams them for
 * listening and downloads them into filesDir/muezzins/<id>.mp3 to use offline.
 */
final class Muezzins {

    static final String D1 = "default_1";   // bundled, Fajr
    static final String D2 = "default_2";   // bundled, other prayers

    /** One downloadable muezzin. path is the file name inside the archive.org item. */
    static final class Remote {
        final String id, ar, en, path;
        Remote(String id, String ar, String en, String path) {
            this.id = id; this.ar = ar; this.en = en; this.path = path;
        }
        String url() {
            return BASE + path.replace(" ", "%20");
        }
    }

    private static final String BASE =
        "https://archive.org/download/adhanclock-qurancube/Adhan%20Clock%20-%20Quran%20Cube%20-%20Final/";

    static final Remote[] REMOTE = {
        new Remote("m_ali_mulla", "الشيخ علي أحمد ملا", "Sheikh Ali Ahmed Mulla",
            "Adhan 1 - Makkah - Sheikh Ali Mulla - High Q.mp3"),
        new Remote("m_afasy", "الشيخ مشاري راشد العفاسي", "Sheikh Mishary Rashid Alafasy",
            "Adhan 3 - Mishary Al Afasy.mp3"),
        new Remote("m_ghazali", "الشيخ محمد غزالي", "Sheikh Mohammed Ghazali",
            "Adhan 6 - Mohammed Ghazali .mp3"),
        new Remote("m_latif", "الشيخ فيصل لطيف", "Sheikh Faisal Latif",
            "Adhan 9 - Faisal Latif.mp3"),
        new Remote("m_madina", "أذان المسجد النبوي - المدينة المنورة", "Prophet's Mosque, Madinah",
            "Adhan 10 - Madina .mp3"),
        new Remote("m_shahat", "الشيخ حسين شحات", "Sheikh Hussain Shahat",
            "Adhan 13 - Hussain shahat.mp3"),
        new Remote("m_khoja", "الشيخ أحمد خوجه", "Sheikh Ahmad Khoja",
            "Adhan 14 - Ahmad Khoja.mp3"),
        new Remote("m_afasy_fajr", "أذان الفجر - الشيخ مشاري راشد العفاسي", "Fajr adhan - Sheikh Mishary Alafasy",
            "Fajr 1 - Mishary .mp3"),
    };

    static Remote remote(String id) {
        for (Remote r : REMOTE) if (r.id.equals(id)) return r;
        return null;
    }

    /** Prefix of a sound the user added from his own phone. The file lives in filesDir/muezzins. */
    static final String CUSTOM = "local_";

    static boolean isCustom(String id) { return id != null && id.startsWith(CUSTOM); }

    /** The sounds the user added himself, oldest first. A row whose file has gone is skipped. */
    static java.util.List<String> customs(Context c) {
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        for (String s : Store.s(c, "muz_customs", "").split(";")) {
            if (s.length() > 0 && isCustom(s) && file(c, s).exists()) out.add(s);
        }
        return out;
    }

    static void addCustom(Context c, String id, String label, String fileName) {
        Store.put(c, "muz_name_" + id, label);
        Store.put(c, "muz_file_" + id, fileName);
        String raw = Store.s(c, "muz_customs", "");
        Store.put(c, "muz_customs", raw.length() == 0 ? id : raw + ";" + id);
    }

    static void forgetCustom(Context c, String id) {
        try { file(c, id).delete(); } catch (Throwable e) { }
        StringBuilder sb = new StringBuilder();
        for (String s : Store.s(c, "muz_customs", "").split(";")) {
            if (s.length() == 0 || s.equals(id)) continue;
            if (sb.length() > 0) sb.append(';');
            sb.append(s);
        }
        Store.put(c, "muz_customs", sb.toString());
    }

    static String name(Context c, String id) {
        if (isCustom(id)) return Store.s(c, "muz_name_" + id, Lang.t("muez_local"));
        if (D1.equals(id)) return Lang.t("muez_d1");
        if (D2.equals(id)) return Lang.t("muez_d2");
        Remote r = remote(id);
        if (r != null) return Lang.ar() ? r.ar : r.en;
        return Lang.t("muez_d1");
    }

    /** Default muezzin for a prayer slot (0 = fajr, 1 = sunrise, ...). */
    static String defaultFor(int idx) { return idx == 0 ? D1 : D2; }

    /** Raw resource id for a bundled muezzin, or 0. */
    static int rawId(Context c, String id) {
        if (!D1.equals(id) && !D2.equals(id)) return 0;
        try { return c.getResources().getIdentifier("adhan_" + id, "raw", c.getPackageName()); }
        catch (Throwable e) { return 0; }
    }

    static File dir(Context c) {
        File d = new File(c.getApplicationContext().getFilesDir(), "muezzins");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    static File file(Context c, String id) {
        if (isCustom(id)) {
            String fn = Store.s(c, "muz_file_" + id, "");
            return new File(dir(c), fn.length() > 0 ? fn : id + ".mp3");
        }
        return new File(dir(c), id + ".mp3");
    }

    static boolean isDownloaded(Context c, String id) {
        if (isCustom(id)) {
            File f = file(c, id);
            return f.exists() && f.length() > 10000;
        }
        if (remote(id) == null) return false;
        File f = file(c, id);
        return f.exists() && f.length() > 100000;
    }

    /** Ids of every muezzin that can be chosen right now: the user's own sounds, the two bundled, the downloaded ones. */
    static String[] selectable(Context c) {
        java.util.ArrayList<String> out = new java.util.ArrayList<>(customs(c));
        out.add(D1);
        out.add(D2);
        for (Remote r : REMOTE) if (isDownloaded(c, r.id)) out.add(r.id);
        return out.toArray(new String[0]);
    }

    /** Keeps a stored choice usable: a downloaded muezzin that is gone falls back to the bundled one. */
    static String resolve(Context c, int idx) {
        String id = Store.s(c, Store.k(idx, "muz"), defaultFor(idx));
        if (D1.equals(id) || D2.equals(id)) return id;
        return isDownloaded(c, id) ? id : defaultFor(idx);
    }
}
