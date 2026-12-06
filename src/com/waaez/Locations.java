package com.waaez;

import java.util.ArrayList;
import java.util.List;

/** Built-in offline list: countries and their governorates/states/main cities. */
final class Locations {
    static final class Country { String code, ar, en, tz; List<Place> places = new ArrayList<>(); }
    static final class Place { String ar, en; double lat, lon; }

    // C|code|ar|en|tz   then   S|ar|en|lat|lon
    private static final String[] DATA = {
"C|EG|مصر|Egypt|Africa/Cairo",
"S|القاهرة|Cairo|30.04|31.24","S|الجيزة|Giza|30.01|31.21","S|الإسكندرية|Alexandria|31.20|29.92","S|الفيوم|Fayoum|29.31|30.84",
"S|بني سويف|Beni Suef|29.07|31.10","S|المنيا|Minya|28.11|30.75","S|أسيوط|Asyut|27.18|31.18","S|سوهاج|Sohag|26.56|31.70",
"S|قنا|Qena|26.16|32.72","S|الأقصر|Luxor|25.69|32.64","S|أسوان|Aswan|24.09|32.90","S|البحر الأحمر (الغردقة)|Red Sea (Hurghada)|27.26|33.81",
"S|الوادي الجديد (الخارجة)|New Valley (Kharga)|25.45|30.55","S|مطروح|Matrouh|31.35|27.24","S|شمال سيناء (العريش)|North Sinai (Arish)|31.13|33.80",
"S|جنوب سيناء (الطور)|South Sinai (El Tor)|28.24|33.62","S|السويس|Suez|29.97|32.55","S|الإسماعيلية|Ismailia|30.60|32.27",
"S|بورسعيد|Port Said|31.27|32.30","S|دمياط|Damietta|31.42|31.81","S|الدقهلية (المنصورة)|Dakahlia (Mansoura)|31.04|31.38",
"S|الشرقية (الزقازيق)|Sharqia (Zagazig)|30.59|31.50","S|القليوبية (بنها)|Qalyubia (Banha)|30.46|31.18","S|كفر الشيخ|Kafr El Sheikh|31.11|30.94",
"S|الغربية (طنطا)|Gharbia (Tanta)|30.79|31.00","S|المنوفية (شبين الكوم)|Monufia (Shibin El Kom)|30.55|31.01","S|البحيرة (دمنهور)|Beheira (Damanhur)|31.04|30.47",
"C|SA|السعودية|Saudi Arabia|Asia/Riyadh",
"S|الرياض|Riyadh|24.71|46.68","S|مكة المكرمة|Makkah|21.42|39.83","S|جدة|Jeddah|21.54|39.17","S|المدينة المنورة|Madinah|24.47|39.61",
"S|الشرقية (الدمام)|Eastern (Dammam)|26.43|50.10","S|القصيم (بريدة)|Qassim (Buraydah)|26.33|43.97","S|حائل|Hail|27.52|41.70","S|تبوك|Tabuk|28.38|36.57",
"S|عسير (أبها)|Asir (Abha)|18.22|42.50","S|جازان|Jazan|16.89|42.55","S|نجران|Najran|17.49|44.13","S|الباحة|Al Bahah|20.01|41.47",
"S|الجوف (سكاكا)|Al Jawf (Sakaka)|29.97|40.21","S|الحدود الشمالية (عرعر)|Northern Borders (Arar)|30.98|41.02",
"C|AE|الإمارات|United Arab Emirates|Asia/Dubai",
"S|أبوظبي|Abu Dhabi|24.45|54.38","S|دبي|Dubai|25.20|55.27","S|الشارقة|Sharjah|25.35|55.42","S|عجمان|Ajman|25.41|55.44",
"S|أم القيوين|Umm Al Quwain|25.56|55.55","S|رأس الخيمة|Ras Al Khaimah|25.79|55.94","S|الفجيرة|Fujairah|25.12|56.33",
"C|KW|الكويت|Kuwait|Asia/Kuwait",
"S|مدينة الكويت|Kuwait City|29.38|47.99","S|الأحمدي|Al Ahmadi|29.08|48.08","S|الجهراء|Al Jahra|29.34|47.66",
"C|QA|قطر|Qatar|Asia/Qatar",
"S|الدوحة|Doha|25.29|51.53","S|الريان|Al Rayyan|25.29|51.42","S|الوكرة|Al Wakrah|25.16|51.60",
"C|BH|البحرين|Bahrain|Asia/Bahrain",
"S|المنامة|Manama|26.23|50.59","S|المحرق|Muharraq|26.26|50.62",
"C|OM|عُمان|Oman|Asia/Muscat",
"S|مسقط|Muscat|23.59|58.41","S|ظفار (صلالة)|Dhofar (Salalah)|17.02|54.09","S|شمال الباطنة (صحار)|North Batinah (Sohar)|24.35|56.71","S|الداخلية (نزوى)|Dakhiliyah (Nizwa)|22.93|57.53",
"C|JO|الأردن|Jordan|Asia/Amman",
"S|عمّان|Amman|31.95|35.93","S|إربد|Irbid|32.56|35.85","S|الزرقاء|Zarqa|32.07|36.09","S|العقبة|Aqaba|29.53|35.01","S|البلقاء (السلط)|Balqa (Salt)|32.04|35.73",
"S|مادبا|Madaba|31.72|35.79","S|الكرك|Karak|31.18|35.70","S|معان|Ma'an|30.19|35.74","S|جرش|Jerash|32.27|35.90","S|عجلون|Ajloun|32.33|35.75",
"S|المفرق|Mafraq|32.34|36.21","S|الطفيلة|Tafilah|30.84|35.60",
"C|PS|فلسطين|Palestine|Asia/Hebron",
"S|القدس|Jerusalem|31.77|35.21","S|غزة|Gaza|31.50|34.47","S|رام الله|Ramallah|31.90|35.20","S|الخليل|Hebron|31.53|35.10","S|نابلس|Nablus|32.22|35.25",
"S|بيت لحم|Bethlehem|31.70|35.20","S|جنين|Jenin|32.46|35.30","S|رفح|Rafah|31.30|34.25",
"C|LB|لبنان|Lebanon|Asia/Beirut",
"S|بيروت|Beirut|33.89|35.50","S|طرابلس|Tripoli|34.44|35.83","S|صيدا|Sidon|33.56|35.37","S|صور|Tyre|33.27|35.20","S|زحلة|Zahle|33.85|35.90","S|بعلبك|Baalbek|34.00|36.21",
"C|SY|سوريا|Syria|Asia/Damascus",
"S|دمشق|Damascus|33.51|36.29","S|حلب|Aleppo|36.20|37.16","S|حمص|Homs|34.73|36.72","S|حماة|Hama|35.13|36.75","S|اللاذقية|Latakia|35.52|35.79",
"S|طرطوس|Tartus|34.89|35.89","S|إدلب|Idlib|35.93|36.63","S|دير الزور|Deir ez-Zor|35.34|40.14","S|الحسكة|Al-Hasakah|36.50|40.75",
"S|الرقة|Raqqa|35.95|39.01","S|درعا|Daraa|32.63|36.10","S|السويداء|As-Suwayda|32.71|36.57",
"C|IQ|العراق|Iraq|Asia/Baghdad",
"S|بغداد|Baghdad|33.31|44.37","S|البصرة|Basra|30.51|47.78","S|نينوى (الموصل)|Nineveh (Mosul)|36.34|43.13","S|أربيل|Erbil|36.19|44.01",
"S|النجف|Najaf|32.00|44.34","S|كربلاء|Karbala|32.62|44.02","S|السليمانية|Sulaymaniyah|35.56|45.43","S|كركوك|Kirkuk|35.47|44.39",
"S|الأنبار (الرمادي)|Anbar (Ramadi)|33.42|43.30","S|ديالى (بعقوبة)|Diyala (Baqubah)|33.75|44.62","S|دهوك|Duhok|36.87|42.95",
"S|ذي قار (الناصرية)|Dhi Qar (Nasiriyah)|31.04|46.26","S|ميسان (العمارة)|Maysan (Amarah)|31.84|47.14","S|واسط (الكوت)|Wasit (Kut)|32.51|45.82",
"S|بابل (الحلة)|Babil (Hillah)|32.48|44.42","S|القادسية (الديوانية)|Qadisiyah (Diwaniyah)|31.99|44.93","S|المثنى (السماوة)|Muthanna (Samawah)|31.31|45.28",
"S|صلاح الدين (تكريت)|Saladin (Tikrit)|34.60|43.68",
"C|YE|اليمن|Yemen|Asia/Aden",
"S|صنعاء|Sanaa|15.37|44.19","S|عدن|Aden|12.79|45.02","S|تعز|Taiz|13.58|44.02","S|الحديدة|Al Hudaydah|14.80|42.95","S|إب|Ibb|13.97|44.18",
"S|حضرموت (المكلا)|Hadramawt (Mukalla)|14.54|49.12","S|مأرب|Marib|15.46|45.32","S|ذمار|Dhamar|14.54|44.40",
"C|LY|ليبيا|Libya|Africa/Tripoli",
"S|طرابلس|Tripoli|32.89|13.19","S|بنغازي|Benghazi|32.12|20.07","S|مصراتة|Misrata|32.38|15.09","S|سبها|Sabha|27.04|14.43","S|البيضاء|Al Bayda|32.77|21.75",
"S|طبرق|Tobruk|32.08|23.98","S|سرت|Sirte|31.21|16.59","S|الزاوية|Zawiya|32.76|12.73",
"C|TN|تونس|Tunisia|Africa/Tunis",
"S|تونس|Tunis|36.81|10.18","S|صفاقس|Sfax|34.74|10.76","S|سوسة|Sousse|35.83|10.64","S|القيروان|Kairouan|35.68|10.10","S|بنزرت|Bizerte|37.27|9.87",
"S|قابس|Gabes|33.88|10.10","S|مدنين|Medenine|33.35|10.50","S|توزر|Tozeur|33.92|8.13",
"C|DZ|الجزائر|Algeria|Africa/Algiers",
"S|الجزائر العاصمة|Algiers|36.75|3.06","S|وهران|Oran|35.70|-0.63","S|قسنطينة|Constantine|36.37|6.61","S|عنابة|Annaba|36.90|7.77","S|سطيف|Setif|36.19|5.41",
"S|باتنة|Batna|35.56|6.17","S|تلمسان|Tlemcen|34.88|-1.32","S|ورقلة|Ouargla|31.95|5.32","S|غرداية|Ghardaia|32.49|3.67","S|بجاية|Bejaia|36.75|5.06","S|تمنراست|Tamanrasset|22.79|5.52",
"C|MA|المغرب|Morocco|Africa/Casablanca",
"S|الرباط|Rabat|34.02|-6.84","S|الدار البيضاء|Casablanca|33.57|-7.59","S|مراكش|Marrakesh|31.63|-8.01","S|فاس|Fes|34.03|-5.00","S|طنجة|Tangier|35.76|-5.80",
"S|أكادير|Agadir|30.43|-9.60","S|مكناس|Meknes|33.89|-5.56","S|وجدة|Oujda|34.68|-1.91","S|تطوان|Tetouan|35.58|-5.37","S|العيون|Laayoune|27.15|-13.20",
"C|SD|السودان|Sudan|Africa/Khartoum",
"S|الخرطوم|Khartoum|15.50|32.56","S|أم درمان|Omdurman|15.64|32.48","S|بورتسودان|Port Sudan|19.62|37.22","S|كسلا|Kassala|15.45|36.40","S|الأبيض|El Obeid|13.18|30.22",
"S|نيالا|Nyala|12.05|24.88","S|القضارف|Al-Qadarif|14.03|35.38","S|عطبرة|Atbara|17.70|33.99","S|دنقلا|Dongola|19.17|30.48","S|ود مدني|Wad Madani|14.40|33.52",
"C|TR|تركيا|Turkey|Europe/Istanbul",
"S|إسطنبول|Istanbul|41.01|28.98","S|أنقرة|Ankara|39.93|32.86","S|إزمير|Izmir|38.42|27.14","S|بورصة|Bursa|40.19|29.06","S|قونية|Konya|37.87|32.49",
"S|أنطاليا|Antalya|36.90|30.69","S|غازي عنتاب|Gaziantep|37.07|37.38","S|طرابزون|Trabzon|41.00|39.72","S|أضنة|Adana|37.00|35.32","S|شانلي أورفا|Sanliurfa|37.16|38.79"
    };

