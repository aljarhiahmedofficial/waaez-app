package com.waaez;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

/**
 * "تواصل معنا": opens a WhatsApp chat with the app's support number.
 *
 * The number is kept here in full international format, digits only, with no plus sign, because that is
 * what a wa.me link takes. While it is empty the settings row is not shown at all, so a build can never
 * open a chat with an unknown number.
 */
final class Contact {
    /** The app's support number in full international format, digits only: 20 100 792 3815. */
    static final String NUMBER = "201007923815";

    private Contact() { }

    static boolean ready() { return NUMBER.length() > 0; }

    static String uri() { return "https://wa.me/" + NUMBER; }

    /**
     * WhatsApp first, then WhatsApp Business, then whatever else can open the link (a browser), and if
     * nothing can, a plain message instead of a tap that does nothing.
     */
    static void open(Activity a) {
        if (!ready()) return;
        String uri = uri();
        for (String pkg : new String[]{"com.whatsapp", "com.whatsapp.w4b"}) {
            try {
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
                i.setPackage(pkg);
                a.startActivity(i);
                return;
            } catch (Throwable e) { }
        }
        try {
            a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(uri)));
            return;
        } catch (Throwable e) { }
        try { Toast.makeText(a, Lang.t("contact_no_app"), Toast.LENGTH_LONG).show(); } catch (Throwable e) { }
    }
}
