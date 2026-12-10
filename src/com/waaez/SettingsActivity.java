package com.waaez;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

public class SettingsActivity extends BaseActivity {
    private TextView locV, methV, hijV;
    private Switch silSw;
    private boolean pendingSilent;

    private TextView section(String t) {
        TextView s = U.tv(this, t, 15, U.GOLD, U.plexMed(this));
        s.setPadding(U.dp(this, 6), U.dp(this, 18), 0, U.dp(this, 4));
        return s;
    }
    private AlertDialog.Builder dlg() { return new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = page(true);
        header(col, Lang.t("settings"));

        col.addView(section(Lang.t("set_time")));
        locV = U.tv(this, "", 14, U.MINT, U.plex(this));
        LinearLayout r1 = U.row(this, Lang.t("set_location"), locV);
        r1.setOnClickListener(v -> startActivity(new Intent(this, LocationActivity.class)));
        col.addView(r1);

        methV = U.tv(this, "", 13, U.MINT, U.plex(this));
        methV.setMaxWidth(U.dp(this, 170));
        LinearLayout r2 = U.row(this, Lang.t("set_method"), methV);
        r2.setOnClickListener(v -> {
            String[] n = new String[Astro.METHODS.length];
            for (int i = 0; i < n.length; i++) n[i] = Astro.METHOD_NAMES[i][Lang.ar() ? 0 : 1];
            dlg().setTitle(Lang.t("set_method")).setItems(n, (d, w) -> {
                Store.put(this, "method", w); refresh(); reschedule();
            }).show();
        });
        col.addView(r2);

        Switch dst = new Switch(this);
        dst.setChecked(Store.b(this, "dst", true));
        dst.setOnCheckedChangeListener((v, c) -> { Store.put(this, "dst", c); reschedule(); });
        col.addView(U.row(this, Lang.t("set_dst"), dst));
        TextView note = U.tv(this, Lang.t("set_dst_note"), 12, U.GRAY, U.plex(this));
        note.setPadding(U.dp(this, 8), 0, U.dp(this, 8), 0);
        col.addView(note);

        hijV = U.tv(this, "", 15, U.MINT, U.plex(this));
        LinearLayout r3 = U.row(this, Lang.t("set_hijri"), hijV);
        r3.setOnClickListener(v -> {
            String[] n = {Lang.num(-1), Lang.num(0), "+" + Lang.num(1), "+" + Lang.num(2)};
            final int[] vals = {-1, 0, 1, 2};
            dlg().setTitle(Lang.t("set_hijri")).setItems(n, (d, w) -> { Store.put(this, "hadj", vals[w]); refresh(); }).show();
        });
        col.addView(r3);

        col.addView(section(Lang.t("set_adhan")));
        for (int i = 0; i < 6; i++) {
            final int idx = i;
            TextView tm = U.tv(this, PrayerCalc.clock(this, PrayerCalc.timesFor(this, 0)[i]), 15, U.GRAY, U.plex(this));
            LinearLayout r = U.row(this, Lang.t(PrayerCalc.KEYS[i]), tm);
            r.setOnClickListener(v -> startActivity(new Intent(this, PrayerSettingsActivity.class).putExtra("idx", idx)));
            col.addView(r);
        }

        Switch flip = new Switch(this);
        flip.setChecked(Store.b(this, "flip_mute", true));
        flip.setOnCheckedChangeListener((v, c) -> Store.put(this, "flip_mute", c));
        col.addView(U.row(this, Lang.t("set_flip"), flip));
        TextView flipNote = U.tv(this, Lang.t("set_flip_note"), 12, U.GRAY, U.plex(this));
        flipNote.setPadding(U.dp(this, 8), 0, U.dp(this, 8), U.dp(this, 4));
        col.addView(flipNote);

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
        silNote.setPadding(U.dp(this, 8), 0, U.dp(this, 8), U.dp(this, 4));
        col.addView(silNote);

        LinearLayout rSilTest = U.row(this, Lang.t("sil_test"), null);
        rSilTest.setOnClickListener(v -> {
            if (!Silent.allowed(this)) { pendingSilent = true; Silent.requestAccess(this); return; }
            boolean started = Silent.test(this);
            dlg().setTitle(Lang.t("sil_test")).setMessage(Lang.t(started ? "sil_test_msg" : "sil_test_no"))
                .setPositiveButton(Lang.t("continue"), null).show();
        });
        col.addView(rSilTest);

        col.addView(section(Lang.t("tile_adhkar")));
        LinearLayout rAdh = U.row(this, Lang.t("adhkar_settings"), null);
        rAdh.setOnClickListener(v -> startActivity(new Intent(this, AdhkarSettingsActivity.class)));
        col.addView(rAdh);

        col.addView(section(Lang.t("set_general")));
        TextView lv = U.tv(this, Lang.t(Lang.ar() ? "lang_ar" : "lang_en"), 15, U.MINT, U.plex(this));
        LinearLayout r4 = U.row(this, Lang.t("set_lang"), lv);
        r4.setOnClickListener(v -> {
            String[] n = {"العربية", "English"};
            dlg().setTitle(Lang.t("set_lang")).setItems(n, (d, w) -> {
                Store.put(this, "lang", w == 0 ? "ar" : "en");
                reschedule();
                Intent in = new Intent(this, MainActivity.class);
                in.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(in);
                finish();
            }).show();
        });
        col.addView(r4);
        LinearLayout r5 = U.row(this, Lang.t("set_share"), null);
        r5.setOnClickListener(v -> {
            Intent s = new Intent(Intent.ACTION_SEND);
            s.setType("text/plain");
            s.putExtra(Intent.EXTRA_TEXT, Lang.t("share_text"));
            startActivity(Intent.createChooser(s, Lang.t("share_via")));
        });
        col.addView(r5);

        if (Contact.ready()) {
            ImageView chat = new ImageView(this);
            chat.setImageResource(R.drawable.ic_chat);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(U.dp(this, 22), U.dp(this, 22));
            ilp.setMarginStart(U.dp(this, 10));
            chat.setLayoutParams(ilp);
            LinearLayout rContact = U.row(this, Lang.t("contact_us"), chat);
            rContact.setOnClickListener(v -> Contact.open(this));
            col.addView(rContact);
        }

        col.addView(section(Lang.t("set_update")));
        TextView ver = U.tv(this, Lang.t("set_version") + " " + Update.ownName(this), 13, U.GRAY, U.plex(this));
        LinearLayout r6 = U.row(this, Lang.t("upd_check"), ver);
        r6.setOnClickListener(v -> Update.check(this, true));
        col.addView(r6);
        LinearLayout r7 = U.row(this, Lang.t("rel_title"), null);
        r7.setOnClickListener(v -> startActivity(new Intent(this, ReliabilityActivity.class)));
        col.addView(r7);
        refresh();
    }

    private void reschedule() { try { Scheduler.scheduleAll(this); } catch (Throwable e) { } }

    private void refresh() {
        locV.setText(Store.locName(this));
        methV.setText(Astro.METHOD_NAMES[Math.max(0, Math.min(Astro.METHODS.length - 1, Store.i(this, "method", 0)))][Lang.ar() ? 0 : 1]);
        int a = Store.i(this, "hadj", 0);
        hijV.setText((a > 0 ? "+" : "") + Lang.num(a));
    }

    @Override protected void onResume() {
        super.onResume();
        refresh();
        // the switch follows the access: asked for it, granted it, it turns on; refused it, it stays off
        if (silSw != null) {
            if (pendingSilent && Silent.allowed(this)) { pendingSilent = false; silSw.setChecked(true); }
            else if (!Silent.allowed(this) && silSw.isChecked()) silSw.setChecked(false);
        }
    }
}
