package com.waaez;

import java.util.ArrayList;
import java.util.List;

/**
 * Arabic folding for search: "الشيخ عبد الله كامل" and "عبدالله كامل" have to find the same reciter, so
 * diacritics, Quranic marks, tatweel, hamza forms, ta marbuta and alef maqsura are all folded away and a
 * leading "ال" is dropped from every word before anything is compared.
 */
final class ArText {
    private ArText() { }

    static String fold(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= 0x064B && ch <= 0x065F) continue;   // harakat and tanween
            if (ch == 0x0670 || ch == 0x0640) continue;    // alef khanjariya, tatweel
            if (ch >= 0x06D6 && ch <= 0x06ED) continue;    // Quranic annotation marks
            switch (ch) {
                case 'أ': case 'إ': case 'آ': case 'ٱ': ch = 'ا'; break;
                case 'ى': case 'ئ': ch = 'ي'; break;
                case 'ؤ': ch = 'و'; break;
                case 'ة': ch = 'ه'; break;
                case 'ک': ch = 'ك'; break;
                case 'ی': ch = 'ي'; break;
                default: break;
            }
            if (ch == ' ' || ch == '\t' || ch == '\n' || ch == '\r') { b.append(' '); continue; }
            b.append(Character.toLowerCase(ch));
        }
        return b.toString().replaceAll("\\s+", " ").trim();
    }

    /** Folded words with a leading "ال" removed. */
    static String[] tokens(String s) {
        String f = fold(s);
        if (f.length() == 0) return new String[0];
        String[] raw = f.split(" ");
        List<String> out = new ArrayList<>();
        for (String t : raw) {
            if (t.length() == 0) continue;
            if (t.length() > 3 && t.startsWith("ال")) t = t.substring(2);
            out.add(t);
        }
        return out.toArray(new String[0]);
    }

    /** How many of the query words the text contains. */
    static int score(String text, String[] q) {
        if (q == null || q.length == 0) return 0;
        String f = fold(text);
        int n = 0;
        for (String t : q) if (f.contains(t)) n++;
        return n;
    }
}
