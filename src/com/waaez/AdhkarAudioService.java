package com.waaez;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;

import java.io.File;
import java.util.List;

/** Plays one adhkar set (from the downloaded file, or streamed) in the foreground. */
public class AdhkarAudioService extends Service {
    private static final int NID = 78;
    private static final long MAX_MS = 60 * 60000L;
    private MediaPlayer mp;
    private PowerManager.WakeLock wl;
    private final Handler h = new Handler(Looper.getMainLooper());

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent in, int flags, int startId) {
        Lang.init(this);
        Notif.ensureChannels(this);
        if (in != null && "com.waaez.ADHKAR_STOP".equals(in.getAction())) { stopAll(); return START_NOT_STICKY; }
        String catId = in == null ? "" : in.getStringExtra("cat");
        Adhkar.Cat cat = null;
        List<Adhkar.Cat> all = Adhkar.all(this);
        for (Adhkar.Cat c : all) if (c.id.equals(catId)) cat = c;
        if (cat == null) { stopAll(); return START_NOT_STICKY; }

        Intent stop = new Intent(this, AdhkarAudioService.class).setAction("com.waaez.ADHKAR_STOP");
        int f = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        PendingIntent sp = PendingIntent.getService(this, 10, stop, f);
        Notification n = Notif.builder(this, Notif.CH_ADHAN)
            .setContentTitle(cat.title())
            .setContentText(Lang.t("adhkar_playing"))
            .addAction(0, Lang.t("stop"), sp).setOngoing(true).build();
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(NID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            else startForeground(NID, n);
        } catch (Throwable e) {
            stopSelf();
            return START_NOT_STICKY;
        }
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "waaez:adhkar");
            wl.acquire(MAX_MS);
        } catch (Throwable e) { }
        h.postDelayed(this::stopAll, MAX_MS);
        play(cat);
        return START_NOT_STICKY;
    }

    private void play(Adhkar.Cat cat) {
        try {
            release();
            mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
            File f = AdhkarAudio.file(this, cat.id);
            if (f.exists() && f.length() > 50000) mp.setDataSource(f.getAbsolutePath());
            else if (cat.audio.length() > 0) mp.setDataSource(cat.audio);
            else { stopAll(); return; }
            mp.setOnCompletionListener(m -> stopAll());
            mp.setOnErrorListener((m, w, e) -> { stopAll(); return true; });
            mp.setOnPreparedListener(m -> { if (mp != null) mp.start(); });
            mp.prepareAsync();
        } catch (Throwable e) {
            stopAll();
        }
    }

    private void release() {
        try { if (mp != null) mp.release(); } catch (Throwable e) { }
        mp = null;
    }

    private void stopAll() {
        release();
        try { if (wl != null && wl.isHeld()) wl.release(); } catch (Throwable e) { }
        try { stopForeground(true); } catch (Throwable e) { }
        stopSelf();
    }

    @Override public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        release();
        try { if (wl != null && wl.isHeld()) wl.release(); } catch (Throwable e) { }
        super.onDestroy();
    }
}
