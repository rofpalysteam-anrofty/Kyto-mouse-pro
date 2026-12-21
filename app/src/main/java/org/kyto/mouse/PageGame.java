// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.kyto.mouse.core.Engine;
import org.kyto.mouse.core.Profile;

import java.util.List;
import java.util.Locale;

/** Game tab: what is connected, Start / Stop, and the games you added (PLAY starts the mapping with that game's profile and opens the game). */
final class PageGame extends Page {
    private TextView playStatus;
    private Ui.Status stAct, stMouse, stKeys;
    private Button startBtn, pauseBtn;

    PageGame(MainActivity a) {
        super(a);
    }

    @Override
    View build() {
        LinearLayout col = ui.column();
        TextView sub = ui.dim(T.s("Play mobile games with a mouse and keyboard, like on a PC."));
        sub.setPadding(0, 0, 0, ui.dp(12));
        col.addView(sub);
        col.addView(statusPanel());
        col.addView(playPanel());
        col.addView(gamesPanel());
        col.addView(toolsPanel());
        return col;
    }

    // ---------------------------------------------------------------- status

    private View statusPanel() {
        LinearLayout p = ui.panel(T.s("Status"));
        LinearLayout r0 = ui.row();
        stAct = ui.status(0, "");
        r0.addView(stAct, new LinearLayout.LayoutParams(0, -2, 1));
        p.addView(r0);
        p.addView(ui.gap(4));
        stMouse = ui.status(0, "");
        p.addView(stMouse);
        p.addView(ui.gap(4));
        stKeys = ui.status(0, "");
        p.addView(stKeys);
        if (!Settings.canDrawOverlays(a)) {
            p.addView(ui.gap(6));
            LinearLayout r = ui.row();
            r.addView(ui.status(0, T.s("Display over other apps: not allowed")), new LinearLayout.LayoutParams(0, -2, 1));
            r.addView(ui.button(T.s("Allow"), true, v -> a.askOverlay()));
            p.addView(r);
        }
        p.addView(ui.buttons(
                ui.button(T.s("Change method"), false, v -> a.activation().chooser()),
                ui.button(T.s("Setup steps"), false, v -> a.activation().steps(backend.method()))));
        return p;
    }

    // ---------------------------------------------------------------- play

    private View playPanel() {
        LinearLayout p = ui.panel(T.s("Play"));
        playStatus = ui.text("", 14, s.text);
        playStatus.setPadding(0, 0, 0, ui.dp(6));
        p.addView(playStatus);
        startBtn = ui.button(T.s("Start"), true, v -> a.startOrStop());
        startBtn.setMinHeight(ui.dp(54));
        startBtn.setTextSize(17);
        p.addView(startBtn, new LinearLayout.LayoutParams(-1, -2));
        pauseBtn = ui.button(T.s("Pause"), false, v -> a.startService(new Intent(a, OverlayService.class).setAction(OverlayService.A_PAUSE)));
        p.addView(ui.buttons(pauseBtn, ui.button(T.s("Edit layout (opens in 5 s)"), false, v -> {
            if (!OverlayService.running) {
                a.toast(T.s("Press Start first"));
                return;
            }
            a.startService(new Intent(a, OverlayService.class).setAction(OverlayService.A_EDIT_LATER));
        })));
        p.addView(ui.dim(T.s("In the game, the round K button opens the side menu: profile, keymap, settings, typing, music, task manager.")));
        return p;
    }

    // ---------------------------------------------------------------- games

    private View gamesPanel() {
        LinearLayout p = ui.panel(T.s("Games"));
        final List<String> games = store.games();
        if (games.isEmpty()) p.addView(ui.dim(T.s("Add your games here. PLAY starts the mapping with the game's profile and opens the game.")));
        for (final String pkg : games) p.addView(gameRow(pkg));
        Button add = ui.button("+ " + T.s("Add game"), false, v -> a.pickApp(T.s("Add game"), games, picked -> {
            store.addGame(picked);
            a.rebuild();
        }));
        add.setLayoutParams(ui.lp(-1, -2, 0, 8, 0, 0));
        p.addView(add);
        return p;
    }

