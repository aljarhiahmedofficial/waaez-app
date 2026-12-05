package com.waaez;

import android.app.Notification;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Posts the salawat reminder and schedules the next one, whether or not the app is open. */
public class SalawatReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent in) {
        String act = in == null || in.getAction() == null ? "" : in.getAction();
        try {
            Lang.init(c);
            Notif.ensureChannels(c);
            if ("com.waaez.TEST".equals(act)) {
                Salawat.Sound ts = Salawat.byId(Salawat.chosen(c));
                Notification n = Notif.builder(c, Notif.salawatChannel(c, ts.id))
                    .setContentTitle(Lang.t("rel_test_ok_title"))
                    .setContentText(Lang.t("rel_test_ok_body")).build();
                Notif.show(c, 401, n);
                return;
            }
            if (!Store.b(c, "sal_on", false)) return;
            // the chosen clip, or a random one of the four when shuffle is on
            Salawat.Sound snd = Salawat.forNow(c);
            boolean alt = (System.currentTimeMillis() / 60000L) % 2 == 0;
            Notification n = Notif.builder(c, Notif.salawatChannel(c, snd.id)).setContentTitle(Lang.t("sal_title"))
                .setContentText(Lang.t(alt ? "sal_text" : "sal_text2")).build();
            Notif.show(c, 400, n);
        } catch (Throwable e) { }
        try { Scheduler.scheduleSalawat(c); } catch (Throwable e) { }
    }
}
