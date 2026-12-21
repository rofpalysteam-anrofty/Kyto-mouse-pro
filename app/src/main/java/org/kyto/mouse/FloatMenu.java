// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.Drawable;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.kyto.mouse.core.Engine;
import org.kyto.mouse.core.Profile;

import java.util.List;

/**
 * The little ball over the game and the side menu it opens (like the in-game menu of a PC mouse tool): switch profile, edit the keymap,
 * keymap and basic settings, type with the keyboard, music, task manager, system keys, stop. While the menu is open the mapping is paused so
 * that the keyboard and mouse do not touch the game under it.
 */
final class FloatMenu {
    interface Host {
        void onEdit();

        void onStop();

        /** The profile object or one of its settings changed: redraw the labels. */
        void onProfile();
    }

    private static final String[] STYLES = {"arrow", "dot", "cross", "ring", "custom"};
    private static final int[] POLL = {125, 250, 500, 0};

    private final Context c;
    private final WindowManager wm;
    private final Backend backend;
    private final Host host;
    private final Handler h = new Handler(Looper.getMainLooper());
    private Ui ui;
    private BallView ball;
    private WindowManager.LayoutParams ballLp;
    private LinearLayout menu, box;
    private boolean open, pausedByMe, shown;

    private final Runnable saver = new Runnable() {
        @Override
        public void run() {
            Store.get(c).save();
            backend.setProfile(Store.get(c).cur());
            host.onProfile();
        }
    };

    FloatMenu(Context c, WindowManager wm, Backend backend, Host host) {
        this.c = c;
        this.wm = wm;
        this.backend = backend;
        this.host = host;
    }

    // ---------------------------------------------------------------- the ball

    private final class BallView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float downX, downY;
        private int startX, startY;
        private boolean moved;
        private final int slop = ViewConfiguration.get(c).getScaledTouchSlop();
        private Drawable logo;
        private boolean logoTried;

        BallView(Context ctx) {
            super(ctx);
        }

        /** The icon of this app: the ball shows the same picture as the launcher. */
        private Drawable logo() {
            if (!logoTried) {
                logoTried = true;
                try {
                    logo = c.getPackageManager().getApplicationIcon(c.getPackageName());
                } catch (Throwable ignore) {
                }
            }
            return logo;
        }

