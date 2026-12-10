package com.waaez;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

final class Notif {
    static final String CH_ADHAN = "adhan_silent", CH_PRE = "pre_reminder";
    /** The daily "a new version is available" notification. Silent: it is information, not a reminder. */
    static final String CH_UPD = "updates";
    /**
     * A channel stores its sound as android.resource://<pkg>/<numeric id>, and those numeric ids move
     * whenever bundled files are added or removed. A channel created by an older build can therefore end
     * up playing a different file after an update, and its sound cannot be changed afterwards. Every
     * sound-bearing channel id carries this version so a new build gets a fresh channel.
     */
    static final String CH_VER = "v21";
    /**
     * The reminders that make a sound. Their ids carry CH_VER for the same reason, and one more: v16 moved
     * every reminder sound onto the media stream, which is the stream the hardware volume keys adjust, so
     * the sound and attributes of the old channels can no longer be used.
     */
    static final String CH_REM = "reminder_" + CH_VER;
    /** The evening fasting reminder: "غدًا صيام الاثنين". */
    static final String CH_FAST = "fasting_" + CH_VER;

    /**
     * Reminder sounds play on the media stream (USAGE_MEDIA), not the notification stream: that is the
     * stream the phone's volume buttons adjust, so pressing volume down while a reminder sounds turns it
     * down. The system default notification sound is kept, so nothing sounds different by default.
     */
    static AudioAttributes soundAttrs() {
        return new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
    }
    /** The bundled pre-prayer reminder recording (res/raw/pre_reminder.wav). */
    static final String PRE_RAW = "pre_reminder";
    /** The bundled birds-at-dawn recording played at sunrise (res/raw/sunrise_birds.m4a). */
    static final String SUN_RAW = "sunrise_birds";
    /** The short two-takbir clip (res/raw/adhan_short.m4a), cut from the bundled adhan's opening. */
    static final String SHORT_RAW = "adhan_short";

    static int rawId(Context c, String name) {
        try { return c.getResources().getIdentifier(name, "raw", c.getPackageName()); } catch (Throwable e) { return 0; }
    }

