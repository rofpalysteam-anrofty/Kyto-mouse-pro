// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** A small dark dialog in the black-hole look: a title and a list to choose one from (languages, profiles, game options ...). */
final class Pick {
    interface OnPick {
        void picked(int index);
    }

    private Pick() {
    }

    static GradientDrawable card(Context c, int fill, int line, float radiusDp) {
        float d = c.getResources().getDisplayMetrics().density;
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radiusDp * d);
        g.setStroke(Math.max(1, Math.round(1.5f * d)), line);
        return g;
    }

    /** selected = -1 when none is marked. The dialog closes when one is chosen. */
    static Dialog show(Activity a, String title, String[] items, int selected, final OnPick cb) {
        final float d = a.getResources().getDisplayMetrics().density;
        final Dialog dlg = new Dialog(a);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(card(a, 0xFF0E0A18, Hole.AMBER, 14));
        box.setPadding(Math.round(18 * d), Math.round(14 * d), Math.round(18 * d), Math.round(10 * d));
        TextView t = new TextView(a);
        t.setText(title);
        t.setTextColor(Hole.AMBER);
        t.setTextSize(17);
        t.setTypeface(Hole.head());
        t.setPadding(0, 0, 0, Math.round(8 * d));
        box.addView(t);
        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < items.length; i++) {
            final int idx = i;
            TextView row = new TextView(a);
            boolean on = i == selected;
            row.setText((on ? "\u25CF  " : "      ") + items[i]);
            row.setTextSize(16);
            row.setTextColor(on ? Hole.AMBER2 : Hole.TEXT);
            row.setPadding(Math.round(6 * d), Math.round(11 * d), Math.round(6 * d), Math.round(11 * d));
            row.setClickable(true);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dlg.dismiss();
                    if (cb != null) cb.picked(idx);
                }
            });
            list.addView(row, new LinearLayout.LayoutParams(-1, -2));
            View line = new View(a);
            line.setBackgroundColor(0xFF241B33);
            list.addView(line, new LinearLayout.LayoutParams(-1, 1));
        }
        ScrollView sv = new ScrollView(a);
        sv.addView(list);
        int maxH = Math.round(a.getResources().getDisplayMetrics().heightPixels * 0.62f);
        box.addView(sv, new LinearLayout.LayoutParams(-1, items.length > 6 ? maxH : -2));
        TextView cancel = new TextView(a);
        cancel.setText(T.s("Cancel"));
        cancel.setTextColor(Hole.DIM);
        cancel.setTextSize(14);
        cancel.setGravity(Gravity.END);
        cancel.setPadding(0, Math.round(10 * d), Math.round(6 * d), Math.round(4 * d));
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        });
        box.addView(cancel, new LinearLayout.LayoutParams(-1, -2));
        dlg.setContentView(box);
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(Math.round(340 * d), ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dlg.show();
        return dlg;
    }

    /** The five backgrounds, each as a small picture. Choosing one saves it (Store number "gs_bg") and runs `changed`. */
    static void backdrops(final Activity a, final Runnable changed) {
        final float d = a.getResources().getDisplayMetrics().density;
        final Store store = Store.get(a);
        final Dialog dlg = new Dialog(a);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(card(a, 0xFF0E0A18, Hole.AMBER, 14));
        box.setPadding(Math.round(16 * d), Math.round(12 * d), Math.round(16 * d), Math.round(10 * d));
        TextView t = new TextView(a);
        t.setText(T.s("Background"));
        t.setTextColor(Hole.AMBER);
        t.setTextSize(17);
        t.setTypeface(Hole.head());
        t.setPadding(0, 0, 0, Math.round(8 * d));
        box.addView(t);
        LinearLayout row = new LinearLayout(a);
        int now = store.num("gs_bg", 0);
        for (int i = 0; i < Hole.BACKDROPS.length; i++) {
            final int idx = i;
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.setPadding(Math.round(5 * d), 0, Math.round(5 * d), 0);
            View pic = new View(a);
            pic.setBackground(new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{
                    new Hole.Backdrop(a, i), card(a, Color.TRANSPARENT, i == now ? Hole.AMBER2 : 0xFF3A3050, 10)}));
            col.addView(pic, new LinearLayout.LayoutParams(Math.round(104 * d), Math.round(62 * d)));
            TextView n = new TextView(a);
            n.setText(T.s(Hole.BACKDROPS[i]));
            n.setTextSize(12);
            n.setTextColor(i == now ? Hole.AMBER2 : Hole.DIM);
            n.setPadding(0, Math.round(4 * d), 0, 0);
            col.addView(n);
            col.setClickable(true);
            col.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    store.setNum("gs_bg", idx);
                    dlg.dismiss();
                    if (changed != null) changed.run();
                }
            });
            row.addView(col);
        }
        android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(row);
        box.addView(hs, new LinearLayout.LayoutParams(-1, -2));
        TextView close = new TextView(a);
        close.setText(T.s("Done"));
        close.setTextColor(Hole.DIM);
        close.setTextSize(14);
        close.setGravity(Gravity.END);
        close.setPadding(0, Math.round(10 * d), Math.round(6 * d), Math.round(4 * d));
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        });
        box.addView(close, new LinearLayout.LayoutParams(-1, -2));
        dlg.setContentView(box);
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(Math.min(Math.round(620 * d), a.getResources().getDisplayMetrics().widthPixels - Math.round(40 * d)), ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dlg.show();
    }

    /** The language list. `changed` runs after a new language is chosen (the screen rebuilds itself there). */
    static void language(final Activity a, final Runnable changed) {
        String[] names = new String[T.LANGS.length];
        int sel = 0;
        for (int i = 0; i < names.length; i++) {
            names[i] = T.LANGS[i][1];
            if (T.LANGS[i][0].equals(T.lang())) sel = i;
        }
        show(a, T.s("Language"), names, sel, new OnPick() {
            @Override
            public void picked(int index) {
                String code = T.LANGS[index][0];
                if (code.equals(T.lang())) return;
                T.set(a, code);
                if (changed != null) changed.run();
            }
        });
    }
}
