package com.waaez;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** Fires at the time he picked for one adhkar set. */
public class AdhkarReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent in) {
        try {
            Lang.init(c);
            String catId = in == null ? "" : in.getStringExtra("cat");
            if (catId == null || catId.length() == 0) return;
            if (!Adhkar.isScheduledSet(catId)) return;
            if (!Store.b(c, "adh_on_" + catId, false)) return;
            Intent s = new Intent(c, AdhkarAudioService.class).putExtra("cat", catId);
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(s); else c.startService(s);
        } catch (Throwable e) { }
        try { Scheduler.scheduleAdhkar(c, in == null ? "" : in.getStringExtra("cat")); } catch (Throwable e) { }
    }
}
