package com.waaez;

/** Pure math: offline prayer times and Hijri date. No Android dependencies. */
final class Astro {
    // {fajrAngle, ishaAngle, ishaMinutesAfterMaghrib}
    static final double[][] METHODS = {
        {19.5, 17.5, 0},   // 0 Egyptian General Authority of Survey (default)
        {18, 17, 0},       // 1 Muslim World League
        {18, 18, 0},       // 2 Karachi
        {18.5, 0, 90},     // 3 Umm al-Qura
        {15, 15, 0}        // 4 ISNA
    };
    static final String[][] METHOD_NAMES = {
        {"الهيئة المصرية العامة للمساحة (الافتراضي)", "Egyptian General Authority of Survey (default)"},
        {"رابطة العالم الإسلامي", "Muslim World League"},
        {"جامعة العلوم الإسلامية بكراتشي", "University of Islamic Sciences, Karachi"},
        {"أم القرى (مكة المكرمة)", "Umm al-Qura (Makkah)"},
        {"أمريكا الشمالية (ISNA)", "North America (ISNA)"}
    };

    private static double dsin(double d) { return Math.sin(Math.toRadians(d)); }
    private static double dcos(double d) { return Math.cos(Math.toRadians(d)); }
    private static double dtan(double d) { return Math.tan(Math.toRadians(d)); }
    private static double dacos(double x) { return Math.toDegrees(Math.acos(x)); }
    private static double dasin(double x) { return Math.toDegrees(Math.asin(x)); }
    private static double datan2(double y, double x) { return Math.toDegrees(Math.atan2(y, x)); }
    private static double dacot(double x) { return Math.toDegrees(Math.atan(1.0 / x)); }
    private static double fixAngle(double a) { a = a - 360.0 * Math.floor(a / 360.0); return a; }
    private static double fixHour(double a) { a = a - 24.0 * Math.floor(a / 24.0); return a; }

    static double julian(int y, int m, int d) {
        if (m <= 2) { y -= 1; m += 12; }
        double a = Math.floor(y / 100.0);
        double b = 2 - a + Math.floor(a / 4.0);
        return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + d + b - 1524.5;
    }

    private static double[] sunPos(double jd) {
        double D = jd - 2451545.0;
        double g = fixAngle(357.529 + 0.98560028 * D);
        double q = fixAngle(280.459 + 0.98564736 * D);
        double L = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g));
        double e = 23.439 - 0.00000036 * D;
        double ra = datan2(dcos(e) * dsin(L), dcos(L)) / 15.0;
        ra = fixHour(ra);
        double eqt = q / 15.0 - ra;
        double decl = dasin(dsin(e) * dsin(L));
        return new double[]{decl, eqt};
    }

    private static double midDay(double jd, double t) {
        double eqt = sunPos(jd + t)[1];
        return fixHour(12 - eqt);
    }

    private static double sunAngleTime(double jd, double lat, double angle, double t, boolean ccw) {
        double decl = sunPos(jd + t)[0];
        double noon = midDay(jd, t);
        double x = (-dsin(angle) - dsin(decl) * dsin(lat)) / (dcos(decl) * dcos(lat));
        if (x > 1 || x < -1) return Double.NaN;
        double tt = dacos(x) / 15.0;
        return noon + (ccw ? -tt : tt);
    }

    private static double asrTime(double jd, double lat, double factor, double t) {
        double decl = sunPos(jd + t)[0];
        double angle = -dacot(factor + dtan(Math.abs(lat - decl)));
        return sunAngleTime(jd, lat, angle, t, false);
    }

    /** Returns local hours for fajr, sunrise, dhuhr, asr, maghrib, isha (NaN if undefined). */
    static double[] times(double lat, double lon, int y, int m, int d, double tz, int method) {
        if (method < 0 || method >= METHODS.length) method = 0;
        double[] mp = METHODS[method];
        double jd = julian(y, m, d) - lon / (15.0 * 24.0);
        double fajr = sunAngleTime(jd, lat, mp[0], 5 / 24.0, true);
        double sunrise = sunAngleTime(jd, lat, 0.833, 6 / 24.0, true);
        double dhuhr = midDay(jd, 12 / 24.0);
        double asr = asrTime(jd, lat, 1, 13 / 24.0);
        double sunset = sunAngleTime(jd, lat, 0.833, 18 / 24.0, false);
        double maghrib = sunset;
        double isha = mp[2] > 0 ? maghrib + 0 : sunAngleTime(jd, lat, mp[1], 18 / 24.0, false);
        double adj = tz - lon / 15.0;
        fajr += adj; sunrise += adj; dhuhr += adj; asr += adj; maghrib += adj; isha += adj;
        if (mp[2] > 0) isha = maghrib + mp[2] / 60.0;
        return new double[]{fajr, sunrise, dhuhr, asr, maghrib, isha};
    }

    /** Umm al-Qura Hijri date for an epoch day (UTC days since 1970-01-01) plus the user's day offset. */
    static int[] hijri(long epochDay, int adjust) { return Hijri.of(epochDay, adjust); }

    /**
     * Kuwaiti (tabular, arithmetic) Hijri conversion from the Julian day number. Only used for dates
     * outside the Umm al-Qura table in Hijri.java, so the app still answers instead of failing.
     */
    static int[] tabular(long epochDay) {
        long jd = epochDay + 2440588L;
        long l = jd - 1948440 + 10632;
        long n = (l - 1) / 10631;
        l = l - 10631 * n + 354;
        long j = ((10985 - l) / 5316) * ((50 * l) / 17719) + (l / 5670) * ((43 * l) / 15238);
        l = l - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29;
        long m = (24 * l) / 709;
        long d = l - (709 * m) / 24;
        long y = 30 * n + j - 30;
        return new int[]{(int) y, (int) m, (int) d};
    }
}
