// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.kyto.mouse.core.KeyCodes;
import org.kyto.mouse.core.Profile;

/** The layout editor that opens over the game: drag the buttons where they belong in the game, press a key to give a button its key. */
final class EditorView extends FrameLayout {
    interface Done {
        void done(boolean saved);
    }

    private interface KeyCb {
        void key(String name);
    }

    private final Backend backend;
    private final Done done;
    private final Ui ui;
    private final Profile work;
    private final Board board;
    private final TextView banner;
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
        addView(board, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        LinearLayout bar = ui.row();
        bar.setPadding(ui.dp(8), ui.dp(6), ui.dp(8), ui.dp(6));
        bar.addView(tool("+ TAP", false, new Runnable() {
            @Override
            public void run() {
                addTap();
            }
        }));
        bar.addView(tool("+ STICK", false, new Runnable() {
            @Override
            public void run() {
                addStick();
            }
        }));
        bar.addView(tool("+ LOOK", false, new Runnable() {
            @Override
            public void run() {
                addLook();
            }
        }));
        bar.addView(tool("KEY", false, new Runnable() {
            @Override
            public void run() {
                relearn();
            }
        }));
        bar.addView(tool("MODE", false, new Runnable() {
            @Override
            public void run() {
                cycleMode();
            }
        }));
        bar.addView(tool("\u2212", false, new Runnable() {
            @Override
            public void run() {
                resize(0.9);
            }
        }));
        bar.addView(tool("+", false, new Runnable() {
            @Override
            public void run() {
                resize(1.1);
            }
        }));
        bar.addView(tool("DEL", false, new Runnable() {
            @Override
            public void run() {
                delete();
            }
        }));
        bar.addView(tool(T.s("Save"), true, new Runnable() {
            @Override
            public void run() {
                save();
            }
        }));
        bar.addView(tool(T.s("Exit"), false, new Runnable() {
            @Override
            public void run() {
                exit();
            }
        }));
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setBackground(ui.s.plain(0xE6000000, ui.s.line));
        hs.addView(bar);
        FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        hp.setMargins(ui.dp(8), ui.dp(24), ui.dp(8), 0);
        addView(hs, hp);

        banner = ui.text("", 14, ui.s.text);
        banner.setGravity(Gravity.CENTER);
        banner.setBackground(ui.s.plain(0xE6000000, ui.s.accent));
        banner.setPadding(ui.dp(14), ui.dp(8), ui.dp(14), ui.dp(8));
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        bp.setMargins(ui.dp(8), 0, ui.dp(8), ui.dp(24));
        addView(banner, bp);
        say(T.s("Drag the buttons to where they are in your game. Tap one to select it."));
    }

