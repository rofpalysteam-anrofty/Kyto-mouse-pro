// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.kyto.mouse.core.Engine;
import org.kyto.mouse.core.KeyCodes;
import org.kyto.mouse.core.Macro;
import org.kyto.mouse.core.Profile;

import java.util.ArrayList;
import java.util.List;

/** The one screen of the app: activation, play buttons, profiles and every setting. Built in code in the look of Skin. */
public class MainActivity extends Activity {
    private interface KeyPick {
        void key(String name);
    }

    private static final String VERSION = "0.2.0";
    private static final String[][] COLOURS = {
            {"White", "#FFFFFF"}, {"Green", "#19E3B1"}, {"Red", "#FF3B4E"}, {"Blue", "#22A7FF"},
            {"Yellow", "#FFD23F"}, {"Pink", "#FF7AC8"}, {"Cyan", "#22E0FF"}};
    private static final String[] STYLES = {"arrow", "dot", "cross", "ring"};

    private Backend backend;
    private Store store;
    private Ui ui;
    private Skin s;
    private ScrollView scroll;
    private TextView chip, playStatus;
    private Ui.Status actStatus;
    private Button startBtn, pauseBtn;
    private final Handler h = new Handler(Looper.getMainLooper());
    private boolean askedMethod;
    private int selectedTab = 0;

    private final Backend.Listener live = new Backend.Listener() {
        @Override
        public void changed() {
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
        backend.reconnect();
        refreshLive();
    }

    @Override
    protected void onPause() {
        backend.removeListener(live);
        h.removeCallbacks(saver);
        saver.run();
        super.onPause();
    }

    private void saveSoon() {
        h.removeCallbacks(saver);
        h.postDelayed(saver, 250);
    }

    private void toast(String t) {
        Toast.makeText(this, t, Toast.LENGTH_SHORT).show();
    }

    private Activation activation() {
        return new Activation(this, backend, new Runnable() {
            @Override
            public void run() {
                refreshLive();
            }
        });
    }

    // ---------------------------------------------------------------- the page

    private void build() {
        ui = new Ui(this);
        s = ui.s;
        int keep = scroll != null ? scroll.getScrollY() : 0;
        getWindow().setStatusBarColor(s.bg);
        getWindow().setNavigationBarColor(s.bg);

        LinearLayout page = ui.column();
        page.setPadding(ui.dp(14), ui.dp(16), ui.dp(14), ui.dp(24));

        // header
        LinearLayout hdr = ui.row();
        TextView title = ui.text("", 24, s.text);
        SpannableStringBuilder sb = new SpannableStringBuilder("KYTO MOUSE PRO 3");
        sb.setSpan(new ForegroundColorSpan(s.accent), 5, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        title.setText(sb);
        title.setTypeface(s.head);
        title.setLetterSpacing(0.08f);
        hdr.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        chip = ui.text("", 12, s.text);
        chip.setTypeface(s.head);
        chip.setLetterSpacing(0.1f);
        chip.setPadding(ui.dp(12), ui.dp(6), ui.dp(12), ui.dp(6));
        hdr.addView(chip);
        page.addView(hdr);
        TextView sub = ui.dim(T.s("Play mobile games with a mouse and keyboard, like on a PC."));
        sub.setPadding(0, ui.dp(2), 0, ui.dp(14));
        page.addView(sub);
        page.addView(heroPanel());

        if (selectedTab == 0) {
            page.addView(GameLibrary.panel(this, ui));
            page.addView(playPanel());
            page.addView(activationPanel());
            page.addView(permissionPanel());
        } else if (selectedTab == 1) {
            page.addView(keymapStudioPanel());
            page.addView(playPanel());
            page.addView(keysPanel());
            page.addView(macroPanel());
        } else if (selectedTab == 2) {
            page.addView(mousePanel());
            page.addView(pointerPanel());
            page.addView(optionsPanel());
            page.addView(themePanel());
            page.addView(activationPanel());
            page.addView(permissionPanel());
            page.addView(helpPanel());
        } else {
            page.addView(profilePanel());
            page.addView(macroPanel());
            page.addView(helpPanel());
        }
        TextView foot = ui.dim("Kyto Mouse Pro 3 " + VERSION + "  \u00B7  BSL-1.0\n" + T.s("An independent app. Not affiliated with any other mouse-mapping app."));
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, ui.dp(6), 0, 0);
        page.addView(foot);

        int maxW = Math.min(getResources().getDisplayMetrics().widthPixels, ui.dp(640));
        FrameLayout wrap = new FrameLayout(this);
        wrap.addView(page, new FrameLayout.LayoutParams(maxW, -2, Gravity.CENTER_HORIZONTAL));
        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(s.bg);
        scroll.addView(wrap, new ViewGroupLayout().match());

        LinearLayout shell = ui.column();
        shell.setBackgroundColor(s.bg);
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        shell.addView(bottomNavigation(), new LinearLayout.LayoutParams(-1, ui.dp(66)));
        setContentView(shell);
        final int fy = keep;
        scroll.post(new Runnable() {
            @Override
            public void run() {
                scroll.scrollTo(0, fy);
            }
        });
        if (!store.methodChosen() && !askedMethod) {
            askedMethod = true;
            scroll.post(new Runnable() {
                @Override
                public void run() {
                    activation().chooser();
                }
            });
        }
    }

    /** Premium Kyto dashboard, built with native Android views and wired to the existing screens. */
    private View heroPanel() {
        LinearLayout root = ui.column();
        root.setPadding(0, 0, 0, ui.dp(8));

        LinearLayout banner = ui.column();
        banner.setPadding(ui.dp(18), ui.dp(20), ui.dp(18), ui.dp(18));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF303B9D, 0xFF20245F, 0xFF171A43});
        bg.setCornerRadius(ui.dp(18));
        bg.setStroke(ui.dp(1), 0xFF747CFF);
        banner.setBackground(bg);