    private View gameRow(final String pkg) {
        final boolean there = GameLibrary.installed(a, pkg);
        LinearLayout r = ui.row();
        r.setBackground(s.plain(s.panel2, s.line));
        r.setPadding(ui.dp(10), ui.dp(8), ui.dp(8), ui.dp(8));
        r.setLayoutParams(ui.lp(-1, -2, 0, 4, 0, 4));

        ImageView ic = new ImageView(a);
        Drawable d = GameLibrary.icon(a, pkg);
        if (d != null) ic.setImageDrawable(d);
        r.addView(ic, new LinearLayout.LayoutParams(ui.dp(42), ui.dp(42)));

        LinearLayout mid = ui.column();
        mid.setPadding(ui.dp(10), 0, ui.dp(6), 0);
        TextView name = ui.text(GameLibrary.label(a, pkg), 15, there ? s.text : s.dim);
        name.setTypeface(s.head);
        mid.addView(name);
        String pn = store.gameProfile(pkg);
        TextView prof = ui.text(T.s("Profile") + ": " + (pn.isEmpty() ? T.s("selected one") : pn) + "  \u25BE", 12, s.accent);
        prof.setPadding(0, ui.dp(4), 0, ui.dp(2));
        prof.setOnClickListener(v -> {
            final String[] labels = new String[store.profiles.size() + 1];
            labels[0] = T.s("selected one");
            for (int i = 0; i < store.profiles.size(); i++) labels[i + 1] = store.profiles.get(i).name;
            ui.pick(T.s("Profile"), labels, -1, i -> {
                store.setGameProfile(pkg, i == 0 ? "" : labels[i]);
                a.rebuild();
            });
        });
        mid.addView(prof);
        r.addView(mid, new LinearLayout.LayoutParams(0, -2, 1));

        Button play = ui.button(T.s("Play"), true, v -> a.launchGame(pkg));
        play.setEnabled(there);
        r.addView(play);
        Button del = ui.button("\u2715", false, v -> {
            store.removeGame(pkg);
            a.rebuild();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(ui.dp(6), 0, 0, 0);
        r.addView(del, lp);
        return r;
    }

    // ---------------------------------------------------------------- tools

    private View toolsPanel() {
        LinearLayout p = ui.panel(T.s("Tools"));
        p.addView(ui.buttons(
                ui.button(T.s("Test touch"), false, v -> touchTest()),
                ui.button(T.s("Diagnostics"), false, v -> diagnostics())));
        return p;
    }

    private void touchTest() {
        if (!backend.connected()) {
            a.toast(T.s("The server is not running."));
            return;
        }
        LinearLayout b = ui.column();
        b.addView(ui.dim(T.s("Press the button. The counter must go up by one although you do not touch the pad.")));
        b.addView(ui.gap(8));
        final int[] n = {0};
        final TextView count = ui.text("0", 28, s.accent);
        count.setTypeface(s.head);
        count.setGravity(Gravity.CENTER);
        final FrameLayout pad = new FrameLayout(a) {
            @Override
            public boolean onTouchEvent(MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    n[0]++;
                    count.setText(String.valueOf(n[0]));
                }
                return true;
            }
        };
        pad.setBackground(s.plain(s.bg, s.accent));
        pad.addView(count, new FrameLayout.LayoutParams(-1, -1));
        b.addView(pad, new LinearLayout.LayoutParams(-1, ui.dp(150)));
        b.addView(ui.buttons(ui.button(T.s("Send test tap"), true, v -> {
            int[] loc = new int[2];
            pad.getLocationOnScreen(loc);
            backend.testTap(loc[0] + pad.getWidth() / 2f, loc[1] + pad.getHeight() / 2f);
        })));
        ui.dialog(T.s("Test touch"), b).show();
    }

    private void diagnostics() {
        final StringBuilder head = new StringBuilder();
        head.append("Kyto Mouse Pro ").append(a.version()).append('\n');
        head.append("Android ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append("), ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n');
        head.append("method: ").append(backend.method()).append(", connected: ").append(backend.connected()).append('\n');
        head.append("shizuku state: ").append(backend.shizukuState()).append('\n');
        head.append("mice: ").append(backend.mice).append(", keyboards: ").append(backend.keyboards).append('\n');
        AndroidInput ai = AndroidInput.scan();
        head.append("Android sees: mice ").append(ai.mice).append(", keyboards ").append(ai.keyboards).append('\n');
        head.append("last message: ").append(backend.lastLog).append("\n\n");
        Thread t = new Thread(() -> {
            final String st = backend.status();
            a.runOnUiThread(() -> {
                final String all = head + st;
                LinearLayout b = ui.column();
                TextView tv = ui.text(all, 12, s.text);
                tv.setTypeface(s.mono);
                tv.setTextIsSelectable(true);
                b.addView(tv);
                b.addView(ui.buttons(ui.button(T.s("Copy"), false, v -> {
                    ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("kyto-diagnostics", all));
                    a.toast(T.s("Copied"));
                })));
                ui.dialog(T.s("Diagnostics"), b).show();
            });
        });
        t.setDaemon(true);
        t.start();
    }

