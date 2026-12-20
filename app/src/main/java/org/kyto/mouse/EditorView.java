// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.kyto.mouse.core.AndroidKeys;
import org.kyto.mouse.core.KeyCodes;
import org.kyto.mouse.core.Profile;

import java.util.Locale;

/**
 * The layout editor that opens over the game: add components (tap, swipe, wheel, joystick, FPS view, free look, skill aim, auto tap,
 * action, recoil, macro), drag them where they belong in the game, press a key to give one its key, tune the selected one in the bar below.
 */
final class EditorView extends FrameLayout {
    interface Done {
        void done(boolean saved);

        /** While a key is being learned the window must be able to take the keyboard (Android then hands us the keys too). */
        default void focusable(boolean on) {
        }
    }

    private interface KeyCb {
        void key(String name);
    }

    /** type, title, what it does (the texts are looked up in T) */
    private static final String[][] COMPONENTS = {
            {"keyboard", "Keyboard key", "Tap here, then press a key on your keyboard (for example N): it is used right away"},
            {"mouse", "Mouse button", "Only the left or the right mouse button"},
            {"tap", "Tap", "A key touches a spot on the screen"},
            {"swipe", "Swipe", "A key slides a finger from one spot to another"},
            {"wheel", "Mouse wheel", "The wheel scrolls at a spot (zoom, lists)"},
            {"stick", "Joystick", "Four keys move your character"},
            {"look", "FPS view", "The mouse turns the camera"},
            {"freelook", "Free look", "Hold a key to look around with a second finger"},
            {"aim", "Skill aim", "Hold a key, aim with the mouse, let go to cast"},
            {"turbo", "Auto tap", "Taps again and again while you hold the key"},
            {"act", "Action", "A key for music, volume, Home or Back"},
            {"recoil", "Recoil control", "Pulls the camera down while you fire"},
            {"macro", "Macro", "A key runs a series of touches"}};

    private static final String[] TRIGGERS = {"press", "hold", "loop", "toggle", "release", "both"};

    private final Backend backend;
    private final Done done;
    private final Ui ui;
    private final Profile work;
    private final Board board;
    private final TextView banner;
    private final LinearLayout props;
    private final HorizontalScrollView propsScroll;
    private final FrameLayout sheet;
    private final float dp;
    private Profile.Item sel;
    private boolean learning, dirty, exitArmed;

    EditorView(Context c, Backend backend, Done done) {
        super(c);
        this.backend = backend;
        this.done = done;
        this.ui = new Ui(c);
        this.dp = ui.s.dp;
        this.work = Profile.fromJson(Store.get(c).cur().toJson());

        board = new Board(c);
        addView(board, new LayoutParams(-1, -1));

        LinearLayout bar = ui.row();
        bar.setPadding(ui.dp(8), ui.dp(6), ui.dp(8), ui.dp(6));
        bar.addView(tool("+ " + T.s("Add component"), true, this::showAddSheet));
        bar.addView(tool(T.s("Items"), false, this::showItemsSheet));
        bar.addView(tool(T.s("Delete"), false, this::delete));
        bar.addView(tool(T.s("Save"), true, this::save));
        bar.addView(tool(T.s("Exit"), false, this::exit));
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setBackground(ui.s.plain(0xE6000000, ui.s.line));
        hs.addView(bar);
        FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        hp.setMargins(ui.dp(8), ui.dp(24), ui.dp(8), 0);
        addView(hs, hp);

        props = ui.row();
        props.setPadding(ui.dp(8), ui.dp(6), ui.dp(8), ui.dp(6));
        propsScroll = new HorizontalScrollView(c);
        propsScroll.setHorizontalScrollBarEnabled(false);
        propsScroll.setBackground(ui.s.plain(0xE6000000, ui.s.accent));
        propsScroll.addView(props);
        propsScroll.setVisibility(GONE);
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        pp.setMargins(ui.dp(8), 0, ui.dp(8), ui.dp(70));
        addView(propsScroll, pp);

        banner = ui.text("", 14, ui.s.text);
        banner.setGravity(Gravity.CENTER);
        banner.setBackground(ui.s.plain(0xE6000000, ui.s.line));
        banner.setPadding(ui.dp(14), ui.dp(8), ui.dp(14), ui.dp(8));
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        bp.setMargins(ui.dp(8), 0, ui.dp(8), ui.dp(20));
        addView(banner, bp);
        sayDefault();

        sheet = new FrameLayout(c);
        sheet.setBackgroundColor(0xB0000000);
        sheet.setClickable(true);
        sheet.setOnClickListener(v -> hideSheet());
        sheet.setVisibility(GONE);
        addView(sheet, new LayoutParams(-1, -1));
    }

