// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.kyto.mouse.core.AndroidKeys;
import org.kyto.mouse.core.KeyCodes;

import java.util.List;
import java.util.Locale;

/** The main screen: four tabs (Game, Keymap, Music, Settings) in the look of Skin. Each tab is a Page. */
public class MainActivity extends Activity {
    interface KeyPick {
        void key(String name);
    }

    interface AppPick {
        void picked(String pkg);
    }

    static final int REQ_IMAGE = 31;
    private static final int GAME = 0, KEYMAP = 1, MUSIC = 2, SETTINGS = 3;

    Backend backend;
    Store store;
    Ui ui;
    private Skin s;
    private int tab = GAME;
    private final int[] scrollAt = new int[4];
    private ScrollView scroll;
    private TextView chip;
    private Page page;
    private final Handler h = new Handler(Looper.getMainLooper());
    private boolean askedMethod;

    private final Backend.Listener live = new Backend.Listener() {
        @Override
        public void changed() {
            refreshLive();
        }
    };

    private final android.hardware.input.InputManager.InputDeviceListener devListener = new android.hardware.input.InputManager.InputDeviceListener() {
        @Override
        public void onInputDeviceAdded(int id) {
            refreshLive();
        }

        @Override
        public void onInputDeviceRemoved(int id) {
            refreshLive();
        }

        @Override
        public void onInputDeviceChanged(int id) {
            refreshLive();
        }
    };

