package com.waaez;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.graphics.drawable.Icon;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;

/**
 * The one media notification used by every long playback (adhkar audio, radio): a MediaSession plus a
 * MediaStyle notification carrying pause/resume and stop, so the sound can be stopped from the shade or
 * the lock screen without opening the app. Swiping the notification away stops playback too, so no
 * notification is ever left behind with nothing playing.
 */
final class Media {
    static final String CH = "media_playing";
    static final int NID_RADIO = 78;
    static final int NID_ADHKAR = 79;

    private Media() { }

    static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            NotificationChannel ch = new NotificationChannel(CH, Lang.t("ch_media"), NotificationManager.IMPORTANCE_LOW);
            ch.setSound(null, null);
            ch.enableVibration(false);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        } catch (Throwable e) { }
    }

    static MediaSession session(Context c, String tag) {
        MediaSession s = new MediaSession(c, tag);
        try {
            s.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
            s.setActive(true);
        } catch (Throwable e) { }
        return s;
    }

    static void state(MediaSession s, boolean playing, boolean buffering) {
        if (s == null) return;
        try {
            int st = buffering ? PlaybackState.STATE_BUFFERING
                : (playing ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED);
            PlaybackState.Builder b = new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE
                    | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_STOP)
                .setState(st, PlaybackState.PLAYBACK_POSITION_UNKNOWN, playing ? 1f : 0f);
            s.setPlaybackState(b.build());
        } catch (Throwable e) { }
    }

    static void release(MediaSession s) {
        if (s == null) return;
        try { s.setActive(false); } catch (Throwable e) { }
        try { s.release(); } catch (Throwable e) { }
    }

    static void cancel(Context c, int id) {
        try {
            ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(id);
        } catch (Throwable e) { }
    }

    private static void action(Context c, Notification.Builder b, int icon, String title, PendingIntent pi) {
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                b.addAction(new Notification.Action.Builder(Icon.createWithResource(c, icon), title, pi).build());
            } else {
                b.addAction(icon, title, pi);
            }
        } catch (Throwable e) { }
    }

    static Notification build(Context c, MediaSession s, String title, String text, boolean playing,
                              PendingIntent open, PendingIntent toggle, PendingIntent stop) {
        ensureChannel(c);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CH) : new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_stat)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setDeleteIntent(stop)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setVisibility(Notification.VISIBILITY_PUBLIC);
        if (Build.VERSION.SDK_INT < 26) b.setPriority(Notification.PRIORITY_LOW);
        action(c, b, playing ? R.drawable.ic_pause : R.drawable.ic_play, Lang.t(playing ? "pause" : "resume"), toggle);
        action(c, b, R.drawable.ic_stop, Lang.t("stop"), stop);
        try {
            Notification.MediaStyle style = new Notification.MediaStyle().setMediaSession(s.getSessionToken());
            style.setShowActionsInCompactView(0, 1);
            b.setStyle(style);
        } catch (Throwable e) { }
        return b.build();
    }
}
