// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

/**
 * The first screen: three ways to use the app. "Mobile PC" is the mouse and keyboard screen (keymap, pointer, profiles), "Gamespace" is the
 * game lobby with tools, side panels and floating music, "Rofpalys" is the music player of your own Rofpalys server, built in. Opens in
 * landscape. The person can let the app skip this screen next time (Rofpalys is never the "last choice": it is its own app).
 */
public class StartActivity extends Activity {
    private Store store;
    private float d;

    private int dp(float v) {
        return Math.round(v * d);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        d = getResources().getDisplayMetrics().density;
        store = Store.get(this);
        Window w = getWindow();
        w.setStatusBarColor(Color.BLACK);
        w.setNavigationBarColor(Color.BLACK);
        w.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        if (!getIntent().getBooleanExtra("choose", false) && store.flag("start_skip", false)) {
            go("gs".equals(store.str("start_last", "pc")), true);
            return;
        }
        build();
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        build();
    }

    @Override
    protected void onResume() {
        super.onResume();
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    private void go(boolean gamespace, boolean closeThis) {
        store.setStr("start_last", gamespace ? "gs" : "pc");
        startActivity(new Intent(this, gamespace ? GamespaceActivity.class : MainActivity.class));
        if (closeThis) finish();
    }

    private TextView label(String text, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Hole.head());
        return t;
    }

    private void build() {
        FrameLayout root = new FrameLayout(this);
        root.setBackground(Hole.background(this));

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(28), dp(14), dp(28), dp(14));
        root.addView(row, new FrameLayout.LayoutParams(-1, -1));

        // ---- left: the emblem and the name
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setGravity(Gravity.CENTER);
        Hole.Emblem emblem = new Hole.Emblem(this);
        left.addView(emblem, new LinearLayout.LayoutParams(-1, 0, 1));
        TextView name = label("KYTO MOUSE PRO", 22, Hole.TEXT, true);
        name.setGravity(Gravity.CENTER);
        left.addView(name, new LinearLayout.LayoutParams(-1, -2));
        TextView sub = label(T.s("Choose how to use it"), 13, Hole.DIM, false);
        sub.setGravity(Gravity.CENTER);
        left.addView(sub, new LinearLayout.LayoutParams(-1, -2));
        row.addView(left, new LinearLayout.LayoutParams(0, -1, 4));
        emblem.setScaleX(0.6f);
        emblem.setScaleY(0.6f);
        emblem.setAlpha(0f);
        emblem.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(700).setInterpolator(new OvershootInterpolator(1.2f)).start();