    /**
     * One channel per salawat sound, because a channel keeps the sound it was created with. The id carries
     * the sound id and the channel version, so a new build or a different clip always gets a fresh channel.
     */
    static String salawatChannel(Context c, String soundId) {
        Salawat.Sound s = Salawat.byId(soundId);
        int raw = rawId(c, s.raw);
        String id = "salawat_" + s.id + (raw != 0 ? "_s_" : "_n_") + CH_VER;
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
                NotificationChannel ch = new NotificationChannel(id, Lang.t("ch_sal"), NotificationManager.IMPORTANCE_DEFAULT);
                if (raw != 0) {
                    ch.setSound(Uri.parse("android.resource://" + c.getPackageName() + "/" + raw), soundAttrs());
                } else {
                    ch.setSound(null, null);
                }
                nm.createNotificationChannel(ch);
            } catch (Throwable e) { }
        }
        return id;
    }

    static void ensureChannels(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            NotificationChannel a = new NotificationChannel(CH_ADHAN, Lang.t("ch_adhan"), NotificationManager.IMPORTANCE_HIGH);
            a.setSound(null, null);
            a.enableVibration(false);
            nm.createNotificationChannel(a);
            NotificationChannel r = new NotificationChannel(CH_REM, Lang.t("ch_rem"), NotificationManager.IMPORTANCE_HIGH);
            r.setSound(Settings.System.DEFAULT_NOTIFICATION_URI, soundAttrs());
            nm.createNotificationChannel(r);
            NotificationChannel up = new NotificationChannel(CH_UPD, Lang.t("ch_upd"), NotificationManager.IMPORTANCE_DEFAULT);
            up.setSound(null, null);
            nm.createNotificationChannel(up);
            NotificationChannel fast = new NotificationChannel(CH_FAST, Lang.t("ch_fast"), NotificationManager.IMPORTANCE_DEFAULT);
            fast.setSound(Settings.System.DEFAULT_NOTIFICATION_URI, soundAttrs());
            nm.createNotificationChannel(fast);
            // the pre-prayer reminder carries its own sound from the player, so the channel stays silent
            NotificationChannel pre = new NotificationChannel(CH_PRE, Lang.t("ch_rem"), NotificationManager.IMPORTANCE_HIGH);
            pre.setSound(null, null);
            nm.createNotificationChannel(pre);
            // the salawat channel is created per sound by salawatChannel(), which also attaches the clip
            salawatChannel(c, Salawat.chosen(c));
            // drop sound-bearing channels left behind by earlier builds
            for (NotificationChannel old : nm.getNotificationChannels()) {
                String oid = old.getId();
                boolean ours = oid.startsWith("salawat_") || oid.startsWith("pre_fb_") || oid.startsWith("adhan_fb_")
                    || oid.startsWith("sunrise_") || oid.startsWith("iqama_") || oid.startsWith("short_");
                boolean legacy = "reminder".equals(oid) || "fasting".equals(oid);
                if (legacy || (ours && !oid.endsWith("_" + CH_VER))) {
                    try { nm.deleteNotificationChannel(oid); } catch (Throwable e2) { }
                }
            }
        } catch (Throwable e) { }
    }

    /** Per-muezzin channel that plays the adhan itself (fallback when the foreground player cannot start). */
    static String fallbackChannel(Context c, String muez) {
        int raw = Muezzins.rawId(c, muez);
        java.io.File f = raw == 0 ? Muezzins.file(c, muez) : null;
        boolean hasFile = f != null && f.exists();
        // a channel cannot play a file inside the app's private storage, so a sound the user added from
        // his phone falls back to a silent notification here; the foreground player is the normal path
        boolean playable = hasFile && !Muezzins.isCustom(muez);
        String id = "adhan_fb_" + muez + (raw != 0 ? "_s" : (playable ? "_f" : "_n")) + "_" + CH_VER;
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
                NotificationChannel ch = new NotificationChannel(id, Lang.t("ch_adhan"), NotificationManager.IMPORTANCE_HIGH);
                AudioAttributes aa = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build();
                if (raw != 0) {
                    ch.setSound(Uri.parse("android.resource://" + c.getPackageName() + "/" + raw), aa);
                } else if (playable) {
                    try { ch.setSound(Uri.fromFile(f), aa); } catch (Throwable e2) { ch.setSound(null, null); }
                } else {
                    ch.setSound(null, null);
                }
                nm.createNotificationChannel(ch);
            } catch (Throwable e) { }
        }
        return id;
    }

    /**
     * Channel that plays the pre-prayer reminder clip itself (used when the player cannot start).
     * One channel per clip, because a channel keeps the sound it was created with.
     */
    static String preChannel(Context c, String clip) {
        String name = clip == null || clip.length() == 0 ? PRE_RAW : clip;
        String id = "pre_fb_" + name + "_" + CH_VER;
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
                NotificationChannel ch = new NotificationChannel(id, Lang.t("ch_rem"), NotificationManager.IMPORTANCE_HIGH);
                AudioAttributes aa = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build();
                int raw = rawId(c, name);
                if (raw == 0) raw = rawId(c, PRE_RAW);
                if (raw != 0) ch.setSound(Uri.parse("android.resource://" + c.getPackageName() + "/" + raw), aa);
                else ch.setSound(null, null);
                nm.createNotificationChannel(ch);
            } catch (Throwable e) { }
        }
        return id;
    }

    /** Channel that plays the bundled iqama recording itself (used when the player cannot start). */
    static String iqamaChannel(Context c) {
        String id = "iqama_fb_s_" + CH_VER;
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
                NotificationChannel ch = new NotificationChannel(id, Lang.t("ch_rem"), NotificationManager.IMPORTANCE_HIGH);
                AudioAttributes aa = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build();
                int raw = rawId(c, "iqama_sound");
                if (raw != 0) ch.setSound(Uri.parse("android.resource://" + c.getPackageName() + "/" + raw), aa);
                else ch.setSound(null, null);
                nm.createNotificationChannel(ch);
            } catch (Throwable e) { }
        }
        return id;
    }

    /** Channel that plays the short two-takbir clip itself (used when the player cannot start). */
    static String shortChannel(Context c) {
        String id = "short_fb_s_" + CH_VER;
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
                NotificationChannel ch = new NotificationChannel(id, Lang.t("ch_rem"), NotificationManager.IMPORTANCE_HIGH);
                AudioAttributes aa = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build();
                int raw = rawId(c, SHORT_RAW);
                if (raw != 0) ch.setSound(Uri.parse("android.resource://" + c.getPackageName() + "/" + raw), aa);
                else ch.setSound(null, null);
                nm.createNotificationChannel(ch);
            } catch (Throwable e) { }
        }
        return id;
    }

    /** Channel that plays the sunrise birds recording itself (used when the player cannot start). */
    static String sunChannel(Context c) {
        String id = "sunrise_fb_s_" + CH_VER;
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
                NotificationChannel ch = new NotificationChannel(id, Lang.t("ch_rem"), NotificationManager.IMPORTANCE_HIGH);
                AudioAttributes aa = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build();
                int raw = rawId(c, SUN_RAW);
                if (raw != 0) ch.setSound(Uri.parse("android.resource://" + c.getPackageName() + "/" + raw), aa);
                else ch.setSound(null, null);
                nm.createNotificationChannel(ch);
            } catch (Throwable e) { }
        }
        return id;
    }

    /** The evening fasting reminder: "غدًا صيام الاثنين". */
    static void fasting(Context c, String msg) {
        try {
            ensureChannels(c);
            Notification n = builder(c, CH_FAST)
                .setContentTitle(Lang.t("fast_notif_title"))
                .setContentText(msg)
                .setStyle(new Notification.BigTextStyle().bigText(msg))
                .build();
            show(c, 600, n);
        } catch (Throwable e) { }
    }

    /** "A new version of واعظ is available": tapping it opens the app, which shows the update dialog. */
    static void updateReady(Context c, int version, String name) {
        try {
            ensureChannels(c);
            int f = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
            Intent in = new Intent(c, MainActivity.class).putExtra("upd_open", 1)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(c, 60, in, f);
            String label = name == null ? "" : name;
            Notification n = builder(c, CH_UPD)
                .setContentTitle(Lang.t("upd_notif_title"))
                .setContentText(label.length() == 0 ? Lang.t("upd_notif_body")
                    : Lang.t("upd_notif_body") + " " + label)
                .setContentIntent(pi)
                .build();
            show(c, 500, n);
        } catch (Throwable e) { }
    }

    static PendingIntent open(Context c) {
        int f = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        return PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), f);
    }

    static Notification.Builder builder(Context c, String channel) {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, channel) : new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_stat).setContentIntent(open(c)).setAutoCancel(true);
        if (Build.VERSION.SDK_INT < 26) b.setPriority(Notification.PRIORITY_HIGH);
        return b;
    }

    static void show(Context c, int id, Notification n) {
        try {
            ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(id, n);
        } catch (Throwable e) { }
    }
}
