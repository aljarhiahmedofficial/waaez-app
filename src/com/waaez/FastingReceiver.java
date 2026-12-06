package com.waaez;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.Calendar;
import java.util.List;

/**
 * The evening fasting reminder: an exact alarm fires it shortly after Maghrib, it works out which
 * voluntary fast is tomorrow, posts one notification, and schedules the next evening. Runs with the app
 * closed, and the boot receiver rebuilds the chain after a reboot or an update.
 */
public class FastingReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent in) {
        try {
            Lang.init(c);
            Notif.ensureChannels(c);
            if (Store.b(c, "fast_on", false)) {
                Calendar cal = Calendar.getInstance();
                int hour = cal.get(Calendar.HOUR_OF_DAY);
                long today = Fasting.epochDay(cal);
                int dow = cal.get(Calendar.DAY_OF_WEEK);
                // normally the reminder is in the evening and announces tomorrow; if a chosen time lands
                // after midnight, the fast being announced is the day that has just started
                boolean pastMidnight = hour < 4;
                long target = pastMidnight ? today : today + 1;
                int targetDow = pastMidnight ? dow : (dow % 7) + 1;
                List<String> labels = Fasting.labels(c, target, targetDow);
                if (!labels.isEmpty()) Notif.fasting(c, Fasting.message(labels));
            }
        } catch (Throwable e) { }
        try { Scheduler.scheduleFasting(c); } catch (Throwable e) { }
    }
}
