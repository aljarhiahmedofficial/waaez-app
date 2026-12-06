package com.waaez;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.security.MessageDigest;

/** In-app update: checks the public GitHub releases of this app's own repository. */
final class Update {
    static final String API = "https://api.github.com/repos/aljarhiahmedofficial/waaez-app/releases/latest";
    /** The launch check runs every time the app opens; this only stops a second check a few seconds later. */
    private static final long LAUNCH_GAP_MS = 60 * 1000L;

    static final class Info {
        int version;
        String tag = "", name = "", notes = "", asset = "", url = "", digest = "";
        long size;
    }

    /** GitHub is rate limiting (403/429). */
    static final class Busy extends Exception { }
    /** No network, or the answer was unusable. */
    static final class Offline extends Exception { }

    private Update() { }

    static int ownVersion(Context c) {
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return Build.VERSION.SDK_INT >= 28 ? (int) pi.getLongVersionCode() : pi.versionCode;
        } catch (Throwable e) { return 0; }
    }

    static String ownName(Context c) {
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return pi.versionName == null ? "" : pi.versionName;
        } catch (Throwable e) { return ""; }
    }

    /** "v12", "v12.3" or "12.0" -> 12. */
    static int parseVersion(String tag) {
        if (tag == null) return 0;
        int i = 0;
        while (i < tag.length() && !Character.isDigit(tag.charAt(i))) i++;
        int j = i;
        while (j < tag.length() && Character.isDigit(tag.charAt(j))) j++;
        if (j <= i) return 0;
        try { return Integer.parseInt(tag.substring(i, j)); } catch (Throwable e) { return 0; }
    }

    static Info fetch() throws Busy, Offline {
        Net.Resp r;
        try {
            r = Net.getResp(API, "Accept", "application/vnd.github+json", "X-GitHub-Api-Version", "2022-11-28");
        } catch (Throwable e) {
            throw new Offline();
        }
        if (r.code == 403 || r.code == 429) throw new Busy();
        if (r.code != 200) throw new Offline();
        Info inf = new Info();
        try {
            JSONObject o = new JSONObject(r.body);
            inf.tag = o.optString("tag_name", "");
            inf.name = o.optString("name", inf.tag);
            inf.notes = o.optString("body", "");
            inf.version = parseVersion(inf.tag);
            JSONArray as = o.optJSONArray("assets");
            if (as != null) {
                for (int i = 0; i < as.length(); i++) {
                    JSONObject a = as.getJSONObject(i);
                    String n = a.optString("name", "");
                    if (n.toLowerCase(java.util.Locale.US).endsWith(".apk")) {
                        inf.asset = n;
                        inf.url = a.optString("browser_download_url", "");
                        inf.size = a.optLong("size", 0);
                        String dg = a.optString("digest", "");
                        if (dg.startsWith("sha256:")) inf.digest = dg.substring(7);
                        break;
                    }
                }
            }
        } catch (Throwable e) {
            throw new Offline();
        }
        if (inf.version <= 0 || inf.url.length() == 0) throw new Offline();
        return inf;
    }

    private static AlertDialog.Builder dlg(Activity a) {
        return new AlertDialog.Builder(a, android.R.style.Theme_Material_Dialog_Alert);
    }

    private static void say(Activity a, String msg) {
        try { dlg(a).setTitle(Lang.t("upd_title")).setMessage(msg)
            .setPositiveButton(Lang.t("ok"), null).show(); } catch (Throwable e) { }
    }

    /** Called from the home screen on every launch: a newer release shows its dialog without opening Settings. */
    static void autoCheck(Activity a) {
        try {
            long last = Store.l(a, "upd_last", 0);
            if (System.currentTimeMillis() - last < LAUNCH_GAP_MS) return;
            check(a, false);
        } catch (Throwable e) { }
    }

    /**
     * The daily background check (UpdateReceiver). No activity, no dialog: one silent notification when a
     * newer release exists. Nothing is posted for a version the user already chose "later" on, and never
     * more than once a day for the same version.
     */
    static void checkInBackground(Context c) {
        Info inf;
        try {
            inf = fetch();
        } catch (Throwable e) {
            return;
        }
        if (inf == null) return;
        int own = ownVersion(c);
        if (inf.version <= own) return;
        if (Store.i(c, "upd_skip", 0) == inf.version) return;
        long now = System.currentTimeMillis();
        if (Store.i(c, "upd_notified", 0) == inf.version && now - Store.l(c, "upd_notified_at", 0) < 24 * 3600 * 1000L) return;
        Notif.updateReady(c, inf.version, inf.name.length() > 0 ? inf.name : inf.tag);
        Store.put(c, "upd_notified", inf.version);
        Store.putL(c, "upd_notified_at", now);
    }

    static void check(final Activity a, final boolean manual) {
        Store.putL(a, "upd_last", System.currentTimeMillis());
        new Thread(new Runnable() {
            @Override public void run() {
                Info inf = null;
                int err = 0;
                try {
                    inf = fetch();
                } catch (Busy e) {
                    err = 1;
                } catch (Throwable e) {
                    err = 2;
                }
                final Info fi = inf;
                final int fe = err;
                a.runOnUiThread(new Runnable() {
                    @Override public void run() {
                        try {
                            if (a.isFinishing()) return;
                            onFetched(a, fi, fe, manual);
                        } catch (Throwable e) { }
                    }
                });
            }
        }).start();
    }

    private static void onFetched(Activity a, Info inf, int err, boolean manual) {
        if (err == 1) {
            if (manual) say(a, Lang.t("upd_busy"));
            return;
        }
        if (err != 0 || inf == null) {
            if (manual) say(a, Lang.t("upd_no_net"));
            return;
        }
        int own = ownVersion(a);
        if (inf.version <= own) {
            if (manual) say(a, Lang.t("upd_none") + " (" + Lang.num(own) + ")");
            return;
        }
        if (!manual && Store.i(a, "upd_skip", 0) == inf.version) return;
        show(a, inf);
    }

    private static void show(final Activity a, final Info inf) {
        String notes = inf.notes == null ? "" : inf.notes.trim();
        if (notes.length() > 1200) notes = notes.substring(0, 1200) + "…";
        String msg = Lang.t("upd_new") + " " + (inf.name.length() > 0 ? inf.name : inf.tag);
        if (notes.length() > 0) msg = msg + "\n\n" + notes;
        dlg(a).setTitle(Lang.t("upd_title")).setMessage(msg)
            .setPositiveButton(Lang.t("upd_now"), new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) { start(a, inf); }
            })
            .setNegativeButton(Lang.t("upd_later"), new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) { Store.put(a, "upd_skip", inf.version); }
            })
            .show();
    }

    /** Android 8+ needs the "install unknown apps" allowance before the installer will run. */
    private static void start(final Activity a, final Info inf) {
        if (Build.VERSION.SDK_INT >= 26) {
            boolean ok = true;
            try { ok = a.getPackageManager().canRequestPackageInstalls(); } catch (Throwable e) { ok = true; }
            if (!ok) {
                dlg(a).setTitle(Lang.t("upd_unknown_title")).setMessage(Lang.t("upd_unknown_msg"))
                    .setPositiveButton(Lang.t("upd_open_settings"), new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int w) {
                            try {
                                a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    Uri.parse("package:" + a.getPackageName())));
                            } catch (Throwable e) {
                                try { a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:" + a.getPackageName()))); } catch (Throwable e2) { }
                            }
                        }
                    })
                    .setNegativeButton(Lang.t("cancel"), null).show();
                return;
            }
        }
        download(a, inf);
    }

    private static void download(final Activity a, final Info inf) {
        final ProgressDialog pd = new ProgressDialog(a);
        pd.setTitle(Lang.t("upd_title"));
        pd.setMessage(Lang.t("upd_downloading"));
        pd.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
        pd.setMax(100);
        pd.setCancelable(false);
        try { pd.show(); } catch (Throwable e) { }

        final File out = new File(ApkProvider.dir(a), safeName(inf.asset));
        try { if (out.exists()) out.delete(); } catch (Throwable e) { }
        // an earlier failed attempt can leave its own file behind; keep only the one being downloaded
        try {
            File[] olds = ApkProvider.dir(a).listFiles();
            if (olds != null) for (File old : olds) if (!old.equals(out)) old.delete();
        } catch (Throwable e) { }

        new Thread(new Runnable() {
            @Override public void run() {
                String err = null;
                try {
                    Net.download(inf.url, out, new Net.Progress() {
                        @Override public void onProgress(final int pct) {
                            a.runOnUiThread(new Runnable() {
                                @Override public void run() { try { pd.setProgress(pct); } catch (Throwable e) { } }
                            });
                        }
                    });
                    if (inf.size > 0 && out.length() != inf.size) err = "size";
                    if (err == null && inf.digest.length() > 0 && !inf.digest.equalsIgnoreCase(sha256(out))) err = "hash";
                } catch (Throwable e) {
                    err = "net";
                }
                final String fe = err;
                a.runOnUiThread(new Runnable() {
                    @Override public void run() {
                        try { pd.dismiss(); } catch (Throwable e) { }
                        if (a.isFinishing()) return;
                        if (fe == null) {
                            install(a, out);
                        } else {
                            try { if (out.exists()) out.delete(); } catch (Throwable e) { }
                            dlg(a).setTitle(Lang.t("upd_title"))
                                .setMessage("hash".equals(fe) || "size".equals(fe) ? Lang.t("upd_bad_file") : Lang.t("upd_failed"))
                                .setPositiveButton(Lang.t("upd_retry"), new DialogInterface.OnClickListener() {
                                    @Override public void onClick(DialogInterface d, int w) { download(a, inf); }
                                })
                                .setNegativeButton(Lang.t("cancel"), null).show();
                        }
                    }
                });
            }
        }).start();
    }

    /**
     * The asset name comes from the network, so it is treated as a name and nothing else: no directory
     * part, no separators, and always an .apk inside the app's own updates directory.
     */
    static String safeName(String name) {
        String n = name == null ? "" : name;
        int cut = Math.max(n.lastIndexOf('/'), n.lastIndexOf('\\'));
        if (cut >= 0) n = n.substring(cut + 1);
        n = n.replaceAll("[^A-Za-z0-9._-]", "_");
        if (n.startsWith(".")) n = "_" + n;
        if (!n.toLowerCase(java.util.Locale.US).endsWith(".apk")) return "waaez-update.apk";
        return n;
    }

    private static void install(Activity a, File f) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(ApkProvider.uriFor(f), ApkProvider.MIME);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(i);
        } catch (Throwable e) {
            say(a, Lang.t("upd_install_failed"));
        }
    }

    static String sha256(File f) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            FileInputStream in = new FileInputStream(f);
            byte[] b = new byte[16384];
            int n;
            while ((n = in.read(b)) > 0) md.update(b, 0, n);
            in.close();
            StringBuilder sb = new StringBuilder();
            for (byte x : md.digest()) sb.append(String.format("%02x", x));
            return sb.toString();
        } catch (Throwable e) {
            return "";
        }
    }
}
