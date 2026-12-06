package com.waaez;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * Serves files from the app's own library over a content:// URI, so the share sheet can hand the
 * real audio or image to another app. Only files inside the app's private folder are reachable, and
 * every request is resolved against that folder and checked again after canonicalisation.
 */
public class LibraryProvider extends ContentProvider {
    static final String AUTHORITY = "com.waaez.library";

    static Uri uriFor(Context c, File f) {
        if (c == null || f == null) return null;
        try {
            File root = c.getFilesDir();
            String base = root.getCanonicalPath();
            String p = f.getCanonicalPath();
            if (!p.startsWith(base + File.separator)) return null;
            String rel = p.substring(base.length()).replace(File.separatorChar, '/');
            return Uri.parse("content://" + AUTHORITY + "/f" + rel);
        } catch (Throwable e) {
            return null;
        }
    }

    private File resolve(Uri u) {
        if (u == null) return null;
        String path = u.getPath();
        if (path == null || !path.startsWith("/f/")) return null;
        String rel = path.substring(3);
        if (rel.length() == 0 || rel.indexOf("..") >= 0) return null;
        try {
            File root = getContext().getFilesDir();
            File f = new File(root, rel);
            String base = root.getCanonicalPath();
            if (!f.getCanonicalPath().startsWith(base + File.separator)) return null;
            return f;
        } catch (Throwable e) {
            return null;
        }
    }

    @Override public boolean onCreate() { return true; }

    @Override public Cursor query(Uri u, String[] projection, String sel, String[] args, String sort) {
        File f = resolve(u);
        if (f == null || !f.isFile()) return null;
        String[] cols = projection != null && projection.length > 0 ? projection
            : new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        MatrixCursor cur = new MatrixCursor(cols, 1);
        Object[] row = new Object[cols.length];
        for (int i = 0; i < cols.length; i++) {
            if (OpenableColumns.DISPLAY_NAME.equals(cols[i])) row[i] = f.getName();
            else if (OpenableColumns.SIZE.equals(cols[i])) row[i] = f.length();
            else row[i] = null;
        }
        cur.addRow(row);
        return cur;
    }

    @Override public String getType(Uri u) {
        File f = resolve(u);
        return f == null ? "application/octet-stream" : Device.mimeFor(f.getAbsolutePath());
    }

    @Override public Uri insert(Uri u, ContentValues v) { return null; }

    @Override public int delete(Uri u, String s, String[] a) { return 0; }

    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }

    @Override public ParcelFileDescriptor openFile(Uri u, String mode) throws FileNotFoundException {
        File f = resolve(u);
        if (f == null || !f.isFile()) throw new FileNotFoundException("no such library file");
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }
}
