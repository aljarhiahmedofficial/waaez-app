package com.waaez;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

/** Streams one radio station in the background, with a notification that can stop it. */
public class RadioService extends Service {
    static final String ACT_PLAY = "com.waaez.RADIO_PLAY";
    static final String ACT_STOP = "com.waaez.RADIO_STOP";
    static final String ACT_SLEEP = "com.waaez.RADIO_SLEEP";
    /** Broadcast the screen listens to for state changes. */
    static final String EV = "com.waaez.RADIO_STATE";

    static final int NID = 78;
    static final String CH = "radio_player";

    static final String IDLE = "idle", BUFFERING = "buffering", PLAYING = "playing", ERROR = "error";
    static volatile String state = IDLE, curId = "", curName = "";
    static volatile long sleepAt = 0;

    private MediaPlayer mp;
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
        if (ACT_SLEEP.equals(a)) {
            int min = in.getIntExtra("min", 0);
            h.removeCallbacks(sleepStop);
            if (min > 0) {
                sleepAt = System.currentTimeMillis() + min * 60000L;
                h.postDelayed(sleepStop, min * 60000L);
            } else {
                sleepAt = 0;
            }
            if (PLAYING.equals(state) || BUFFERING.equals(state)) {
                try { ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE)).notify(NID, notif()); } catch (Throwable e) { }
            }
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

    private void start(String url) {
        state = BUFFERING;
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
                try { ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE)).notify(NID, notif()); } catch (Throwable e) { }
                notifyState();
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

    private Notification notif() {
        ensureChannel();
        int f = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        PendingIntent stopI = PendingIntent.getService(this, 8,
            new Intent(this, RadioService.class).setAction(ACT_STOP), f);
        PendingIntent open = PendingIntent.getActivity(this, 7,
            new Intent(this, RadioActivity.class), f);
        String text = ERROR.equals(state) ? Lang.t("rd_error")
            : (BUFFERING.equals(state) ? Lang.t("rd_buffering") : Lang.t("rd_now"));
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CH) : new Notification.Builder(this);
        b.setSmallIcon(R.drawable.ic_stat).setContentTitle(curName).setContentText(text)
            .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true)
            .addAction(0, Lang.t("rd_stop"), stopI);
        if (Build.VERSION.SDK_INT < 26) b.setPriority(Notification.PRIORITY_LOW);
        return b.build();
    }

    private void ensureChannel() {
        if (Build.VERSION.SDK_INT < 26) return;
        try {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            NotificationChannel ch = new NotificationChannel(CH, Lang.t("rd_title"), NotificationManager.IMPORTANCE_LOW);
            ch.setSound(null, null);
            ch.enableVibration(false);
            nm.createNotificationChannel(ch);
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
        try { ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE)).notify(NID, notif()); } catch (Throwable e) { }
        notifyState();
        try { stopForeground(true); } catch (Throwable e) { }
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
        try { stopForeground(true); } catch (Throwable e) { }
        stopSelf();
    }

    private void release() {
        abandonFocus();
        try { if (mp != null) { mp.reset(); mp.release(); } } catch (Throwable e) { }
        mp = null;
    }

    @Override public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        release();
        if (!ERROR.equals(state)) { state = IDLE; curId = ""; curName = ""; }
        super.onDestroy();
    }
}
