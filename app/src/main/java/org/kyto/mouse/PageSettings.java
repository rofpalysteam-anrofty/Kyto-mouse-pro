// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.kyto.mouse.core.Profile;

import java.util.List;

/** Settings tab: activation method, permissions, basic settings, keymap indicator, pointer, task manager, theme, help. */
final class PageSettings extends Page {
    private static final String[] STYLES = {"arrow", "dot", "cross", "ring", "custom"};
    private static final int[] POLL = {125, 250, 500, 0};

    private Ui.Status actStatus;

    PageSettings(MainActivity a) {
        super(a);
    }

    @Override
    View build() {
        LinearLayout col = ui.column();
        col.addView(activationPanel());
        col.addView(permissionPanel());
        col.addView(basicPanel());
        col.addView(indicatorPanel());
        col.addView(pointerPanel());
        col.addView(optionsPanel());
        col.addView(tasksPanel());
        col.addView(themePanel());
        col.addView(helpPanel());
        TextView foot = ui.dim("Kyto Mouse Pro " + a.version() + "  \u00B7  BSL-1.0\n" + T.s("An independent app. Not affiliated with any other mouse-mapping app."));
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, ui.dp(6), 0, 0);
        col.addView(foot);
        return col;
    }

    // ---------------------------------------------------------------- activation and permissions

    private View activationPanel() {
        LinearLayout p = ui.panel(T.s("Activation"));
        p.addView(ui.dim(T.s("Activation method")));
        TextView name = ui.text(Activation.label(backend.method()), 18, s.text);
        name.setTypeface(s.head);
        name.setPadding(0, ui.dp(2), 0, ui.dp(4));
        p.addView(name);
        actStatus = ui.status(0, "");
        p.addView(actStatus);
        p.addView(ui.buttons(
                ui.button(T.s("Change method"), true, v -> a.activation().chooser()),
                ui.button(T.s("Setup steps"), false, v -> a.activation().steps(backend.method()))));
        return p;
    }

    private View permissionPanel() {
        LinearLayout p = ui.panel(T.s("Permissions"));
        boolean ov = Settings.canDrawOverlays(a);
        LinearLayout r1 = ui.row();
        r1.addView(ui.status(ov ? 2 : 0, ov ? T.s("Display over other apps: allowed") : T.s("Display over other apps: not allowed")), new LinearLayout.LayoutParams(0, -2, 1));
        if (!ov) r1.addView(ui.button(T.s("Allow"), true, v -> a.askOverlay()));
        p.addView(r1);
        if (Build.VERSION.SDK_INT >= 33) {
            boolean nt = a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
            p.addView(ui.gap(6));
            LinearLayout r2 = ui.row();
            r2.addView(ui.status(nt ? 2 : 1, nt ? T.s("Notifications: allowed") : T.s("Notifications: not allowed")), new LinearLayout.LayoutParams(0, -2, 1));
            if (!nt) r2.addView(ui.button(T.s("Allow"), false, v -> a.askNotifications()));
            p.addView(r2);
        }
        return p;
    }

    // ---------------------------------------------------------------- basic settings

    private View basicPanel() {
        final Profile.Settings st = store.cur().settings;
        LinearLayout p = ui.panel(T.s("Basic settings"));
        p.addView(ui.toggle(T.s("Show touch points"), st.showTouches, (b, on) -> {
            st.showTouches = on;
            if (OverlayService.running) backend.showTouches(on);
            a.saveSoon();
        }));
        p.addView(ui.slider(T.s("Look sensitivity X"), 0.1, 5, st.sensX, 2, v -> {
            st.sensX = v;
            a.saveSoon();
        }));
        p.addView(ui.slider(T.s("Look sensitivity Y"), 0.1, 5, st.sensY, 2, v -> {
            st.sensY = v;
            a.saveSoon();
        }));
        p.addView(ui.dim(T.s("Highest mouse polling rate (Hz)")));
        int sel = 3;
        for (int i = 0; i < POLL.length; i++) if (POLL[i] == st.pollHz) sel = i;
        p.addView(ui.chips(new String[]{"125", "250", "500", T.s("No limit")}, sel, i -> {
            st.pollHz = POLL[i];
            a.saveSoon();
        }));
        p.addView(ui.slider(T.s("Lift the look finger after (ms)"), 50, 600, st.lookIdleMs, 0, v -> {
            st.lookIdleMs = (int) v;
            a.saveSoon();
        }));
        p.addView(ui.slider(T.s("Pointer speed"), 0.3, 5, st.cursorSpeed, 2, v -> {
            st.cursorSpeed = v;
            a.saveSoon();
        }));
        p.addView(ui.slider(T.s("Tap length (ms)"), 20, 200, st.tapMs, 0, v -> {
            st.tapMs = (int) v;
            a.saveSoon();
        }));
        return p;
    }

    // ---------------------------------------------------------------- the labels over the game

    private View indicatorPanel() {
        final Profile.Settings st = store.cur().settings;
        LinearLayout p = ui.panel(T.s("Keymap settings"));
        p.addView(ui.toggle(T.s("Show keymap indicator"), st.hints, (b, on) -> {
            st.hints = on;
            a.saveSoon();
        }));
        p.addView(ui.toggle(T.s("Keep the indicators during the match (otherwise they fade away)"), st.hintsInMatch, (b, on) -> {
            st.hintsInMatch = on;
            a.saveSoon();
        }));
        p.addView(ui.dim(T.s("Indicator colour")));
        final PreviewView pv = new PreviewView(a, st, s.bg);
        p.addView(ui.swatches(Draw.SWATCHES, st.hintColor, i -> {
            st.hintColor = Draw.SWATCHES[i];
            pv.invalidate();
            a.saveSoon();
        }));
        p.addView(ui.slider(T.s("Indicator clearness"), 30, 255, st.hintAlpha, 0, v -> {
            st.hintAlpha = (int) v;
            pv.invalidate();
            a.saveSoon();
        }));
        p.addView(ui.dim(T.s("Preview")));
        p.addView(pv, new LinearLayout.LayoutParams(-1, -2));
        return p;
    }

    // ---------------------------------------------------------------- pointer

    private View pointerPanel() {
        final Profile.Settings st = store.cur().settings;
        LinearLayout p = ui.panel(T.s("Pointer"));
        p.addView(ui.dim(T.s("Pointer style")));
        int sel = Math.max(0, indexOf(STYLES, st.cursorStyle));
        p.addView(ui.chips(new String[]{"1", "2", "3", "4", T.s("Picture")}, sel, i -> {
            if (STYLES[i].equals("custom") && Draw.customPointer(a) == null) {
                a.toast(T.s("Choose a picture first: Settings > Pointer"));
                pickImage();
                return;
            }
            st.cursorStyle = STYLES[i];
            a.saveSoon();
        }));
        p.addView(ui.buttons(ui.button(T.s("Choose a picture for the pointer"), false, v -> pickImage())));
        p.addView(ui.dim(T.s("Pointer colour")));
        p.addView(ui.swatches(Draw.SWATCHES, st.cursorColor, i -> {
            st.cursorColor = Draw.SWATCHES[i];
            a.saveSoon();
        }));
        p.addView(ui.toggle(T.s("Pointer size follows the screen"), st.cursorAuto, (b, on) -> {
            st.cursorAuto = on;
            a.saveSoon();
        }));
        p.addView(ui.slider(T.s("Size"), 12, 70, st.cursorSize, 0, v -> {
            st.cursorSize = (int) v;
            a.saveSoon();
        }));
        p.addView(ui.slider(T.s("Opacity"), 60, 255, st.cursorAlpha, 0, v -> {
            st.cursorAlpha = (int) v;
            a.saveSoon();
        }));
        return p;
    }

    @SuppressWarnings("deprecation")
    private void pickImage() {
        try {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
            a.startActivityForResult(i, MainActivity.REQ_IMAGE);
        } catch (Throwable t) {
            a.toast(String.valueOf(t.getMessage()));
        }
    }

    private View optionsPanel() {
        final Profile.Settings st = store.cur().settings;
        LinearLayout p = ui.panel(T.s("Options"));
        p.addView(ui.toggle(T.s("Turn the screen to landscape while mapping (like a game booster)"), st.autoLandscape, (b, on) -> {
            st.autoLandscape = on;
            a.saveSoon();
        }));
        p.addView(ui.toggle(T.s("Take the mouse away from Android while mapping"), st.grabMouse, (b, on) -> {
            st.grabMouse = on;
            a.saveSoon();
        }));
        p.addView(ui.toggle(T.s("Take the keyboard away from Android while mapping"), st.grabKeyboard, (b, on) -> {
            st.grabKeyboard = on;
            a.saveSoon();
        }));
        return p;
    }

    // ---------------------------------------------------------------- task manager

    private View tasksPanel() {
        LinearLayout p = ui.panel(T.s("Task manager"));
        List<String> games = store.games();
        if (games.isEmpty()) p.addView(ui.dim(T.s("Add your games in the app first (Game tab).")));
        for (final String pkg : games) {
            LinearLayout r = ui.row();
            r.setPadding(0, ui.dp(3), 0, ui.dp(3));
            r.addView(ui.text(GameLibrary.label(a, pkg), 14, s.text), new LinearLayout.LayoutParams(0, -2, 1));
            r.addView(ui.button(T.s("Stop"), false, v -> {
                if (!backend.connected()) {
                    a.toast(T.s("The server is not running."));
                    return;
                }
                backend.forceStop(pkg);
                a.toast(T.s("Stopped") + ": " + GameLibrary.label(a, pkg));
            }));
            p.addView(r);
        }
        if (!games.isEmpty()) p.addView(ui.dim(T.s("Stop asks Android to close the game completely (like Force stop in the app settings).")));
        return p;
    }

    // ---------------------------------------------------------------- theme and help

    private View themePanel() {
        LinearLayout p = ui.panel(T.s("Theme"));
        boolean blue = store.theme().equals("blue");
        p.addView(ui.buttons(
                ui.button(T.s("Black / Red"), !blue, v -> setTheme("red")),
                ui.button(T.s("Black / Blue"), blue, v -> setTheme("blue"))));
        p.addView(ui.buttons(
                ui.button(T.s("Language") + ": " + T.langName(T.lang()), false, v -> Pick.language(a, () -> a.recreate()))));
        return p;
    }

    private void setTheme(String t) {
        if (store.theme().equals(t)) return;
        store.setTheme(t);
        a.rebuild();
    }

    private View helpPanel() {
        LinearLayout p = ui.panel(T.s("Help"));
        p.addView(ui.dim(T.help()));
        return p;
    }

    // ---------------------------------------------------------------- live

    @Override
    void refresh() {
        if (actStatus == null) return;
        Backend.Info inf = backend.busy() ? new Backend.Info(1, T.s("Connecting ...")) : backend.info(backend.method());
        String extra = inf.level < 2 && backend.lastLog != null && !backend.lastLog.isEmpty() ? "\n" + backend.lastLog : "";
        actStatus.set(inf.level, inf.text + extra);
    }
}
