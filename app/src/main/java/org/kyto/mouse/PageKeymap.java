// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.kyto.mouse.core.Macro;
import org.kyto.mouse.core.Profile;

import java.util.ArrayList;
import java.util.Locale;

/** Keymap tab: profiles, what the current profile contains, the special keys (pause, pointer, typing) and the macros. */
final class PageKeymap extends Page {
    private static final String[] TRIGGERS = {"press", "hold", "loop", "toggle", "release", "both"};

    PageKeymap(MainActivity a) {
        super(a);
    }

    @Override
    View build() {
        LinearLayout col = ui.column();
        col.addView(profilePanel());
        col.addView(componentsPanel());
        col.addView(keysPanel());
        col.addView(macroPanel());
        return col;
    }

    // ---------------------------------------------------------------- profiles

    private View profilePanel() {
        LinearLayout p = ui.panel(T.s("Profile"));
        final Profile cur = store.cur();
        p.addView(ui.button(cur.name + "  \u25BE", false, v -> {
            String[] names = new String[store.profiles.size()];
            for (int i = 0; i < names.length; i++) names[i] = store.profiles.get(i).name;
            ui.pick(T.s("Profile"), names, store.current, idx -> {
                store.current = idx;
                store.save();
                backend.setProfile(store.cur());
                a.rebuild();
            });
        }), new LinearLayout.LayoutParams(-1, -2));
        p.addView(ui.buttons(
                ui.button(T.s("New"), false, v -> ui.ask(T.s("Name"), "", false, t -> {
                    Profile n = Profile.defaultProfile();
                    n.name = store.uniqueName(t.trim().isEmpty() ? "Profile" : t.trim());
                    addProfile(n);
                })),
                ui.button(T.s("Duplicate"), false, v -> {
                    Profile n = Profile.fromJson(cur.toJson());
                    n.name = store.uniqueName(cur.name);
                    addProfile(n);
                }),
                ui.button(T.s("Rename"), false, v -> ui.ask(T.s("Name"), cur.name, false, t -> {
                    String nn = t.trim();
                    if (!nn.isEmpty() && !nn.equals(cur.name)) {
                        cur.name = store.uniqueName(nn);
                        store.save();
                        a.rebuild();
                    }
                }))));
        p.addView(ui.buttons(
                ui.button(T.s("Delete"), false, v -> {
                    if (store.profiles.size() < 2) {
                        a.toast(T.s("Keep at least one profile"));
                        return;
                    }
                    store.profiles.remove(store.current);
                    store.current = Math.max(0, store.current - 1);
                    store.save();
                    backend.setProfile(store.cur());
                    a.rebuild();
                }),
                ui.button(T.s("Export"), false, v -> {
                    ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("kyto-profile", cur.toJson()));
                    a.toast(T.s("Profile copied to the clipboard"));
                }),
                ui.button(T.s("Import"), false, v -> ui.ask(T.s("Paste a profile here"), "", true, t -> {
                    try {
                        Profile n = Profile.fromJson(t);
                        n.name = store.uniqueName(n.name);
                        addProfile(n);
                    } catch (RuntimeException e) {
                        a.toast(T.s("That is not a profile"));
                    }
                }))));
        return p;
    }

    private void addProfile(Profile n) {
        store.profiles.add(n);
        store.current = store.profiles.size() - 1;
        store.save();
        backend.setProfile(n);
        a.rebuild();
    }

    // ---------------------------------------------------------------- what the profile contains

    private static String typeName(String type) {
        switch (type) {
            case "tap": return T.s("Tap");
            case "swipe": return T.s("Swipe");
            case "wheel": return T.s("Mouse wheel");
            case "stick": return T.s("Joystick");
            case "look": return T.s("FPS view");
            case "freelook": return T.s("Free look");
            case "aim": return T.s("Skill aim");
            case "turbo": return T.s("Auto tap");
            case "act": return T.s("Action");
            case "recoil": return T.s("Recoil control");
            case "macro": return T.s("Macro");
            default: return type;
        }
    }

    private View componentsPanel() {
        LinearLayout p = ui.panel(T.s("Components"));
        final Profile cur = store.cur();
        if (cur.items.isEmpty()) p.addView(ui.dim(T.s("Nothing here yet. Press + Add component.")));
        for (final Profile.Item it : new ArrayList<Profile.Item>(cur.items)) {
            LinearLayout r = ui.row();
            r.setPadding(0, ui.dp(3), 0, ui.dp(3));
            TextView t = ui.text(typeName(it.type) + "   " + it.label(), 14, s.text);
            r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            Button del = ui.button("\u2715", false, v -> {
                cur.items.remove(it);
                store.save();
                backend.setProfile(cur);
                a.rebuild();
            });
            r.addView(del);
            p.addView(r);
        }
        p.addView(ui.button(T.s("Edit layout (opens in 5 s)"), true, v -> {
            if (!OverlayService.running) {
                a.toast(T.s("Press Start first"));
                return;
            }
            a.startService(new Intent(a, OverlayService.class).setAction(OverlayService.A_EDIT_LATER));
        }), ui.lp(-1, -2, 0, 8, 0, 0));
        p.addView(ui.dim(T.s("Components: tap, swipe, mouse wheel, joystick, FPS view, free look, skill aim, auto tap, action (music, Home, Back), recoil control, macro.")));
        return p;
    }

    // ---------------------------------------------------------------- special keys

    private View keysPanel() {
        final Profile.Settings st = store.cur().settings;
        LinearLayout p = ui.panel(T.s("Keys"));
        p.addView(ui.button(T.s("Pause key") + ": " + st.pauseKey, false, v -> a.pickKey(T.s("Pause key"), n -> {
            st.pauseKey = n;
            a.saveSoon();
            a.rebuild();
        })), new LinearLayout.LayoutParams(-1, -2));
        p.addView(ui.gap(6));
        p.addView(ui.button(T.s("Pointer key") + ": " + st.cursorKey, false, v -> a.pickKey(T.s("Pointer key"), n -> {
            st.cursorKey = n;
            a.saveSoon();
            a.rebuild();
        })), new LinearLayout.LayoutParams(-1, -2));
        p.addView(ui.gap(6));
        p.addView(ui.button(T.s("Pointer key works as") + ": " + T.s(st.cursorMode), false, v -> {
            st.cursorMode = st.cursorMode.equals("hold") ? "toggle" : "hold";
            a.saveSoon();
            a.rebuild();
        }), new LinearLayout.LayoutParams(-1, -2));
        p.addView(ui.gap(6));
        p.addView(ui.toggle(T.s("Lobby first: pointer in the lobby, camera in the match"), st.autoLobby, (b, on) -> {
            st.autoLobby = on;
            a.saveSoon();
        }));
        p.addView(ui.button(T.s("Lobby / match key") + ": " + (st.modeKey.isEmpty() ? "-" : st.modeKey), false, v -> a.pickKey(T.s("Lobby / match key"), n -> {
            st.modeKey = n;
            a.saveSoon();
            a.rebuild();
        })), new LinearLayout.LayoutParams(-1, -2));
        p.addView(ui.dim(T.s("In the lobby the mouse moves a pointer and clicks. Walking (W A S D) or this key starts the match: the pointer goes away and the mouse turns the camera like a finger on the screen. The ball menu switches too.")));
        p.addView(ui.gap(6));
        p.addView(ui.button(T.s("Type with keyboard key") + ": " + (st.typeKey.isEmpty() ? "-" : st.typeKey), false, v -> a.pickKey(T.s("Type with keyboard key"), n -> {
            st.typeKey = n;
            a.saveSoon();
            a.rebuild();
        })), new LinearLayout.LayoutParams(-1, -2));
        Button clear = ui.button(T.s("No typing key"), false, v -> {
            st.typeKey = "";
            a.saveSoon();
            a.rebuild();
        });
        clear.setLayoutParams(ui.lp(-1, -2, 0, 6, 0, 0));
        p.addView(clear);
        p.addView(ui.dim(T.s("Typing: the keyboard types into the game (chat). ESC leaves it. You can also start it from the side menu.")));
        return p;
    }

    // ---------------------------------------------------------------- macros

    private View macroPanel() {
        LinearLayout p = ui.panel(T.s("Macros"));
        final Profile cur = store.cur();
        for (final Profile.Item it : new ArrayList<Profile.Item>(cur.items)) {
            if (!it.type.equals("macro")) continue;
            LinearLayout r = ui.row();
            r.setPadding(0, ui.dp(3), 0, ui.dp(3));
            TextView t = ui.text(it.key + "  \u00B7  " + T.s(it.trigger), 14, s.text);
            r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            r.addView(ui.button(T.s("Edit"), false, v -> macroDialog(it, false)));
            Button del = ui.button("\u2715", false, v -> {
                cur.items.remove(it);
                store.save();
                backend.setProfile(cur);
                a.rebuild();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(ui.dp(6), 0, 0, 0);
            r.addView(del, lp);
            p.addView(r);
        }
        p.addView(ui.button(T.s("Add macro"), false, v -> {
            Profile.Item n = new Profile.Item();
            n.type = "macro";
            n.key = "";
            n.trigger = "press";
            n.script = "tap 0.5 0.5\nwait 100\ntap 0.5 0.5";
            macroDialog(n, true);
        }), new LinearLayout.LayoutParams(-1, -2));
        return p;
    }

    private void macroDialog(final Profile.Item it, final boolean isNew) {
        final String[] key = {it.key};
        final String[] stop = {it.stopKey};
        final String[] trig = {it.trigger};
        LinearLayout b = ui.column();
        final Button kb = ui.button(T.s("Key") + ": " + (key[0].isEmpty() ? "?" : key[0]), false, null);
        kb.setOnClickListener(v -> a.pickKey(T.s("Key"), n -> {
            key[0] = n;
            kb.setText((T.s("Key") + ": " + n).toUpperCase(Locale.ROOT));
        }));
        b.addView(kb, new LinearLayout.LayoutParams(-1, -2));
        b.addView(ui.gap(6));
        final String[] labels = new String[TRIGGERS.length];
        for (int i = 0; i < labels.length; i++) labels[i] = T.s(TRIGGERS[i]);
        final Button tb = ui.button(T.s("Runs") + ": " + T.s(trig[0]), false, null);
        tb.setOnClickListener(v -> ui.pick(T.s("Runs"), labels, indexOf(TRIGGERS, trig[0]), i -> {
            trig[0] = TRIGGERS[i];
            tb.setText((T.s("Runs") + ": " + T.s(trig[0])).toUpperCase(Locale.ROOT));
        }));
        b.addView(tb, new LinearLayout.LayoutParams(-1, -2));
        b.addView(ui.dim(T.s("press: once. hold: while held. loop: again and again while held. toggle: on / off. release: when you let go. both: on press and on release.")));
        b.addView(ui.gap(6));
        final Button sb = ui.button(T.s("Stop key") + ": " + (stop[0].isEmpty() ? "-" : stop[0]), false, null);
        sb.setOnClickListener(v -> a.pickKey(T.s("Stop key"), n -> {
            stop[0] = n;
            sb.setText((T.s("Stop key") + ": " + n).toUpperCase(Locale.ROOT));
        }));
        b.addView(sb, new LinearLayout.LayoutParams(-1, -2));
        b.addView(ui.gap(8));
        b.addView(ui.dim(T.s("Script") + ":  tap x y [ms]  \u00B7  swipe x1 y1 x2 y2 [ms]  \u00B7  down x y  \u00B7  up x y  \u00B7  wait ms   (x, y = 0 .. 1)"));
        final EditText e = new EditText(a);
        e.setText(it.script);
        e.setTextColor(s.text);
        e.setTypeface(s.mono);
        e.setTextSize(13);
        e.setMinLines(5);
        e.setGravity(Gravity.TOP);
        e.setBackground(s.plain(s.bg, s.line));
        e.setPadding(ui.dp(10), ui.dp(8), ui.dp(10), ui.dp(8));
        e.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        b.addView(e, new LinearLayout.LayoutParams(-1, -2));
        final Dialog[] d = new Dialog[1];
        b.addView(ui.buttons(
                ui.button(T.s("Cancel"), false, v -> d[0].dismiss()),
                ui.button(T.s("OK"), true, v -> {
                    if (key[0].isEmpty()) {
                        a.toast(T.s("Press a key or a mouse button"));
                        return;
                    }
                    Macro m = Macro.parse(e.getText().toString(), store.cur().settings.tapMs);
                    if (!m.errors.isEmpty()) {
                        StringBuilder sbd = new StringBuilder();
                        for (String er : m.errors) sbd.append(er).append('\n');
                        ui.message(T.s("Script"), sbd.toString().trim(), true);
                        return;
                    }
                    it.key = key[0];
                    it.stopKey = stop[0];
                    it.trigger = trig[0];
                    it.script = e.getText().toString();
                    if (isNew) store.cur().items.add(it);
                    store.save();
                    backend.setProfile(store.cur());
                    d[0].dismiss();
                    a.rebuild();
                })));
        d[0] = ui.dialog(T.s("Macros"), b);
        d[0].show();
    }
}