    private final Runnable saver = new Runnable() {
        @Override
        public void run() {
            store.save();
            backend.setProfile(store.cur());
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        backend = Backend.get(this);
        store = Store.get(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        build();
        backend.addListener(live);
        try {
            android.hardware.input.InputManager im = (android.hardware.input.InputManager) getSystemService(android.content.Context.INPUT_SERVICE);
            if (im != null) im.registerInputDeviceListener(devListener, h);
        } catch (Throwable ignore) {
        }
        backend.reconnect();
        refreshLive();
    }

    @Override
    protected void onPause() {
        backend.removeListener(live);
        try {
            android.hardware.input.InputManager im = (android.hardware.input.InputManager) getSystemService(android.content.Context.INPUT_SERVICE);
            if (im != null) im.unregisterInputDeviceListener(devListener);
        } catch (Throwable ignore) {
        }
        h.removeCallbacks(saver);
        saver.run();
        super.onPause();
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_IMAGE && res == RESULT_OK && data != null && data.getData() != null) {
            if (Draw.saveCustomPointer(this, data.getData())) {
                store.cur().settings.cursorStyle = "custom";
                saveSoon();
                toast(T.s("Picture saved"));
                rebuild();
            } else {
                toast(T.s("That picture could not be read"));
            }
        }
    }

    // ---------------------------------------------------------------- shared helpers for the pages

    void saveSoon() {
        h.removeCallbacks(saver);
        h.postDelayed(saver, 250);
    }

    void toast(String t) {
        Toast.makeText(this, t, Toast.LENGTH_SHORT).show();
    }

    Activation activation() {
        return new Activation(this, backend, new Runnable() {
            @Override
            public void run() {
                refreshLive();
            }
        });
    }

    String version() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Throwable t) {
            return "?";
        }
    }

    void askOverlay() {
        try {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
        } catch (Throwable t) {
            toast(String.valueOf(t.getMessage()));
        }
    }

    void askNotifications() {
        if (android.os.Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 5);
    }

    /** Starts the mapping service when everything it needs is in place. Returns false (with a message) when it cannot. */
    boolean startMapping() {
        if (OverlayService.running) return true;
        if (!Settings.canDrawOverlays(this)) {
            toast(T.s("Allow \"Display over other apps\" first"));
            askOverlay();
            return false;
        }
        String m = backend.method();
        if (m.equals(Backend.M_WIRELESS)) {
            activation().chooser();
            return false;
        }
        if ((m.equals(Backend.M_SHIZUKU) || m.equals(Backend.M_LEGACY)) && backend.shizukuState() != 3) {
            toast(T.s("Shizuku is not ready"));
            activation().steps(m);
            return false;
        }
        if (m.equals(Backend.M_CABLE) && !backend.connected()) backend.reconnect();
        startForegroundService(new Intent(this, OverlayService.class).setAction(OverlayService.A_START));
        return true;
    }

    void stopMapping() {
        startService(new Intent(this, OverlayService.class).setAction(OverlayService.A_STOP));
    }

    void startOrStop() {
        if (OverlayService.running) stopMapping();
        else startMapping();
    }

    /** Starts the mapping (when it is off) with the profile of that game, then opens the game. */
    void launchGame(String pkg) {
        Intent li = GameLibrary.launchIntent(this, pkg);
        if (li == null) {
            toast(T.s("This game is not installed"));
            return;
        }
        boolean changed = store.selectProfileOf(pkg);
        if (changed) backend.setProfile(store.cur());
        if (!OverlayService.running) {
            if (!startMapping()) return;
        } else if (changed) {
            startService(new Intent(this, OverlayService.class).setAction(OverlayService.A_PROFILE));
        }
        li.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(li);
        } catch (Throwable t) {
            toast(String.valueOf(t.getMessage()));
        }
    }

    /** Lists the apps on the phone (this app and the ones in exclude left out); calls cb with the one that is tapped. */
    void pickApp(final String title, final List<String> exclude, final AppPick cb) {
        toast(T.s("Loading ..."));
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                final List<GameLibrary.App> apps = GameLibrary.launchable(MainActivity.this);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing() || isDestroyed()) return;
                        final Dialog[] d = new Dialog[1];
                        LinearLayout list = ui.column();
                        for (final GameLibrary.App app : apps) {
                            if (exclude != null && exclude.contains(app.pkg)) continue;
                            LinearLayout r = ui.row();
                            r.setPadding(0, ui.dp(5), 0, ui.dp(5));
                            ImageView ic = new ImageView(MainActivity.this);
                            ic.setImageDrawable(GameLibrary.icon(MainActivity.this, app.pkg));
                            r.addView(ic, new LinearLayout.LayoutParams(ui.dp(38), ui.dp(38)));
                            TextView name = ui.text(app.label, 15, s.text);
                            name.setPadding(ui.dp(12), 0, 0, 0);
                            r.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
                            r.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    d[0].dismiss();
                                    cb.picked(app.pkg);
                                }
                            });
                            list.addView(r);
                        }
                        d[0] = ui.dialog(title, list);
                        d[0].show();
                    }
                });
            }
        }, "kyto-apps");
        t.setDaemon(true);
        t.start();
    }

    /** Press the key on the real keyboard (when the server is running) or pick it from a list. */
    void pickKey(String title, final KeyPick cb) {
        final Dialog[] d = new Dialog[1];
        LinearLayout b = ui.column();
        final Backend.Learner lr = new Backend.Learner() {
            @Override
            public void learned(int code) {
                if (d[0] != null) d[0].dismiss();
                cb.key(KeyCodes.name(code));
            }
        };
        if (backend.connected()) {
            b.addView(ui.dim(T.s("Press the key or the mouse button now ...")));
            backend.learner = lr;
            backend.learn(true);
        } else {
            b.addView(ui.dim(T.s("The server is not running: choose from the list.")));
        }
        b.addView(ui.buttons(ui.button(T.s("Choose from list"), false, v -> {
            d[0].dismiss();
            final String[] names = KeyCodes.names();
            ui.pick(title, names, -1, i -> cb.key(names[i]));
        })));
        d[0] = ui.dialog(title, b);
        // Android hands us the keys of a plugged-in keyboard too: this works even when the server cannot read the keyboard itself
        d[0].setOnKeyListener((dlg, keyCode, ev) -> {
            if (keyCode == android.view.KeyEvent.KEYCODE_BACK) return false;
            if (ev.getAction() == android.view.KeyEvent.ACTION_DOWN && ev.getRepeatCount() == 0) {
                String n = AndroidKeys.linuxName(keyCode);
                if (n != null) {
                    dlg.dismiss();
                    cb.key(n);
                    return true;
                }
            }
            return false;
        });
        d[0].setOnDismissListener(di -> {
            if (backend.learner == lr) {
                backend.learner = null;
                backend.learn(false);
            }
        });
        d[0].show();
    }

    // ---------------------------------------------------------------- the screen

    void rebuild() {
        build();
        refreshLive();
    }

    private void switchTab(int t) {
        if (scroll != null) scrollAt[tab] = scroll.getScrollY();
        tab = t;
        rebuild();
    }

    private void build() {
        ui = new Ui(this);
        s = ui.s;
        getWindow().setStatusBarColor(s.bg);
        getWindow().setNavigationBarColor(s.bg);
        switch (tab) {
            case KEYMAP: page = new PageKeymap(this); break;
            case MUSIC: page = new PageMusic(this); break;
            case SETTINGS: page = new PageSettings(this); break;
            default: page = new PageGame(this); break;
        }

        LinearLayout col = ui.column();

        LinearLayout hdr = ui.row();
        hdr.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(6));
        TextView title = ui.text("", 22, s.text);
        SpannableStringBuilder sb = new SpannableStringBuilder("KYTO MOUSE PRO");
        sb.setSpan(new ForegroundColorSpan(s.accent), 5, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        title.setText(sb);
        title.setTypeface(s.head);
        title.setLetterSpacing(0.08f);
        hdr.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        TextView gs = ui.text("GAMESPACE", 12, 0xFFE6CC00);
        gs.setTypeface(s.head);
        gs.setLetterSpacing(0.1f);
        gs.setPadding(ui.dp(12), ui.dp(6), ui.dp(12), ui.dp(6));
        gs.setBackground(s.plain(s.panel, 0xFFE6CC00));
        gs.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, GamespaceActivity.class)));
        LinearLayout.LayoutParams gsp = new LinearLayout.LayoutParams(-2, -2);
        gsp.setMargins(0, 0, ui.dp(8), 0);
        hdr.addView(gs, gsp);
        chip = ui.text("", 12, s.text);
        chip.setTypeface(s.head);
        chip.setLetterSpacing(0.1f);
        chip.setPadding(ui.dp(12), ui.dp(6), ui.dp(12), ui.dp(6));
        hdr.addView(chip);
        col.addView(hdr);

        LinearLayout body = ui.column();
        body.setPadding(ui.dp(14), ui.dp(6), ui.dp(14), ui.dp(16));
        body.addView(page.build());
        scroll = new ScrollView(this);
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        final int keep = scrollAt[tab];
        scroll.post(new Runnable() {
            @Override
            public void run() {
                scroll.scrollTo(0, keep);
            }
        });

        col.addView(nav());

        int maxW = Math.min(getResources().getDisplayMetrics().widthPixels, ui.dp(680));
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(s.bg);
        root.addView(col, new FrameLayout.LayoutParams(maxW, -1, Gravity.CENTER_HORIZONTAL));
        setContentView(root);

        if (!store.methodChosen() && !askedMethod) {
            askedMethod = true;
            root.post(new Runnable() {
                @Override
                public void run() {
                    activation().chooser();
                }
            });
        }
    }

    private View nav() {
        String[] names = {T.s("Game"), T.s("Keymap"), T.s("Music"), T.s("Settings")};
        LinearLayout bar = ui.row();
        bar.setBackground(s.plain(s.panel, s.line));
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            LinearLayout cell = ui.column();
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            View line = new View(this);
            line.setBackgroundColor(i == tab ? s.accent : 0);
            cell.addView(line, new LinearLayout.LayoutParams(ui.dp(34), ui.dp(3)));
            TextView t = ui.text(names[i].toUpperCase(Locale.ROOT), 12.5f, i == tab ? s.accent : s.dim);
            t.setTypeface(s.head);
            t.setLetterSpacing(0.1f);
            t.setPadding(0, ui.dp(11), 0, ui.dp(12));
            cell.addView(t);
            cell.setOnClickListener(v -> {
                if (idx != tab) switchTab(idx);
            });
            bar.addView(cell, new LinearLayout.LayoutParams(0, -2, 1));
        }
        return bar;
    }

    private void refreshLive() {
        if (chip == null) return;
        boolean c = backend.connected();
        chip.setText(c ? "\u25CF " + T.s("CONNECTED") : "\u25CB " + T.s("OFFLINE"));
        chip.setTextColor(c ? s.ok : s.dim);
        chip.setBackground(s.plain(s.panel, c ? s.ok : s.line));
        if (page != null) page.refresh();
    }
}