    private View tool(String label, boolean primary, final Runnable r) {
        Button b = ui.button(label, primary, v -> {
            cancelLearn();
            exitArmed = false;
            r.run();
        });
        b.setMinHeight(ui.dp(40));
        b.setMinimumHeight(ui.dp(40));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.setMargins(ui.dp(3), 0, ui.dp(3), 0);
        b.setLayoutParams(p);
        return b;
    }

    private void say(String t) {
        banner.setText(t);
    }

    private void sayDefault() {
        say(T.s("Drag the buttons to where they are in your game. Tap one to select it."));
    }

    private void toast(String t) {
        Toast.makeText(getContext(), t, Toast.LENGTH_SHORT).show();
    }

    /** Called when something changed in the item that is selected. */
    private void bump() {
        dirty = true;
        exitArmed = false;
        buildProps();
        board.invalidate();
    }

    // ---------------------------------------------------------------- learning keys

    private KeyCb learnCb;

    private void cancelLearn() {
        if (!learning) return;
        learning = false;
        learnCb = null;
        backend.learner = null;
        backend.learn(false);
        done.focusable(false);
    }

    /**
     * Waits for one key or mouse button. Two ways in: the server (it reads the USB devices directly) and Android itself (the window takes the
     * keyboard while we wait), so it also works when the server cannot read the devices. Whoever is first wins.
     */
    private void learnKey(String prompt, final KeyCb cb) {
        if (!backend.connected()) {
            toast(T.s("The server is not ready: keys cannot be learned"));
            return;
        }
        learning = true;
        learnCb = cb;
        say(prompt);
        backend.learner = code -> finishLearn(KeyCodes.name(code));
        backend.learn(true);
        done.focusable(true);
        setFocusable(true);
        setFocusableInTouchMode(true);
        requestFocus();
    }

