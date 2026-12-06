package com.waaez;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Everything that has been downloaded or added: every item on its own row with play or open,
 * share, save to the phone and delete. Below it, the section's settings.
 */
public class QuranLibraryActivity extends BaseActivity {
    private static final int REQ_IMG = 71;

    private LinearLayout list;
    private TextView used;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("qdl_library"));

        used = U.tv(this, "", 13, U.GRAY, U.plex(this));
        col.addView(used, U.lpm(this, U.MATCH, U.WRAP, 4, 2, 4, 8));

        LinearLayout add = U.row(this, Lang.t("qdl_add_image"), null);
        add.setOnClickListener(v -> importImage());
        col.addView(add, U.lpm(this, U.MATCH, U.WRAP, 0, 2, 0, 10));

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        col.addView(list);

        TextView sec = U.tv(this, Lang.t("qdl_settings"), 15, U.GOLD, U.plexMed(this));
        sec.setPadding(U.dp(this, 6), U.dp(this, 22), 0, U.dp(this, 4));
        col.addView(sec);

        Switch wifi = new Switch(this);
        wifi.setChecked(Store.b(this, "q_wifi", true));
        wifi.setOnCheckedChangeListener((v, c) -> Store.put(this, "q_wifi", c));
        col.addView(U.row(this, Lang.t("qdl_wifi"), wifi));

        Switch retry = new Switch(this);
        retry.setChecked(Store.b(this, "q_retry", true));
        retry.setOnCheckedChangeListener((v, c) -> Store.put(this, "q_retry", c));
        col.addView(U.row(this, Lang.t("qdl_retry"), retry));

        LinearLayout del = U.row(this, Lang.t("qdl_delete_all"), null);
        del.setOnClickListener(v -> { deleteAll(); refresh(); });
        col.addView(del);
    }

    private void deleteAll() {
        for (QuranDl.E e : QuranDl.all(this)) QuranDl.deleteSet(this, e.setKey);
    }

    @Override protected void onResume() { super.onResume(); refresh(); }

    private void refresh() {
        if (list == null) return;
        list.removeAllViews();
        List<QuranDl.E> done = QuranDl.done(this);
        used.setText(Lang.t("qdl_used") + " " + QuranDl.size(QuranDl.used(this)) + " · "
            + Lang.num(done.size()) + " " + Lang.t("qdl_files"));
        if (done.isEmpty()) {
            list.addView(emptyState());
            return;
        }
        Map<String, List<QuranDl.E>> bySet = new LinkedHashMap<>();
        for (QuranDl.E e : done) {
            List<QuranDl.E> l = bySet.get(e.setKey);
            if (l == null) { l = new ArrayList<>(); bySet.put(e.setKey, l); }
            l.add(e);
        }
        for (Map.Entry<String, List<QuranDl.E>> en : bySet.entrySet()) {
            final String key = en.getKey();
            final List<QuranDl.E> files = en.getValue();
            list.addView(groupHeader(key, files));
            for (QuranDl.E e : files) list.addView(itemRow(e));
        }
    }

    private View emptyState() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        c.setBackground(U.shape(this, U.CARD, 18, U.WHITE_LINE, 1));
        int p = U.dp(this, 22);
        c.setPadding(p, p, p, p);
        TextView t = U.tv(this, Lang.t("qdl_empty"), 15, U.CREAM, U.plexMed(this));
        t.setGravity(Gravity.CENTER);
        c.addView(t);
        TextView h = U.tv(this, Lang.t("qdl_note"), 12, U.GRAY, U.plex(this));
        h.setGravity(Gravity.CENTER);
        h.setLineSpacing(0, 1.35f);
        h.setPadding(0, U.dp(this, 8), 0, 0);
        c.addView(h);
        LinearLayout.LayoutParams lp = U.lpm(this, U.MATCH, U.WRAP, 0, 8, 0, 8);
        c.setLayoutParams(lp);
        return c;
    }

    private View groupHeader(String key, List<QuranDl.E> files) {
        long size = 0;
        for (QuranDl.E e : files) size += new File(e.path).length();
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        String title = files.get(0).reciter;
        if ("images".equals(key)) title = Lang.t("qdl_images");
        texts.addView(U.tv(this, title, 16, U.GOLD, U.plexMed(this)));
        TextView sub = U.tv(this, Lang.num(files.size()) + " " + Lang.t("qdl_files") + " · " + QuranDl.size(size),
            12, U.GRAY, U.plex(this));
        sub.setPadding(0, U.dp(this, 3), 0, 0);
        texts.addView(sub);
        r.addView(texts, new LinearLayout.LayoutParams(0, U.WRAP, 1f));
        TextView play = U.tv(this, Lang.t("play"), 12, U.MINT, U.plexMed(this));
        play.setPadding(U.dp(this, 8), U.dp(this, 5), U.dp(this, 8), U.dp(this, 5));
        play.setOnClickListener(v -> {
            for (QuranDl.E e : files) {
                if (!e.image()) { QuranPlayService.play(this, e); return; }
            }
        });
        if (!"images".equals(key)) r.addView(play);
        TextView del = U.tv(this, Lang.t("delete"), 12, 0xFFE0857B, U.plexMed(this));
        del.setPadding(U.dp(this, 8), U.dp(this, 5), U.dp(this, 8), U.dp(this, 5));
        del.setOnClickListener(v -> { QuranDl.deleteSet(this, key); refresh(); });
        r.addView(del);
        r.setPadding(U.dp(this, 6), U.dp(this, 16), U.dp(this, 6), U.dp(this, 6));
        return r;
    }

    private View itemRow(final QuranDl.E e) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(U.shape(this, U.CARD, 14, U.WHITE_LINE, 1));
        int p = U.dp(this, 13);
        card.setPadding(p, p, p, p);

        TextView title = U.tv(this, e.label, 15, U.CREAM, U.plex(this));
        title.setMaxLines(2);
        card.addView(title);

        StringBuilder sub = new StringBuilder(QuranDl.size(new File(e.path).length()));
        if (e.device != null && e.device.length() > 0) sub.append(" · ").append(Lang.t("qdl_saved_device"));
        TextView s = U.tv(this, sub.toString(), 12, U.GRAY, U.plex(this));
        s.setPadding(0, U.dp(this, 4), 0, U.dp(this, 8));
        card.addView(s);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        if (e.image()) {
            actions.addView(act(Lang.t("qdl_view"), U.MINT, v -> view(e)));
        } else {
            actions.addView(act(Lang.t("play"), U.MINT, v -> QuranPlayService.play(this, e)));
        }
        actions.addView(act(Lang.t("qdl_share"), U.GOLD, v -> share(e)));
        if (e.device == null || e.device.length() == 0) {
            actions.addView(act(Lang.t("qdl_save_device"), U.GRAY, v -> saveToDevice(e)));
        }
        actions.addView(act(Lang.t("delete"), 0xFFE0857B, v -> { QuranDl.delete(this, e.setKey, e.n); refresh(); }));
        card.addView(actions);

        LinearLayout.LayoutParams lp = U.lpm(this, U.MATCH, U.WRAP, 0, 4, 0, 4);
        card.setLayoutParams(lp);
        return card;
    }

    private TextView act(String label, int color, View.OnClickListener l) {
        TextView t = U.tv(this, label, 12, color, U.plexMed(this));
        t.setPadding(U.dp(this, 9), U.dp(this, 6), U.dp(this, 9), U.dp(this, 6));
        t.setOnClickListener(l);
        return t;
    }

    private void share(QuranDl.E e) {
        Intent i = Device.share(this, new File(e.path), e.mime);
        if (i == null) { toast(Lang.t("qdl_no_share")); return; }
        try {
            startActivity(Intent.createChooser(i, Lang.t("qdl_share_title")));
        } catch (Throwable t) {
            toast(Lang.t("qdl_no_share"));
        }
    }

    private void view(QuranDl.E e) {
        Uri u = LibraryProvider.uriFor(this, new File(e.path));
        if (u == null) { toast(Lang.t("qdl_open_failed")); return; }
        Intent i = new Intent(Intent.ACTION_VIEW).setDataAndType(u, e.mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(i);
        } catch (Throwable t) {
            toast(Lang.t("qdl_open_failed"));
        }
    }

    private void saveToDevice(final QuranDl.E e) {
        if (Device.needsStoragePermission() && Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            permCb = () -> saveToDevice(e);
            requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, 72);
            toast(Lang.t("qdl_storage_perm"));
            return;
        }
        String uri = Device.export(this, new File(e.path), QuranDl.exportName(e), e.mime);
        if (uri.length() == 0) { toast(Lang.t("qdl_save_failed")); return; }
        QuranDl.setDevice(this, e.setKey, e.n, uri);
        toast(Lang.t("qdl_saved_device"));
        refresh();
    }

    private void importImage() {
        Intent i;
        if (Build.VERSION.SDK_INT >= 19) {
            i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        } else {
            i = new Intent(Intent.ACTION_GET_CONTENT);
        }
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        try {
            startActivityForResult(i, REQ_IMG);
        } catch (Throwable t) {
            toast(Lang.t("qdl_import_failed"));
        }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_IMG || res != RESULT_OK || data == null || data.getData() == null) return;
        final Uri u = data.getData();
        new Thread(() -> {
            try {
                String mime = getContentResolver().getType(u);
                String label = displayName(u);
                InputStream in = getContentResolver().openInputStream(u);
                if (in == null) throw new Exception("no stream");
                final QuranDl.E e = QuranDl.addImage(this, in, mime, label);
                try { in.close(); } catch (Throwable t) { }
                String copy = Device.export(this, new File(e.path), QuranDl.exportName(e), e.mime);
                if (copy.length() > 0) QuranDl.setDevice(this, e.setKey, e.n, copy);
                runOnUiThread(() -> { toast(Lang.t("qdl_added_toast")); refresh(); });
            } catch (Throwable t) {
                runOnUiThread(() -> toast(Lang.t("qdl_import_failed")));
            }
        }).start();
    }

    private String displayName(Uri u) {
        Cursor c = null;
        try {
            c = getContentResolver().query(u, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (c != null && c.moveToFirst()) {
                String n = c.getString(0);
                if (n != null && n.length() > 0) {
                    int dot = n.lastIndexOf('.');
                    return dot > 0 ? n.substring(0, dot) : n;
                }
            }
        } catch (Throwable t) {
        } finally {
            try { if (c != null) c.close(); } catch (Throwable t) { }
        }
        return "";
    }

    private void toast(String s) {
        try {
            android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_SHORT).show();
        } catch (Throwable t) { }
    }
}
