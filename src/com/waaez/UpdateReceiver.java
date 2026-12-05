package com.waaez;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * The daily background update check: an exact alarm fires this receiver, it asks GitHub for the latest
 * release and posts one notification when a newer version exists. Tapping it opens the app, which shows
 * the same update dialog. Nothing is posted for a version the user already chose "later" on, and never
 * more than once a day for the same version.
 *
 * The network call runs on its own thread through goAsync(), so the receiver is not killed while the
 * request is in flight. Whatever happens, the next day's alarm is scheduled before the receiver finishes.
 */
public class UpdateReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent in) {
        try { Lang.init(c); Notif.ensureChannels(c); } catch (Throwable e) { }
        final PendingResult pr = goAsync();
        final Context app = c.getApplicationContext();
        new Thread(new Runnable() {
            @Override public void run() {
                try { Update.checkInBackground(app); } catch (Throwable e) { }
                try { Store.putL(app, "upd_next", 0); Scheduler.scheduleUpdateCheck(app); } catch (Throwable e) { }
                try { pr.finish(); } catch (Throwable e) { }
            }
        }).start();
    }
}
