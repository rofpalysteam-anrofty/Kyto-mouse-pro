// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;

/** The look of the app: black with red, or black with blue; cut corners like a game menu. */
final class Skin {
    static final int BLACK_RED = 0, BLACK_BLUE = 1;

    final boolean blue;
    final int bg, panel, panel2, line, accent, accent2, onAccent, text, dim, ok, warn, bad;
    final float dp;
    final Typeface head, body, mono;

    static Skin of(Context c) {
        return new Skin(c, Store.get(c).theme().equals("blue"));
    }

    private Skin(Context c, boolean blue) {
        this.blue = blue;
        dp = c.getResources().getDisplayMetrics().density;
        if (!blue) {
            bg = 0xFF070709;
            panel = 0xFF140A0E;
            panel2 = 0xFF1E0E14;
            line = 0xFF5A1422;
            accent = 0xFFFF2D46;
            accent2 = 0xFFFF7A3C;
        } else {
            bg = 0xFF04060B;
            panel = 0xFF08121F;
            panel2 = 0xFF0C1C30;
            line = 0xFF11416F;
            accent = 0xFF1FA2FF;
            accent2 = 0xFF22E0FF;
        }
        onAccent = 0xFF05060A;
        text = 0xFFF1F2F6;
        dim = 0xFF8D90A0;
        ok = 0xFF19E3B1;
        warn = 0xFFFFB020;
        bad = 0xFFFF5566;
        head = Typeface.create("sans-serif-condensed", Typeface.BOLD);
        body = Typeface.create("sans-serif", Typeface.NORMAL);
        mono = Typeface.MONOSPACE;
    }

    int px(float v) {
        return Math.round(v * dp);
    }

    /** A rectangle with two cut corners (top-left and bottom-right) and an accent mark on the top edge. */
    static final class Cut extends Drawable {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mark = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final float cut, sw, markLen;
        private final boolean hasMark;

        Cut(int fillColor, int strokeColor, int markColor, float cutPx, float strokePx, float markLenPx) {
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(fillColor);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setColor(strokeColor);
            stroke.setStrokeWidth(strokePx);
            mark.setStyle(Paint.Style.STROKE);
            mark.setColor(markColor);
            mark.setStrokeWidth(strokePx * 3);
            cut = cutPx;
            sw = strokePx;
            markLen = markLenPx;
            hasMark = markColor != 0;
        }

        @Override
        protected void onBoundsChange(android.graphics.Rect b) {
            float h = sw / 2f;
            float l = b.left + h, t = b.top + h, r = b.right - h, bt = b.bottom - h;
            path.reset();
            path.moveTo(l + cut, t);
            path.lineTo(r, t);
            path.lineTo(r, bt - cut);
            path.lineTo(r - cut, bt);
            path.lineTo(l, bt);
            path.lineTo(l, t + cut);
            path.close();
        }

        @Override
        public void draw(Canvas c) {
            c.drawPath(path, fill);
            if (sw > 0) c.drawPath(path, stroke);
            if (hasMark) {
                android.graphics.Rect b = getBounds();
                float y = b.top + sw * 1.5f;
                c.drawLine(b.left + cut + sw * 2, y, b.left + cut + sw * 2 + markLen, y, mark);
            }
        }

        @Override
        public void setAlpha(int a) {
            fill.setAlpha(a);
            stroke.setAlpha(a);
            mark.setAlpha(a);
        }

        @Override
        public void setColorFilter(ColorFilter f) {
            fill.setColorFilter(f);
            stroke.setColorFilter(f);
            mark.setColorFilter(f);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    Drawable panelBg() {
        return new Cut(panel, line, accent, px(12), Math.max(1, px(1)), px(34));
    }

    Drawable plain(int fill, int stroke) {
        return new Cut(fill, stroke, 0, px(8), Math.max(1, px(1)), 0);
    }

    /** primary: filled with the accent; otherwise dark with a thin accent line. */
    Drawable button(boolean primary) {
        StateListDrawable s = new StateListDrawable();
        if (primary) {
            s.addState(new int[]{android.R.attr.state_pressed}, new Cut(accent2, accent2, 0, px(9), Math.max(1, px(1)), 0));
            s.addState(new int[]{-android.R.attr.state_enabled}, new Cut(line, line, 0, px(9), Math.max(1, px(1)), 0));
            s.addState(new int[]{}, new Cut(accent, accent, 0, px(9), Math.max(1, px(1)), 0));
        } else {
            s.addState(new int[]{android.R.attr.state_pressed}, new Cut(line, accent, 0, px(9), Math.max(1, px(1)), 0));
            s.addState(new int[]{-android.R.attr.state_enabled}, new Cut(panel, panel2, 0, px(9), Math.max(1, px(1)), 0));
            s.addState(new int[]{}, new Cut(panel2, line, 0, px(9), Math.max(1, px(1)), 0));
        }
        return s;
    }
}