        LinearLayout top = ui.row();
        TextView brand = ui.text("KYTO  /  GAMING CONTROL", 11, 0xFFC7CCFF);
        brand.setTypeface(s.head);
        brand.setLetterSpacing(0.12f);
        top.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        TextView version = ui.text("PRO 3", 11, 0xFFFFFFFF);
        version.setTypeface(s.head);
        version.setPadding(ui.dp(9), ui.dp(5), ui.dp(9), ui.dp(5));
        version.setBackground(s.plain(0xFF535FE0, 0xFF9298FF));
        top.addView(version);
        banner.addView(top);

        TextView title = ui.text("YOUR GAME.\nYOUR CONTROLS.", 27, 0xFFFFFFFF);
        title.setTypeface(s.head);
        title.setLetterSpacing(0.025f);
        title.setPadding(0, ui.dp(18), 0, ui.dp(5));
        banner.addView(title);

        TextView copy = ui.text("Precision mouse and keyboard mapping,\nwith profiles made for the way you play.", 13, 0xFFD8DBFF);
        copy.setLineSpacing(ui.dp(2), 1.05f);
        banner.addView(copy);

        LinearLayout state = ui.row();
        TextView dot = ui.text(OverlayService.running ? "●" : "●", 13, OverlayService.running ? s.ok : 0xFFFFC66D);
        state.addView(dot);
        TextView status = ui.text(OverlayService.running ? "  MAPPING SESSION ACTIVE" : "  SYSTEM STANDBY  ·  READY TO CONFIGURE", 10, 0xFFE7E9FF);
        status.setTypeface(s.head);
        status.setLetterSpacing(0.04f);
        state.addView(status);
        state.setPadding(0, ui.dp(16), 0, ui.dp(12));
        banner.addView(state);

        banner.addView(ui.buttons(
                ui.button(OverlayService.running ? "OPEN KEYMAP" : "START MAPPING", true, v -> {
                    if (OverlayService.running) {
                        startService(new Intent(this, OverlayService.class).setAction(OverlayService.A_EDIT_LATER));
                    } else {
                        startOrStop();
                    }
                }),
                ui.button("CONTROL SETTINGS", false, v -> {
                    selectedTab = 2;
                    build();
                })));
        root.addView(banner, new LinearLayout.LayoutParams(-1, -2));