    private void finishLearn(String name) {
        if (!learning) return;
        KeyCb cb = learnCb;
        learnCb = null;
        learning = false;
        backend.learner = null;
        backend.learn(false);
        done.focusable(false);
        dirty = true;
        if (cb != null) cb.key(name);
        board.invalidate();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (!learning) return super.dispatchKeyEvent(e);
        if (e.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            if (e.getAction() == KeyEvent.ACTION_UP) {
                cancelLearn();
                sayDefault();
            }
            return true;
        }
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
            String n = AndroidKeys.linuxName(e.getKeyCode());
            if (n != null) finishLearn(n);
        }
        return true;
    }

    private void learnStick(final Profile.Item it, final int step) {
        String[] prompts = {T.s("Press the key for UP"), T.s("Press the key for LEFT"), T.s("Press the key for DOWN"), T.s("Press the key for RIGHT")};
        if (step >= 4) {
            sayDefault();
            buildProps();
            return;
        }
        learnKey(prompts[step], name -> {
            if (step == 0) it.up = name;
            else if (step == 1) it.left = name;
            else if (step == 2) it.down = name;
            else it.right = name;
            learnStick(it, step + 1);
        });
    }

    // ---------------------------------------------------------------- sheets (add component, items, choices)

    private void hideSheet() {
        sheet.setVisibility(GONE);
        sheet.removeAllViews();
    }

    private void openSheet(String title, View body, int maxHeightDp) {
        sheet.removeAllViews();
        LinearLayout panel = ui.column();
        panel.setBackground(ui.s.panelBg());
        panel.setPadding(ui.dp(14), ui.dp(18), ui.dp(14), ui.dp(12));
        panel.setClickable(true);
        LinearLayout top = ui.row();
        top.addView(ui.head(title), new LinearLayout.LayoutParams(0, -2, 1));
        TextView x = ui.text("\u2715", 20, ui.s.text);
        x.setPadding(ui.dp(14), ui.dp(2), ui.dp(2), ui.dp(2));
        x.setOnClickListener(v -> hideSheet());
        top.addView(x);
        panel.addView(top);
        ScrollView sv = new ScrollView(getContext());
        sv.addView(body, new ViewGroupParams().matchWidth());
        int[] sz = Backend.realSize(getContext());
        int maxH = Math.min(sz[1] - ui.dp(120), ui.dp(maxHeightDp));
        panel.addView(sv, new LinearLayout.LayoutParams(-1, Math.max(ui.dp(120), maxH)));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Math.min(sz[0] - ui.dp(32), ui.dp(600)), -2, Gravity.CENTER);
        sheet.addView(panel, lp);
        sheet.setVisibility(VISIBLE);
    }

    private static final class ViewGroupParams {
        android.view.ViewGroup.LayoutParams matchWidth() {
            return new android.view.ViewGroup.LayoutParams(-1, -2);
        }
    }

    private void showAddSheet() {
        int[] sz = Backend.realSize(getContext());
        int cols = sz[0] > ui.dp(700) ? 3 : 2;
        LinearLayout grid = ui.column();
        LinearLayout row = null;
        for (int i = 0; i < COMPONENTS.length; i++) {
            if (i % cols == 0) {
                row = ui.row();
                row.setLayoutParams(ui.lp(-1, -2, 0, 0, 0, 0));
                grid.addView(row);
            }
            final String type = COMPONENTS[i][0];
            LinearLayout cell = ui.column();
            cell.setBackground(ui.s.plain(ui.s.panel2, ui.s.line));
            cell.setPadding(ui.dp(10), ui.dp(8), ui.dp(10), ui.dp(8));
            TextView t = ui.text(T.s(COMPONENTS[i][1]).toUpperCase(Locale.ROOT), 13, ui.s.accent);
            t.setTypeface(ui.s.head);
            cell.addView(t);
            TextView d = ui.text(T.s(COMPONENTS[i][2]), 11, ui.s.dim);
            cell.addView(d);
            cell.setOnClickListener(v -> add(type));
            LinearLayout.LayoutParams lp = ui.lp(0, -1, 3, 3, 3, 3);
            lp.weight = 1;
            row.addView(cell, lp);
        }
        // the last row may be short: fill it so that the cells keep the same width
        int rest = COMPONENTS.length % cols;
        if (rest != 0 && row != null) {
            for (int k = rest; k < cols; k++) {
                View v = new View(getContext());
                LinearLayout.LayoutParams lp = ui.lp(0, 1, 3, 3, 3, 3);
                lp.weight = 1;
                row.addView(v, lp);
            }
        }
        openSheet(T.s("Add component"), grid, 360);
    }

    private void showItemsSheet() {
        LinearLayout list = ui.column();
        if (work.items.isEmpty()) list.addView(ui.dim(T.s("Nothing here yet. Press + Add component.")));
        for (final Profile.Item it : new java.util.ArrayList<Profile.Item>(work.items)) {
            LinearLayout r = ui.row();
            r.setPadding(0, ui.dp(3), 0, ui.dp(3));
            TextView t = ui.text(title(it.type) + "   " + it.label(), 14, ui.s.text);
            r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            Button pick = ui.button(T.s("Select"), false, v -> {
                hideSheet();
                select(it);
            });
            r.addView(pick);
            Button del = ui.button("\u2715", false, v -> {
                work.items.remove(it);
                if (sel == it) select(null);
                dirty = true;
                board.invalidate();
                showItemsSheet();
            });
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-2, -2);
            dl.setMargins(ui.dp(6), 0, 0, 0);
            r.addView(del, dl);
            list.addView(r);
        }
        openSheet(T.s("Items"), list, 340);
    }

    private void choose(String title, String[] labels, final Ui.Pick cb) {
        LinearLayout b = ui.column();
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            Button bt = ui.button(labels[i], false, v -> {
                hideSheet();
                cb.picked(idx);
            });
            bt.setLayoutParams(ui.lp(-1, -2, 0, 3, 0, 3));
            b.addView(bt);
        }
        openSheet(title, b, 360);
    }

    // ---------------------------------------------------------------- adding

    private static String title(String type) {
        for (String[] c : COMPONENTS) if (c[0].equals(type)) return T.s(c[1]);
        return type;
    }

    private void select(Profile.Item it) {
        sel = it;
        exitArmed = false;
        buildProps();
        board.invalidate();
        if (it == null) sayDefault();
    }

    private Profile.Item blank(String type) {
        Profile.Item it = new Profile.Item();
        it.type = type;
        it.key = "";
        it.x = 0.5;
        it.y = 0.5;
        it.r = Profile.Item.defaultRadius(type);
        return it;
    }

    private void place(Profile.Item it) {
        work.items.add(it);
        dirty = true;
        select(it);
    }

    private static boolean isMouseButton(String key) {
        return "MOUSE_LEFT".equals(key) || "MOUSE_RIGHT".equals(key);
    }

    /** "Mouse button": the left or the right button, nothing to learn. */
    private void addMouse() {
        choose(T.s("Mouse button"), new String[]{T.s("Left mouse button"), T.s("Right mouse button")}, i -> {
            Profile.Item it = blank("tap");
            it.key = i == 0 ? "MOUSE_LEFT" : "MOUSE_RIGHT";
            place(it);
            say(T.s("Drag the circle to where the mouse button should touch."));
        });
    }

    private void add(String type) {
        hideSheet();
        cancelLearn();
        if (type.equals("mouse")) {
            addMouse();
            return;
        }
        if (type.equals("keyboard")) type = "tap";                 // a tap on a spot, the key is learned right away
        if ((type.equals("stick") || type.equals("look")) && work.firstOf(type) != null) {
            toast(type.equals("stick") ? T.s("There is only one move stick") : T.s("There is only one look area"));
            return;
        }
        final Profile.Item it = blank(type);
        switch (type) {
            case "stick":
                it.x = 0.18;
                it.y = 0.72;
                it.r = 0.12;
                place(it);
                learnStick(it, 0);
                break;
            case "look":
                it.x = 0.72;
                it.r = 0.25;
                place(it);
                say(T.s("The look area uses the mouse movement"));
                break;
            case "wheel":
                place(it);
                say(T.s("The mouse wheel scrolls here. Drag the circle to the place."));
                break;
            case "swipe":
                it.x = 0.4;
                it.x2 = 0.6;
                it.y2 = 0.5;
                place(it);
                learnKey(T.s("Press a key or a mouse button"), name -> {
                    it.key = name;
                    say(T.s("Drag the circle to where the swipe starts and the small ring to where it ends."));
                    buildProps();
                });
                break;
            case "act":
                choose(T.s("Action"), Music.actionLabels(), i -> {
                    it.action = AndroidKeys.ACTIONS[i];
                    place(it);
                    learnKey(T.s("Press a key or a mouse button"), name -> {
                        it.key = name;
                        sayDefault();
                        buildProps();
                    });
                });
                break;
            case "recoil":
                it.vy = 80;
                place(it);
                learnKey(T.s("Press the key that fires (for example the left mouse button)"), name -> {
                    it.key = name;
                    sayDefault();
                    buildProps();
                });
                break;
            case "macro":
                it.trigger = "press";
                it.script = "tap 0.5 0.5 40";
                place(it);
                learnKey(T.s("Press a key or a mouse button"), name -> {
                    it.key = name;
                    say(T.s("The macro taps the middle of the screen. Change its script in the app: Keymap > Macros."));
                    buildProps();
                });
                break;
            default: // tap, turbo, freelook, aim
                if (type.equals("turbo")) it.mode = "hold";
                place(it);
                learnKey(T.s("Press a key or a mouse button"), name -> {
                    it.key = name;
                    sayDefault();
                    buildProps();
                });
                break;
        }
    }

    // ---------------------------------------------------------------- the bar for the selected item

    private static boolean hasKey(String t) {
        return !(t.equals("stick") || t.equals("look") || t.equals("wheel"));
    }

    private View pbtn(String label, Runnable r) {
        Button b = ui.button(label, false, v -> {
            cancelLearn();
            r.run();
        });
        b.setMinHeight(ui.dp(38));
        b.setMinimumHeight(ui.dp(38));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.setMargins(ui.dp(3), 0, ui.dp(3), 0);
        b.setLayoutParams(p);
        return b;
    }

    /** "name value" with a minus and a plus button. */
    private void pstep(String name, String value, final Runnable minus, final Runnable plus) {
        TextView t = ui.text(name + " " + value, 13, ui.s.text);
        t.setPadding(ui.dp(8), 0, ui.dp(2), 0);
        props.addView(t);
        props.addView(pbtn("\u2212", minus));
        props.addView(pbtn("+", plus));
    }

    private void buildProps() {
        props.removeAllViews();
        final Profile.Item it = sel;
        if (it == null) {
            propsScroll.setVisibility(GONE);
            return;
        }
        propsScroll.setVisibility(VISIBLE);
        String t = it.type;
        TextView name = ui.text(title(t).toUpperCase(Locale.ROOT), 13, ui.s.accent);
        name.setTypeface(ui.s.head);
        name.setPadding(ui.dp(6), 0, ui.dp(6), 0);
        props.addView(name);

        if (t.equals("stick")) {
            props.addView(pbtn(T.s("Keys"), () -> learnStick(it, 0)));
        } else if (t.equals("tap") && isMouseButton(it.key)) {
            final boolean left = "MOUSE_LEFT".equals(it.key);
            props.addView(pbtn(T.s("Mouse") + ": " + (left ? T.s("Left") : T.s("Right")), () -> {
                it.key = left ? "MOUSE_RIGHT" : "MOUSE_LEFT";
                bump();
            }));
            props.addView(pbtn(T.s("Use a keyboard key"), () -> learnKey(T.s("Press a key on your keyboard"), n -> {
                it.key = n;
                sayDefault();
                bump();
            })));
        } else if (hasKey(t)) {
            props.addView(pbtn(T.s("Key") + ": " + Draw.shortName(it.key), () -> learnKey(T.s("Press a key or a mouse button"), n -> {
                it.key = n;
                sayDefault();
                bump();
            })));
        }

        switch (t) {
            case "tap":
                props.addView(pbtn(T.s("Button mode") + ": " + T.s(it.mode == null ? "hold" : it.mode), () -> {
                    String m = it.mode == null ? "hold" : it.mode;
                    it.mode = m.equals("hold") ? "tap" : (m.equals("tap") ? "toggle" : "hold");
                    bump();
                }));
                break;
            case "turbo": {
                props.addView(pbtn(T.s("Button mode") + ": " + T.s("toggle".equals(it.mode) ? "toggle" : "hold"), () -> {
                    it.mode = "toggle".equals(it.mode) ? "hold" : "toggle";
                    bump();
                }));
                final int cur = it.ms > 0 ? it.ms : 100;
                pstep(T.s("Every"), cur + " ms", () -> {
                    it.ms = Math.max(30, cur - 10);
                    bump();
                }, () -> {
                    it.ms = Math.min(1000, cur + 10);
                    bump();
                });
                break;
            }
            case "swipe": {
                props.addView(pbtn(T.s("Button mode") + ": " + T.s("hold".equals(it.mode) ? "hold" : "tap"), () -> {
                    it.mode = "hold".equals(it.mode) ? "tap" : "hold";
                    bump();
                }));
                final int cur = it.ms > 0 ? it.ms : 150;
                pstep(T.s("Time"), cur + " ms", () -> {
                    it.ms = Math.max(50, cur - 50);
                    bump();
                }, () -> {
                    it.ms = Math.min(2000, cur + 50);
                    bump();
                });
                break;
            }
            case "wheel": {
                final boolean inv = "invert".equals(it.mode);
                props.addView(pbtn(T.s("Reverse") + ": " + (inv ? T.s("on") : T.s("off")), () -> {
                    it.mode = inv ? "hold" : "invert";
                    bump();
                }));
                final int cur = it.ms > 0 ? it.ms : 120;
                pstep(T.s("Time"), cur + " ms", () -> {
                    it.ms = Math.max(40, cur - 20);
                    bump();
                }, () -> {
                    it.ms = Math.min(1000, cur + 20);
                    bump();
                });
                break;
            }
            case "aim":
            case "freelook":
                pstep(T.s("Sensitivity"), String.format(Locale.US, "%.1f", it.scale), () -> {
                    it.scale = Math.max(0.1, Math.round((it.scale - 0.1) * 10) / 10.0);
                    bump();
                }, () -> {
                    it.scale = Math.min(5, Math.round((it.scale + 0.1) * 10) / 10.0);
                    bump();
                });
                break;
            case "act":
                props.addView(pbtn(T.s("Action") + ": " + Music.label(it.action), () -> choose(T.s("Action"), Music.actionLabels(), i -> {
                    it.action = AndroidKeys.ACTIONS[i];
                    bump();
                })));
                break;
            case "recoil":
                pstep(T.s("Down"), String.valueOf((int) it.vy), () -> {
                    it.vy = Math.max(-1000, it.vy - 20);
                    bump();
                }, () -> {
                    it.vy = Math.min(1000, it.vy + 20);
                    bump();
                });
                pstep(T.s("Side"), String.valueOf((int) it.vx), () -> {
                    it.vx = Math.max(-1000, it.vx - 10);
                    bump();
                }, () -> {
                    it.vx = Math.min(1000, it.vx + 10);
                    bump();
                });
                break;
            case "macro":
                props.addView(pbtn(T.s("Runs") + ": " + T.s(it.trigger), () -> {
                    int i = 0;
                    for (int k = 0; k < TRIGGERS.length; k++) if (TRIGGERS[k].equals(it.trigger)) i = k;
                    it.trigger = TRIGGERS[(i + 1) % TRIGGERS.length];
                    bump();
                }));
                props.addView(pbtn(T.s("Stop key") + ": " + (it.stopKey.isEmpty() ? "-" : Draw.shortName(it.stopKey)), () -> learnKey(T.s("Press the key that stops the macro"), n -> {
                    it.stopKey = n;
                    sayDefault();
                    bump();
                })));
                break;
            default:
                break;
        }

        if (Draw.placed(t)) {
            props.addView(pbtn(T.s("Size") + " \u2212", () -> resize(0.9)));
            props.addView(pbtn(T.s("Size") + " +", () -> resize(1.1)));
        }
    }

    private void resize(double f) {
        if (sel == null || !Draw.placed(sel.type)) return;
        boolean small = sel.type.equals("tap") || sel.type.equals("turbo") || sel.type.equals("swipe");
        sel.r = Math.max(small ? 0.02 : 0.05, Math.min(small ? 0.12 : 0.45, sel.r * f));
        bump();
    }

    private void delete() {
        if (sel == null) {
            toast(T.s("Select a button first"));
            return;
        }
        work.items.remove(sel);
        dirty = true;
        select(null);
    }

    private void save() {
        Profile cur = Store.get(getContext()).cur();
        cur.items = work.items;
        Store.get(getContext()).save();
        backend.setProfile(cur);
        toast(T.s("Layout saved"));
        done.done(true);
    }

    private void exit() {
        if (dirty && !exitArmed) {
            exitArmed = true;
            say(T.s("There are changes. Press Exit again to throw them away."));
            return;
        }
        done.done(false);
    }

    /** Called by the service when the editor goes away. */
    void release() {
        cancelLearn();
    }

    // ---------------------------------------------------------------- the board

    private final class Board extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int[] loc = new int[2];
        private Profile.Item drag;
        private boolean dragEnd;
        private float offX, offY;

        Board(Context c) {
            super(c);
        }

        @Override
        protected void onDraw(Canvas c) {
            c.drawColor(0xAA000000);
            getLocationOnScreen(loc);
            int[] sz = Backend.realSize(getContext());
            for (Profile.Item it : work.items) Draw.item(c, paint, it, sz[0], sz[1], loc[0], loc[1], dp, it == sel, 255, 0xFFFFFFFF);
        }

        private Profile.Item hit(float rx, float ry, int[] sz) {
            for (int i = work.items.size() - 1; i >= 0; i--) {
                Profile.Item it = work.items.get(i);
                if (!Draw.placed(it.type)) continue;
                float cx = (float) (it.x * sz[0]), cy = (float) (it.y * sz[1]);
                float rad = Math.max(Draw.radiusPx(it, sz[0], sz[1], dp), 28 * dp);
                float dx = rx - cx, dy = ry - cy;
                if (dx * dx + dy * dy <= rad * rad) return it;
            }
            return null;
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (learning) {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN && e.getToolType(0) == MotionEvent.TOOL_TYPE_MOUSE) {
                    int b = e.getButtonState();
                    finishLearn((b & MotionEvent.BUTTON_SECONDARY) != 0 ? "MOUSE_RIGHT" : (b & MotionEvent.BUTTON_TERTIARY) != 0 ? "MOUSE_MIDDLE" : "MOUSE_LEFT");
                }
                return true;
            }
            int[] sz = Backend.realSize(getContext());
            float rx = e.getRawX(), ry = e.getRawY();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: {
                    dragEnd = false;
                    if (sel != null && sel.type.equals("swipe")) {
                        float dx = rx - (float) (sel.x2 * sz[0]), dy = ry - (float) (sel.y2 * sz[1]);
                        if (dx * dx + dy * dy <= 30 * dp * 30 * dp) {
                            dragEnd = true;
                            drag = sel;
                            return true;
                        }
                    }
                    Profile.Item it = hit(rx, ry, sz);
                    drag = it;
                    if (it != sel) select(it);
                    if (it != null) {
                        offX = (float) (it.x * sz[0]) - rx;
                        offY = (float) (it.y * sz[1]) - ry;
                        say(T.s("Drag to move"));
                    }
                    invalidate();
                    return true;
                }
                case MotionEvent.ACTION_MOVE:
                    if (drag != null) {
                        if (dragEnd) {
                            drag.x2 = Math.max(0, Math.min(1, rx / sz[0]));
                            drag.y2 = Math.max(0, Math.min(1, ry / sz[1]));
                        } else {
                            drag.x = Math.max(0, Math.min(1, (rx + offX) / sz[0]));
                            drag.y = Math.max(0, Math.min(1, (ry + offY) / sz[1]));
                        }
                        dirty = true;
                        invalidate();
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    drag = null;
                    dragEnd = false;
                    return true;
                default:
                    return true;
            }
        }
    }
}
