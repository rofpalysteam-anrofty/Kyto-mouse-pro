// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Locale;

/** Builds the screens in code (no XML layouts) in the look of Skin. */
final class Ui {
    interface Num {
        void value(double v);
    }

    interface Pick {
        void picked(int index);
    }

    interface Text {
        void text(String s);
    }

    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    final Context c;
    final Skin s;

    Ui(Context c) {
        this.c = c;
        this.s = Skin.of(c);
    }

    int dp(float v) {
        return s.px(v);
    }

    LinearLayout.LayoutParams lp(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    // ---------------------------------------------------------------- text

    TextView text(String t, float sp, int color) {
        TextView v = new TextView(c);
        v.setText(t);
        v.setTextSize(sp);
        v.setTextColor(color);
        v.setTypeface(s.body);
        return v;
    }

    TextView dim(String t) {
        TextView v = text(t, 13, s.dim);
        v.setLineSpacing(0, 1.15f);
        return v;
    }

    TextView head(String t) {
        TextView v = text(t.toUpperCase(Locale.ROOT), 14, s.accent);
        v.setTypeface(s.head);
        v.setLetterSpacing(0.12f);
        return v;
    }

    // ---------------------------------------------------------------- containers

    LinearLayout column() {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout row() {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    LinearLayout panel(String title) {
        LinearLayout p = column();
        p.setBackground(s.panelBg());
        p.setPadding(dp(16), dp(20), dp(16), dp(14));
        p.setLayoutParams(lp(MATCH, WRAP, 0, 0, 0, 12));
        if (title != null) {
            TextView h = head(title);
            h.setPadding(0, 0, 0, dp(8));
            p.addView(h);
        }
        return p;
    }

    View gap(int h) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(MATCH, dp(h)));
        return v;
    }

    // ---------------------------------------------------------------- controls

    Button button(String t, boolean primary, View.OnClickListener l) {
        Button b = new Button(c);
        b.setText(t.toUpperCase(Locale.ROOT));
        b.setAllCaps(false);
        b.setTypeface(s.head);
        b.setTextSize(13.5f);
        b.setLetterSpacing(0.06f);
        restyle(b, primary);
        b.setMinHeight(dp(44));
        b.setMinimumHeight(dp(44));
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(12), 0, dp(12), 0);
        b.setStateListAnimator(null);
        b.setOnClickListener(l);
        return b;
    }

    /** Filled with the accent (primary) or dark with a thin line. */
    void restyle(Button b, boolean primary) {
        int col = primary ? s.onAccent : s.text;
        b.setTextColor(new ColorStateList(new int[][]{{-android.R.attr.state_enabled}, {}}, new int[]{s.dim, col}));
        b.setBackground(s.button(primary));
    }