        // ---- right: the two choices
        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setGravity(Gravity.CENTER_VERTICAL);
        right.setPadding(dp(26), 0, 0, 0);
        View pc = card(Hole.Icon.MOUSE, 0xFF3C8DFF, T.s("Mobile PC"), T.s("Use a mouse and keyboard in your games, like on a computer: keys and clicks become touches."), 0);
        View gs = card(Hole.Icon.PAD, Hole.AMBER, "GameSpace", T.s("The game lobby with tools, side panels over the game and a floating music player."), 1);
        View rp = card(Hole.Icon.MUSIC, 0xFF2AD18C, "Rofpalys", T.s("Your own music server as an app: type its address once, then play your songs, also in the background."), 2);
        View[] cards = {pc, gs, rp};
        for (int i = 0; i < cards.length; i++) {
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, dp(80));
            if (i < cards.length - 1) cp.bottomMargin = dp(8);
            right.addView(cards[i], cp);
        }
        for (int i = 0; i < cards.length; i++) {
            View v = cards[i];
            v.setAlpha(0f);
            v.setTranslationX(dp(60));
            v.animate().alpha(1f).translationX(0).setStartDelay(250L + i * 140L).setDuration(380).start();
        }

        // skip next time
        final boolean[] skip = {store.flag("start_skip", false)};
        LinearLayout sk = new LinearLayout(this);
        sk.setGravity(Gravity.CENTER_VERTICAL);
        sk.setPadding(0, dp(10), 0, 0);
        final View box = new View(this);
        sk.addView(box, new LinearLayout.LayoutParams(dp(20), dp(20)));
        TextView st = label(T.s("Open the last choice next time without asking"), 12.5f, Hole.DIM, false);
        st.setPadding(dp(10), 0, 0, 0);
        sk.addView(st);
        final Runnable paint = new Runnable() {
            @Override
            public void run() {
                GradientDrawable g = new GradientDrawable();
                g.setCornerRadius(dp(5));
                g.setColor(skip[0] ? Hole.AMBER : Color.TRANSPARENT);
                g.setStroke(dp(2), skip[0] ? Hole.AMBER : 0xFF6B6480);
                box.setBackground(g);
            }
        };
        paint.run();
        sk.setClickable(true);
        sk.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                skip[0] = !skip[0];
                store.setFlag("start_skip", skip[0]);
                paint.run();
            }
        });
        right.addView(sk, new LinearLayout.LayoutParams(-1, -2));
        row.addView(right, new LinearLayout.LayoutParams(0, -2, 6));

        // ---- the language button, top right
        LinearLayout lang = new LinearLayout(this);
        lang.setGravity(Gravity.CENTER_VERTICAL);
        lang.setBackground(Pick.card(this, 0xFF120C1E, Hole.EDGE, 18));
        lang.setPadding(dp(12), dp(6), dp(14), dp(6));
        ImageView gi = new ImageView(this);
        gi.setImageDrawable(new Hole.Icon(Hole.Icon.GLOBE, Hole.AMBER2));
        lang.addView(gi, new LinearLayout.LayoutParams(dp(18), dp(18)));
        TextView ln = label(T.langName(T.lang()), 13, Hole.TEXT, true);
        ln.setPadding(dp(8), 0, 0, 0);
        lang.addView(ln);
        lang.setClickable(true);
        lang.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Pick.language(StartActivity.this, new Runnable() {
                    @Override
                    public void run() {
                        recreate();
                    }
                });
            }
        });
        // ---- the background button, then the language button, top right
        final FrameLayout rootRef = root;
        FrameLayout pal = new FrameLayout(this);
        pal.setBackground(Pick.card(this, 0xFF120C1E, Hole.EDGE, 18));
        ImageView pi = new ImageView(this);
        pi.setImageDrawable(new Hole.Icon(Hole.Icon.PALETTE, Hole.AMBER2));
        pal.addView(pi, new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        pal.setClickable(true);
        pal.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Pick.backdrops(StartActivity.this, new Runnable() {
                    @Override
                    public void run() {
                        rootRef.setBackground(Hole.background(StartActivity.this));
                    }
                });
            }
        });
        LinearLayout topRight = new LinearLayout(this);
        topRight.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(dp(36), dp(36));
        pl.rightMargin = dp(8);
        topRight.addView(pal, pl);
        topRight.addView(lang, new LinearLayout.LayoutParams(-2, -2));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.END);
        lp.setMargins(0, dp(12), dp(18), 0);
        root.addView(topRight, lp);

        setContentView(root);
    }

    /** One big choice: icon in a ring, the title, a line of text and an arrow. */
    private View card(int iconKind, int accent, String title, String text, final int which) {
        LinearLayout c = new LinearLayout(this);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setPadding(dp(16), dp(6), dp(14), dp(6));
        c.setBackground(new Hole.Shape(Hole.Shape.CARD, 0xFF171022, 0xFF241238, accent, Math.max(1, dp(1.8f)), dp(22)));

        FrameLayout ring = new FrameLayout(this);
        GradientDrawable rg = new GradientDrawable();
        rg.setShape(GradientDrawable.OVAL);
        rg.setColor(0xFF0C0814);
        rg.setStroke(dp(2), accent);
        ring.setBackground(rg);
        ImageView ic = new ImageView(this);
        ic.setImageDrawable(new Hole.Icon(iconKind, accent));
        ring.addView(ic, new FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER));
        c.addView(ring, new LinearLayout.LayoutParams(dp(52), dp(52)));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(14), 0, dp(8), 0);
        col.addView(label(title.toUpperCase(Locale.ROOT), 18, Hole.TEXT, true));
        TextView t = label(text, 11.5f, Hole.DIM, false);
        t.setMaxLines(2);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        col.addView(t);
        c.addView(col, new LinearLayout.LayoutParams(0, -2, 1));

        ImageView ar = new ImageView(this);
        ar.setImageDrawable(new Hole.Icon(Hole.Icon.CHEVRON, accent));
        c.addView(ar, new LinearLayout.LayoutParams(dp(26), dp(26)));

        c.setClickable(true);
        c.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(final View v) {
                v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                        if (which == 2) startActivity(new Intent(StartActivity.this, RofpalysActivity.class));
                        else go(which == 1, false);
                    }
                }).start();
            }
        });
        return c;
    }
}
