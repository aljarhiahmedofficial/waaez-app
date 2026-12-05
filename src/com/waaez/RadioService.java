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

/**
 * Streams one radio station in the background, with a media notification that carries pause/resume and
 * stop. The notification is removed when playback stops, fails or the app is swiped away.
 */
public class RadioService extends Service {
    static final String ACT_PLAY = "com.waaez.RADIO_PLAY";
    static final String ACT_STOP = "com.waaez.RADIO_STOP";
    static final String ACT_SLEEP = "com.waaez.RADIO_SLEEP";
    static final String ACT_TOGGLE = "com.waaez.RADIO_TOGGLE";
    /** Broadcast the screen listens to for state changes. */
    static final String EV = "com.waaez.RADIO_STATE";

    static final int NID = Media.NID_RADIO;

    static final String IDLE = "idle", BUFFERING = "buffering", PLAYING = "playing",
        PAUSED = "paused", ERROR = "error";
    static volatile String state = IDLE, curId = "", curName = "";
    static volatile long sleepAt = 0;

    private MediaPlayer mp;
    private MediaSession session;
    private AudioManager am;
    private String altUrl = "";
    private boolean triedAlt;
    private final Handler h = new Handler(Looper.getMainLooper());
    /** A stream that never answers must not leave the screen on "buffering" for ever. */
    private final Runnable prepTimeout = new Runnable() {
        @Override public void run() { if (BUFFERING.equals(state)) fail(); }
    };
    private final Runnable sleepStop = new Runnable() {
        @Override public void run() { sleepAt = 0; stopAll(); }
    };

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent in, int flags, int startId) {
        Lang.init(this);
        if (in == null) return START_NOT_STICKY;
        String a = in.getAction();
        if (ACT_STOP.equals(a)) { stopAll(); return START_NOT_STICKY; }
        if (ACT_TOGGLE.equals(a)) {
            if (PLAYING.equals(state)) pause(); else resume();
            return START_NOT_STICKY;
        }
        if (ACT_SLEEP.equals(a)) {
            int min = in.getIntExtra("min", 0);
            h.removeCallbacks(sleepStop);
            if (min > 0) {
                sleepAt = System.currentTimeMillis() + min * 60000L;
                h.postDelayed(sleepStop, min * 60000L);
            } else {
                sleepAt = 0;
            }
            if (PLAYING.equals(state) || PAUSED.equals(state) || BUFFERING.equals(state)) refresh();
            notifyState();
            return START_NOT_STICKY;
        }
        curId = in.getStringExtra("id") == null ? "" : in.getStringExtra("id");
        curName = in.getStringExtra("name") == null ? "" : in.getStringExtra("name");
        altUrl = in.getStringExtra("alt") == null ? "" : in.getStringExtra("alt");
        triedAlt = false;
        String url = in.getStringExtra("url");
        start(url);
        return START_NOT_STICKY;
    }

    private int pflags() {
        return PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
    }

    private PendingIntent openPi() {
        return PendingIntent.getActivity(this, 7, new Intent(this, RadioActivity.class), pflags());
    }

    private PendingIntent togglePi() {
        return PendingIntent.getService(this, 6,
            new Intent(this, RadioService.class).setAction(ACT_TOGGLE), pflags());
    }

    private PendingIntent stopPi() {
        return PendingIntent.getService(this, 8,
            new Intent(this, RadioService.class).setAction(ACT_STOP), pflags());
    }

    private void start(String url) {
        state = BUFFERING;
        if (session == null) {
            session = Media.session(this, "waaez-radio");
            try {
                session.setCallback(new MediaSession.Callback() {
                    @Override public void onPlay() { resume(); }
                    @Override public void onPause() { pause(); }
                    @Override public void onStop() { stopAll(); }
                });
            } catch (Throwable e) { }
        }
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(NID, notif(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            else startForeground(NID, notif());
        } catch (Throwable e) { }
        notifyState();
        release();
        if (url == null || url.length() == 0) { fail(); return; }
        try {
            requestFocus();
            mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            mp.setDataSource(url);
            mp.setOnPreparedListener(m -> {
                h.removeCallbacks(prepTimeout);
                state = PLAYING;
                try { m.start(); } catch (Throwable e) { fail(); return; }
                refresh();
            });
            mp.setOnErrorListener((m, w, e) -> { h.removeCallbacks(prepTimeout); fail(); return true; });
            mp.setOnCompletionListener(m -> stopAll());
            mp.prepareAsync();
            h.removeCallbacks(prepTimeout);
            h.postDelayed(prepTimeout, 20000);
        } catch (Throwable e) {
            fail();
        }
    }

    private void requestFocus() {
        try {
            am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            if (am != null) am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
        } catch (Throwable e) { }
    }

    private void abandonFocus() {
        try { if (am != null) am.abandonAudioFocus(null); } catch (Throwable e) { }
        am = null;
    }

    void pause() {
        try { if (mp != null && mp.isPlaying()) mp.pause(); } catch (Throwable e) { }
        if (PLAYING.equals(state) || BUFFERING.equals(state)) state = PAUSED;
        refresh();
        notifyState();
    }

    void resume() {
        try {
            if (mp != null && !mp.isPlaying()) {
                requestFocus();
                mp.start();
                state = PLAYING;
                refresh();
                notifyState();
            }
        } catch (Throwable e) { }
    }

    private Notification notif() {
        boolean playing = PLAYING.equals(state) || BUFFERING.equals(state);
        String text = ERROR.equals(state) ? Lang.t("rd_error")
            : (BUFFERING.equals(state) ? Lang.t("rd_buffering")
            : (PAUSED.equals(state) ? Lang.t("paused") : Lang.t("rd_now")));
        return Media.build(this, session, curName, text, playing, openPi(), togglePi(), stopPi());
    }

    private void refresh() {
        Media.state(session, PLAYING.equals(state), BUFFERING.equals(state));
        try {
            ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE)).notify(NID, notif());
        } catch (Throwable e) { }
    }

    private void notifyState() {
        try { sendBroadcast(new Intent(EV).setPackage(getPackageName())); } catch (Throwable e) { }
    }

    private void fail() {
        h.removeCallbacks(prepTimeout);
        // one retry on the station's fallback URL before giving up
        if (!triedAlt && altUrl.length() > 0) {
            triedAlt = true;
            String next = altUrl;
            altUrl = "";
            start(next);
            return;
        }
        release();
        state = ERROR;
        try {
            ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE)).notify(NID, notif());
        } catch (Throwable e) { }
        notifyState();
        clearUi();
        stopSelf();
    }

    private void stopAll() {
        h.removeCallbacks(sleepStop);
        h.removeCallbacks(prepTimeout);
        sleepAt = 0;
        release();
        state = IDLE;
        curId = "";
        curName = "";
        notifyState();
        clearUi();
        stopSelf();
    }

    /** Drops the notification and the media session, so nothing is left in the shade. */
    private void clearUi() {
        Media.release(session);
        session = null;
        try { stopForeground(true); } catch (Throwable e) { }
        Media.cancel(this, NID);
    }

    private void release() {
        abandonFocus();
        try { if (mp != null) { mp.reset(); mp.release(); } } catch (Throwable e) { }
        mp = null;
    }

    /** Swiping the app away stops the radio and clears its notification. */
    @Override public void onTaskRemoved(Intent root) {
        stopAll();
        super.onTaskRemoved(root);
    }

    @Override public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        release();
        clearUi();
        if (!ERROR.equals(state)) { state = IDLE; curId = ""; curName = ""; }
        super.onDestroy();
    }
}