    /** A row of choices of the same width, one of them filled. */
    LinearLayout chips(String[] labels, int selected, final Pick cb) {
        final LinearLayout r = row();
        r.setLayoutParams(lp(MATCH, WRAP, 0, 4, 0, 4));
        final Button[] bs = new Button[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            bs[i] = button(labels[i], i == selected, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    for (int j = 0; j < bs.length; j++) restyle(bs[j], j == idx);
                    cb.picked(idx);
                }
            });
            LinearLayout.LayoutParams p = lp(0, WRAP, i == 0 ? 0 : 4, 0, 0, 0);
            p.weight = 1;
            bs[i].setLayoutParams(p);
            r.addView(bs[i]);
        }
        return r;
    }

    private static int parse(String hex) {
        try {
            return Color.parseColor(hex);
        } catch (IllegalArgumentException e) {
            return Color.WHITE;
        }
    }

    /** Small coloured squares; the chosen one has a white frame. */
    LinearLayout swatches(final String[] hex, String current, final Pick cb) {
        final LinearLayout r = row();
        r.setLayoutParams(lp(MATCH, WRAP, 0, 6, 0, 6));
        final View[] vs = new View[hex.length];
        for (int i = 0; i < hex.length; i++) {
            final int idx = i;
            vs[i] = new View(c);
            LinearLayout.LayoutParams p = lp(0, dp(34), i == 0 ? 0 : 4, 0, 0, 0);
            p.weight = 1;
            vs[i].setLayoutParams(p);
            vs[i].setBackground(swatch(parse(hex[i]), hex[i].equalsIgnoreCase(current)));
            vs[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    for (int j = 0; j < vs.length; j++) vs[j].setBackground(swatch(parse(hex[j]), j == idx));
                    cb.picked(idx);
                }
            });
            r.addView(vs[i]);
        }
        return r;
    }

    private GradientDrawable swatch(int color, boolean chosen) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(4));
        g.setStroke(dp(chosen ? 3 : 1), chosen ? 0xFFFFFFFF : s.line);
        return g;
    }

    /** Buttons side by side with the same width (they wrap onto a new line only if you add several rows). */
    LinearLayout buttons(View... vs) {
        LinearLayout r = row();
        r.setLayoutParams(lp(MATCH, WRAP, 0, 6, 0, 0));
        for (int i = 0; i < vs.length; i++) {
            vs[i].setLayoutParams(lp(0, WRAP, i == 0 ? 0 : 6, 0, 0, 0));
            ((LinearLayout.LayoutParams) vs[i].getLayoutParams()).weight = 1;
            r.addView(vs[i]);
        }
        return r;
    }

    /** A label on the left and its value on the right, above a slider. */
    LinearLayout slider(String label, double min, double max, double val, final int decimals, final Num cb) {
        LinearLayout box = column();
        box.setPadding(0, dp(6), 0, dp(2));
        LinearLayout top = row();
        final TextView name = text(label, 14, s.text);
        final TextView value = text("", 14, s.accent);
        value.setTypeface(s.head);
        top.addView(name, new LinearLayout.LayoutParams(0, WRAP, 1));
        top.addView(value);
        box.addView(top);
        final double mn = min, mx = max;
        SeekBar sb = new SeekBar(c);
        sb.setMax(1000);
        sb.setProgress((int) Math.round((Math.max(mn, Math.min(mx, val)) - mn) / (mx - mn) * 1000));
        ColorStateList acc = ColorStateList.valueOf(s.accent);
        sb.setProgressTintList(acc);
        sb.setThumbTintList(acc);
        sb.setProgressBackgroundTintList(ColorStateList.valueOf(s.line));
        value.setText(fmt(val, decimals));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int p, boolean fromUser) {
                double v = mn + (mx - mn) * p / 1000.0;
                if (decimals == 0) v = Math.round(v);
                else {
                    double f = Math.pow(10, decimals);
                    v = Math.round(v * f) / f;
                }
                value.setText(fmt(v, decimals));
                if (fromUser) cb.value(v);
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
            }
        });
        box.addView(sb, new LinearLayout.LayoutParams(MATCH, WRAP));
        return box;
    }

    private static String fmt(double v, int decimals) {
        return decimals == 0 ? String.valueOf((long) v) : String.format(Locale.US, "%." + decimals + "f", v);
    }

    LinearLayout toggle(String label, boolean on, CompoundButton.OnCheckedChangeListener l) {
        LinearLayout r = row();
        r.setPadding(0, dp(6), 0, dp(6));
        TextView t = text(label, 14, s.text);
        r.addView(t, new LinearLayout.LayoutParams(0, WRAP, 1));
        Switch sw = new Switch(c);
        sw.setChecked(on);
        int[][] st = new int[][]{{android.R.attr.state_checked}, {}};
        sw.setThumbTintList(new ColorStateList(st, new int[]{s.accent, s.dim}));
        sw.setTrackTintList(new ColorStateList(st, new int[]{s.line, s.panel2}));
        sw.setOnCheckedChangeListener(l);
        r.addView(sw);
        return r;
    }

    /** The coloured dot + text. */
    final class Status extends LinearLayout {
        private final View dot;
        private final TextView tv;

        Status(Context ctx) {
            super(ctx);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            dot = new View(ctx);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(10), dp(10));
            p.setMargins(0, 0, dp(8), 0);
            addView(dot, p);
            tv = text("", 14, s.text);
            addView(tv, new LinearLayout.LayoutParams(0, WRAP, 1));
        }

        void set(int level, String t) {
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(level >= 2 ? s.ok : (level == 1 ? s.warn : s.bad));
            dot.setBackground(g);
            tv.setText(t);
        }
    }

    Status status(int level, String t) {
        Status st = new Status(c);
        st.set(level, t);
        return st;
    }

    // ---------------------------------------------------------------- dialogs (only inside an activity)

    Dialog dialog(String title, View body) {
        final Dialog d = new Dialog(c, android.R.style.Theme_DeviceDefault_Dialog_NoActionBar);
        LinearLayout root = column();
        root.setBackground(s.panelBg());
        root.setPadding(dp(16), dp(20), dp(16), dp(14));
        LinearLayout top = row();
        TextView h = head(title);
        top.addView(h, new LinearLayout.LayoutParams(0, WRAP, 1));
        TextView x = text("\u2715", 20, s.text);
        x.setPadding(dp(14), dp(4), dp(4), dp(4));
        x.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                d.dismiss();
            }
        });
        top.addView(x);
        root.addView(top);
        root.addView(gap(8));
        ScrollView sv = new ScrollView(c);
        sv.addView(body, new ViewGroup.LayoutParams(MATCH, WRAP));
        root.addView(sv, new LinearLayout.LayoutParams(MATCH, WRAP));
        d.setContentView(root);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            DisplayMetrics dm = c.getResources().getDisplayMetrics();
            w.setLayout(Math.min(dm.widthPixels - dp(24), dp(560)), WRAP);
            w.setDimAmount(0.75f);
        }
        return d;
    }

    void message(String title, String msg, boolean mono) {
        LinearLayout b = column();
        TextView t = text(msg, mono ? 12 : 14, s.text);
        if (mono) t.setTypeface(s.mono);
        t.setTextIsSelectable(true);
        b.addView(t);
        dialog(title, b).show();
    }

    void pick(String title, String[] labels, int selected, final Pick cb) {
        LinearLayout b = column();
        final Dialog[] d = new Dialog[1];
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            Button bt = button(labels[i], i == selected, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    d[0].dismiss();
                    cb.picked(idx);
                }
            });
            bt.setLayoutParams(lp(MATCH, WRAP, 0, 3, 0, 3));
            b.addView(bt);
        }
        d[0] = dialog(title, b);
        d[0].show();
    }

    void ask(String title, String initial, boolean multiline, final Text cb) {
        LinearLayout b = column();
        final EditText e = new EditText(c);
        e.setText(initial);
        e.setTextColor(s.text);
        e.setTypeface(multiline ? s.mono : s.body);
        e.setTextSize(multiline ? 13 : 15);
        e.setBackground(s.plain(s.bg, s.line));
        e.setPadding(dp(10), dp(8), dp(10), dp(8));
        if (multiline) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            e.setMinLines(6);
            e.setGravity(Gravity.TOP);
        } else {
            e.setInputType(InputType.TYPE_CLASS_TEXT);
            e.setSingleLine(true);
        }
        e.setSelection(e.getText().length());
        b.addView(e, new LinearLayout.LayoutParams(MATCH, WRAP));
        final Dialog[] d = new Dialog[1];
        b.addView(buttons(
                button(T.s("Cancel"), false, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        d[0].dismiss();
                    }
                }),
                button(T.s("OK"), true, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        d[0].dismiss();
                        cb.text(e.getText().toString());
                    }
                })));
        d[0] = dialog(title, b);
        d[0].show();
    }
}