        TextView section = ui.head("QUICK ACCESS");
        section.setPadding(ui.dp(2), ui.dp(16), 0, ui.dp(7));
        root.addView(section);
        String[][] tiles = {
                {"⌖", "KEYMAP STUDIO", "Touch layout editor", "1"},
                {"◉", "MOUSE TUNING", "Sensitivity and pointer", "2"},
                {"▣", "PROFILES", "Save and switch layouts", "3"},
                {"⌘", "MACRO LAB", "Automated input sequences", "3"}
        };
        for (int i = 0; i < tiles.length; i += 2) {
            LinearLayout line = ui.row();
            for (int j = i; j < i + 2; j++) {
                final int tab = Integer.parseInt(tiles[j][3]);
                LinearLayout tile = ui.column();
                tile.setPadding(ui.dp(12), ui.dp(12), ui.dp(10), ui.dp(12));
                tile.setBackground(s.plain(0xFF171B46, 0xFF424B9E));
                TextView glyph = ui.text(tiles[j][0], 25, s.accent2);
                glyph.setTypeface(s.head);
                tile.addView(glyph);
                TextView name = ui.text(tiles[j][1], 12, s.text);
                name.setTypeface(s.head);
                name.setPadding(0, ui.dp(7), 0, ui.dp(2));
                tile.addView(name);
                TextView desc = ui.dim(tiles[j][2]);
                desc.setTextSize(11);
                tile.addView(desc);
                tile.setOnClickListener(v -> {
                    selectedTab = tab;
                    build();
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
                lp.setMargins(ui.dp(3), ui.dp(3), ui.dp(3), ui.dp(3));
                line.addView(tile, lp);
            }
            root.addView(line);
        }
        return root;
    }

    private LinearLayout bottomNavigation() {
        LinearLayout bar = ui.row();
        bar.setPadding(ui.dp(7), ui.dp(6), ui.dp(7), ui.dp(6));
        bar.setBackgroundColor(0xFF171C50);
        String[] labels = {"⌂\\nGAME", "⌘\\nKEYMAP", "⚙\\nSETTING", "◉\\nPROFILE"};
        for (int i = 0; i < labels.length; i++) {
            final int tab = i;
            TextView item = ui.text(labels[i], 12, i == selectedTab ? 0xFFFFFFFF : 0xFFB8BCEB);
            item.setTypeface(s.head);
            item.setGravity(Gravity.CENTER);
            item.setLineSpacing(0, 0.95f);
            item.setBackground(s.plain(i == selectedTab ? 0xFF5965F5 : 0xFF252B70,
                    i == selectedTab ? 0xFF9A9EFF : 0xFF414A9A));
            item.setPadding(ui.dp(3), ui.dp(4), ui.dp(3), ui.dp(4));
            item.setOnClickListener(v -> {
                if (selectedTab != tab) {
                    selectedTab = tab;
                    build();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
            lp.setMargins(ui.dp(3), 0, ui.dp(3), 0);
            bar.addView(item, lp);
        }
        return bar;
    }

    private View keymapStudioPanel() {
        LinearLayout p = ui.panel("Keymap studio");
        p.addView(ui.dim("Buka editor overlay Kyto untuk menempatkan titik sentuh dan mengatur kontrol game. Mesin pemetaan yang sudah ada tetap digunakan."));
        p.addView(ui.button("BUKA EDITOR KEYMAP", true, v -> {
            if (!OverlayService.running) {
                toast(T.s("Press Start first"));
                return;
            }
            startService(new Intent(this, OverlayService.class).setAction(OverlayService.A_EDIT_LATER));
        }), new LinearLayout.LayoutParams(-1, -2));
        p.addView(ui.gap(12));
        String[][] tools = {
                {"☝", "Sentuh", "Tap dan tombol aksi"},
                {"↗", "Geser", "Gerakan swipe"},
                {"↕", "Gulir Mouse", "Scroll mouse"},
                {"⌘", "Makro", "Rangkaian input otomatis"},
                {"✥", "Joystick", "Gerakan WASD"},
                {"⊕", "Tampilan FPS", "Area bidik dan kontrol"},
                {"◎", "Lihat Bebas", "Kontrol pandangan"},
                {"◉", "Pilih Mouse", "Tombol mouse"}
        };
        for (int i = 0; i < tools.length; i += 2) {
            LinearLayout r = ui.row();
            for (int j = i; j < Math.min(i + 2, tools.length); j++) {
                LinearLayout tile = ui.column();
                tile.setGravity(Gravity.CENTER);
                tile.setPadding(ui.dp(8), ui.dp(12), ui.dp(8), ui.dp(12));
                tile.setBackground(s.plain(0xFF20265A, 0xFF747BFF));
                TextView glyph = ui.text(tools[j][0], 26, 0xFFE9E8FF);
                glyph.setGravity(Gravity.CENTER);
                tile.addView(glyph);
                TextView name = ui.text(tools[j][1], 14, s.text);
                name.setTypeface(s.head);
                name.setGravity(Gravity.CENTER);
                tile.addView(name);
                TextView detail = ui.dim(tools[j][2]);
                detail.setGravity(Gravity.CENTER);
                tile.addView(detail);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
                lp.setMargins(ui.dp(4), ui.dp(4), ui.dp(4), ui.dp(4));
                r.addView(tile, lp);
            }
            p.addView(r);
        }
        p.addView(ui.dim("Catatan: pilihan komponen di atas adalah panduan visual. Penempatan dan pengikatan tombol dilakukan melalui editor overlay yang aktif."));
        return p;
    }

    /** Tiny helper so that the scroll child gets MATCH_PARENT x WRAP_CONTENT. */
    private static final class ViewGroupLayout {
        android.view.ViewGroup.LayoutParams match() {
            return new android.view.ViewGroup.LayoutParams(-1, -2);
        }
    }

    // ---------------------------------------------------------------- panels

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
                ui.button(T.s("Change method"), true, v -> activation().chooser()),
                ui.button(T.s("Setup steps"), false, v -> activation().steps(backend.method()))));
        return p;
    }

    private View permissionPanel() {
        LinearLayout p = ui.panel(T.s("Permissions"));
        boolean ov = Settings.canDrawOverlays(this);
        LinearLayout r1 = ui.row();
        Ui.Status s1 = ui.status(ov ? 2 : 0, ov ? T.s("Display over other apps: allowed") : T.s("Display over other apps: not allowed"));
        r1.addView(s1, new LinearLayout.LayoutParams(0, -2, 1));
        if (!ov) r1.addView(ui.button(T.s("Allow"), true, v -> askOverlay()));
        p.addView(r1);
        if (Build.VERSION.SDK_INT >= 33) {
            boolean nt = checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
            p.addView(ui.gap(6));
            LinearLayout r2 = ui.row();
            r2.addView(ui.status(nt ? 2 : 1, nt ? T.s("Notifications: allowed") : T.s("Notifications: not allowed")), new LinearLayout.LayoutParams(0, -2, 1));
            if (!nt) r2.addView(ui.button(T.s("Allow"), false, v -> requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 5)));
            p.addView(r2);
        }
        return p;
    }

