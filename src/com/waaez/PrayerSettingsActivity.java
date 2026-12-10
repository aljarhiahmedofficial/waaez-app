package com.waaez;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.content.res.ColorStateList;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class PrayerSettingsActivity extends BaseActivity {
    private int idx;
    private boolean on, pre, dua, iq;
    private int vol;
    private int preMin;
    private String muz;
    private String style;
    private TextView muzValue, preVal, styleValue, preSoundValue;
    private MediaPlayer preview;
    private Switch silSw;
    private boolean pendingSilent;

    private Switch sw(boolean checked) {
        Switch s = new Switch(this);
        s.setChecked(checked);
        return s;
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        idx = Math.max(0, Math.min(5, getIntent().getIntExtra("idx", 0)));
        on = Store.prayerOn(this, idx); vol = Store.vol(this, idx); pre = Store.pre(this, idx);
        muz = Store.muez(this, idx); dua = Store.dua(this, idx); iq = Store.iqama(this, idx);
        style = Store.style(this, idx);
        boolean sunrise = idx == 1;

        LinearLayout col = page(true);
        header(col, Lang.t(PrayerCalc.KEYS[idx]));
        TextView tm = U.tv(this, PrayerCalc.clock(this, PrayerCalc.timesFor(this, 0)[idx]), 34, U.CREAM, U.plexMed(this));
        col.addView(tm, U.lpm(this, U.WRAP, U.WRAP, 8, 0, 8, 12));

        if (sunrise) {
            // sunrise has one single option: the birds-at-dawn sound on/off
            Switch sSun = sw(on);
            sSun.setOnCheckedChangeListener((v, c) -> on = c);
            col.addView(U.row(this, Lang.t("pset_sun_sound"), sSun));
        } else {
            Switch sOn = sw(on);
            sOn.setOnCheckedChangeListener((v, c) -> on = c);
            col.addView(U.row(this, Lang.t("pset_enable"), sOn));
        }

        {
            LinearLayout vb = new LinearLayout(this);
            vb.setOrientation(LinearLayout.VERTICAL);
            vb.setBackground(U.shape(this, U.CARD, 16, U.WHITE_LINE, 1));
            vb.setPadding(U.dp(this, 16), U.dp(this, 14), U.dp(this, 16), U.dp(this, 10));
            final String volLabel = Lang.t(sunrise ? "pset_sun_vol" : "pset_volume");
            final TextView vl = U.tv(this, volLabel + "  " + Lang.num(vol) + "%", 17, U.CREAM, U.plex(this));
            vb.addView(vl);
            SeekBar sb = new SeekBar(this);
            sb.setMax(100); sb.setProgress(vol);
            try {
                sb.setProgressTintList(ColorStateList.valueOf(U.MINT));
                sb.setThumbTintList(ColorStateList.valueOf(U.MINT));
            } catch (Throwable e) { }
            sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar s, int p, boolean u) {
                    vol = p; vl.setText(volLabel + "  " + Lang.num(p) + "%");
                }
                @Override public void onStartTrackingTouch(SeekBar s) { }
                @Override public void onStopTrackingTouch(SeekBar s) { }
            });
            vb.addView(sb, U.lp(U.MATCH, U.WRAP));
            vb.setLayoutParams(U.lpm(this, U.MATCH, U.WRAP, 0, 5, 0, 5));
            col.addView(vb);
        }

        // the pre-prayer reminder belongs to the five prayers only, never to sunrise
        if (!sunrise) {
        Switch sPre = sw(pre);
        sPre.setOnCheckedChangeListener((v, c) -> pre = c);
        col.addView(U.row(this, Lang.t("pset_pre"), sPre));

        preMin = Store.preMin(this, idx);
        preVal = U.tv(this, Store.preLabel(this, preMin), 15, U.MINT, U.plex(this));
        LinearLayout pr = U.row(this, Lang.t("pset_pre_when"), preVal);
        pr.setOnClickListener(v -> {
            final int[] mins = Store.PRE_MINS;
            String[] items = new String[mins.length];
            for (int i = 0; i < mins.length; i++) items[i] = Store.preLabel(this, mins[i]);
            dlg().setTitle(Lang.t("pset_pre_when")).setItems(items, (d, w) -> {
                preMin = mins[w];
                if (preVal != null) preVal.setText(Store.preLabel(this, preMin));
            }).show();
        });
        col.addView(pr);

        preSoundValue = U.tv(this, preSoundLabel(Store.preSound(this, idx)), 15, U.MINT, U.plex(this));
        LinearLayout sr = U.row(this, Lang.t("pset_pre_sound"), preSoundValue);
        sr.setOnClickListener(v -> choosePreSound());
        col.addView(sr);

        TextView soundNote = U.tv(this, Lang.t("pset_pre_sound_note"), 12, U.GRAY, U.plex(this));
        soundNote.setLineSpacing(0, 1.2f);
        soundNote.setPadding(U.dp(this, 6), 0, U.dp(this, 6), U.dp(this, 6));
        col.addView(soundNote, U.lp(U.MATCH, U.WRAP));

        // the silent window is one setting for every prayer, shown here as well as in the settings
        silSw = new Switch(this);
        silSw.setChecked(Silent.on(this) && Silent.allowed(this));
        silSw.setOnCheckedChangeListener((v, want) -> {
            if (want && !Silent.allowed(this)) {
                pendingSilent = true;
                v.setChecked(false);
                Silent.requestAccess(this);
                return;
            }
            Silent.setOn(this, want);
        });
        col.addView(U.row(this, Lang.t("set_silent"), silSw));

        final TextView silV = U.tv(this, Silent.minLabel(Silent.minutes(this)), 15, U.MINT, U.plex(this));
        LinearLayout rSil = U.row(this, Lang.t("sil_min_title"), silV);
        rSil.setOnClickListener(v -> {
            String[] n = {Lang.t("sil_15"), Lang.t("sil_30")};
            final int[] vals = {15, 30};
            dlg().setTitle(Lang.t("sil_min_title")).setItems(n, (d, w) -> {
                Silent.setMinutes(this, vals[w]);
                silV.setText(Silent.minLabel(Silent.minutes(this)));
            }).show();
        });
        col.addView(rSil);

        TextView silNote = U.tv(this, Lang.t("set_silent_note"), 12, U.GRAY, U.plex(this));
        silNote.setLineSpacing(0, 1.2f);
        silNote.setPadding(U.dp(this, 6), 0, U.dp(this, 6), U.dp(this, 6));
        col.addView(silNote, U.lp(U.MATCH, U.WRAP));

        LinearLayout rSilTest = U.row(this, Lang.t("sil_test"), null);
        rSilTest.setOnClickListener(v -> {
            if (!Silent.allowed(this)) { pendingSilent = true; Silent.requestAccess(this); return; }
            boolean started = Silent.test(this);
            dlg().setTitle(Lang.t("sil_test")).setMessage(Lang.t(started ? "sil_test_msg" : "sil_test_no"))
                .setPositiveButton(Lang.t("continue"), null).show();
        });
        col.addView(rSilTest);
        }

        if (!sunrise) {
            muzValue = U.tv(this, Muezzins.name(this, muz), 15, U.MINT, U.plex(this));
            LinearLayout mr = U.row(this, Lang.t("pset_muezzin"), muzValue);
            mr.setOnClickListener(v -> chooseMuezzin());
            col.addView(mr);

            styleValue = U.tv(this, styleLabel(style), 15, U.MINT, U.plex(this));
            LinearLayout st = U.row(this, Lang.t("pset_style"), styleValue);
            st.setOnClickListener(v -> chooseStyle());
            col.addView(st);

            TextView styleNote = U.tv(this, Lang.t("style_note"), 12, U.GRAY, U.plex(this));
            styleNote.setLineSpacing(0, 1.2f);
            styleNote.setPadding(U.dp(this, 6), 0, U.dp(this, 6), U.dp(this, 6));
            col.addView(styleNote, U.lp(U.MATCH, U.WRAP));

            Switch sDua = sw(dua);
            sDua.setOnCheckedChangeListener((v, c) -> dua = c);
            col.addView(U.row(this, Lang.t("pset_dua"), sDua));
            Switch sIq = sw(iq);
            sIq.setOnCheckedChangeListener((v, c) -> iq = c);
            col.addView(U.row(this, Lang.t("pset_iqama"), sIq));
        }

        TextView save = U.tv(this, Lang.t("save"), 18, 0xFF090B10, U.plexBold(this));
        save.setGravity(Gravity.CENTER);
        save.setBackground(U.shape(this, U.GOLD, 26, 0, 0));
        save.setPadding(0, U.dp(this, 14), 0, U.dp(this, 14));
        save.setOnClickListener(v -> askApply());
        col.addView(save, U.lpm(this, U.MATCH, U.WRAP, 0, 18, 0, 0));
    }

    private AlertDialog.Builder dlg() { return new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert); }

    private String styleLabel(String v) {
        if ("two".equals(v)) return Lang.t("style_two");
        if ("notify".equals(v)) return Lang.t("style_notify");
        return Lang.t("style_full");
    }

    private void chooseStyle() {
        final String[] vals = Store.STYLES;
        String[] labels = new String[vals.length];
        for (int i = 0; i < vals.length; i++) labels[i] = (vals[i].equals(style) ? "\u2713  " : "") + styleLabel(vals[i]);
        dlg().setTitle(Lang.t("pset_style")).setItems(labels, (d, w) -> {
            style = vals[w];
            if (styleValue != null) styleValue.setText(styleLabel(style));
        }).show();
    }

    private void chooseMuezzin() {
        final String[] ids = Muezzins.selectable(this);
        String[] labels = new String[ids.length + 1];
        for (int i = 0; i < ids.length; i++) labels[i] = (ids[i].equals(muz) ? "\u2713  " : "") + Muezzins.name(this, ids[i]);
        labels[ids.length] = Lang.t("more_muezzins");
        dlg().setTitle(Lang.t("pset_muezzin")).setItems(labels, (d, which) -> {
            if (which < ids.length) { muz = ids[which]; if (muzValue != null) muzValue.setText(Muezzins.name(this, muz)); }
            else startActivityForResult(new Intent(this, MuezzinListActivity.class).putExtra("sel", muz), 77);
        }).show();
    }

    @Override protected void onActivityResult(int rq, int rs, Intent data) {
        super.onActivityResult(rq, rs, data);
        if (rq == 77 && rs == RESULT_OK && data != null) {
            String id = data.getStringExtra("id");
            if (id != null) { muz = id; if (muzValue != null) muzValue.setText(Muezzins.name(this, muz)); }
        }
    }

    /** The five bundled clips plus the old single one; tapping a row picks it and plays it. */
    private void choosePreSound() {
        final String cur = Store.preSound(this, idx);
        final java.util.ArrayList<String> names = new java.util.ArrayList<>();
        names.add(Store.PRE_SOUND_OLD);
        for (String n : Store.PRE_SOUNDS) if (n != null) names.add(n);
        String[] items = new String[names.size()];
        for (int i = 0; i < items.length; i++) {
            items[i] = (names.get(i).equals(cur) ? "\u2713  " : "") + preSoundLabel(names.get(i));
        }
        dlg().setTitle(Lang.t("pset_pre_sound")).setItems(items, (d, w) -> {
            String pick = names.get(w);
            Store.setPreSound(this, idx, pick);
            if (preSoundValue != null) preSoundValue.setText(preSoundLabel(pick));
            playPreview(pick);
        }).show();
    }

    private String preSoundLabel(String name) {
        if ("pre_fajr".equals(name)) return Lang.t("pre_s_fajr");
        if ("pre_dhuhr".equals(name)) return Lang.t("pre_s_dhuhr");
        if ("pre_asr".equals(name)) return Lang.t("pre_s_asr");
        if ("pre_maghrib".equals(name)) return Lang.t("pre_s_maghrib");
        if ("pre_isha".equals(name)) return Lang.t("pre_s_isha");
        return Lang.t("pre_s_old");
    }

    private void playPreview(String name) {
        stopPreview();
        int raw = Notif.rawId(this, name);
        if (raw == 0) raw = Notif.rawId(this, Store.PRE_SOUND_OLD);
        if (raw == 0) return;
        try {
            AssetFileDescriptor afd = getResources().openRawResourceFd(raw);
            if (afd == null) return;
            preview = new MediaPlayer();
            preview.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build());
            preview.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
            preview.setOnCompletionListener(m -> stopPreview());
            preview.prepare();
            preview.start();
        } catch (Throwable e) {
            stopPreview();
        }
    }

    private void stopPreview() {
        try { if (preview != null) preview.release(); } catch (Throwable e) { }
        preview = null;
    }

    @Override protected void onResume() {
        super.onResume();
        if (silSw != null) {
            if (pendingSilent && Silent.allowed(this)) { pendingSilent = false; silSw.setChecked(true); }
            else if (!Silent.allowed(this) && silSw.isChecked()) silSw.setChecked(false);
        }
    }

    @Override protected void onPause() {
        super.onPause();
        stopPreview();
    }

    private void askApply() {
        if (idx == 1) { write(new int[]{1}); return; }
        dlg().setTitle(Lang.t("apply_title")).setMessage(Lang.t("apply_msg"))
            .setPositiveButton(Lang.t("apply_all"), (d, w) -> write(new int[]{0, 2, 3, 4, 5}))
            .setNegativeButton(Lang.t("apply_one"), (d, w) -> write(new int[]{idx}))
            .setNeutralButton(Lang.t("cancel"), null).show();
    }

    private void write(int[] targets) {
        for (int i : targets) {
            Store.put(this, Store.k(i, "vol"), vol);
            if (i != 1) {
                Store.put(this, Store.k(i, "pre"), pre);
                Store.put(this, Store.k(i, "pre_min"), preMin);
                Store.put(this, Store.k(i, "muz"), muz);
                Store.put(this, Store.k(i, "style"), style);
                Store.put(this, Store.k(i, "dua"), dua);
                Store.put(this, Store.k(i, "iq"), iq);
            } else {
                // clear any pre-prayer reminder a previous version stored for sunrise
                Store.put(this, Store.k(i, "pre"), false);
            }
        }
        // the enable switch applies only to this time, unless saving for all prayers
        for (int i : targets) Store.put(this, Store.k(i, "on"), on);
        try { Scheduler.scheduleAll(this); } catch (Throwable e) { }
        Toast.makeText(this, Lang.t("saved"), Toast.LENGTH_SHORT).show();
        finish();
    }
}
