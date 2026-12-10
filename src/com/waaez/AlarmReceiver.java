package com.waaez;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent in) {
        try {
            Lang.init(c);
            Notif.ensureChannels(c);
            int type = in.getIntExtra("type", 0), idx = in.getIntExtra("idx", 0);
            if (idx < 0 || idx > 5) idx = 0;
            String pname = Lang.t(PrayerCalc.KEYS[idx]);
            // prayer time itself: the silent window for the iqama starts here, whatever the adhan style is
            if (type == 0) { try { Silent.begin(c, idx); } catch (Throwable e) { } }
            if (type == 1 && idx == 1) {
                // sunrise has no pre-prayer reminder any more: ignore a leftover alarm
            } else if (type == 1) {
                String when = Store.preLabel(c, Store.preMin(c, idx));
                String body = Lang.t("pre_after") + " " + when;
                Notification n = Notif.builder(c, Notif.CH_PRE).setContentTitle(pname)
                    .setContentText(body).build();
                Notif.show(c, 100 + idx, n);
                if (idx != 1 && !startPlayer(c, 3, idx)) {
                    try {
                        String clip = Store.preSound(c, idx);
                        if (Notif.rawId(c, clip) == 0) clip = Store.PRE_SOUND_OLD;
                        String ch = Notif.preChannel(c, clip);
                        Notif.show(c, 100 + idx, Notif.builder(c, ch).setContentTitle(pname)
                            .setContentText(body).build());
                    } catch (Throwable e2) { }
                }
            } else if (type == 2) {
                boolean ok = startPlayer(c, 2, idx);
                // when the player is sounding the iqama the notification must stay silent, or the channel
                // sound plays over it; the sound-bearing channel is only the fallback
                Notification n = Notif.builder(c, ok ? Notif.CH_ADHAN : Notif.iqamaChannel(c))
                    .setContentTitle(Lang.t("iqama_body") + pname)
                    .setContentText(pname).build();
                Notif.show(c, 200 + idx, n);
            } else if (idx == 1) {
                // sunrise: the birds-at-dawn recording, played by the foreground player like the adhan
                if (!startPlayer(c, 4, idx)) {
                    String ch = Notif.sunChannel(c);
                    int fl = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
                    PendingIntent stopI = PendingIntent.getService(c, 9,
                        new Intent(c, AdhanService.class).setAction("com.waaez.STOP"), fl);
                    Notification n = Notif.builder(c, ch).setContentTitle(pname)
                        .setContentText(Lang.t("sun_body"))
                        .addAction(0, Lang.t("stop"), stopI).build();
                    Notif.show(c, 300 + idx, n);
                }
            } else {
                String style = Store.style(c, idx);
                if ("notify".equals(style)) {
                    // notification only: the adhan channel carries no sound, so nothing is played
                    Notification n = Notif.builder(c, Notif.CH_ADHAN).setContentTitle(pname)
                        .setContentText(Lang.t("adhan_body") + pname).build();
                    Notif.show(c, 300 + idx, n);
                } else if ("two".equals(style)) {
                    if (!startPlayer(c, 5, idx)) {
                        String ch = Notif.shortChannel(c);
                        int fl = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
                        PendingIntent stopI = PendingIntent.getService(c, 9,
                            new Intent(c, AdhanService.class).setAction("com.waaez.STOP"), fl);
                        Notification n = Notif.builder(c, ch).setContentTitle(pname)
                            .setContentText(Lang.t("style_two"))
                            .addAction(0, Lang.t("stop"), stopI).build();
                        Notif.show(c, 300 + idx, n);
                    }
                } else {
                    if (!startPlayer(c, 0, idx)) {
                        String ch = Notif.fallbackChannel(c, Store.muez(c, idx));
                        int fl = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
                        PendingIntent stopI = PendingIntent.getService(c, 9,
                            new Intent(c, AdhanService.class).setAction("com.waaez.STOP"), fl);
                        Notification n = Notif.builder(c, ch).setContentTitle(pname)
                            .setContentText(Lang.t("adhan_body") + pname)
                            .addAction(0, Lang.t("fs_stop"), stopI).build();
                        Notif.show(c, 300 + idx, n);
                    }
                }
            }
        } catch (Throwable e) { }
        try { Scheduler.scheduleAll(c); } catch (Throwable e) { }
    }

    private boolean startPlayer(Context c, int kind, int idx) {
        try {
            Intent s = new Intent(c, AdhanService.class);
            s.putExtra("kind", kind).putExtra("idx", idx);
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(s); else c.startService(s);
            return true;
        } catch (Throwable e) {
            return false;
        }
    }
}