    private void askOverlay() {
        try {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
        } catch (Throwable t) {
            toast(t.getMessage());
        }
    }

    private View playPanel() {
        LinearLayout p = ui.panel(T.s("Play"));
        playStatus = ui.text("", 14, s.text);
        playStatus.setPadding(0, 0, 0, ui.dp(6));
        p.addView(playStatus);
        startBtn = ui.button(T.s("Start"), true, v -> startOrStop());
        startBtn.setMinHeight(ui.dp(54));
        startBtn.setTextSize(17);
        p.addView(startBtn, new LinearLayout.LayoutParams(-1, -2));
        pauseBtn = ui.button(T.s("Pause"), false, v -> startService(new Intent(this, OverlayService.class).setAction(OverlayService.A_PAUSE)));
        p.addView(ui.buttons(pauseBtn, ui.button(T.s("Edit layout (opens in 5 s)"), false, v -> {
            if (!OverlayService.running) {
                toast(T.s("Press Start first"));
                return;
            }
            startService(new Intent(this, OverlayService.class).setAction(OverlayService.A_EDIT_LATER));
        })));
        p.addView(ui.buttons(
                ui.button(T.s("Test touch"), false, v -> touchTest()),
                ui.button(T.s("Diagnostics"), false, v -> diagnostics())));
        return p;
    }

