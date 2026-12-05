package com.waaez;

import android.Manifest;
import android.content.Intent;
import android.app.AlertDialog;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class SalawatActivity extends BaseActivity {
    /** Reminder intervals in minutes, starting at 2. */
    static final int[] MINS = {2, 5, 10, 15, 30, 60, 120, 180, 360, 720};

    static String label(int mins) {
        if (Lang.ar()) {
            switch (mins) {
                case 2: return "دقيقتان";
                case 5: return "٥ دقائق";
                case 10: return "١٠ دقائق";
                case 15: return "١٥ دقيقة";
                case 30: return "٣٠ دقيقة";
                case 60: return "ساعة";
                case 120: return "ساعتان";
                case 180: return "٣ ساعات";
                case 360: return "٦ ساعات";
                case 720: return "١٢ ساعة";
            }
            return Lang.num(mins) + " دقيقة";
        }
        if (mins == 60) return "1 hour";
        if (mins == 120) return "2 hours";
        if (mins == 180) return "3 hours";
        if (mins == 360) return "6 hours";
        if (mins == 720) return "12 hours";
        return mins + " minutes";
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("sal_title"));
        TextView txt = U.tv(this, Lang.t("sal_text"), 24, U.GOLD, U.amiri(this));
        txt.setLineSpacing(0, 1.3f);
        col.addView(txt, U.lpm(this, U.MATCH, U.WRAP, 8, 8, 8, 16));

        Switch s = new Switch(this);
        s.setChecked(Store.b(this, "sal_on", false));
        s.setOnCheckedChangeListener((v, c) -> {
            Store.put(this, "sal_on", c);
            if (c && Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 5);
            }
            try { Scheduler.scheduleSalawat(this); } catch (Throwable e) { }
        });
        col.addView(U.row(this, Lang.t("sal_on"), s));

        int cur = Store.i(this, "sal_min", 60);
        boolean known = false;
        for (int m : MINS) if (m == cur) known = true;
        if (!known) cur = 60;
        val = U.tv(this, label(cur), 15, U.MINT, U.plex(this));
        LinearLayout r = U.row(this, Lang.t("sal_interval"), val);
        r.setOnClickListener(v -> {
            String[] items = new String[MINS.length];
            for (int i = 0; i < items.length; i++) items[i] = label(MINS[i]);
            new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(Lang.t("sal_interval")).setItems(items, (d, w) -> {
                    Store.put(this, "sal_min", MINS[w]);
                    val.setText(label(MINS[w]));
                    try { Scheduler.scheduleSalawat(this); } catch (Throwable e) { }
                }).show();
        });
        col.addView(r);

        // the salawat sounds: each one can be listened to and chosen
        TextView sh = U.tv(this, Lang.t("sal_sound_title"), 17, U.GOLD, U.plexMed(this));
        sh.setPadding(U.dp(this, 4), U.dp(this, 16), U.dp(this, 4), U.dp(this, 6));
        col.addView(sh, U.lp(U.MATCH, U.WRAP));
        for (Salawat.Sound snd : Salawat.ALL) col.addView(soundRow(snd), U.lpm(this, U.MATCH, U.WRAP, 0, 3, 0, 3));

        Switch shuf = new Switch(this);
        shuf.setChecked(Store.b(this, "sal_shuffle", false));
        shuf.setOnCheckedChangeListener((v, c) -> Store.put(this, "sal_shuffle", c));
        col.addView(U.row(this, Lang.t("sal_shuffle"), shuf));

        TextView shNote = U.tv(this, Lang.t("sal_shuffle_note"), 12, U.GRAY, U.plex(this));
        shNote.setLineSpacing(0, 1.25f);
        shNote.setPadding(U.dp(this, 6), 0, U.dp(this, 6), U.dp(this, 6));
        col.addView(shNote, U.lp(U.MATCH, U.WRAP));

        LinearLayout rel = U.row(this, Lang.t("rel_title"), null);
        rel.setOnClickListener(v -> startActivity(new Intent(this, ReliabilityActivity.class)));
        col.addView(rel);

        TextView note = U.tv(this, Lang.t("sal_note"), 12, U.GRAY, U.plex(this));
        note.setLineSpacing(0, 1.25f);
        note.setPadding(U.dp(this, 6), U.dp(this, 12), U.dp(this, 6), 0);
        col.addView(note, U.lp(U.MATCH, U.WRAP));
    }

    private TextView val;
    private MediaPlayer mp;
    private String playing;
    private TextView playingBtn;

    /** One row per salawat sound: tap the row to choose it, tap استماع to hear it first. */
    private LinearLayout soundRow(final Salawat.Sound s) {
        boolean chosen = s.id.equals(Salawat.chosen(this));
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setBackground(U.shape(this, U.CARD, 14, chosen ? 0x886DE1C4 : U.WHITE_LINE, 1));
        box.setPadding(U.dp(this, 14), U.dp(this, 9), U.dp(this, 12), U.dp(this, 9));
        TextView name = U.tv(this, (chosen ? "\u2713  " : "") + s.label(), 16, U.CREAM, U.plexMed(this));
        box.addView(name, new LinearLayout.LayoutParams(0, U.WRAP, 1f));
        final TextView listen = U.tv(this, Lang.t("listen"), 13, U.GOLD, U.plexMed(this));
        listen.setGravity(Gravity.CENTER);
        listen.setPadding(U.dp(this, 10), U.dp(this, 5), U.dp(this, 10), U.dp(this, 5));
        listen.setBackground(U.shape(this, 0x00000000, 16, 0x66D4AF67, 1));
        listen.setOnClickListener(v -> playSound(s, listen));
        box.addView(listen);
        box.setOnClickListener(v -> {
            stopSound();
            Store.put(this, "sal_sound", s.id);
            recreate();
        });
        return box;
    }

    private void playSound(final Salawat.Sound s, final TextView btn) {
        boolean same = s.id.equals(playing);
        stopSound();
        if (same) return;
        try {
            int raw = Notif.rawId(this, s.raw);
            AssetFileDescriptor afd = raw == 0 ? null : getResources().openRawResourceFd(raw);
            if (afd == null) { Toast.makeText(this, Lang.t("sound_missing"), Toast.LENGTH_SHORT).show(); return; }
            mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
            mp.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
            mp.setOnCompletionListener(p -> stopSound());
            mp.setOnErrorListener((p, w, e) -> { stopSound(); return true; });
            mp.prepare();
            mp.start();
            playing = s.id;
            playingBtn = btn;
            btn.setText(Lang.t("stop"));
        } catch (Throwable e) {
            stopSound();
            Toast.makeText(this, Lang.t("sound_missing"), Toast.LENGTH_SHORT).show();
        }
    }

    private void stopSound() {
        try { if (mp != null) mp.release(); } catch (Throwable e) { }
        mp = null;
        if (playingBtn != null) playingBtn.setText(Lang.t("listen"));
        playing = null;
        playingBtn = null;
    }

    @Override protected void onPause() { super.onPause(); stopSound(); }
    @Override protected void onDestroy() { stopSound(); super.onDestroy(); }
}
