package com.waaez;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** The end of a silent window: puts the phone's ringer mode back exactly as it was. */
public class SilentReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent in) {
        try { Lang.init(c); Silent.finish(c); } catch (Throwable e) { }
    }
}