        @Override
        protected void onDraw(Canvas cv) {
            float r = Math.min(getWidth(), getHeight()) / 2f - 2 * ui.s.dp;
            float x = getWidth() / 2f, y = getHeight() / 2f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xDD05060A);
            cv.drawCircle(x, y, r, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.5f * ui.s.dp);
            p.setColor(ui.s.accent);
            cv.drawCircle(x, y, r, p);
            Drawable d = logo();
            if (d != null) {
                float side = r * 2f * 1.46f;                    // an adaptive icon only shows the middle two thirds of its picture
                Path clip = new Path();
                clip.addCircle(x, y, r - 2 * ui.s.dp, Path.Direction.CW);
                cv.save();
                cv.clipPath(clip);
                d.setBounds(Math.round(x - side / 2), Math.round(y - side / 2), Math.round(x + side / 2), Math.round(y + side / 2));
                d.draw(cv);
                cv.restore();
            } else {
                p.setStyle(Paint.Style.FILL);
                p.setTextAlign(Paint.Align.CENTER);
                p.setTextSize(r * 0.95f);
                p.setTypeface(ui.s.head);
                cv.drawText("K", x, y + r * 0.33f, p);
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = e.getRawX();
                    downY = e.getRawY();
                    startX = ballLp.x;
                    startY = ballLp.y;
                    moved = false;
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
                    if (!moved && Math.abs(dx) + Math.abs(dy) > slop * 2) moved = true;
                    if (moved) {
                        ballLp.x = startX + Math.round(dx);
                        ballLp.y = startY + Math.round(dy);
                        try {
                            wm.updateViewLayout(this, ballLp);
                        } catch (Throwable ignore) {
                        }
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                    if (moved) Store.get(c).setBall(ballLp.x, ballLp.y);
                    else toggle();
                    return true;
                default:
                    return true;
            }
        }
    }

    void show() {
        if (shown) return;
        ui = new Ui(c);
        ball = new BallView(c);
        int size = ui.dp(46);
        ballLp = new WindowManager.LayoutParams(size, size, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT);
        ballLp.gravity = Gravity.TOP | Gravity.START;
        ballLp.alpha = 0.95f;                              // the ball is the one thing that stays clearly visible during the match
        int[] sz = Backend.realSize(c);
        int[] saved = Store.get(c).ball();
        ballLp.x = saved[0] >= 0 ? Math.min(saved[0], sz[0] - size) : sz[0] - size - ui.dp(16);
        ballLp.y = saved[1] >= 0 ? Math.min(saved[1], sz[1] - size) : ui.dp(110);
        try {
            wm.addView(ball, ballLp);
            shown = true;
        } catch (Throwable t) {
            ball = null;
        }
    }

    /** After the screen turned: move the ball back inside. */
    void keepInside() {
        if (ball == null || ballLp == null) return;
        int[] sz = Backend.realSize(c);
        int size = ballLp.width;
        ballLp.x = Math.max(0, Math.min(ballLp.x, sz[0] - size));
        ballLp.y = Math.max(0, Math.min(ballLp.y, sz[1] - size));
        try {
            wm.updateViewLayout(ball, ballLp);
        } catch (Throwable ignore) {
        }
    }

    void hide() {
        close();
        h.removeCallbacks(saver);
        if (ball != null) {
            try {
                wm.removeView(ball);
            } catch (Throwable ignore) {
            }
            ball = null;
        }
        shown = false;
    }

    boolean isShown() {
        return shown;
    }

    // ---------------------------------------------------------------- the menu

    private void toggle() {
        if (open) close();
        else openMenu();
    }

    private Profile cur() {
        return Store.get(c).cur();
    }

    private void saveSoon() {
        h.removeCallbacks(saver);
        h.postDelayed(saver, 250);
    }

    private void toast(String t) {
        Toast.makeText(c.getApplicationContext(), t, Toast.LENGTH_SHORT).show();
    }

    /** The mode before the menu paused the mapping (the menu itself must not be what decides which of Home / Match is lit). */
    private int modeBefore = Engine.OFF;

    private void openMenu() {
        if (open) return;
        ui = new Ui(c);
        int[] sz = Backend.realSize(c);
        modeBefore = backend.mode;
        if (backend.mode == Engine.GAME || backend.mode == Engine.CURSOR || backend.mode == Engine.LOBBY || backend.mode == Engine.TYPING) {
            backend.setPaused(true);
            pausedByMe = true;
        }
        menu = ui.column();
        menu.setBackground(ui.s.plain(0xF4070910, ui.s.accent));
        menu.setPadding(ui.dp(12), ui.dp(14), ui.dp(12), ui.dp(10));
        LinearLayout top = ui.row();
        TextView title = ui.head("Kyto Mouse Pro");
        top.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        TextView x = ui.text("\u2715", 20, ui.s.text);
        x.setPadding(ui.dp(14), ui.dp(2), ui.dp(2), ui.dp(2));
        x.setOnClickListener(v -> close());
        top.addView(x);
        menu.addView(top);
        menu.addView(ui.gap(6));
        box = ui.column();
        ScrollView sv = new ScrollView(c);
        sv.addView(box, new android.view.ViewGroup.LayoutParams(-1, -2));
        menu.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));

        int w = Math.min(ui.dp(310), Math.round(sz[0] * 0.8f));
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(w, WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.END;
        if (Build.VERSION.SDK_INT >= 28) lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        page("main");
        try {
            wm.addView(menu, lp);
            open = true;
        } catch (Throwable t) {
            toast("menu: " + t.getMessage());
            menu = null;
            if (pausedByMe) {
                backend.setPaused(false);
                pausedByMe = false;
            }
        }
    }

    void close() {
        if (!open) return;
        open = false;
        h.removeCallbacks(saver);
        saver.run();
        try {
            wm.removeView(menu);
        } catch (Throwable ignore) {
        }
        menu = null;
        if (pausedByMe) {
            backend.setPaused(false);
            pausedByMe = false;
        }
    }

    private Button item(String label, final Runnable r) {
        Button b = ui.button(label, false, v -> r.run());
        b.setLayoutParams(ui.lp(-1, -2, 0, 3, 0, 3));
        return b;
    }

    private void back(String label) {
        Button b = ui.button("\u2190 " + label, false, v -> page("main"));
        b.setLayoutParams(ui.lp(-1, -2, 0, 0, 0, 8));
        box.addView(b);
    }

    private void page(String name) {
        box.removeAllViews();
        switch (name) {
            case "profile": pageProfile(); break;
            case "keymap": pageKeymap(); break;
            case "basic": pageBasic(); break;
            case "music": pageMusic(); break;
            case "tasks": pageTasks(); break;
            default: pageMain(); break;
        }
    }

    private void pageMain() {
        Profile p = cur();
        TextView st = ui.dim(T.s("Profile") + ": " + p.name);
        st.setPadding(0, 0, 0, ui.dp(6));
        box.addView(st);
        // Home = the normal pointer (menus, lobby), Match = no pointer, the mouse turns the camera like a finger on the screen
        final boolean home = modeBefore == Engine.LOBBY;
        final boolean match = modeBefore == Engine.GAME || modeBefore == Engine.CURSOR;
        LinearLayout hm = ui.buttons(
                ui.button("Home", home, v -> {
                    close();
                    backend.setLobby(true);
                }),
                ui.button("Match", match, v -> {
                    close();
                    backend.setLobby(false);
                }));
        hm.setLayoutParams(ui.lp(-1, -2, 0, 0, 0, 4));
        box.addView(hm);
        TextView hint = ui.dim(home ? T.s("Home: the normal pointer. Left click taps.") : match ? T.s("Match: no pointer. Moving the mouse moves the screen like a finger.") : T.s("Choose Home for the pointer or Match for the camera."));
        hint.setPadding(0, 0, 0, ui.dp(8));
        box.addView(hint);
        box.addView(item(T.s("Profile") + "  \u25B8", () -> page("profile")));
        box.addView(item(T.s("Edit keymap"), () -> {
            close();
            host.onEdit();
        }));
        box.addView(item(T.s("Keymap settings"), () -> page("keymap")));
        box.addView(item(T.s("Basic settings"), () -> page("basic")));
        box.addView(item(T.s("Type with keyboard"), () -> {
            close();
            backend.setTyping(true);
        }));
        box.addView(item(T.s("Music"), () -> page("music")));
        box.addView(item(T.s("Task manager"), () -> page("tasks")));
        LinearLayout sys = ui.buttons(
                ui.button(T.s("Back"), false, v -> sysKey("back")),
                ui.button(T.s("Home screen"), false, v -> sysKey("home")),
                ui.button(T.s("Recent apps"), false, v -> sysKey("recents")));
        box.addView(sys);
        Button stop = ui.button(T.s("Stop mapping"), true, v -> {
            close();
            host.onStop();
        });
        stop.setLayoutParams(ui.lp(-1, -2, 0, 12, 0, 0));
        box.addView(stop);
    }

    private void sysKey(String action) {
        if (!Music.press(c, backend, action)) {
            toast(T.s("The server is not running."));
            return;
        }
        close();
    }

    private void pageProfile() {
        back(T.s("Profile"));
        final List<Profile> all = Store.get(c).profiles;
        for (int i = 0; i < all.size(); i++) {
            final int idx = i;
            Button b = ui.button(all.get(i).name, i == Store.get(c).current, v -> {
                Store st = Store.get(c);
                st.current = idx;
                st.save();
                backend.setProfile(st.cur());
                host.onProfile();
                page("main");
            });
            b.setLayoutParams(ui.lp(-1, -2, 0, 3, 0, 3));
            box.addView(b);
        }
    }

    private void pageKeymap() {
        back(T.s("Keymap settings"));
        final Profile.Settings st = cur().settings;
        box.addView(ui.toggle(T.s("Show keymap indicator"), st.hints, (b, on) -> {
            st.hints = on;
            saveSoon();
        }));
        box.addView(ui.dim(T.s("Indicator colour")));
        final PreviewView pv = new PreviewView(c, st, 0xFF0B0D14);
        box.addView(ui.swatches(Draw.SWATCHES, st.hintColor, i -> {
            st.hintColor = Draw.SWATCHES[i];
            pv.invalidate();
            saveSoon();
        }));
        box.addView(ui.slider(T.s("Indicator clearness"), 30, 255, st.hintAlpha, 0, v -> {
            st.hintAlpha = (int) v;
            pv.invalidate();
            saveSoon();
        }));
        box.addView(ui.dim(T.s("Preview")));
        box.addView(pv, new LinearLayout.LayoutParams(-1, -2));
    }

    private void pageBasic() {
        back(T.s("Basic settings"));
        final Profile.Settings st = cur().settings;
        box.addView(ui.toggle(T.s("Show touch points"), st.showTouches, (b, on) -> {
            st.showTouches = on;
            backend.showTouches(on);
            saveSoon();
        }));
        box.addView(ui.slider(T.s("Look sensitivity X"), 0.1, 5, st.sensX, 2, v -> {
            st.sensX = v;
            saveSoon();
        }));
        box.addView(ui.slider(T.s("Look sensitivity Y"), 0.1, 5, st.sensY, 2, v -> {
            st.sensY = v;
            saveSoon();
        }));
        box.addView(ui.dim(T.s("Highest mouse polling rate (Hz)")));
        int sel = 3;
        for (int i = 0; i < POLL.length; i++) if (POLL[i] == st.pollHz) sel = i;
        box.addView(ui.chips(new String[]{"125", "250", "500", T.s("No limit")}, sel, i -> {
            st.pollHz = POLL[i];
            saveSoon();
        }));
        box.addView(ui.slider(T.s("Pointer size"), 12, 70, st.cursorSize, 0, v -> {
            st.cursorSize = (int) v;
            saveSoon();
        }));
        box.addView(ui.dim(T.s("Pointer style")));
        int ss = 0;
        for (int i = 0; i < STYLES.length; i++) if (STYLES[i].equals(st.cursorStyle)) ss = i;
        box.addView(ui.chips(new String[]{"1", "2", "3", "4", T.s("Picture")}, ss, i -> {
            if (STYLES[i].equals("custom") && Draw.customPointer(c) == null) {
                toast(T.s("Choose a picture first: Settings > Pointer"));
                return;
            }
            st.cursorStyle = STYLES[i];
            saveSoon();
        }));
    }

    private void pageMusic() {
        back(T.s("Music"));
        box.addView(ui.dim(T.s("Works with the music player that shows a media notification, Rofpalys included.")));
        box.addView(ui.buttons(
                ui.button(T.s("Previous song"), false, v -> Music.press(c, backend, "prev")),
                ui.button(T.s("Play / pause"), true, v -> Music.press(c, backend, "play_pause")),
                ui.button(T.s("Next song"), false, v -> Music.press(c, backend, "next"))));
        box.addView(ui.buttons(
                ui.button(T.s("Volume -"), false, v -> Music.press(c, backend, "vol_down")),
                ui.button(T.s("Mute"), false, v -> Music.press(c, backend, "mute")),
                ui.button(T.s("Volume +"), false, v -> Music.press(c, backend, "vol_up"))));
        Button open = item(T.s("Open music app"), () -> {
            if (!Music.openPlayer(c)) toast(T.s("No music app chosen. Choose one in the app: Music tab."));
        });
        open.setLayoutParams(ui.lp(-1, -2, 0, 10, 0, 0));
        box.addView(open);
    }

    private void pageTasks() {
        back(T.s("Task manager"));
        List<String> games = Store.get(c).games();
        if (games.isEmpty()) box.addView(ui.dim(T.s("Add your games in the app first (Game tab).")));
        for (final String pkg : games) {
            LinearLayout r = ui.row();
            r.setPadding(0, ui.dp(3), 0, ui.dp(3));
            r.addView(ui.text(GameLibrary.label(c, pkg), 14, ui.s.text), new LinearLayout.LayoutParams(0, -2, 1));
            r.addView(ui.button(T.s("Stop"), false, v -> {
                if (!backend.connected()) {
                    toast(T.s("The server is not running."));
                    return;
                }
                backend.forceStop(pkg);
                toast(T.s("Stopped") + ": " + GameLibrary.label(c, pkg));
            }));
            box.addView(r);
        }
    }
}
