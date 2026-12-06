package com.waaez;

import android.content.Context;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

/**
 * The voluntary fasts the app reminds about, and the evening message that announces tomorrow's fast.
 *
 * Days covered:
 *  - Monday and Thursday (صيام الاثنين والخميس)
 *  - the white days: 13, 14 and 15 of every Hijri month (الأيام البيض)
 *  - تاسوعاء (9 محرم) and عاشوراء (10 محرم)
 *  - يوم عرفة (9 ذو الحجة) and the first nine days of ذو الحجة (1-8 are announced as "أول تسع")
 *  - the six days of شوال (2-7 شوال)
 * Not announced: Ramadan itself (the fast is obligatory), the two Eids, and the days of Tashreeq
 * (10-13 ذو الحجة), where fasting is not allowed.
 */
final class Fasting {
    static final int TIME_AFTER_MAGHRIB = 0, TIME_AFTER_MAGHRIB_30 = 1, TIME_20 = 2, TIME_21 = 3, TIME_22 = 4;
    static final int[] TIMES = {TIME_AFTER_MAGHRIB, TIME_AFTER_MAGHRIB_30, TIME_20, TIME_21, TIME_22};

    private Fasting() { }

    /** Epoch day (UTC days since 1970-01-01) of the local calendar day in {@code local}. */
    static long epochDay(Calendar local) {
        Calendar u = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        u.clear();
        u.set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH));
        return u.getTimeInMillis() / 86400000L;
    }

    static int[] hijri(Context c, long epochDay) { return Astro.hijri(epochDay, Store.i(c, "hadj", 0)); }

    static String monthName(int month) {
        int i = Math.max(0, Math.min(11, month - 1));
        return (Lang.ar() ? PrayerCalc.AR_H : PrayerCalc.EN_H)[i];
    }

    /**
     * Labels of the voluntary fasts on that day, for the categories the user left on. Empty when there is
     * none, or when fasting that day is not allowed.
     *
     * @param dowMonday the day of week as java.util.Calendar.DAY_OF_WEEK (SUNDAY = 1 ... SATURDAY = 7)
     */
    static List<String> labels(Context c, long epochDay, int dowMonday) {
        List<String> out = new ArrayList<>();
        int[] h = hijri(c, epochDay);
        int hm = h[1], hd = h[2];
        boolean ramadan = hm == 9;
        boolean forbidden = (hm == 10 && hd == 1) || (hm == 12 && hd >= 10 && hd <= 13);
        if (forbidden) return out;

        if (!ramadan) {
            if (Store.b(c, "fast_mon_thu", true)) {
                if (dowMonday == Calendar.MONDAY) out.add(Lang.t("fast_mon"));
                else if (dowMonday == Calendar.THURSDAY) out.add(Lang.t("fast_thu"));
            }
            if (Store.b(c, "fast_white", true) && hd >= 13 && hd <= 15) {
                out.add(Lang.t("fast_white") + " (" + Lang.num(hd) + " " + monthName(hm) + ")");
            }
            if (Store.b(c, "fast_other", true)) {
                if (hm == 1 && hd == 9) out.add(Lang.t("fast_tasua"));
                else if (hm == 1 && hd == 10) out.add(Lang.t("fast_ashura"));
                else if (hm == 12 && hd == 9) out.add(Lang.t("fast_arafah"));
                else if (hm == 12 && hd >= 1 && hd <= 8) out.add(Lang.t("fast_dhulhijjah"));
                else if (hm == 10 && hd >= 2 && hd <= 7) out.add(Lang.t("fast_shawwal"));
            }
        }
        return out;
    }

    /** "غدًا صيام الاثنين" and, when two fall on the same day, "غدًا صيام الاثنين وصيام الأيام البيض". */
    static String message(List<String> labels) {
        StringBuilder sb = new StringBuilder(Lang.t("fast_tomorrow"));
        for (int i = 0; i < labels.size(); i++) {
            if (i > 0) sb.append(Lang.t("fast_and"));
            sb.append(labels.get(i));
        }
        return sb.toString();
    }
}
