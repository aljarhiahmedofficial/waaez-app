package com.waaez;

import android.app.Notification;
import android.app.NotificationManager;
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
import android.os.PowerManager;

import java.io.File;
import java.util.List;

/**
 * Plays one adhkar set (downloaded file, or streamed) in the foreground, with a media notification that
 * carries pause/resume and stop. The same set is started by the adhkar schedule, so a scheduled set can
 * be stopped from the shade as well.
 */
public class AdhkarAudioService extends Service {
    static final String ACT_PLAY = "com.waaez.ADHKAR_PLAY";
    static final String ACT_STOP = "com.waaez.ADHKAR_STOP";
    static final String ACT_TOGGLE = "com.waaez.ADHKAR_TOGGLE";
    /** Broadcast the open screen listens to, so its own buttons follow the real state. */
    static final String EV = "com.waaez.ADHKAR_STATE";

    static final String IDLE = "idle", PLAYING = "playing", PAUSED = "paused", BUFFERING = "buffering";
    static volatile String state = IDLE, curId = "", curTitle = "";

    private static final long MAX_MS = 60 * 60000L;
    private MediaPlayer mp;
    private MediaSession session;
    private AudioManager am;
    private PowerManager.WakeLock wl;
    private final Handler h = new Handler(Looper.getMainLooper());

    private final AudioManager.OnAudioFocusChangeListener focus = new AudioManager.OnAudioFocusChangeListener() {
        @Override public void onAudioFocusChange(int f) {
            if (f == AudioManager.AUDIOFOCUS_LOSS || f == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                pause();
            } else if (f == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
                try { if (mp != null) mp.setVolume(0.3f, 0.3f); } catch (Throwable e) { }
            } else if (f == AudioManager.AUDIOFOCUS_GAIN) {
                try { if (mp != null) mp.setVolume(1f, 1f); } catch (Throwable e) { }
            }
        }
    };

    @Override public IBinder onBind(Intent i) { return null; }

    /** Foreground notification, then straight out: only used on a path that will not play anything. */
    private void postAndStop() {
        try {
            Notification n = Notif.builder(this, Notif.CH_ADHAN)
                .setContentTitle(Lang.t("tile_adhkar")).build();
            if (Build.VERSION.SDK_INT >= 29) startForeground(Media.NID_ADHKAR, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            else startForeground(Media.NID_ADHKAR, n);
        } catch (Throwable e) { }
        stopAll();
    }

    @Override public int onStartCommand(Intent in, int flags, int startId) {
        Lang.init(this);
        Notif.ensureChannels(this);
        String act = in == null || in.getAction() == null ? ACT_PLAY : in.getAction();
        if (ACT_STOP.equals(act)) { stopAll(); return START_NOT_STICKY; }
        if (ACT_TOGGLE.equals(act)) {
            if (PLAYING.equals(state)) pause(); else resume();
            return START_NOT_STICKY;
        }
        String catId = in == null ? "" : in.getStringExtra("cat");
        if (catId == null) catId = "";
        Adhkar.Cat cat = null;
        List<Adhkar.Cat> all = Adhkar.all(this);
        for (Adhkar.Cat c : all) if (c.id.equals(catId)) cat = c;
        // an alarm can arrive for a set that no longer exists (or with no extra at all). The service was
        // started with startForegroundService, so it must post a foreground notification before it goes:
        // returning without one makes the system kill the process.
        if (cat == null) { postAndStop(); return START_NOT_STICKY; }

        curId = cat.id;
        curTitle = cat.title();
        state = BUFFERING;
        if (session == null) {
            session = Media.session(this, "waaez-adhkar");
            try {
                session.setCallback(new MediaSession.Callback() {
                    @Override public void onPlay() { resume(); }
                    @Override public void onPause() { pause(); }
                    @Override public void onStop() { stopAll(); }
                });
            } catch (Throwable e) { }
        }
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(Media.NID_ADHKAR, notif(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            else startForeground(Media.NID_ADHKAR, notif());
        } catch (Throwable e) {
            stopSelf();
            return START_NOT_STICKY;
        }
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "waaez:adhkar");
            wl.acquire(MAX_MS);
        } catch (Throwable e) { }
        h.removeCallbacksAndMessages(null);
        h.postDelayed(this::stopAll, MAX_MS);
        play(cat);
        return START_NOT_STICKY;
    }