    private static List<Country> list;

    static synchronized List<Country> all() {
        if (list == null) {
            List<Country> l = new ArrayList<>();
            Country cur = null;
            for (String line : DATA) {
                try {
                    String[] p = line.split("\\|");
                    if (p.length < 5) continue;
                    if (p[0].equals("C")) {
                        cur = new Country(); cur.code = p[1]; cur.ar = p[2]; cur.en = p[3]; cur.tz = p[4]; l.add(cur);
                    } else if (cur != null) {
                        Place pl = new Place(); pl.ar = p[1]; pl.en = p[2];
                        pl.lat = Double.parseDouble(p[3]); pl.lon = Double.parseDouble(p[4]);
                        cur.places.add(pl);
                    }
                } catch (Throwable e) {
                    // a malformed line is skipped: the rest of the list still opens
                }
            }
            list = l;
        }
        return list;
    }

    static String name(Country c) { return Lang.ar() ? c.ar : c.en; }
    static String name(Place p) { return Lang.ar() ? p.ar : p.en; }

    /** Nearest listed place within maxKm, as "ar|en", or null. */
    static String nearest(double lat, double lon, double maxKm) {
        Place best = null; double bd = 1e18;
        for (Country c : all()) for (Place p : c.places) {
            double d = dist(lat, lon, p.lat, p.lon);
            if (d < bd) { bd = d; best = p; }
        }
        if (best != null && bd <= maxKm) return best.ar + "|" + best.en;
        return null;
    }

    static double dist(double la1, double lo1, double la2, double lo2) {
        double r = 6371.0;
        double dLa = Math.toRadians(la2 - la1), dLo = Math.toRadians(lo2 - lo1);
        double a = Math.sin(dLa / 2) * Math.sin(dLa / 2) + Math.cos(Math.toRadians(la1)) * Math.cos(Math.toRadians(la2)) * Math.sin(dLo / 2) * Math.sin(dLo / 2);
        return 2 * r * Math.asin(Math.min(1, Math.sqrt(a)));
    }
}
