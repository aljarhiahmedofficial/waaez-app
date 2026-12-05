package com.waaez;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Rebuilds every alarm after a reboot, an app update, a clock or timezone change, and every six hours
 * (com.waaez.WATCHDOG) in case a vendor ROM silently dropped the chain.
 */
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent in) {
        try { Scheduler.scheduleEverything(c); } catch (Throwable e) { }
    }
}
