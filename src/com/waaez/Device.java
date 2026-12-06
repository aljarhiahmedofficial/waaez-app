package com.waaez;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Two things the library needs from the phone itself:
 * a copy of every downloaded file in a folder other apps can see (Music/واعظ, Pictures/واعظ),
 * and a share intent that hands the real file to WhatsApp or anything else.
 */
final class Device {
    /** The folder the phone's own file manager, music player and gallery show. */
    static final String FOLDER = "واعظ";

    private Device() { }

    static boolean audio(String mime) {
        return mime == null || mime.length() == 0 || mime.startsWith("audio");
    }

    static String ext(String mime) {
        if (mime == null) return ".mp3";
        if (mime.startsWith("image/png")) return ".png";
        if (mime.startsWith("image/webp")) return ".webp";
        if (mime.startsWith("image/gif")) return ".gif";
        if (mime.startsWith("image")) return ".jpg";
        if (mime.startsWith("audio/mp4") || mime.startsWith("audio/m4a")) return ".m4a";
        return ".mp3";
    }

    /** A name a person can read in their Downloads or Music folder. */
    static String nameFor(String reciter, String label, String mime) {
        String a = reciter == null ? "" : reciter.trim();
        String b = label == null ? "" : label.trim();
        String out = a.length() == 0 ? b : (b.length() == 0 ? a : a + " - " + b);
        out = out.replace('/', '-').replace('\\', '-').replace(':', '-').replace('*', '-')
                 .replace('?', '-').replace('"', '-').replace('<', '-').replace('>', '-').replace('|', '-');
        if (out.length() == 0) out = "waaez";
        if (out.length() > 90) out = out.substring(0, 90);
        return out + ext(mime);
    }

    /**
     * Copies the file into Music/واعظ for audio or Pictures/واعظ for images, using MediaStore on
     * Android 10 and later so no storage permission is needed. Returns the content:// uri of the
     * copy, or "" when the copy could not be made.
     */
    static String export(Context c, File src, String name, String mime) {
        if (c == null || src == null || !src.isFile()) return "";
        try {
            if (Build.VERSION.SDK_INT >= 29) return exportModern(c, src, name, mime);
            return exportLegacy(c, src, name, mime);
        } catch (Throwable e) {
            return "";
        }
    }

    private static String exportModern(Context c, File src, String name, String mime) throws Exception {
        ContentResolver cr = c.getContentResolver();
        boolean isAudio = audio(mime);
        Uri coll = isAudio ? MediaStore.Audio.Media.EXTERNAL_CONTENT_URI : MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        String rel = (isAudio ? Environment.DIRECTORY_MUSIC : Environment.DIRECTORY_PICTURES) + "/" + FOLDER;
        try {
            String sel = MediaStore.MediaColumns.RELATIVE_PATH + "=? AND " + MediaStore.MediaColumns.DISPLAY_NAME + "=?";
            cr.delete(coll, sel, new String[]{rel + "/", name});
        } catch (Throwable e) { }
        ContentValues v = new ContentValues();
        v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        v.put(MediaStore.MediaColumns.MIME_TYPE, isAudio ? "audio/mpeg" : (mime == null || mime.length() == 0 ? "image/jpeg" : mime));
        v.put(MediaStore.MediaColumns.RELATIVE_PATH, rel);
        if (isAudio) v.put(MediaStore.Audio.Media.IS_MUSIC, 1);
        Uri u = cr.insert(coll, v);
        if (u == null) return "";
        OutputStream out = null;
        try {
            out = cr.openOutputStream(u);
            if (out == null) return "";
            copy(src, out);
        } finally {
            try { if (out != null) out.close(); } catch (Throwable e) { }
        }
        return u.toString();
    }

    @SuppressWarnings("deprecation")
    private static String exportLegacy(Context c, File src, String name, String mime) throws Exception {
        boolean isAudio = audio(mime);
        File dir = new File(Environment.getExternalStoragePublicDirectory(
                isAudio ? Environment.DIRECTORY_MUSIC : Environment.DIRECTORY_PICTURES), FOLDER);
        if (!dir.exists()) dir.mkdirs();
        File out = new File(dir, name);
        OutputStream os = new FileOutputStream(out, false);
        try {
            copy(src, os);
        } finally {
            try { os.close(); } catch (Throwable e) { }
        }
        try {
            MediaScannerConnection.scanFile(c, new String[]{out.getAbsolutePath()},
                new String[]{isAudio ? "audio/mpeg" : (mime == null ? "image/jpeg" : mime)}, null);
        } catch (Throwable e) { }
        return Uri.fromFile(out).toString();
    }

    private static void copy(File src, OutputStream out) throws Exception {
        InputStream in = new FileInputStream(src);
        try {
            byte[] b = new byte[32768];
            int n;
            while ((n = in.read(b)) > 0) out.write(b, 0, n);
            out.flush();
        } finally {
            try { in.close(); } catch (Throwable e) { }
        }
    }

    /** True when this build is old enough that writing the public folder needs the storage permission. */
    static boolean needsStoragePermission() {
        return Build.VERSION.SDK_INT < 29;
    }

    static String mimeFor(String path) {
        String p = path == null ? "" : path.toLowerCase();
        if (p.endsWith(".png")) return "image/png";
        if (p.endsWith(".webp")) return "image/webp";
        if (p.endsWith(".gif")) return "image/gif";
        if (p.endsWith(".jpg") || p.endsWith(".jpeg")) return "image/jpeg";
        if (p.endsWith(".m4a")) return "audio/mp4";
        return "audio/mpeg";
    }

    /** Hands the actual file to whatever the person picks in the share sheet. */
    static Intent share(Context c, File f, String mime) {
        if (c == null || f == null || !f.isFile()) return null;
        Uri u = LibraryProvider.uriFor(c, f);
        if (u == null) return null;
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType(mime == null || mime.length() == 0 ? mimeFor(f.getAbsolutePath()) : mime);
        i.putExtra(Intent.EXTRA_STREAM, u);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return i;
    }
}
