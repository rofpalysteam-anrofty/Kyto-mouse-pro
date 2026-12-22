// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Gamespace: the game lobby. Games on the left, the black-hole emblem in the middle, the big "Start game" button on the right; below, the
 * tabs LOBBY / TOOLBOX / MUSIC. Starting a game starts the mouse mapping (when it is on) and the side panels, then the game.
 * Landscape only (see the manifest).
 */
public class GamespaceActivity extends Activity implements GsTools.Host {
    private static final int LOBBY = 0, TOOLBOX = 1, MUSIC = 2;

    private Backend backend;
    private Store store;
    private float d;
    private final Handler h = new Handler(Looper.getMainLooper());

    private FrameLayout body;
    private FrameLayout rootView;
    private TextView clock, topTemp, topBattery;
    private final TextView[] tabText = new TextView[3];
    private final View[] tabLine = new View[3];
    private int tab = LOBBY;
    private String chosen = "";

    // what the open tab shows and updates every second
    private GsTools.Grid grid;
    private GsTools.Strip strip;
    private Hole.Gauge gauge;
    private Hole.Emblem emblem;
    private View startButton;
    private ObjectAnimator pulse;
    private TextView mapState;
    private TextView musicState;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            update();
            h.postDelayed(this, 1000);
        }
    };

    // ------------------------------------------------------------------ Host (the tools of the Toolbox tab)

    @Override
    public Context ctx() {
        return this;
    }

    @Override
    public Backend backend() {
        return backend;
    }

    @Override
    public String pkg() {
        return chosen;
    }

    @Override
    public void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void closePanel() {
    }

    // ------------------------------------------------------------------ small view helpers

    private int dp(float v) {
        return Math.round(v * d);
    }

    private TextView label(String text, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Hole.head());
        return t;
    }

    private ImageView icon(int kind, int color, float sizeDp) {
        ImageView v = new ImageView(this);
        v.setImageDrawable(new Hole.Icon(kind, color));
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return v;
    }

    /** A round button with an icon. */
    private View round(int kind, int color, float sizeDp, View.OnClickListener l) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(Pick.card(this, 0xFF120C1E, Hole.AMBER, sizeDp / 2));
        ImageView v = new ImageView(this);
        v.setImageDrawable(new Hole.Icon(kind, color));
        f.addView(v, new FrameLayout.LayoutParams(dp(sizeDp * 0.54f), dp(sizeDp * 0.54f), Gravity.CENTER));
        f.setClickable(true);
        f.setOnClickListener(l);
        f.setMinimumWidth(dp(sizeDp));
        f.setMinimumHeight(dp(sizeDp));
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return f;
    }

    /** The orange-edged hexagon button with a text. */
    private TextView hex(String text, View.OnClickListener l) {
        TextView t = label(text.toUpperCase(Locale.ROOT), 14, Hole.AMBER, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Hole.hexButton(d));
        t.setPadding(dp(18), 0, dp(18), 0);
        t.setSingleLine(true);
        t.setClickable(true);
        t.setOnClickListener(l);
        return t;
    }

    private static String clip(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "\u2026";
    }

    private LinearLayout.LayoutParams withMargin(int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.setMargins(l, t, r, b);
        return p;
    }

    /** Full width, with a margin above. */
    private LinearLayout.LayoutParams fillWidth(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = top;
        return p;
    }

    /** An exact size with margins. */
    private LinearLayout.LayoutParams sized(int w, int h2, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h2);
        p.setMargins(l, t, r, b);
        return p;
    }

    // ------------------------------------------------------------------ the screen

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        d = getResources().getDisplayMetrics().density;
        backend = Backend.get(this);
        store = Store.get(this);
        chosen = store.str("gs_chosen", "");
        Window w = getWindow();
        w.setStatusBarColor(Color.BLACK);
        w.setNavigationBarColor(Color.BLACK);
        w.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        build();
    }

    private void immersive() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    private void build() {
        FrameLayout root = new FrameLayout(this);
        rootView = root;
        root.setBackground(Hole.background(this));
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        root.addView(page, new FrameLayout.LayoutParams(-1, -1));

        // ---- top bar
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setBackground(new Hole.Bar(true, dp(34), Math.max(1, dp(1.5f))));
        top.setPadding(dp(16), 0, dp(40), 0);
        ImageView mark = new ImageView(this);
        mark.setImageDrawable(Hole.mark(this, Hole.AMBER));
        top.addView(mark, new LinearLayout.LayoutParams(dp(26), dp(26)));
        TextView title = label("GAMESPACE", 18, Hole.TEXT, true);
        title.setPadding(dp(10), 0, 0, 0);
        top.addView(title);
        top.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        topTemp = label("--", 14, Hole.TEXT, true);
        topBattery = label("--", 14, Hole.TEXT, true);
        clock = label("--:--", 15, Hole.AMBER2, true);
        top.addView(icon(Hole.Icon.THERMO, Hole.TEXT, 16));
        top.addView(topTemp);
        top.addView(icon(Hole.Icon.BATTERY, Hole.TEXT, 18), sized(dp(18), dp(18), dp(14), 0, 0, 0));
        top.addView(topBattery);
        clock.setPadding(dp(16), 0, dp(14), 0);
        top.addView(clock);
        top.addView(round(Hole.Icon.PALETTE, Hole.AMBER2, 34, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Pick.backdrops(GamespaceActivity.this, new Runnable() {
                    @Override
                    public void run() {
                        rootView.setBackground(Hole.background(GamespaceActivity.this));
                    }
                });
            }
        }), withMargin(dp(4), 0, 0, 0));
        top.addView(round(Hole.Icon.GLOBE, Hole.AMBER2, 34, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Pick.language(GamespaceActivity.this, new Runnable() {
                    @Override
                    public void run() {
                        recreate();
                    }
                });
            }
        }), withMargin(dp(8), 0, dp(8), 0));
        top.addView(round(Hole.Icon.HOME, Hole.AMBER2, 34, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(GamespaceActivity.this, StartActivity.class).putExtra("choose", true));
                finish();
            }
        }), withMargin(0, 0, dp(8), 0));
        top.addView(hex(T.s("Mobile PC"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(GamespaceActivity.this, MainActivity.class));
            }
        }), new LinearLayout.LayoutParams(-2, dp(34)));
        page.addView(top, new LinearLayout.LayoutParams(-1, dp(46)));

        // ---- body
        body = new FrameLayout(this);
        page.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));

        // ---- bottom bar
        LinearLayout bottom = new LinearLayout(this);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.setBackground(new Hole.Bar(false, dp(34), Math.max(1, dp(1.5f))));
        bottom.setPadding(dp(16), 0, dp(34), 0);
        bottom.addView(round(Hole.Icon.PLUS, Hole.AMBER, 42, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openAdd();
            }
        }));
        LinearLayout tabs = new LinearLayout(this);
        tabs.setGravity(Gravity.CENTER);
        String[] names = {T.s("Lobby"), T.s("Toolbox"), T.s("Music")};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.setPadding(dp(22), dp(4), dp(22), 0);
            tabText[i] = label(names[i].toUpperCase(Locale.ROOT), 15, Hole.DIM, true);
            col.addView(tabText[i]);
            tabLine[i] = new View(this);
            tabLine[i].setBackgroundColor(Hole.AMBER);
            col.addView(tabLine[i], new LinearLayout.LayoutParams(dp(36), dp(3)));
            col.setClickable(true);
            col.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showTab(idx, true);
                }
            });
            tabs.addView(col);
        }
        bottom.addView(tabs, new LinearLayout.LayoutParams(0, -1, 1));
        bottom.addView(hex(T.s("Back"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        }), new LinearLayout.LayoutParams(dp(110), dp(36)));
        page.addView(bottom, new LinearLayout.LayoutParams(-1, dp(56)));

        setContentView(root);
        showTab(tab, false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        immersive();
        update();
        h.removeCallbacks(tick);
        h.postDelayed(tick, 1000);
        if (body != null) showTab(tab, false);     // the games, the mapping state or the language may have changed
    }

    @Override
    protected void onPause() {
        h.removeCallbacks(tick);
        if (pulse != null) pulse.cancel();
        super.onPause();
    }

    @Override
    public void onWindowFocusChanged(boolean has) {
        super.onWindowFocusChanged(has);
        if (has) immersive();
    }

    // ------------------------------------------------------------------ tabs

    private void showTab(int t, boolean animate) {
        tab = t;
        if (pulse != null) pulse.cancel();
        grid = null;
        strip = null;
        gauge = null;
        emblem = null;
        startButton = null;
        mapState = null;
        musicState = null;
        for (int i = 0; i < 3; i++) {
            tabText[i].setTextColor(i == t ? Hole.AMBER2 : Hole.DIM);
            tabLine[i].setVisibility(i == t ? View.VISIBLE : View.INVISIBLE);
        }
        body.removeAllViews();
        View v = t == LOBBY ? lobby() : (t == TOOLBOX ? toolbox() : music());
        body.addView(v, new FrameLayout.LayoutParams(-1, -1));
        if (animate) {
            v.setAlpha(0f);
            v.setTranslationX(dp(40));
            v.animate().alpha(1f).translationX(0).setDuration(240).start();
        }
        update();
    }

    private void update() {
        if (clock == null) return;
        GsStats s = GsStats.read(this);
        clock.setText(android.text.format.DateFormat.format("HH:mm", System.currentTimeMillis()));
        topTemp.setText(s.tempC < 0 ? "--" : Math.round(s.tempC) + "\u00B0C");
        topTemp.setTextColor(s.tempColor());
        topBattery.setText(s.battery < 0 ? "--" : s.battery + "%" + (s.charging ? "+" : ""));
        if (strip != null) strip.update();
        if (gauge != null) gauge.set(100 - s.ramPct, (100 - s.ramPct) + "%");
        if (grid != null) grid.refresh();
        if (mapState != null) showMapState();
        if (musicState != null) showMusicState();
    }

    // ------------------------------------------------------------------ LOBBY

    private View lobby() {
        List<String> games = new ArrayList<String>();
        for (String p : store.games()) if (GameLibrary.installed(this, p)) games.add(p);
        if (!games.contains(chosen)) {
            chosen = games.isEmpty() ? "" : games.get(0);
            store.setStr("gs_chosen", chosen);
        }

        LinearLayout row = new LinearLayout(this);
        row.setPadding(dp(14), dp(8), dp(14), dp(4));

        // ---- left: the list of games
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        sv.addView(list);
        if (games.isEmpty()) {
            TextView e = label(T.s("The list is empty."), 18, Hole.TEXT, true);
            e.setPadding(dp(6), dp(30), dp(6), dp(4));
            list.addView(e);
            TextView e2 = label(T.s("Tap + to add your games."), 13, Hole.DIM, false);
            e2.setPadding(dp(6), 0, dp(6), 0);
            list.addView(e2);
        }
        for (int i = 0; i < games.size(); i++) {
            View card = gameRow(games.get(i));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(58));
            lp.bottomMargin = dp(8);
            list.addView(card, lp);
            card.setAlpha(0f);
            card.setTranslationX(-dp(40));
            card.animate().alpha(1f).translationX(0).setStartDelay(i * 45L).setDuration(260).start();
        }
        row.addView(sv, new LinearLayout.LayoutParams(dp(250), -1));

        // ---- middle: the emblem
        FrameLayout mid = new FrameLayout(this);
        emblem = new Hole.Emblem(this);
        mid.addView(emblem, new FrameLayout.LayoutParams(-1, -1));
        row.addView(mid, new LinearLayout.LayoutParams(0, -1, 1));
        emblem.setScaleX(0.7f);
        emblem.setScaleY(0.7f);
        emblem.animate().scaleX(1f).scaleY(1f).setDuration(520).setInterpolator(new OvershootInterpolator(1.4f)).start();

        // ---- right: the chosen game and the big button
        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setGravity(Gravity.CENTER_VERTICAL);
        right.setPadding(dp(6), 0, dp(26), 0);
        if (chosen.isEmpty()) {
            right.addView(label(T.s("No game yet").toUpperCase(Locale.ROOT), 12, Hole.DIM, true));
            TextView t = label(T.s("Add your first game"), 22, Hole.TEXT, true);
            t.setPadding(0, dp(4), 0, dp(14));
            right.addView(t);
            right.addView(bigButton(T.s("Add games"), Hole.Icon.PLUS, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openAdd();
                }
            }), new LinearLayout.LayoutParams(-1, dp(56)));
        } else {
            right.addView(label(T.s("Selected game").toUpperCase(Locale.ROOT), 12, Hole.DIM, true));
            TextView name = label(GameLibrary.label(this, chosen), 26, Hole.TEXT, true);
            name.setMaxLines(2);
            name.setEllipsize(TextUtils.TruncateAt.END);
            name.setPadding(0, dp(2), 0, dp(4));
            right.addView(name);
            String pr = store.gameProfile(chosen);
            right.addView(label(T.s("Profile") + ": " + (pr.isEmpty() ? store.cur().name : pr), 13, Hole.AMBER2, false));
            mapState = label("", 12.5f, Hole.DIM, false);
            mapState.setPadding(0, dp(2), 0, dp(14));
            right.addView(mapState);
            startButton = bigButton(T.s("Start game"), Hole.Icon.PLAY, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startGame();
                }
            });
            right.addView(startButton, new LinearLayout.LayoutParams(-1, dp(58)));
            right.addView(switchRow(T.s("Mouse mapping"), "map", true), fillWidth(dp(14)));
            right.addView(switchRow(T.s("Side panels"), "panel", true), fillWidth(dp(4)));
            pulse = ObjectAnimator.ofPropertyValuesHolder(startButton, PropertyValuesHolder.ofFloat("scaleX", 1f, 1.035f),
                    PropertyValuesHolder.ofFloat("scaleY", 1f, 1.035f));
            pulse.setDuration(900);
            pulse.setRepeatCount(ObjectAnimator.INFINITE);
            pulse.setRepeatMode(ObjectAnimator.REVERSE);
            pulse.start();
        }
        row.addView(right, new LinearLayout.LayoutParams(dp(270), -1));
        return row;
    }

    private void showMapState() {
        String p = Launch.mappingProblem(this, backend);
        boolean map = store.flag("map", true);
        if (!map) {
            mapState.setText(T.s("Mouse mapping is off"));
            mapState.setTextColor(Hole.DIM);
        } else if (p == null) {
            mapState.setText(T.s("Mouse mapping is ready"));
            mapState.setTextColor(Hole.GREEN);
        } else {
            mapState.setText(p);
            mapState.setTextColor(Hole.YELLOW);
        }
    }

    /** The big gradient parallelogram button. */
    private View bigButton(String text, int iconKind, View.OnClickListener l) {
        LinearLayout b = new LinearLayout(this);
        b.setGravity(Gravity.CENTER);
        b.setBackground(new Hole.Shape(Hole.Shape.PARA, Hole.AMBER, Hole.AMBER2, Hole.HOT, Math.max(1, dp(1.5f)), dp(18)));
        b.addView(icon(iconKind, Hole.INK, 24));
        TextView t = label(text.toUpperCase(Locale.ROOT), 19, Hole.INK, true);
        t.setPadding(dp(10), 0, 0, 0);
        b.addView(t);
        b.setClickable(true);
        b.setOnClickListener(l);
        return b;
    }

    private View switchRow(String text, final String flag, boolean def) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = label(text, 14, Hole.TEXT, false);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        final View knob = new View(this);
        r.addView(knob, new LinearLayout.LayoutParams(dp(46), dp(24)));
        r.setPadding(0, dp(6), 0, dp(6));
        final boolean[] on = {store.flag(flag, def)};
        final Runnable paint = new Runnable() {
            @Override
            public void run() {
                GradientDrawable g = new GradientDrawable();
                g.setCornerRadius(dp(12));
                g.setColor(on[0] ? 0x66FF8A1E : 0xFF1A1426);
                g.setStroke(Math.max(1, dp(1.5f)), on[0] ? Hole.AMBER : Hole.EDGE);
                GradientDrawable dot = new GradientDrawable();
                dot.setShape(GradientDrawable.OVAL);
                dot.setColor(on[0] ? Hole.AMBER2 : Hole.DIM);
                dot.setSize(dp(14), dp(14));
                LayerDrawable ld = new LayerDrawable(new Drawable[]{g, dot});
                ld.setLayerGravity(1, (on[0] ? Gravity.END : Gravity.START) | Gravity.CENTER_VERTICAL);
                ld.setLayerInset(1, dp(5), 0, dp(5), 0);
                ld.setLayerSize(1, dp(14), dp(14));
                knob.setBackground(ld);
            }
        };
        paint.run();
        r.setClickable(true);
        r.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                on[0] = !on[0];
                store.setFlag(flag, on[0]);
                paint.run();
                if (mapState != null) showMapState();
            }
        });
        return r;
    }

    private View gameRow(final String pkg) {
        boolean sel = pkg.equals(chosen);
        LinearLayout c = new LinearLayout(this);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setPadding(dp(10), dp(4), dp(14), dp(4));
        c.setBackground(sel ? new Hole.Shape(Hole.Shape.CARD, 0xFF2A1659, 0xFF3A1E10, Hole.AMBER, Math.max(1, dp(1.5f)), dp(14))
                : new Hole.Shape(Hole.Shape.CARD, 0xFF120E1C, Hole.EDGE, Math.max(1, dp(1f)), dp(14)));
        ImageView ic = new ImageView(this);
        Drawable dr = GameLibrary.icon(this, pkg);
        if (dr != null) ic.setImageDrawable(dr);
        c.addView(ic, new LinearLayout.LayoutParams(dp(42), dp(42)));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(10), 0, 0, 0);
        TextView n = label(clip(GameLibrary.label(this, pkg), 22), 14, sel ? Hole.HOT : Hole.TEXT, true);
        n.setSingleLine(true);
        col.addView(n);
        int count = store.launches(pkg);
        long at = store.lastPlayed(pkg);
        String sub = count == 0 ? T.s("Never played") : count + " " + T.s("starts") + " \u00B7 "
                + DateUtils.getRelativeTimeSpanString(at, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE);
        TextView s = label(sub, 11, Hole.DIM, false);
        s.setSingleLine(true);
        s.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(s);
        c.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        c.setClickable(true);
        c.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (pkg.equals(chosen)) return;
                chosen = pkg;
                store.setStr("gs_chosen", pkg);
                showTab(LOBBY, false);
                if (emblem != null) {
                    emblem.setScaleX(0.86f);
                    emblem.setScaleY(0.86f);
                    emblem.animate().scaleX(1f).scaleY(1f).setDuration(380).setInterpolator(new OvershootInterpolator(2f)).start();
                }
            }
        });
        c.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                gameOptions(pkg);
                return true;
            }
        });
        return c;
    }

    private void gameOptions(final String pkg) {
        String[] items = {T.s("Choose the profile for this game"), T.s("Remove from Gamespace")};
        Pick.show(this, GameLibrary.label(this, pkg), items, -1, new Pick.OnPick() {
            @Override
            public void picked(int i) {
                if (i == 1) {
                    store.removeGame(pkg);
                    if (pkg.equals(chosen)) {
                        chosen = "";
                        store.setStr("gs_chosen", "");
                    }
                    showTab(LOBBY, false);
                } else {
                    chooseProfile(pkg);
                }
            }
        });
    }

    private void chooseProfile(final String pkg) {
        final List<String> names = new ArrayList<String>();
        names.add(T.s("selected one"));
        int sel = 0;
        String now = store.gameProfile(pkg);
        for (int i = 0; i < store.profiles.size(); i++) {
            String n = store.profiles.get(i).name;
            names.add(n);
            if (n.equals(now)) sel = i + 1;
        }
        Pick.show(this, T.s("Profile"), names.toArray(new String[0]), sel, new Pick.OnPick() {
            @Override
            public void picked(int i) {
                store.setGameProfile(pkg, i == 0 ? "" : names.get(i));
                showTab(LOBBY, false);
            }
        });
    }

    // ------------------------------------------------------------------ starting a game

    private void startGame() {
        if (chosen.isEmpty()) {
            openAdd();
            return;
        }
        final boolean map = store.flag("map", true);
        boolean panel = store.flag("panel", true);
        if ((map || panel) && !Settings.canDrawOverlays(this)) {
            askOverlay();
            return;
        }
        final String pkg = chosen;
        View e = emblem;
        Runnable go = new Runnable() {
            @Override
            public void run() {
                String problem = Launch.play(GamespaceActivity.this, backend, store, pkg, map);
                if (problem != null) toast(problem);
            }
        };
        if (e == null) {
            go.run();
            return;
        }
        e.animate().scaleX(2.4f).scaleY(2.4f).alpha(0f).setDuration(360).setInterpolator(new AccelerateInterpolator()).withEndAction(go).start();
    }

    private void askOverlay() {
        Pick.show(this, T.s("Allow \"Display over other apps\" first"), new String[]{T.s("Allow")}, -1, new Pick.OnPick() {
            @Override
            public void picked(int i) {
                try {
                    startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
                } catch (Throwable t) {
                    toast(String.valueOf(t.getMessage()));
                }
            }
        });
    }

    // ------------------------------------------------------------------ TOOLBOX

    private View toolbox() {
        LinearLayout row = new LinearLayout(this);
        row.setPadding(dp(18), dp(8), dp(18), dp(4));

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        grid = new GsTools.Grid(this, 4, 60, 11.5f);
        sv.addView(grid.view);
        row.addView(sv, new LinearLayout.LayoutParams(0, -1, 5));

        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setGravity(Gravity.CENTER_VERTICAL);
        right.setPadding(dp(22), 0, 0, 0);
        strip = new GsTools.Strip(this, 13);
        right.addView(strip.view, new LinearLayout.LayoutParams(-1, -2));
        right.addView(GsTools.sliders(this), fillWidth(dp(10)));
        gauge = new Hole.Gauge(this);
        gauge.setClickable(true);
        gauge.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                GsTools.tap(GamespaceActivity.this, "clean", new Runnable() {
                    @Override
                    public void run() {
                        update();
                    }
                });
            }
        });
        LinearLayout g = new LinearLayout(this);
        g.setGravity(Gravity.CENTER_VERTICAL);
        g.addView(gauge, new LinearLayout.LayoutParams(dp(92), dp(92)));
        LinearLayout gt = new LinearLayout(this);
        gt.setOrientation(LinearLayout.VERTICAL);
        gt.setPadding(dp(12), 0, 0, 0);
        gt.addView(label(T.s("Booster"), 16, Hole.AMBER2, true));
        gt.addView(label(T.s("Tap the ring to clean the RAM"), 12, Hole.DIM, false));
        g.addView(gt, new LinearLayout.LayoutParams(0, -2, 1));
        right.addView(g, new LinearLayout.LayoutParams(-1, -2));
        row.addView(right, new LinearLayout.LayoutParams(0, -1, 4));
        return row;
    }

    // ------------------------------------------------------------------ MUSIC

    private View music() {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        row.setPadding(dp(26), dp(10), dp(26), dp(6));

        FrameLayout badge = new FrameLayout(this);
        badge.setBackground(Pick.card(this, 0xFF120C1E, Hole.AMBER, 46));
        ImageView mi = new ImageView(this);
        mi.setImageDrawable(new Hole.Icon(Hole.Icon.MUSIC, Hole.AMBER2));
        badge.addView(mi, new FrameLayout.LayoutParams(dp(54), dp(54), Gravity.CENTER));
        row.addView(badge, new LinearLayout.LayoutParams(dp(92), dp(92)));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(26), 0, 0, 0);
        col.addView(label(T.s("Floating music"), 24, Hole.TEXT, true));
        TextView hint = label(T.s("A small player that floats over your game: song, picture, progress and buttons. Drag it anywhere, tap it to open."), 13, Hole.DIM, false);
        hint.setPadding(0, dp(2), 0, dp(10));
        col.addView(hint, new LinearLayout.LayoutParams(dp(420), -2));
        musicState = label("", 13, Hole.DIM, false);
        col.addView(musicState);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        buttons.setPadding(0, dp(12), 0, 0);
        buttons.addView(hex(MusicWidget.running ? T.s("Hide player") : T.s("Show player"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (MusicWidget.running) {
                    MusicWidget.stop(GamespaceActivity.this);
                } else {
                    String p = MusicWidget.start(GamespaceActivity.this);
                    if (p != null) {
                        toast(p);
                        if (!Settings.canDrawOverlays(GamespaceActivity.this)) askOverlay();
                    }
                }
                h.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        if (tab == MUSIC) showTab(MUSIC, false);
                    }
                }, 350);
            }
        }), new LinearLayout.LayoutParams(dp(150), dp(40)));
        LinearLayout.LayoutParams second = new LinearLayout.LayoutParams(-2, dp(40));
        second.leftMargin = dp(10);
        buttons.addView(hex(T.s("Open music app"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!Music.openPlayer(GamespaceActivity.this)) toast(T.s("Rofpalys is not installed and no other music app is chosen."));
            }
        }), second);
        if (!MusicWidget.listenerAllowed(this)) {
            LinearLayout.LayoutParams third = new LinearLayout.LayoutParams(-2, dp(40));
            third.leftMargin = dp(10);
            buttons.addView(hex(T.s("Allow song info"), new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    try {
                        startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
                    } catch (Throwable t) {
                        toast(String.valueOf(t.getMessage()));
                    }
                }
            }), third);
        }
        col.addView(buttons);

        LinearLayout keys = new LinearLayout(this);
        keys.setGravity(Gravity.CENTER_VERTICAL);
        keys.setPadding(0, dp(14), 0, 0);
        keys.addView(musicKey(Hole.Icon.PREV, "prev"), withMargin(0, 0, dp(10), 0));
        keys.addView(musicKey(Hole.Icon.PLAY, "play_pause"), withMargin(0, 0, dp(10), 0));
        keys.addView(musicKey(Hole.Icon.NEXT, "next"), withMargin(0, 0, dp(18), 0));
        keys.addView(musicKey(Hole.Icon.VOLUME, "vol_down"), withMargin(0, 0, dp(10), 0));
        keys.addView(musicKey(Hole.Icon.PLUS, "vol_up"), withMargin(0, 0, 0, 0));
        col.addView(keys);
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        return row;
    }

    private View musicKey(int kind, final String action) {
        return round(kind, Hole.AMBER2, 46, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!Music.press(GamespaceActivity.this, backend, action)) toast(T.s("That did not work"));
            }
        });
    }

    private void showMusicState() {
        boolean on = MusicWidget.running;
        musicState.setText((on ? T.s("The player is showing") : T.s("The player is hidden"))
                + (MusicWidget.listenerAllowed(this) ? "" : " \u00B7 " + T.s("song info is not allowed yet")));
        musicState.setTextColor(on ? Hole.GREEN : Hole.DIM);
    }

    // ------------------------------------------------------------------ add games

    private void openAdd() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackground(Hole.background(this));
        page.setPadding(dp(24), dp(10), dp(24), dp(8));

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView mk = new ImageView(this);
        mk.setImageDrawable(Hole.mark(this, Hole.AMBER));
        head.addView(mk, new LinearLayout.LayoutParams(dp(24), dp(24)));
        TextView t = label(T.s("Add games to Gamespace"), 19, Hole.AMBER, true);
        t.setPadding(dp(10), 0, 0, 0);
        head.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        head.addView(hex(T.s("Done"), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        }), new LinearLayout.LayoutParams(dp(110), dp(36)));
        page.addView(head, new LinearLayout.LayoutParams(-1, -2));

        final EditText search = new EditText(this);
        search.setHint(T.s("Search"));
        search.setHintTextColor(Hole.DIM);
        search.setTextColor(Hole.TEXT);
        search.setTextSize(14);
        search.setSingleLine(true);
        search.setBackground(Pick.card(this, 0xFF120E1C, Hole.EDGE, 10));
        search.setPadding(dp(12), dp(6), dp(12), dp(6));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = dp(8);
        sp.bottomMargin = dp(6);
        page.addView(search, sp);

        ScrollView sv = new ScrollView(this);
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        sv.addView(list);
        list.addView(label(T.s("Loading ..."), 15, Hole.DIM, false));
        page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));

        dlg.setContentView(page);
        dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(android.content.DialogInterface di) {
                if (chosen.isEmpty()) {
                    List<String> g = store.games();
                    if (!g.isEmpty()) {
                        chosen = g.get(0);
                        store.setStr("gs_chosen", chosen);
                    }
                }
                if (tab == LOBBY) showTab(LOBBY, false);
            }
        });
        dlg.show();
        Window w = dlg.getWindow();
        if (w != null) w.setBackgroundDrawable(new ColorDrawable(Color.BLACK));

        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<GameLibrary.App> apps = GameLibrary.launchable(GamespaceActivity.this);
                final List<Drawable> icons = new ArrayList<Drawable>();
                for (GameLibrary.App a : apps) icons.add(GameLibrary.icon(GamespaceActivity.this, a.pkg));
                h.post(new Runnable() {
                    @Override
                    public void run() {
                        if (!dlg.isShowing()) return;
                        fillAdd(list, apps, icons, "");
                        search.addTextChangedListener(new TextWatcher() {
                            @Override
                            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
                            }

                            @Override
                            public void onTextChanged(CharSequence s, int a, int b, int c) {
                            }

                            @Override
                            public void afterTextChanged(Editable e) {
                                fillAdd(list, apps, icons, e.toString());
                            }
                        });
                    }
                });
            }
        }, "kyto-apps").start();
    }

    private void fillAdd(LinearLayout list, List<GameLibrary.App> apps, List<Drawable> icons, String query) {
        list.removeAllViews();
        String q = query.trim().toLowerCase(Locale.ROOT);
        LinearLayout row = null;     // two columns
        int n = 0;
        for (int i = 0; i < apps.size(); i++) {
            GameLibrary.App a = apps.get(i);
            if (!q.isEmpty() && !a.label.toLowerCase(Locale.ROOT).contains(q) && !a.pkg.toLowerCase(Locale.ROOT).contains(q)) continue;
            if (n % 2 == 0) {
                row = new LinearLayout(this);
                list.addView(row, new LinearLayout.LayoutParams(-1, -2));
            }
            n++;
            row.addView(addCell(a, icons.get(i)), cellParams());
        }
        if (row != null && n % 2 == 1) row.addView(new View(this), cellParams());
        if (n == 0) list.addView(label(T.s("The list is empty."), 15, Hole.DIM, false));
    }

    private LinearLayout.LayoutParams cellParams() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.setMargins(dp(4), dp(3), dp(4), dp(3));
        return p;
    }

    private View addCell(final GameLibrary.App a, Drawable icon) {
        LinearLayout c = new LinearLayout(this);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setPadding(dp(10), dp(6), dp(12), dp(6));
        c.setBackground(Pick.card(this, 0xFF14101F, 0xFF241B33, 10));
        ImageView ic = new ImageView(this);
        if (icon != null) ic.setImageDrawable(icon);
        c.addView(ic, new LinearLayout.LayoutParams(dp(36), dp(36)));
        TextView n = label(clip(a.label, 30), 14, Hole.TEXT, false);
        n.setSingleLine(true);
        n.setPadding(dp(10), 0, 0, 0);
        c.addView(n, new LinearLayout.LayoutParams(0, -2, 1));
        final View radio = new View(this);
        c.addView(radio, new LinearLayout.LayoutParams(dp(20), dp(20)));
        final boolean[] on = {store.games().contains(a.pkg)};
        final Runnable paint = new Runnable() {
            @Override
            public void run() {
                GradientDrawable g = new GradientDrawable();
                g.setShape(GradientDrawable.OVAL);
                g.setColor(on[0] ? Hole.AMBER : Color.TRANSPARENT);
                g.setStroke(dp(2), on[0] ? Hole.AMBER : 0xFF6B6480);
                radio.setBackground(g);
            }
        };
        paint.run();
        c.setClickable(true);
        c.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                on[0] = !on[0];
                if (on[0]) store.addGame(a.pkg);
                else store.removeGame(a.pkg);
                paint.run();
            }
        });
        return c;
    }
}
