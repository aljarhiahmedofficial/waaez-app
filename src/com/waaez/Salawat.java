package com.waaez;

import android.content.Context;

/**
 * The sounds the salawat reminder can play. All of them are bundled in res/raw, so a reminder never needs
 * the network: the sound is attached to the notification channel, exactly like the single sound before.
 *
 * s0 is the recording the app shipped with; s1..s4 are the four clips the user sent. Shuffle picks at
 * random from s1..s4 only, and never the same clip twice in a row.
 */
final class Salawat {

    static final class Sound {
        final String id, raw, ar, en;
        Sound(String id, String raw, String ar, String en) {
            this.id = id; this.raw = raw; this.ar = ar; this.en = en;
        }
        String label() { return Lang.ar() ? ar : en; }
    }

    static final Sound[] ALL = {
        new Sound("s0", "salawat_sound", "الصوت السابق", "Previous sound"),
        new Sound("s1", "salawat_1", "مقطع ١", "Clip 1"),
        new Sound("s2", "salawat_2", "مقطع ٢", "Clip 2"),
        new Sound("s3", "salawat_3", "مقطع ٣", "Clip 3"),
        new Sound("s4", "salawat_4", "مقطع ٤", "Clip 4"),
    };

    /** Shuffle only rotates through the four clips the user sent. */
    static final String[] SHUFFLE = {"s1", "s2", "s3", "s4"};

    static final String DEFAULT = "s0";

    static Sound byId(String id) {
        for (Sound s : ALL) if (s.id.equals(id)) return s;
        return ALL[0];
    }

    /** The sound chosen in the settings (ignored while shuffle is on). */
    static String chosen(Context c) {
        String id = Store.s(c, "sal_sound", DEFAULT);
        for (Sound s : ALL) if (s.id.equals(id)) return id;
        return DEFAULT;
    }

    static boolean shuffle(Context c) { return Store.b(c, "sal_shuffle", false); }

    /**
     * The sound this reminder plays. With shuffle on it is a random one of the four, never the one that
     * played last; the choice is remembered so the next reminder can avoid it.
     */
    static Sound forNow(Context c) {
        if (!shuffle(c)) return byId(chosen(c));
        String last = Store.s(c, "sal_last", "");
        String pick = null;
        for (int i = 0; i < 12 && pick == null; i++) {
            String cand = SHUFFLE[(int) (Math.random() * SHUFFLE.length)];
            if (!cand.equals(last)) pick = cand;
        }
        if (pick == null) pick = SHUFFLE[0].equals(last) ? SHUFFLE[1] : SHUFFLE[0];
        Store.put(c, "sal_last", pick);
        return byId(pick);
    }
}
