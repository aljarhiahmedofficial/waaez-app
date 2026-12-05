package com.waaez;

import android.app.Notification;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class SalawatReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent in) {
        try {
            Lang.init(c);
            if (!Store.b(c, "sal_on", false)) return;
            Notif.ensureChannels(c);
            boolean alt = (System.currentTimeMillis() / 60000L) % 2 == 0;
            Notification n = Notif.builder(c, Notif.salawatChannel(c)).setContentTitle(Lang.t("sal_title"))
                .setContentText(Lang.t(alt ? "sal_text" : "sal_text2")).build();
            Notif.show(c, 400, n);
        } catch (Throwable e) { }
        try { Scheduler.scheduleSalawat(c); } catch (Throwable e) { }
    }
}
