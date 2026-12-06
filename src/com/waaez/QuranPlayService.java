package com.waaez;

import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.session.MediaSession;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Plays downloaded Quran audio with the screen off. Same rules as the adhan: the sound is on the media
 * stream so the volume keys control it, and playback holds audio focus and a media session so the lock
 * screen and headset buttons work.
 */
public class QuranPlayService extends Service {
    static final String ACT_PLAY = "com.waaez.QPLAY";
    static final String ACT_STOP = "com.waaez.QSTOP";
    static final String ACT_TOGGLE = "com.waaez.QTOGGLE";
    private static final int NID = 620;

    private MediaPlayer mp;
    private MediaSession session;
    private AudioManager am;
    private AudioManager.OnAudioFocusChangeListener focus;
    private final Handler h = new Handler(Looper.getMainLooper());
    private String setKey = "", title = "";
    private int n;
    private boolean playing;

    static void play(Context c, QuranDl.E e) {
        Intent i = new Intent(c, QuranPlayService.class).setAction(ACT_PLAY)
            .putExtra("setKey", e.setKey).putExtra("n", e.n)
            .putExtra("title", e.reciter + " · " + e.label);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent in, int flags, int startId) {
        Lang.init(this);
        String act = in == null || in.getAction() == null ? ACT_PLAY : in.getAction();
        if (ACT_STOP.equals(act)) { stopAll(); return START_NOT_STICKY; }
        if (ACT_TOGGLE.equals(act)) {
            try {
                if (mp != null && mp.isPlaying()) { mp.pause(); playing = false; }
                else if (mp != null) { mp.start(); playing = true; }
            } catch (Throwable e) { }
            refresh();
            return START_NOT_STICKY;
        }
        setKey = in == null ? "" : in.getStringExtra("setKey");
        n = in == null ? 0 : in.getIntExtra("n", 0);
        title = in == null ? "" : in.getStringExtra("title");
        if (session == null) {
            session = Media.session(this, "waaez-quran");
            try {
                session.setCallback(new MediaSession.Callback() {
                    @Override public void onPlay() { try { if (mp != null) { mp.start(); playing = true; refresh(); } } catch (Throwable e) { } }
                    @Override public void onPause() { try { if (mp != null) { mp.pause(); playing = false; refresh(); } } catch (Throwable e) { } }
                    @Override public void onStop() { stopAll(); }
                });
            } catch (Throwable e) { }
        }
        try {
            if (Build.VERSION.SDK_INT >= 29)
                startForeground(NID, notif(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            else startForeground(NID, notif());
        } catch (Throwable e) { stopAll(); return START_NOT_STICKY; }
        start();
        return START_NOT_STICKY;
    }

    private QuranDl.E item() {
        List<QuranDl.E> all = QuranDl.done(this);
        for (QuranDl.E e : all) if (e.n == n && e.setKey.equals(setKey)) return e;
        return null;
    }

    private void start() {
        QuranDl.E e = item();
        if (e == null) { stopAll(); return; }
        release();
        requestFocus();
        try {
            mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            mp.setDataSource(new File(e.path).getAbsolutePath());
            mp.setOnPreparedListener(m -> {
                try { m.start(); playing = true; } catch (Throwable t) { stopAll(); return; }
                refresh();
            });
            mp.setOnCompletionListener(m -> next());
            mp.setOnErrorListener((m, w, x) -> { next(); return true; });
            mp.prepareAsync();
            refresh();
        } catch (Throwable t) {
            next();
        }
    }

    /** The next downloaded surah of the same set, so a full mushaf plays through. */
    private void next() {
        List<QuranDl.E> all = new ArrayList<>(QuranDl.done(this));
        QuranDl.E best = null;
        for (QuranDl.E e : all) {
            if (!e.setKey.equals(setKey)) continue;
            if (e.n > n && (best == null || e.n < best.n)) best = e;
        }
        if (best == null) { stopAll(); return; }
        n = best.n;
        title = best.reciter + " · " + best.label;
        start();
    }

    private void requestFocus() {
        try {
            am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            if (am == null) return;
            focus = f -> { if (f == AudioManager.AUDIOFOCUS_LOSS) { try { h.post(this::stopAll); } catch (Throwable e) { } } };
            am.requestAudioFocus(focus, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
        } catch (Throwable e) { }
    }

    private void abandonFocus() {
        try { if (am != null && focus != null) am.abandonAudioFocus(focus); } catch (Throwable e) { }
        am = null;
        focus = null;
    }

    private PendingIntent pi(String action, int code) {
        int f = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        return PendingIntent.getService(this, code, new Intent(this, QuranPlayService.class).setAction(action), f);
    }

    private PendingIntent openPi() {
        int f = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        return PendingIntent.getActivity(this, 621, new Intent(this, QuranLibraryActivity.class), f);
    }

    private android.app.Notification notif() {
        return Media.build(this, session,
            title, Lang.t("q_playing"), playing, openPi(), pi(ACT_TOGGLE, 622), pi(ACT_STOP, 623));
    }

    private void refresh() {
        try { Media.state(session, playing, false); } catch (Throwable e) { }
        try {
            android.app.NotificationManager nm = (android.app.NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.notify(NID, notif());
        } catch (Throwable e) { }
    }

    private void release() {
        playing = false;
        try { if (mp != null) mp.release(); } catch (Throwable e) { }
        mp = null;
    }

    private void stopAll() {
        release();
        abandonFocus();
        Media.release(session);
        session = null;
        try { stopForeground(true); } catch (Throwable e) { }
        stopSelf();
    }

    @Override public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        release();
        abandonFocus();
        Media.release(session);
        session = null;
        super.onDestroy();
    }
}