    // ---------------------------------------------------------------- live

    @Override
    void refresh() {
        if (stAct == null || startBtn == null) return;
        boolean c = backend.connected();
        Backend.Info inf = backend.busy() ? new Backend.Info(1, T.s("Connecting ...")) : backend.info(backend.method());
        String extra = inf.level < 2 && backend.lastLog != null && !backend.lastLog.isEmpty() ? "\n" + backend.lastLog : "";
        stAct.set(inf.level, Activation.label(backend.method()) + ": " + inf.text + extra);
        if (!c) {
            stMouse.set(0, T.s("Mouse: connect the server first"));
            stKeys.set(0, T.s("Keyboard: connect the server first"));
        } else {
            AndroidInput ai = AndroidInput.scan();
            if (backend.mice > 0) {
                stMouse.set(2, T.s("Mouse: connected") + (ai.mice.isEmpty() ? "" : " (" + AndroidInput.first(ai.mice) + ")"));
            } else if (!ai.mice.isEmpty()) {
                String why = backend.deviceNote();
                stMouse.set(1, T.s("Mouse: Android sees it, but the server cannot read it yet") + " (" + AndroidInput.first(ai.mice) + ")." + (why.isEmpty() ? " " + T.s("Open Diagnostics in Tools.") : "\n" + why));
            } else {
                stMouse.set(1, T.s("Mouse: not found. Plug it in with an OTG adapter."));
            }
            if (backend.keyboards > 0) {
                stKeys.set(2, T.s("Keyboard: connected") + (ai.keyboards.isEmpty() ? "" : " (" + AndroidInput.first(ai.keyboards) + ")"));
            } else if (!ai.keyboards.isEmpty()) {
                stKeys.set(1, T.s("Keyboard: Android sees it, but the server cannot read it yet") + " (" + AndroidInput.first(ai.keyboards) + ")." + (ai.mice.isEmpty() || backend.mice > 0 ? (backend.deviceNote().isEmpty() ? " " + T.s("Open Diagnostics in Tools.") : "\n" + backend.deviceNote()) : ""));
            } else {
                stKeys.set(1, T.s("Keyboard: not found. Plug it in with an OTG adapter."));
            }
        }

        boolean run = OverlayService.running;
        startBtn.setText((run ? T.s("Stop") : T.s("Start")).toUpperCase(Locale.ROOT));
        ui.restyle(startBtn, !run);
        boolean paused = backend.mode == Engine.PAUSED;
        pauseBtn.setText((paused ? T.s("Resume") : T.s("Pause")).toUpperCase(Locale.ROOT));
        pauseBtn.setEnabled(run && c);
        String stt;
        if (!run) stt = T.s("Status: off");
        else if (backend.mode == Engine.GAME) stt = T.s("Status: mapping (game mode)");
        else if (backend.mode == Engine.LOBBY) stt = T.s("Status: lobby (pointer)");
        else if (backend.mode == Engine.CURSOR) stt = T.s("Status: pointer mode");
        else if (backend.mode == Engine.TYPING) stt = T.s("Status: typing with the keyboard");
        else if (paused) stt = T.s("Status: paused");
        else stt = T.s("Connecting ...");
        playStatus.setText(stt + "   \u00B7   " + store.cur().name);
    }
}
