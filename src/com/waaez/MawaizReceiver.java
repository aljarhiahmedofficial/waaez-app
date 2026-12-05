package com.waaez;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.List;
import java.util.Random;

/** Posts one written exhortation, then schedules the next one. */
public class MawaizReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent in) {
        try {
            Lang.init(c);
            if (!Store.b(c, "mw_on", false)) return;
            Notif.ensureChannels(c);
            List<Mawaiz.Item> all = Mawaiz.all(c);
            if (all.isEmpty()) return;
            Mawaiz.Item it = all.get(new Random().nextInt(all.size()));
            Intent open = new Intent(c, MawaizReadActivity.class).putExtra("id", it.id);
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            int f = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
            PendingIntent pi = PendingIntent.getActivity(c, 5000 + (it.id.hashCode() & 0xFFF), open, f);
            Notification n = Notif.builder(c, Notif.CH_REM)
                .setContentTitle(Lang.t("mw_title"))
                .setContentText(it.title)
                .setStyle(new Notification.BigTextStyle().bigText(it.hadith.length() > 0 ? it.hadith : it.title))
                .setContentIntent(pi)
                .build();
            Notif.show(c, 600, n);
        } catch (Throwable e) { }
        try { Scheduler.scheduleMawaiz(c); } catch (Throwable e) { }
    }
}
