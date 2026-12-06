package com.waaez;

/**
 * Umm al-Qura Hijri calendar, computed offline on the device.
 *
 * The month lengths below are the Umm al-Qura (KACST) month starts for the Hijri years 1435 to 1475,
 * i.e. Gregorian 4 Nov 2013 to about 2053: '9' means that month has 29 days, '0' means 30. The anchor is
 * 1 Muharram 1435 = 4 November 2013 (epoch day 16013). A Gregorian date is turned into a Hijri one by
 * walking the table, so there is no floating point and no network.
 *
 * Checked against an independent converter (api.aladhan.com, Umm al-Qura): 5 Jul 2025 = 10 Muharram 1447,
 * 26 May 2026 = 9 Dhu al-Hijjah 1447, 18 Feb 2026 = 1 Ramadan 1447, 20 Mar 2026 = 1 Shawwal 1447,
 * 26 Jun 2025 = 1 Muharram 1447.
 *
 * Outside the table the old arithmetic (Kuwaiti) routine is used, so the app still answers for a date far
 * in the past or future instead of failing.
 */
final class Hijri {
    /** First Hijri year in the table. */
    static final int Y0 = 1435;
    /** Number of Hijri years in the table. */
    static final int YEARS = 41;
    /** Epoch day (days since 1970-01-01) of 1 Muharram 1435. */
    static final long ANCHOR = 16013L;

    private static final String LENS =
        "0909090900909090909090900900990909900900099099090900090909909090009090990909"
        + "0090090990909090090909090909090090900990909090009099099090009009909909000909"
        + "0909909009009090990909009009090990909009009099090909000909909090900099090909"
        + "9000909090909900909009090990909000909099099009000909909900900090990990090090"
        + "9090990090900909090909090909009090990900900909099090900090909909900009090990"
        + "9090090090990909090090909090990090090099099009090009909909009009090909909009"
        + "090090990909009009099090909000909909";

    private Hijri() { }

    static int monthLength(int index) { return LENS.charAt(index) == '9' ? 29 : 30; }

    static int totalDays() { return 14529; }

    /** {year, month (1-12), day} for an epoch day, with a manual day offset (the user's adjustment). */
    static int[] of(long epochDay, int adjust) {
        long d = epochDay + adjust - ANCHOR;
        if (d < 0 || d >= totalDays()) return Astro.tabular(epochDay + adjust);
        int y = Y0, m = 1;
        while (true) {
            int len = monthLength((y - Y0) * 12 + (m - 1));
            if (d < len) return new int[]{y, m, (int) d + 1};
            d -= len;
            m++;
            if (m > 12) {
                m = 1;
                y++;
                if (y > Y0 + YEARS - 1) return Astro.tabular(epochDay + adjust);
            }
        }
    }
}
