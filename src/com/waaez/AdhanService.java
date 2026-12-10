package com.waaez;

import android.app.Notification;
import android.app.NotificationManager;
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
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;

import java.io.File;

/**
 * Foreground player: plays adhan / dua / iqama / the reminder clips at the user's chosen volume.
 *
 * The sound goes out on the media stream (USAGE_MEDIA), which is the stream the hardware volume keys
 * adjust, so pressing volume down while the adhan plays turns it down. Media is not muted by the normal
 * Do Not Disturb modes, but "Alarms only" and "Total silence" do silence it, and the adhan has to be
 * heard then: in those two modes the player asks for the alarm stream instead, which those modes let
 * through. That is the one case where the volume keys adjust the alarm volume.
 */
public class AdhanService extends Service {
    private static final int NID = 77;
    private MediaPlayer mp;
    private AudioManager am;
    private AudioManager.OnAudioFocusChangeListener focus;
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

        // the pre-prayer reminder plays this prayer's own clip; the old single clip is the fallback
        String preClip = kind == 3 ? Store.preSound(this, idx) : null;
        if (kind == 3 && Notif.rawId(this, preClip) == 0) preClip = Store.PRE_SOUND_OLD;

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
                String ch = kind == 3 ? Notif.preChannel(this, preClip)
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
        requestFocus();
        if (kind == 2) play("iqama_sound");
        else if (kind == 3) play(preClip == null ? Store.PRE_SOUND_OLD : preClip);
        else if (kind == 4) play(Notif.SUN_RAW);
        else if (kind == 5) play(Notif.SHORT_RAW);
        else playMuezzin(Store.muez(this, idx));
        if (kind == 0) openFullScreen();
        registerFlip();
        return START_NOT_STICKY;
    }

    /** True when Do Not Disturb is set to a mode that silences media. */
    private boolean dndSilencesMedia() {
        try {
            if (Build.VERSION.SDK_INT < 23) return false;
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return false;
            int f = nm.getCurrentInterruptionFilter();
            return f == NotificationManager.INTERRUPTION_FILTER_ALARMS
                || f == NotificationManager.INTERRUPTION_FILTER_NONE;
        } catch (Throwable e) { return false; }
    }

    private AudioAttributes attrs() {
        return new AudioAttributes.Builder()
            .setUsage(dndSilencesMedia() ? AudioAttributes.USAGE_ALARM : AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
    }

    /** Audio focus, so the adhan pauses whatever else is playing and a phone call can stop it. */
    private void requestFocus() {
        try {
            am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            if (am == null) return;
            focus = f -> {
                if (f == AudioManager.AUDIOFOCUS_LOSS) {
                    try { h.post(AdhanService.this::stopAll); } catch (Throwable e) { }
                }
            };
            am.requestAudioFocus(focus, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT);
        } catch (Throwable e) { }
    }

    private void abandonFocus() {
        try { if (am != null && focus != null) am.abandonAudioFocus(focus); } catch (Throwable e) { }
        am = null;
        focus = null;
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
            mp.setAudioAttributes(attrs());
            mp.setDataSource(f.getAbsolutePath());
            prepareAndPlay();
        } catch (Throwable e) {
            done();
        }
    }

    private void start(AssetFileDescriptor afd) {
        try {
            release();
            mp = new MediaPlayer();
            mp.setAudioAttributes(attrs());
            mp.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
            prepareAndPlay();
        } catch (Throwable e) {
            done();
        }
    }

    /**
     * Prepares off the service thread: a downloaded adhan on slow storage can take seconds to open, and a
     * blocking prepare() on the main thread is an ANR waiting to happen.
     */
    private void prepareAndPlay() {
        final MediaPlayer p = mp;
        p.setVolume(vol, vol);
        p.setOnCompletionListener(m -> done());
        p.setOnErrorListener((m, w, e) -> { done(); return true; });
        p.setOnPreparedListener(m -> {
            try {
                if (m != mp) return;
                m.start();
                playing = true;
            } catch (Throwable e) {
                done();
            }
        });
        p.prepareAsync();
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
        abandonFocus();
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