    private View tool(String label, boolean primary, final Runnable r) {
        android.widget.Button b = ui.button(label, primary, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cancelLearn();
                exitArmed = false;
                r.run();
            }
        });
        b.setMinHeight(ui.dp(40));
        b.setMinimumHeight(ui.dp(40));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.setMargins(ui.dp(3), 0, ui.dp(3), 0);
        b.setLayoutParams(p);
        return b;
    }

    private void say(String t) {
        banner.setText(t);
    }

    private void toast(String t) {
        Toast.makeText(getContext(), t, Toast.LENGTH_SHORT).show();
    }

    // ---------------------------------------------------------------- learning keys

    private void cancelLearn() {
        if (!learning) return;
        learning = false;
        backend.learner = null;
        backend.learn(false);
    }

    private void learnKey(String prompt, final KeyCb cb) {
        if (!backend.connected()) {
            toast(T.s("The server is not ready: keys cannot be learned"));
            return;
        }
        learning = true;
        say(prompt);
        backend.learner = new Backend.Learner() {
            @Override
            public void learned(int code) {
                backend.learner = null;
                backend.learn(false);
                learning = false;
                dirty = true;
                cb.key(KeyCodes.name(code));
                board.invalidate();
            }
        };
        backend.learn(true);
    }

    private void learnStick(final Profile.Item it, final int step) {
        String[] prompts = {T.s("Press the key for UP"), T.s("Press the key for LEFT"), T.s("Press the key for DOWN"), T.s("Press the key for RIGHT")};
        if (step >= 4) {
            say(T.s("Drag the buttons to where they are in your game. Tap one to select it."));
            return;
        }
        learnKey(prompts[step], new KeyCb() {
            @Override
            public void key(String name) {
                if (step == 0) it.up = name;
                else if (step == 1) it.left = name;
                else if (step == 2) it.down = name;
                else it.right = name;
                learnStick(it, step + 1);
            }
        });
    }

    // ---------------------------------------------------------------- toolbar

    private void addTap() {
        final Profile.Item it = new Profile.Item();
        it.type = "tap";
        it.key = "";
        it.x = 0.5;
        it.y = 0.5;
        it.r = 0.045;
        work.items.add(it);
        sel = it;
        dirty = true;
        board.invalidate();
        learnKey(T.s("Press a key or a mouse button"), new KeyCb() {
            @Override
            public void key(String name) {
                it.key = name;
                say(T.s("Drag the buttons to where they are in your game. Tap one to select it."));
            }
        });
    }

    private void addStick() {
        if (work.firstOf("stick") != null) {
            toast(T.s("There is only one move stick"));
            return;
        }
        Profile.Item it = new Profile.Item();
        it.type = "stick";
        it.x = 0.18;
        it.y = 0.72;
        it.r = 0.12;
        work.items.add(it);
        sel = it;
        dirty = true;
        board.invalidate();
        learnStick(it, 0);
    }

    private void addLook() {
        if (work.firstOf("look") != null) {
            toast(T.s("There is only one look area"));
            return;
        }
        Profile.Item it = new Profile.Item();
        it.type = "look";
        it.x = 0.72;
        it.y = 0.5;
        it.r = 0.25;
        work.items.add(it);
        sel = it;
        dirty = true;
        board.invalidate();
        say(T.s("The look area uses the mouse movement"));
    }

    private void relearn() {
        if (sel == null) {
            toast(T.s("Select a button first"));
            return;
        }
        final Profile.Item it = sel;
        if (it.type.equals("stick")) {
            learnStick(it, 0);
        } else if (it.type.equals("tap")) {
            learnKey(T.s("Press a key or a mouse button"), new KeyCb() {
                @Override
                public void key(String name) {
                    it.key = name;
                    say(T.s("Drag the buttons to where they are in your game. Tap one to select it."));
                }
            });
        } else {
            say(T.s("The look area uses the mouse movement"));
        }
    }

    private void cycleMode() {
        if (sel == null || !sel.type.equals("tap")) {
            toast(T.s("Select a button first"));
            return;
        }
        String m = sel.mode == null ? "hold" : sel.mode;
        sel.mode = m.equals("hold") ? "tap" : (m.equals("tap") ? "toggle" : "hold");
        dirty = true;
        say(T.s("Button mode") + ": " + T.s(sel.mode));
        board.invalidate();
    }

    private void resize(double f) {
        if (sel == null) {
            toast(T.s("Select a button first"));
            return;
        }
        boolean tap = sel.type.equals("tap");
        sel.r = Math.max(tap ? 0.02 : 0.05, Math.min(tap ? 0.12 : 0.45, sel.r * f));
        dirty = true;
        board.invalidate();
    }

    private void delete() {
        if (sel == null) {
            toast(T.s("Select a button first"));
            return;
        }
        work.items.remove(sel);
        sel = null;
        dirty = true;
        board.invalidate();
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
        private float offX, offY;

        Board(Context c) {
            super(c);
        }

        @Override
        protected void onDraw(Canvas c) {
            c.drawColor(0xAA000000);
            getLocationOnScreen(loc);
            int[] sz = Backend.realSize(getContext());
            for (Profile.Item it : work.items) Draw.item(c, paint, it, sz[0], sz[1], loc[0], loc[1], dp, it == sel, 255);
        }

        private Profile.Item hit(float rx, float ry, int[] sz) {
            for (int i = work.items.size() - 1; i >= 0; i--) {
                Profile.Item it = work.items.get(i);
                if (it.type.equals("macro")) continue;
                float cx = (float) (it.x * sz[0]), cy = (float) (it.y * sz[1]);
                float rad = Math.max((float) (it.r * Math.min(sz[0], sz[1])), 28 * dp);
                float dx = rx - cx, dy = ry - cy;
                if (dx * dx + dy * dy <= rad * rad) return it;
            }
            return null;
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (learning) return true;
            int[] sz = Backend.realSize(getContext());
            float rx = e.getRawX(), ry = e.getRawY();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: {
                    Profile.Item it = hit(rx, ry, sz);
                    sel = it;
                    drag = it;
                    if (it != null) {
                        offX = (float) (it.x * sz[0]) - rx;
                        offY = (float) (it.y * sz[1]) - ry;
                        say(it.type.equals("tap") ? T.s("Button") + " " + it.key + " - " + T.s(it.mode == null ? "hold" : it.mode) : T.s("Drag to move"));
                    }
                    invalidate();
                    return true;
                }
                case MotionEvent.ACTION_MOVE:
                    if (drag != null) {
                        drag.x = Math.max(0, Math.min(1, (rx + offX) / sz[0]));
                        drag.y = Math.max(0, Math.min(1, (ry + offY) / sz[1]));
                        dirty = true;
                        invalidate();
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    drag = null;
                    return true;
                default:
                    return true;
            }
        }
    }
}
