// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.kyto.mouse.core.AndroidKeys;
import org.kyto.mouse.core.Profile;

import java.util.ArrayList;
import java.util.Locale;

/**
 * Music tab: control the song that is playing (Rofpalys or any player with a media notification) from the app and, in the game,
 * from keys of the keyboard (they become "action" components in the profile).
 */
final class PageMusic extends Page {
    /** The keys of the "usual keys" button: key, action. */
    private static final String[][] USUAL = {{"F7", "prev"}, {"F8", "play_pause"}, {"F9", "next"}, {"F10", "vol_down"}, {"F11", "vol_up"}, {"F12", "mute"}};

    PageMusic(MainActivity a) {
        super(a);
    }

    @Override
    View build() {
        LinearLayout col = ui.column();
        col.addView(controlPanel());
        col.addView(playerPanel());
        col.addView(keysPanel());
        return col;
    }

    private void act(String action) {
        if (!Music.press(a, backend, action)) a.toast(T.s("The server is not running."));
    }

    private View controlPanel() {
        LinearLayout p = ui.panel(T.s("Music"));
        p.addView(ui.dim(T.s("Controls the song that is playing now. It works with Rofpalys and with any player that shows a media notification.")));
        p.addView(ui.buttons(
                ui.button(T.s("Previous song"), false, v -> act("prev")),
                ui.button(T.s("Play / pause"), true, v -> act("play_pause")),
                ui.button(T.s("Next song"), false, v -> act("next"))));
        p.addView(ui.buttons(
                ui.button(T.s("Volume -"), false, v -> act("vol_down")),
                ui.button(T.s("Mute"), false, v -> act("mute")),
                ui.button(T.s("Volume +"), false, v -> act("vol_up"))));
        p.addView(ui.buttons(ui.button(T.s("Stop music"), false, v -> act("stop_music"))));
        return p;
    }

    private View playerPanel() {
        LinearLayout p = ui.panel(T.s("Music app"));
        String pkg = Music.player(a);
        if (pkg.isEmpty()) {
            p.addView(ui.dim(T.s("Rofpalys is not installed and no other music app is chosen.")));
        } else {
            TextView t = ui.text(GameLibrary.label(a, pkg), 17, s.text);
            t.setTypeface(s.head);
            t.setPadding(0, 0, 0, ui.dp(4));
            p.addView(t);
        }
        Button open = ui.button(T.s("Open music app"), true, v -> {
            if (!Music.openPlayer(a)) a.toast(T.s("No music app chosen. Choose one in the app: Music tab."));
        });
        open.setEnabled(!pkg.isEmpty());
        p.addView(open, new LinearLayout.LayoutParams(-1, -2));
        p.addView(ui.buttons(
                ui.button(T.s("Choose music app"), false, v -> a.pickApp(T.s("Choose music app"), null, picked -> {
                    store.setMusicPkg(picked);
                    a.rebuild();
                })),
                ui.button(T.s("Get Rofpalys"), false, v -> {
                    try {
                        a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Music.ROFPALYS_RELEASES)));
                    } catch (Throwable t) {
                        a.toast(String.valueOf(t.getMessage()));
                    }
                })));
        p.addView(ui.dim(T.s("Rofpalys is the music player of the same developer. Its notification (5.19 and newer) answers these buttons, also with the screen off.")));
        return p;
    }

    // ---------------------------------------------------------------- keys for music in the game

    private View keysPanel() {
        LinearLayout p = ui.panel(T.s("Music keys in the game"));
        final Profile cur = store.cur();
        boolean any = false;
        for (final Profile.Item it : new ArrayList<Profile.Item>(cur.items)) {
            if (!it.type.equals("act")) continue;
            any = true;
            LinearLayout r = ui.row();
            r.setPadding(0, ui.dp(3), 0, ui.dp(3));
            r.addView(ui.text(it.key + "  \u2192  " + Music.label(it.action), 14, s.text), new LinearLayout.LayoutParams(0, -2, 1));
            Button del = ui.button("\u2715", false, v -> {
                cur.items.remove(it);
                store.save();
                backend.setProfile(cur);
                a.rebuild();
            });
            r.addView(del);
            p.addView(r);
        }
        if (!any) p.addView(ui.dim(T.s("No keys yet. A key can play / pause, change the song or the volume while you play.")));
        p.addView(ui.button(T.s("Add a key"), false, v -> ui.pick(T.s("Action"), Music.actionLabels(), -1, i -> {
            final String action = AndroidKeys.ACTIONS[i];
            a.pickKey(T.s("Key"), n -> addAct(n, action));
        })), ui.lp(-1, -2, 0, 8, 0, 0));
        p.addView(ui.button(T.s("Add the usual keys (F7 - F12)"), false, v -> {
            int added = 0;
            for (String[] u : USUAL) if (tryAdd(u[0], u[1])) added++;
            store.save();
            backend.setProfile(cur);
            a.toast(T.s("Added") + ": " + added);
            a.rebuild();
        }), ui.lp(-1, -2, 0, 6, 0, 0));
        p.addView(ui.dim(T.s("F7 previous, F8 play / pause, F9 next, F10 volume -, F11 volume +, F12 mute.")));
        return p;
    }

    private void addAct(String key, String action) {
        if (tryAdd(key, action)) {
            store.save();
            backend.setProfile(store.cur());
            a.rebuild();
        } else {
            a.toast(T.s("That key is already used in this profile"));
        }
    }

    /** False when something in the profile already uses the key. */
    private boolean tryAdd(String key, String action) {
        Profile cur = store.cur();
        for (Profile.Item it : cur.items) if (key.equals(it.key)) return false;
        Profile.Item n = new Profile.Item();
        n.type = "act";
        n.key = key;
        n.action = action;
        cur.items.add(n);
        return true;
    }
}
