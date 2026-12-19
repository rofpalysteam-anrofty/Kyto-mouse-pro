// Kyto Mouse Pro 3 - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Small local game launcher. It only stores package names and launches apps selected by the user. */
final class GameLibrary {
    private static final String PREFS = "kyto_game_library";
    private static final String KEY_GAMES = "games";

    private static final class Game {
        final String packageName;
        final String label;
        Game(String packageName, String label) {
            this.packageName = packageName;
            this.label = label;
        }
    }

    static LinearLayout panel(final Context context, final Ui ui) {
        final PackageManager pm = context.getPackageManager();
        final SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        final LinearLayout panel = ui.panel("Game library");
        panel.addView(ui.dim("Pilih game yang terpasang, lalu jalankan dari sini. Profil keymapping tetap dikelola oleh mesin Kyto."));
        panel.addView(ui.buttons(
                ui.button("Tambah game", true, v -> choose(context, ui, pm, prefs, panel)),
                ui.button("Segarkan", false, v -> render(context, ui, pm, prefs, panel))));
        render(context, ui, pm, prefs, panel);
        return panel;
    }

    private static List<Game> installed(PackageManager pm) {
        List<Game> games = new ArrayList<Game>();
        List<ApplicationInfo> apps = pm.getInstalledApplications(PackageManager.GET_META_DATA);
        for (ApplicationInfo app : apps) {
            Intent launch = pm.getLaunchIntentForPackage(app.packageName);
            if (launch != null) {
                String label;
                try { label = String.valueOf(pm.getApplicationLabel(app)); }
                catch (RuntimeException e) { label = app.packageName; }
                games.add(new Game(app.packageName, label));
            }
        }
        Collections.sort(games, new Comparator<Game>() {
            @Override public int compare(Game a, Game b) {
                return a.label.compareToIgnoreCase(b.label);
            }
        });
        return games;
    }

    private static void choose(final Context context, final Ui ui, PackageManager pm,
                               final SharedPreferences prefs, final LinearLayout panel) {
        List<Game> all = installed(pm);
        if (all.isEmpty()) {
            Toast.makeText(context, "Tidak ditemukan aplikasi yang bisa dijalankan.", Toast.LENGTH_SHORT).show();
            return;
        }
        final List<Game> available = new ArrayList<Game>();
        Set<String> selected = prefs.getStringSet(KEY_GAMES, Collections.<String>emptySet());
        for (Game game : all) if (!selected.contains(game.packageName)) available.add(game);
        if (available.isEmpty()) {
            Toast.makeText(context, "Semua game yang terdeteksi sudah ditambahkan.", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[available.size()];
        for (int i = 0; i < labels.length; i++) labels[i] = available.get(i).label;
        ui.pick("Pilih game", labels, -1, index -> {
            if (index < 0 || index >= available.size()) return;
            Set<String> next = new HashSet<String>(prefs.getStringSet(KEY_GAMES, Collections.<String>emptySet()));
            next.add(available.get(index).packageName);
            prefs.edit().putStringSet(KEY_GAMES, next).apply();
            render(context, ui, pm, prefs, panel);
        });
    }

    private static void render(final Context context, final Ui ui, final PackageManager pm,
                               final SharedPreferences prefs, final LinearLayout panel) {
        // Keep the first two controls; rebuild only the dynamic game rows.
        while (panel.getChildCount() > 3) panel.removeViewAt(3);
        Set<String> selected = prefs.getStringSet(KEY_GAMES, Collections.<String>emptySet());
        List<Game> games = installed(pm);
        int count = 0;
        for (Game game : games) {
            if (!selected.contains(game.packageName)) continue;
            count++;
            LinearLayout row = ui.column();
            row.setPadding(ui.dp(10), ui.dp(8), ui.dp(10), ui.dp(8));
            row.setBackground(ui.s.panelBg());
            TextView name = ui.text(game.label, 15, ui.s.text);
            name.setTypeface(ui.s.head);
            row.addView(name);
            TextView pkg = ui.dim(game.packageName);
            row.addView(pkg);
            final String packageName = game.packageName;
            row.addView(ui.buttons(
                    ui.button("Mainkan", true, v -> {
                        Intent launch = pm.getLaunchIntentForPackage(packageName);
                        if (launch != null) {
                            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            context.startActivity(launch);
                        } else {
                            Toast.makeText(context, "Game tidak dapat dibuka.", Toast.LENGTH_SHORT).show();
                        }
                    }),
                    ui.button("Hapus", false, v -> {
                        Set<String> next = new HashSet<String>(prefs.getStringSet(KEY_GAMES, Collections.<String>emptySet()));
                        next.remove(packageName);
                        prefs.edit().putStringSet(KEY_GAMES, next).apply();
                        render(context, ui, pm, prefs, panel);
                    })));
            row.setLayoutParams(ui.lp(-1, -2, 0, 6, 0, 0));
            panel.addView(row);
        }
        if (count == 0) panel.addView(ui.dim("Belum ada game. Tekan Tambah game untuk memilih dari aplikasi yang terpasang."));
    }
}
