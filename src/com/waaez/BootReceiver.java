package com.waaez;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent in) {
        try { Scheduler.scheduleAll(c); } catch (Throwable e) { }
        try { Scheduler.scheduleSalawat(c); } catch (Throwable e) { }
        try { Scheduler.scheduleAllAdhkar(c); } catch (Throwable e) { }
        try { Scheduler.scheduleMawaiz(c); } catch (Throwable e) { }
    }
}