    private int flags() {
        return PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
    }

    private PendingIntent openPi() {
        return PendingIntent.getActivity(this, 5, new Intent(this, AdhkarActivity.class), flags());
    }

    private PendingIntent togglePi() {
        return PendingIntent.getService(this, 6,
            new Intent(this, AdhkarAudioService.class).setAction(ACT_TOGGLE), flags());
    }

    private PendingIntent stopPi() {
        return PendingIntent.getService(this, 7,
            new Intent(this, AdhkarAudioService.class).setAction(ACT_STOP), flags());
    }

    private Notification notif() {
        boolean playing = PLAYING.equals(state);
        String title = curTitle.length() > 0 ? curTitle : Lang.t("tile_adhkar");
        return Media.build(this, session, title, Lang.t(playing ? "adhkar_playing" : "paused"),
            playing, openPi(), togglePi(), stopPi());
    }

    private void refresh() {
        Media.state(session, PLAYING.equals(state), BUFFERING.equals(state));
        try {
            ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE)).notify(Media.NID_ADHKAR, notif());
        } catch (Throwable e) { }
        try { sendBroadcast(new Intent(EV).setPackage(getPackageName())); } catch (Throwable e) { }
    }

    private void play(Adhkar.Cat cat) {
        try {
            releasePlayer();
            mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
            File f = AdhkarAudio.file(this, cat.id);
            if (f.exists() && f.length() > 50000) mp.setDataSource(f.getAbsolutePath());
            else if (cat.audio.length() > 0) mp.setDataSource(cat.audio);
            else { stopAll(); return; }
            mp.setOnCompletionListener(m -> stopAll());
            mp.setOnErrorListener((m, w, e) -> { stopAll(); return true; });
            mp.setOnPreparedListener(m -> {
                if (mp == null) return;
                if (requestFocus()) {
                    try { mp.start(); state = PLAYING; } catch (Throwable e) { stopAll(); return; }
                } else {
                    state = PAUSED;
                }
                refresh();
            });
            mp.prepareAsync();
        } catch (Throwable e) {
            stopAll();
        }
    }

    private boolean requestFocus() {
        try {
            am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            if (am == null) return true;
            return am.requestAudioFocus(focus, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
                == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
        } catch (Throwable e) { return true; }
    }

    void pause() {
        try { if (mp != null && mp.isPlaying()) mp.pause(); } catch (Throwable e) { }
        if (PLAYING.equals(state) || BUFFERING.equals(state)) state = PAUSED;
        refresh();
    }

    void resume() {
        try {
            if (mp != null && !mp.isPlaying()) {
                requestFocus();
                mp.start();
                state = PLAYING;
                refresh();
            }
        } catch (Throwable e) { }
    }

    private void releasePlayer() {
        try { if (mp != null) { mp.reset(); mp.release(); } } catch (Throwable e) { }
        mp = null;
    }

    private void abandonFocus() {
        try { if (am != null) am.abandonAudioFocus(focus); } catch (Throwable e) { }
        am = null;
    }

    private void stopAll() {
        h.removeCallbacksAndMessages(null);
        releasePlayer();
        abandonFocus();
        try { if (wl != null && wl.isHeld()) wl.release(); } catch (Throwable e) { }
        state = IDLE;
        curId = "";
        curTitle = "";
        Media.release(session);
        session = null;
        try { stopForeground(true); } catch (Throwable e) { }
        Media.cancel(this, Media.NID_ADHKAR);
        try { sendBroadcast(new Intent(EV).setPackage(getPackageName())); } catch (Throwable e) { }
        stopSelf();
    }

    /** Swiping the app away must not leave the sound or the notification behind. */
    @Override public void onTaskRemoved(Intent root) {
        stopAll();
        super.onTaskRemoved(root);
    }

    @Override public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        releasePlayer();
        abandonFocus();
        try { if (wl != null && wl.isHeld()) wl.release(); } catch (Throwable e) { }
        Media.release(session);
        session = null;
        Media.cancel(this, Media.NID_ADHKAR);
        state = IDLE;
        super.onDestroy();
    }
}
