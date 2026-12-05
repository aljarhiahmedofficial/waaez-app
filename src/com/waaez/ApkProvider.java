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
 * Serves the downloaded update APK over a content:// URI so the system installer can read it.
 * This is the same mechanism androidx FileProvider uses; this build carries no third-party
 * libraries, so the provider is written here instead of pulling in androidx.core.
 */
public class ApkProvider extends ContentProvider {
    static final String AUTHORITY = "com.waaez.fileprovider";
    static final String MIME = "application/vnd.android.package-archive";

    static File dir(Context c) {
        Context app = c.getApplicationContext();
        if (app == null) app = c;
        File d = new File(app.getFilesDir(), "updates");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    static Uri uriFor(File f) { return Uri.parse("content://" + AUTHORITY + "/" + f.getName()); }

    private File resolve(Uri u) {
        String name = u == null ? null : u.getLastPathSegment();
        if (name == null || name.length() == 0 || name.indexOf('/') >= 0 || name.indexOf("..") >= 0) return null;
        File d = dir(getContext());
        File f = new File(d, name);
        try {
            if (!f.getCanonicalPath().startsWith(d.getCanonicalPath())) return null;
        } catch (Throwable e) { return null; }
        return f;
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

    @Override public String getType(Uri u) { return MIME; }

    @Override public Uri insert(Uri u, ContentValues v) { return null; }

    @Override public int delete(Uri u, String s, String[] a) { return 0; }

    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }

    @Override public ParcelFileDescriptor openFile(Uri u, String mode) throws FileNotFoundException {
        File f = resolve(u);
        if (f == null || !f.isFile()) throw new FileNotFoundException("no such update file");
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }
}
