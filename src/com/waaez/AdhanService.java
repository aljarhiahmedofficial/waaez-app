package com.waaez;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;

import java.io.File;

/** Foreground player: plays adhan / dua / iqama at the user's chosen volume on the alarm stream. */
public class AdhanService extends Service {
    private static final int NID = 77;
    private MediaPlayer mp;
    private PowerManager.WakeLock wl;
    private final Handler h = new Handler(Looper.getMainLooper());
    private int kind, idx;
    private float vol = 0.8f;
    private boolean duaPlayed;
    private static volatile boolean playing;
    private SensorManager sm;
    private boolean wasUp, flipMuted;
    private long downSince;

    /** True while the service is actually sounding, so the full-screen adhan can close itself. */
    static boolean isPlaying() { return playing; }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent in, int flags, int startId) {
        Lang.init(this);
        Notif.ensureChannels(this);
        if (in != null && "com.waaez.STOP".equals(in.getAction())) { stopAll(); return START_NOT_STICKY; }
        kind = in == null ? 0 : in.getIntExtra("kind", 0);
        idx = in == null ? 0 : in.getIntExtra("idx", 0);
        if (idx < 0 || idx > 5) idx = 0;
        vol = Math.max(0f, Math.min(1f, Store.vol(this, idx) / 100f));

        String pname = Lang.t(PrayerCalc.KEYS[idx]);
        Intent stop = new Intent(this, AdhanService.class).setAction("com.waaez.STOP");
        int f = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        PendingIntent sp = PendingIntent.getService(this, 9, stop, f);
        PendingIntent fsPi = null;
        if (kind == 0) {
            Intent fs = new Intent(this, AdhanFullScreenActivity.class).putExtra("idx", idx)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            fsPi = PendingIntent.getActivity(this, 40 + idx, fs, f);
        }
        Notification.Builder nb = Notif.builder(this, Notif.CH_ADHAN)
            .setContentTitle(kind == 2 ? Lang.t("iqama_body") + pname : pname)
            .setContentText(kind == 3
                ? Lang.t("pre_after") + " " + Store.preLabel(this, Store.preMin(this, idx))
                : (kind == 4 ? Lang.t("sun_body")
                : (kind == 5 ? Lang.t("style_two") : Lang.t("adhan_body") + pname)))
            .addAction(0, kind == 0 ? Lang.t("fs_stop") : Lang.t("stop"), sp).setOngoing(true);
        if (fsPi != null) nb.setFullScreenIntent(fsPi, true);
        Notification n = nb.build();
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(NID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            else startForeground(NID, n);
        } catch (Throwable e) {
            // cannot run as foreground: post a normal notification that carries the sound, then stop
            try {
                String ch = kind == 3 ? Notif.preChannel(this)
                    : (kind == 4 ? Notif.sunChannel(this)
                    : (kind == 2 ? Notif.iqamaChannel(this) : Notif.fallbackChannel(this, Store.muez(this, idx))));
                Notif.show(this, 300 + idx, Notif.builder(this, ch).setContentTitle(pname)
                    .setContentText(kind == 4 ? Lang.t("sun_body") : Lang.t("adhan_body") + pname).build());
            } catch (Throwable e2) { }
            stopSelf();
            return START_NOT_STICKY;
        }
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "waaez:adhan");
            wl.acquire(7 * 60000L);
        } catch (Throwable e) { }
        h.postDelayed(this::stopAll, 7 * 60000L);
        if (kind == 2) play("iqama_sound");
        else if (kind == 3) play(Notif.PRE_RAW);
        else if (kind == 4) play(Notif.SUN_RAW);
        else if (kind == 5) play(Notif.SHORT_RAW);
        else playMuezzin(Store.muez(this, idx));
        if (kind == 0) openFullScreen();
        registerFlip();
        return START_NOT_STICKY;
    }

    /** Bundled recording, looked up by res/raw name (used for the dua after the adhan). */
    private void play(String name) {
        int raw = Notif.rawId(this, name);
        if (raw == 0) { done(); return; }
        try {
            AssetFileDescriptor afd = getResources().openRawResourceFd(raw);
            if (afd == null) { done(); return; }
            start(afd);
        } catch (Throwable e) {
            done();
        }
    }

    /** A muezzin: the bundled slot first, then a downloaded file. */
    private void playMuezzin(String id) {
        int raw = Muezzins.rawId(this, id);
        if (raw != 0) { play("adhan_" + id); return; }
        File f = Muezzins.file(this, id);
        if (!f.exists()) { done(); return; }
        try {
            release();
            mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            mp.setDataSource(f.getAbsolutePath());
            mp.setVolume(vol, vol);
            mp.setOnCompletionListener(m -> done());
            mp.setOnErrorListener((m, w, e) -> { done(); return true; });
            mp.prepare();
            mp.start();
            playing = true;
        } catch (Throwable e) {
            done();
        }
    }

    private void start(AssetFileDescriptor afd) {
        try {
            release();
            mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            mp.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
            mp.setVolume(vol, vol);
            mp.setOnCompletionListener(m -> done());
            mp.setOnErrorListener((m, w, e) -> { done(); return true; });
            mp.prepare();
            mp.start();
            playing = true;
        } catch (Throwable e) {
            done();
        }
    }

    private void done() {
        if ((kind == 0 || kind == 5) && !duaPlayed && Store.dua(this, idx)) {
            duaPlayed = true;
            play("dua_after_adhan");
            return;
        }
        stopAll();
    }

    /** Opens the full-screen adhan over the lock screen, on top of whatever is running. */
    private void openFullScreen() {
        try {
            Intent fs = new Intent(this, AdhanFullScreenActivity.class).putExtra("idx", idx)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(fs);
        } catch (Throwable e) { }
    }

    /** Silences the adhan when the phone is turned face down (only after it was face up during this adhan). */
    private final SensorEventListener flip = new SensorEventListener() {
        @Override public void onSensorChanged(SensorEvent ev) {
            if (flipMuted) return;
            try {
                if (!Store.b(AdhanService.this, "flip_mute", true)) return;
                float z = ev.values[2];
                if (z > -4f) { wasUp = true; downSince = 0; return; }
                if (z >= -7.5f) { downSince = 0; return; }
                if (!wasUp) return;
                long now = SystemClock.elapsedRealtime();
                if (downSince == 0) downSince = now;
                else if (now - downSince >= 400) { flipMuted = true; stopAll(); }
            } catch (Throwable e) { }
        }
        @Override public void onAccuracyChanged(Sensor s, int a) { }
    };

    private void registerFlip() {
        wasUp = false;
        flipMuted = false;
        downSince = 0;
        try {
            sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
            if (sm == null) return;
            Sensor a = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (a != null) sm.registerListener(flip, a, SensorManager.SENSOR_DELAY_UI);
        } catch (Throwable e) { }
    }

    private void unregisterFlip() {
        try { if (sm != null) sm.unregisterListener(flip); } catch (Throwable e) { }
        sm = null;
    }

    private void release() {
        playing = false;
        try { if (mp != null) mp.release(); } catch (Throwable e) { }
        mp = null;
    }

    private void stopAll() {
        unregisterFlip();
        release();
        try { if (wl != null && wl.isHeld()) wl.release(); } catch (Throwable e) { }
        try { stopForeground(true); } catch (Throwable e) { }
        stopSelf();
    }

    @Override public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        release();
        unregisterFlip();
        try { if (wl != null && wl.isHeld()) wl.release(); } catch (Throwable e) { }
        super.onDestroy();
    }
}