    private void startOrStop() {
        if (OverlayService.running) {
            startService(new Intent(this, OverlayService.class).setAction(OverlayService.A_STOP));
            return;
        }
        if (!Settings.canDrawOverlays(this)) {
            toast(T.s("Allow \"Display over other apps\" first"));
            askOverlay();
            return;
        }
        String m = backend.method();
        if (m.equals(Backend.M_WIRELESS)) {
            activation().chooser();
            return;
        }
        if ((m.equals(Backend.M_SHIZUKU) || m.equals(Backend.M_LEGACY)) && backend.shizukuState() != 3) {
            toast(T.s("Shizuku is not ready"));
            activation().steps(m);
            return;
        }
        if (m.equals(Backend.M_CABLE) && !backend.connected()) {
            backend.reconnect();
        }
        startForegroundService(new Intent(this, OverlayService.class).setAction(OverlayService.A_START));
    }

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
                build();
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
                        build();
                    }
                }))));
        p.addView(ui.buttons(
                ui.button(T.s("Delete"), false, v -> {
                    if (store.profiles.size() < 2) {
                        toast(T.s("Keep at least one profile"));
                        return;
                    }
                    store.profiles.remove(store.current);
                    store.current = Math.max(0, store.current - 1);
                    store.save();
                    backend.setProfile(store.cur());
                    build();
                }),
                ui.button(T.s("Export"), false, v -> {
                    ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("kyto-profile", cur.toJson()));
                    toast(T.s("Profile copied to the clipboard"));
                }),
                ui.button(T.s("Import"), false, v -> ui.ask(T.s("Paste a profile here"), "", true, t -> {
                    try {
                        Profile n = Profile.fromJson(t);
                        n.name = store.uniqueName(n.name);
                        addProfile(n);
                    } catch (RuntimeException e) {
                        toast(T.s("That is not a profile"));
                    }
                }))));
        return p;
    }

    private void addProfile(Profile n) {
        store.profiles.add(n);
        store.current = store.profiles.size() - 1;
        store.save();
        backend.setProfile(n);
        build();
    }

    private View mousePanel() {
        final Profile.Settings st = store.cur().settings;
        LinearLayout p = ui.panel(T.s("Mouse"));
        p.addView(ui.slider(T.s("Look sensitivity X"), 0.1, 5, st.sensX, 2, v -> {
            st.sensX = v;
            saveSoon();
        }));
        p.addView(ui.slider(T.s("Look sensitivity Y"), 0.1, 5, st.sensY, 2, v -> {
            st.sensY = v;
            saveSoon();
        }));
        p.addView(ui.slider(T.s("Lift the look finger after (ms)"), 50, 600, st.lookIdleMs, 0, v -> {
            st.lookIdleMs = (int) v;
            saveSoon();
        }));
        p.addView(ui.slider(T.s("Pointer speed"), 0.3, 5, st.cursorSpeed, 2, v -> {
            st.cursorSpeed = v;
            saveSoon();
        }));
        p.addView(ui.slider(T.s("Tap length (ms)"), 20, 200, st.tapMs, 0, v -> {
            st.tapMs = (int) v;
            saveSoon();
        }));
        return p;
    }

    private View keysPanel() {
        final Profile.Settings st = store.cur().settings;
        LinearLayout p = ui.panel(T.s("Keys"));
        p.addView(ui.button(T.s("Pause key") + ": " + st.pauseKey, false, v -> pickKey(T.s("Pause key"), n -> {
            st.pauseKey = n;
            saveSoon();
            build();
        })), new LinearLayout.LayoutParams(-1, -2));
        p.addView(ui.gap(6));
        p.addView(ui.button(T.s("Pointer key") + ": " + st.cursorKey, false, v -> pickKey(T.s("Pointer key"), n -> {
            st.cursorKey = n;
            saveSoon();
            build();
        })), new LinearLayout.LayoutParams(-1, -2));
        p.addView(ui.gap(6));
        p.addView(ui.button(T.s("Pointer key works as") + ": " + T.s(st.cursorMode), false, v -> {
            st.cursorMode = st.cursorMode.equals("hold") ? "toggle" : "hold";
            saveSoon();
            build();
        }), new LinearLayout.LayoutParams(-1, -2));
        return p;
    }

    private View pointerPanel() {
        final Profile.Settings st = store.cur().settings;
        LinearLayout p = ui.panel(T.s("Pointer"));
        String[] styleNames = new String[STYLES.length];
        for (int i = 0; i < STYLES.length; i++) styleNames[i] = T.s(STYLES[i]);
        p.addView(ui.button(T.s("Style") + ": " + T.s(st.cursorStyle), false, v -> ui.pick(T.s("Style"), styleNames, indexOf(STYLES, st.cursorStyle), i -> {
            st.cursorStyle = STYLES[i];
            saveSoon();
            build();
        })), new LinearLayout.LayoutParams(-1, -2));
        p.addView(ui.gap(6));
        String colourName = T.s("Other");
        String[] colourNames = new String[COLOURS.length];
        for (int i = 0; i < COLOURS.length; i++) {
            colourNames[i] = T.s(COLOURS[i][0]);
            if (COLOURS[i][1].equalsIgnoreCase(st.cursorColor)) colourName = colourNames[i];
        }
        p.addView(ui.button(T.s("Colour") + ": " + colourName, false, v -> ui.pick(T.s("Colour"), colourNames, -1, i -> {
            st.cursorColor = COLOURS[i][1];
            saveSoon();
            build();
        })), new LinearLayout.LayoutParams(-1, -2));
        p.addView(ui.slider(T.s("Size"), 12, 70, st.cursorSize, 0, v -> {
            st.cursorSize = (int) v;
            saveSoon();
        }));
        p.addView(ui.slider(T.s("Opacity"), 60, 255, st.cursorAlpha, 0, v -> {
            st.cursorAlpha = (int) v;
            saveSoon();
        }));
        return p;
    }

    private static int indexOf(String[] a, String v) {
        for (int i = 0; i < a.length; i++) if (a[i].equals(v)) return i;
        return -1;
    }

    private View optionsPanel() {
        final Profile.Settings st = store.cur().settings;
        LinearLayout p = ui.panel(T.s("Options"));
        p.addView(ui.toggle(T.s("Show the layout on the game"), st.hints, (b, on) -> {
            st.hints = on;
            saveSoon();
        }));
        p.addView(ui.toggle(T.s("Take the mouse away from Android while mapping"), st.grabMouse, (b, on) -> {
            st.grabMouse = on;
            saveSoon();
        }));
        p.addView(ui.toggle(T.s("Take the keyboard away from Android while mapping"), st.grabKeyboard, (b, on) -> {
            st.grabKeyboard = on;
            saveSoon();
        }));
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
                build();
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
        final String[] trig = {it.trigger};
        LinearLayout b = ui.column();
        final Button kb = ui.button(T.s("Key") + ": " + (key[0].isEmpty() ? "?" : key[0]), false, null);
        kb.setOnClickListener(v -> pickKey(T.s("Key"), n -> {
            key[0] = n;
            kb.setText((T.s("Key") + ": " + n).toUpperCase(java.util.Locale.ROOT));
        }));
        b.addView(kb, new LinearLayout.LayoutParams(-1, -2));
        b.addView(ui.gap(6));
        final String[] trigs = {"press", "hold", "toggle"};
        final Button tb = ui.button(T.s("Runs") + ": " + T.s(trig[0]), false, null);
        tb.setOnClickListener(v -> ui.pick(T.s("Runs"), new String[]{T.s("press"), T.s("hold"), T.s("toggle")}, indexOf(trigs, trig[0]), i -> {
            trig[0] = trigs[i];
            tb.setText((T.s("Runs") + ": " + T.s(trig[0])).toUpperCase(java.util.Locale.ROOT));
        }));
        b.addView(tb, new LinearLayout.LayoutParams(-1, -2));
        b.addView(ui.gap(8));
        b.addView(ui.dim(T.s("Script") + ":  tap x y [ms]  \u00B7  swipe x1 y1 x2 y2 [ms]  \u00B7  down x y  \u00B7  up x y  \u00B7  wait ms   (x, y = 0 .. 1)"));
        final EditText e = new EditText(this);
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
                        toast(T.s("Press a key or a mouse button"));
                        return;
                    }
                    Macro m = Macro.parse(e.getText().toString(), store.cur().settings.tapMs);
                    if (!m.errors.isEmpty()) {
                        StringBuilder sb = new StringBuilder();
                        for (String er : m.errors) sb.append(er).append('\n');
                        ui.message(T.s("Script"), sb.toString().trim(), true);
                        return;
                    }
                    it.key = key[0];
                    it.trigger = trig[0];
                    it.script = e.getText().toString();
                    if (isNew) store.cur().items.add(it);
                    store.save();
                    backend.setProfile(store.cur());
                    d[0].dismiss();
                    build();
                })));
        d[0] = ui.dialog(T.s("Macros"), b);
        d[0].show();
    }

    // ---------------------------------------------------------------- choosing a key

    /** Press the key on the real keyboard (when the server is running) or pick it from a list. */
    private void pickKey(String title, final KeyPick cb) {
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
        d[0].setOnDismissListener(di -> {
            if (backend.learner == lr) {
                backend.learner = null;
                backend.learn(false);
            }
        });
        d[0].show();
    }

    // ---------------------------------------------------------------- tests

    private void touchTest() {
        if (!backend.connected()) {
            toast(T.s("The server is not running."));
            return;
        }
        LinearLayout b = ui.column();
        b.addView(ui.dim(T.s("Press the button. The counter must go up by one although you do not touch the pad.")));
        b.addView(ui.gap(8));
        final int[] n = {0};
        final TextView count = ui.text("0", 28, s.accent);
        count.setTypeface(s.head);
        count.setGravity(Gravity.CENTER);
        final FrameLayout pad = new FrameLayout(this) {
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
        head.append("Kyto Mouse Pro ").append(VERSION).append('\n');
        head.append("Android ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append("), ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n');
        head.append("method: ").append(backend.method()).append(", connected: ").append(backend.connected()).append('\n');
        head.append("shizuku state: ").append(backend.shizukuState()).append('\n');
        head.append("last message: ").append(backend.lastLog).append("\n\n");
        Thread t = new Thread(() -> {
            final String st = backend.status();
            runOnUiThread(() -> {
                final String all = head + st;
                LinearLayout b = ui.column();
                TextView tv = ui.text(all, 12, s.text);
                tv.setTypeface(s.mono);
                tv.setTextIsSelectable(true);
                b.addView(tv);
                b.addView(ui.buttons(ui.button(T.s("Copy"), false, v -> {
                    ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("kyto-diagnostics", all));
                    toast(T.s("Copied"));
                })));
                ui.dialog(T.s("Diagnostics"), b).show();
            });
        });
        t.setDaemon(true);
        t.start();
    }

    // ---------------------------------------------------------------- theme and help

    private View themePanel() {
        LinearLayout p = ui.panel(T.s("Theme"));
        boolean blue = store.theme().equals("blue");
        p.addView(ui.buttons(
                ui.button(T.s("Black / Red"), !blue, v -> setTheme("red")),
                ui.button(T.s("Black / Blue"), blue, v -> setTheme("blue"))));
        return p;
    }

    private void setTheme(String t) {
        if (store.theme().equals(t)) return;
        store.setTheme(t);
        build();
    }

    private View helpPanel() {
        LinearLayout p = ui.panel(T.s("Help"));
        p.addView(ui.dim(T.help()));
        return p;
    }

    // ---------------------------------------------------------------- live parts

    private void refreshLive() {
        if (chip == null || actStatus == null) return;
        boolean c = backend.connected();
        chip.setText((c ? "\u25CF " + T.s("CONNECTED") : "\u25CB " + T.s("OFFLINE")));
        chip.setTextColor(c ? s.ok : s.dim);
        chip.setBackground(s.plain(s.panel, c ? s.ok : s.line));
        Backend.Info inf = backend.busy() ? new Backend.Info(1, T.s("Connecting ...")) : backend.info(backend.method());
        String extra = inf.level < 2 && backend.lastLog != null && !backend.lastLog.isEmpty() ? "\n" + backend.lastLog : "";
        actStatus.set(inf.level, inf.text + extra);

        boolean run = OverlayService.running;
        startBtn.setText((run ? T.s("Stop") : T.s("Start")).toUpperCase(java.util.Locale.ROOT));
        startBtn.setBackground(s.button(!run));
        startBtn.setTextColor(run ? s.text : s.onAccent);
        boolean paused = backend.mode == Engine.PAUSED;
        pauseBtn.setText((paused ? T.s("Resume") : T.s("Pause")).toUpperCase(java.util.Locale.ROOT));
        pauseBtn.setEnabled(run && c);
        String stt;
        if (!run) stt = T.s("Status: off");
        else if (backend.mode == Engine.GAME) stt = T.s("Status: mapping (game mode)");
        else if (backend.mode == Engine.CURSOR) stt = T.s("Status: pointer mode");
        else if (paused) stt = T.s("Status: paused");
        else stt = T.s("Connecting ...");
        playStatus.setText(stt);
    }
}
