// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.SystemClock;
import android.view.View;

/**
 * The "black hole" look of Gamespace: black and deep violet with the orange of an accretion disc, the Rofpalys vortex in the middle.
 * Colours, the shapes of bars / buttons / cards, the icons, the animated emblem and the round RAM gauge - all drawn in code.
 */
final class Hole {
    static final int AMBER = 0xFFFF8A1E, AMBER2 = 0xFFFFC04D, HOT = 0xFFFFF1D0, VIOLET = 0xFF7C3CFF, VIOLET_DIM = 0xFF2A1659, MINT = 0xFF9FF5D8,
            EDGE = 0xFF7A3E0C, DARK = 0xFF0B0813, PANEL = 0xF2090710, ROW = 0xFF14101F, TEXT = 0xFFF4F1FA, DIM = 0xFF8E88A0,
            GREEN = 0xFF35E08A, YELLOW = 0xFFFFC04D, RED = 0xFFFF4A5A, INK = 0xFF0A0710;

    private Hole() {
    }

    static Drawable background() {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFF020204, 0xFF0A0614, 0xFF030206});
        return g;
    }

    /** The backgrounds the person can choose from (texts go through T.s). */
    static final String[] BACKDROPS = {"Black hole", "Crimson", "Cyber blue", "Aurora", "Nebula"};

    /** The background the person chose (Store number "gs_bg"). */
    static Drawable background(Context c) {
        return new Backdrop(c, Store.get(c).num("gs_bg", 0));
    }

    /**
     * Five backgrounds: black + violet with an orange glow (Black hole), black + red with slanted lines (Crimson), navy + cyan with a faint
     * grid (Cyber blue), black + green and violet clouds (Aurora), purple + pink with many stars (Nebula). Everything is drawn in code.
     */
    static final class Backdrop extends Drawable {
        private static final int[][] BASE = {
                {0xFF020204, 0xFF0A0614, 0xFF030206}, {0xFF0A0204, 0xFF170409, 0xFF050102}, {0xFF010409, 0xFF04122A, 0xFF010510},
                {0xFF010806, 0xFF04120E, 0xFF010604}, {0xFF08020F, 0xFF150524, 0xFF05010A}};
        // glow A and B: colour, x, y, radius (as a share of the width)
        private static final int[] GLOW_A = {0x55FF8A1E, 0x66FF2D46, 0x5522E0FF, 0x5519E3B1, 0x55D946FF};
        private static final float[][] POS_A = {{0.78f, 0.45f, 0.55f}, {0.10f, 0.10f, 0.60f}, {0.50f, 1.00f, 0.70f}, {0.25f, 0.35f, 0.60f}, {0.50f, 0.50f, 0.65f}};
        private static final int[] GLOW_B = {0x44803CFF, 0x55B3001E, 0x443C8DFF, 0x44A07CFF, 0x44FF5C8A};
        private static final float[][] POS_B = {{0.12f, 0.95f, 0.50f}, {0.92f, 0.95f, 0.60f}, {0.92f, 0.08f, 0.45f}, {0.85f, 0.70f, 0.55f}, {0.08f, 0.10f, 0.45f}};
        private static final int[] STARS = {70, 24, 26, 46, 110};

        private final int v;
        private final float dp;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float[] star;                 // x, y (0..1), size, alpha per star
        private Shader base, a, b;
        private int w, h;

        Backdrop(Context c, int variant) {
            v = ((variant % BASE.length) + BASE.length) % BASE.length;
            dp = c.getResources().getDisplayMetrics().density;
            java.util.Random r = new java.util.Random(7919L * (v + 1));
            int n = STARS[v];
            star = new float[n * 4];
            for (int i = 0; i < n; i++) {
                star[i * 4] = r.nextFloat();
                star[i * 4 + 1] = r.nextFloat();
                star[i * 4 + 2] = 0.5f + r.nextFloat() * 1.3f;
                star[i * 4 + 3] = 0.15f + r.nextFloat() * 0.6f;
            }
        }

        @Override
        protected void onBoundsChange(Rect r) {
            w = r.width();
            h = r.height();
            if (w <= 0 || h <= 0) return;
            base = new LinearGradient(0, 0, 0, h, BASE[v], null, Shader.TileMode.CLAMP);
            a = new RadialGradient(POS_A[v][0] * w, POS_A[v][1] * h, Math.max(1, POS_A[v][2] * w), GLOW_A[v], 0x00000000, Shader.TileMode.CLAMP);
            b = new RadialGradient(POS_B[v][0] * w, POS_B[v][1] * h, Math.max(1, POS_B[v][2] * w), GLOW_B[v], 0x00000000, Shader.TileMode.CLAMP);
        }

        @Override
        public void draw(Canvas c) {
            if (base == null) return;
            Rect r = getBounds();
            c.save();
            c.translate(r.left, r.top);
            p.setStyle(Paint.Style.FILL);
            p.setShader(base);
            c.drawRect(0, 0, w, h, p);
            p.setShader(a);
            c.drawRect(0, 0, w, h, p);
            p.setShader(b);
            c.drawRect(0, 0, w, h, p);
            p.setShader(null);
            if (v == 1) {                                   // slanted lines, like a racing logo
                p.setColor(0x16FF3B4E);
                p.setStrokeWidth(Math.max(1f, dp * 1.4f));
                float gap = 30f * dp;
                for (float x = -h; x < w; x += gap) c.drawLine(x, h, x + h * 0.7f, 0, p);
            } else if (v == 2) {                            // a faint grid
                p.setColor(0x1222A7FF);
                p.setStrokeWidth(Math.max(1f, dp));
                float gap = 40f * dp;
                for (float x = 0; x < w; x += gap) c.drawLine(x, 0, x, h, p);
                for (float y = 0; y < h; y += gap) c.drawLine(0, y, w, y, p);
            }
            for (int i = 0; i < star.length; i += 4) {
                p.setColor(0xFFFFFFFF);
                p.setAlpha((int) (star[i + 3] * 255));
                c.drawCircle(star[i] * w, star[i + 1] * h, star[i + 2] * dp, p);
            }
            c.restore();
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter f) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.OPAQUE;
        }
    }

    /** Colour of a number: green is good, yellow so-so, red bad (good01 = 1 is as good as it gets). */
    static int level(float good01) {
        return good01 >= 0.5f ? GREEN : (good01 >= 0.25f ? YELLOW : RED);
    }

    static Typeface head() {
        return Typeface.create("sans-serif-condensed", Typeface.BOLD);
    }

    static Drawable mark(Context c, int color) {
        Drawable d = c.getResources().getDrawable(R.drawable.rofpalys_mark, c.getTheme()).mutate();
        d.setTint(color);
        return d;
    }

    // ---------------------------------------------------------------- bars

    /** The bar at the top-left (diagonal edge on the right, going up) or bottom-left (going down). */
    static final class Bar extends Drawable {
        private final boolean top;
        private final float slant;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path shape = new Path();
        private final Path edge = new Path();

        Bar(boolean top, float slantPx, float linePx) {
            this.top = top;
            this.slant = slantPx;
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(0xE60B0814);
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeWidth(linePx);
            line.setColor(EDGE);
        }

        @Override
        protected void onBoundsChange(Rect b) {
            float w = b.width(), h = b.height();
            shape.reset();
            edge.reset();
            if (top) {
                shape.moveTo(0, 0);
                shape.lineTo(w, 0);
                shape.lineTo(w - slant, h);
                shape.lineTo(0, h);
                edge.moveTo(0, h);
                edge.lineTo(w - slant, h);
                edge.lineTo(w, 0);
            } else {
                shape.moveTo(0, 0);
                shape.lineTo(w - slant, 0);
                shape.lineTo(w, h);
                shape.lineTo(0, h);
                edge.moveTo(0, 0);
                edge.lineTo(w - slant, 0);
                edge.lineTo(w, h);
            }
            shape.close();
        }

        @Override
        public void draw(Canvas c) {
            Rect b = getBounds();
            c.save();
            c.translate(b.left, b.top);
            c.drawPath(shape, fill);
            c.drawPath(edge, line);
            c.restore();
        }

        @Override
        public void setAlpha(int a) {
            fill.setAlpha(a);
            line.setAlpha(a);
        }

        @Override
        public void setColorFilter(ColorFilter f) {
            fill.setColorFilter(f);
            line.setColorFilter(f);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    // ---------------------------------------------------------------- shapes with cut corners

    /** HEX: pointed left and right (buttons). CARD: one cut corner. PLATE: two cut corners. PARA: leans to the right (tabs, the start button). */
    static final class Shape extends Drawable {
        static final int HEX = 0, CARD = 1, PLATE = 2, PARA = 3;
        private final int kind;
        private final float stroke, cut;
        private final int fillA, fillB, lineColor;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        /** fillB != fillA makes a left-to-right gradient. */
        Shape(int kind, int fillA, int fillB, int lineColor, float strokePx, float cutPx) {
            this.kind = kind;
            this.fillA = fillA;
            this.fillB = fillB;
            this.lineColor = lineColor;
            stroke = strokePx;
            cut = cutPx;
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(fillA);
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeWidth(strokePx);
            line.setStrokeJoin(Paint.Join.MITER);
            line.setColor(lineColor);
        }

        Shape(int kind, int fillColor, int lineColor, float strokePx, float cutPx) {
            this(kind, fillColor, fillColor, lineColor, strokePx, cutPx);
        }

        @Override
        protected void onBoundsChange(Rect b) {
            float h = stroke / 2f;
            float l = b.left + h, t = b.top + h, r = b.right - h, bt = b.bottom - h;
            float mid = (t + bt) / 2f;
            path.reset();
            if (kind == HEX) {
                float c = Math.min(cut, (r - l) / 3f);
                path.moveTo(l + c, t);
                path.lineTo(r - c, t);
                path.lineTo(r, mid);
                path.lineTo(r - c, bt);
                path.lineTo(l + c, bt);
                path.lineTo(l, mid);
            } else if (kind == CARD) {
                path.moveTo(l, t);
                path.lineTo(r - cut, t);
                path.lineTo(r, t + cut);
                path.lineTo(r, bt);
                path.lineTo(l, bt);
            } else if (kind == PARA) {
                path.moveTo(l + cut, t);
                path.lineTo(r, t);
                path.lineTo(r - cut, bt);
                path.lineTo(l, bt);
            } else {
                path.moveTo(l + cut, t);
                path.lineTo(r, t);
                path.lineTo(r, bt - cut);
                path.lineTo(r - cut, bt);
                path.lineTo(l, bt);
                path.lineTo(l, t + cut);
            }
            path.close();
            if (fillA != fillB) fill.setShader(new LinearGradient(b.left, 0, b.right, 0, fillA, fillB, Shader.TileMode.CLAMP));
        }

        @Override
        public void draw(Canvas c) {
            c.drawPath(path, fill);
            if (stroke > 0) c.drawPath(path, line);
        }

        @Override
        public void setAlpha(int a) {
            fill.setAlpha(a);
            line.setAlpha(a);
        }

        @Override
        public void setColorFilter(ColorFilter f) {
            fill.setColorFilter(f);
            line.setColorFilter(f);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /** The orange-edged button (BACK, ADD ...): dark inside, orange when pressed. */
    static Drawable hexButton(float dp) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, new Shape(Shape.HEX, AMBER, AMBER2, AMBER, 2 * dp, 16 * dp));
        s.addState(new int[]{-android.R.attr.state_enabled}, new Shape(Shape.HEX, 0xFF141018, EDGE, 2 * dp, 16 * dp));
        s.addState(new int[]{}, new Shape(Shape.HEX, 0xFF120C1E, AMBER, 2 * dp, 16 * dp));
        return s;
    }

    // ---------------------------------------------------------------- icons

    /** Small icons on a 24 x 24 grid. */
    static final class Icon extends Drawable {
        static final int CHIP = 0, SIGNAL = 1, THERMO = 2, STAR = 3, CLIP = 4, NO = 5, PAD = 6, CLEAN = 7, GEAR = 8, GLOBE = 9, MUSIC = 10,
                CAMERA = 11, RECORD = 12, FAN = 13, SUN = 14, VOLUME = 15, BOLT = 16, CROSS = 17, PLUS = 18, GRID = 19, PLAY = 20, MOUSE = 21,
                EYE = 22, ROTATE = 23, HOME = 24, CHEVRON = 25, BATTERY = 26, PREV = 27, NEXT = 28, PAUSE = 29, SCREEN = 30,
                PALETTE = 31, CLOCK = 32, TAP = 33, SPEED = 34, MUTE = 35, PULSE = 36, SEARCH = 37, CLOSE = 38;
        private final int kind, color;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Icon(int kind, int color) {
            this.kind = kind;
            this.color = color;
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
        }

        private void stroke() {
            p.setStyle(Paint.Style.STROKE);
        }

        private void solid() {
            p.setStyle(Paint.Style.FILL);
        }

        private Path poly(float... xy) {
            Path q = new Path();
            for (int i = 0; i + 1 < xy.length; i += 2) {
                if (i == 0) q.moveTo(xy[i], xy[i + 1]);
                else q.lineTo(xy[i], xy[i + 1]);
            }
            q.close();
            return q;
        }

        @Override
        public void draw(Canvas c) {
            Rect b = getBounds();
            float s = Math.min(b.width(), b.height());
            if (s <= 0) return;
            float u = s / 24f;
            p.setColor(color);
            c.save();
            c.translate(b.exactCenterX() - 12f * u, b.exactCenterY() - 12f * u);
            c.scale(u, u);
            p.setStrokeWidth(2f);
            switch (kind) {
                case CHIP: {
                    stroke();
                    c.drawRect(6, 6, 18, 18, p);
                    solid();
                    c.drawRect(9.5f, 9.5f, 14.5f, 14.5f, p);
                    stroke();
                    for (int i = 0; i < 3; i++) {
                        float v = 9 + i * 3;
                        c.drawLine(v, 2, v, 6, p);
                        c.drawLine(v, 18, v, 22, p);
                        c.drawLine(2, v, 6, v, p);
                        c.drawLine(18, v, 22, v, p);
                    }
                    break;
                }
                case SIGNAL: {
                    solid();
                    c.drawCircle(12, 18, 1.8f, p);
                    stroke();
                    for (int i = 1; i <= 3; i++) {
                        float r = 4.2f * i;
                        c.drawArc(new RectF(12 - r, 18 - r, 12 + r, 18 + r), -135, 90, false, p);
                    }
                    break;
                }
                case THERMO: {
                    stroke();
                    c.drawRoundRect(new RectF(10, 3, 14, 15), 2, 2, p);
                    solid();
                    c.drawCircle(12, 18, 4f, p);
                    c.drawRect(11.2f, 7, 12.8f, 17, p);
                    stroke();
                    c.drawLine(16.5f, 6, 19.5f, 6, p);
                    c.drawLine(16.5f, 9.5f, 19.5f, 9.5f, p);
                    break;
                }
                case STAR: {
                    stroke();
                    Path star = new Path();
                    for (int i = 0; i < 16; i++) {
                        double a = Math.PI * 2 * i / 16 - Math.PI / 2;
                        float r = i % 2 == 0 ? 10.8f : 8.2f;
                        float x = 12 + (float) Math.cos(a) * r, y = 12 + (float) Math.sin(a) * r;
                        if (i == 0) star.moveTo(x, y);
                        else star.lineTo(x, y);
                    }
                    star.close();
                    c.drawPath(star, p);
                    solid();
                    Path five = new Path();
                    for (int i = 0; i < 10; i++) {
                        double a = Math.PI * 2 * i / 10 - Math.PI / 2;
                        float r = i % 2 == 0 ? 5.2f : 2.2f;
                        float x = 12 + (float) Math.cos(a) * r, y = 12.4f + (float) Math.sin(a) * r;
                        if (i == 0) five.moveTo(x, y);
                        else five.lineTo(x, y);
                    }
                    five.close();
                    c.drawPath(five, p);
                    break;
                }
                case CLIP: {
                    stroke();
                    c.drawRoundRect(new RectF(5, 4, 19, 22), 2, 2, p);
                    solid();
                    c.drawRect(9, 2, 15, 6, p);
                    stroke();
                    c.drawLine(8.5f, 11, 15.5f, 11, p);
                    c.drawLine(8.5f, 15, 15.5f, 15, p);
                    c.drawLine(8.5f, 19, 13, 19, p);
                    break;
                }
                case NO: {
                    stroke();
                    p.setStrokeWidth(2.4f);
                    c.drawCircle(12, 12, 8.6f, p);
                    c.drawLine(6.2f, 6.2f, 17.8f, 17.8f, p);
                    break;
                }
                case PAD: {
                    solid();
                    c.drawPath(poly(9, 3, 15, 3, 15, 9, 21, 9, 21, 15, 15, 15, 15, 21, 9, 21, 9, 15, 3, 15, 3, 9, 9, 9), p);
                    break;
                }
                case CLEAN: {
                    stroke();
                    c.drawArc(new RectF(5, 5, 19, 19), -30, 270, false, p);
                    solid();
                    c.drawPath(poly(19.5f, 2.5f, 19.5f, 9.5f, 12.5f, 9.5f), p);
                    break;
                }
                case GEAR: {
                    stroke();
                    c.drawCircle(12, 12, 3.2f, p);
                    c.drawCircle(12, 12, 7f, p);
                    p.setStrokeWidth(3.4f);
                    for (int i = 0; i < 8; i++) {
                        double a = Math.PI * 2 * i / 8;
                        c.drawLine(12 + (float) Math.cos(a) * 8.2f, 12 + (float) Math.sin(a) * 8.2f, 12 + (float) Math.cos(a) * 10.2f, 12 + (float) Math.sin(a) * 10.2f, p);
                    }
                    break;
                }
                case GLOBE: {
                    stroke();
                    c.drawCircle(12, 12, 9f, p);
                    c.drawOval(new RectF(8, 3, 16, 21), p);
                    c.drawLine(3, 12, 21, 12, p);
                    c.drawLine(5, 7.5f, 19, 7.5f, p);
                    c.drawLine(5, 16.5f, 19, 16.5f, p);
                    break;
                }
                case MUSIC: {
                    solid();
                    c.drawCircle(7.5f, 18, 3f, p);
                    c.drawCircle(17, 16, 3f, p);
                    stroke();
                    p.setStrokeWidth(2.2f);
                    c.drawLine(10.5f, 18, 10.5f, 5, p);
                    c.drawLine(20, 16, 20, 3, p);
                    p.setStrokeWidth(3f);
                    c.drawLine(10.5f, 5.5f, 20, 3.5f, p);
                    break;
                }
                case CAMERA: {
                    stroke();
                    c.drawRoundRect(new RectF(3, 7, 21, 20), 2.5f, 2.5f, p);
                    c.drawCircle(12, 13.5f, 3.8f, p);
                    solid();
                    c.drawRect(8, 4, 16, 7.4f, p);
                    break;
                }
                case RECORD: {
                    stroke();
                    c.drawCircle(12, 12, 9f, p);
                    solid();
                    c.drawCircle(12, 12, 4.6f, p);
                    break;
                }
                case FAN: {
                    stroke();
                    c.drawCircle(12, 12, 10.2f, p);
                    solid();
                    c.drawCircle(12, 12, 1.9f, p);
                    for (int i = 0; i < 3; i++) {
                        c.save();
                        c.rotate(i * 120f, 12, 12);
                        c.drawOval(new RectF(9.8f, 3f, 14.2f, 10.2f), p);
                        c.restore();
                    }
                    break;
                }
                case SUN: {
                    solid();
                    c.drawCircle(12, 12, 4.2f, p);
                    stroke();
                    for (int i = 0; i < 8; i++) {
                        double a = Math.PI * 2 * i / 8;
                        c.drawLine(12 + (float) Math.cos(a) * 7.2f, 12 + (float) Math.sin(a) * 7.2f, 12 + (float) Math.cos(a) * 10f, 12 + (float) Math.sin(a) * 10f, p);
                    }
                    break;
                }
                case VOLUME: {
                    solid();
                    c.drawPath(poly(3.5f, 9, 8, 9, 13, 5, 13, 19, 8, 15, 3.5f, 15), p);
                    stroke();
                    c.drawArc(new RectF(8, 7, 18, 17), -50, 100, false, p);
                    c.drawArc(new RectF(5, 3.5f, 21, 20.5f), -50, 100, false, p);
                    break;
                }
                case BOLT: {
                    solid();
                    c.drawPath(poly(13.5f, 2, 5, 13.5f, 11, 13.5f, 9.8f, 22, 19, 10, 13, 10), p);
                    break;
                }
                case CROSS: {
                    stroke();
                    c.drawCircle(12, 12, 6f, p);
                    c.drawLine(12, 2, 12, 8, p);
                    c.drawLine(12, 16, 12, 22, p);
                    c.drawLine(2, 12, 8, 12, p);
                    c.drawLine(16, 12, 22, 12, p);
                    solid();
                    c.drawCircle(12, 12, 1.4f, p);
                    break;
                }
                case PLUS: {
                    stroke();
                    p.setStrokeWidth(2.8f);
                    c.drawLine(12, 4.5f, 12, 19.5f, p);
                    c.drawLine(4.5f, 12, 19.5f, 12, p);
                    break;
                }
                case GRID: {
                    solid();
                    c.drawRoundRect(new RectF(4, 4, 10.5f, 10.5f), 1.2f, 1.2f, p);
                    c.drawRoundRect(new RectF(13.5f, 4, 20, 10.5f), 1.2f, 1.2f, p);
                    c.drawRoundRect(new RectF(4, 13.5f, 10.5f, 20), 1.2f, 1.2f, p);
                    c.drawRoundRect(new RectF(13.5f, 13.5f, 20, 20), 1.2f, 1.2f, p);
                    break;
                }
                case PLAY: {
                    solid();
                    c.drawPath(poly(7, 4, 20, 12, 7, 20), p);
                    break;
                }
                case MOUSE: {
                    stroke();
                    c.drawRoundRect(new RectF(6, 2.5f, 18, 21.5f), 6f, 6f, p);
                    c.drawLine(12, 2.5f, 12, 10, p);
                    p.setStrokeWidth(2.6f);
                    c.drawLine(12, 5, 12, 7.5f, p);
                    break;
                }
                case EYE: {
                    stroke();
                    Path e = new Path();
                    e.moveTo(2, 12);
                    e.quadTo(12, 2.5f, 22, 12);
                    e.quadTo(12, 21.5f, 2, 12);
                    c.drawPath(e, p);
                    solid();
                    c.drawCircle(12, 12, 3.2f, p);
                    break;
                }
                case ROTATE: {
                    stroke();
                    c.drawRoundRect(new RectF(8, 6.5f, 16, 17.5f), 1.6f, 1.6f, p);
                    c.drawArc(new RectF(2.5f, 2.5f, 21.5f, 21.5f), -60, 70, false, p);
                    c.drawArc(new RectF(2.5f, 2.5f, 21.5f, 21.5f), 120, 70, false, p);
                    break;
                }
                case HOME: {
                    stroke();
                    Path hp = new Path();
                    hp.moveTo(3, 11.5f);
                    hp.lineTo(12, 3.5f);
                    hp.lineTo(21, 11.5f);
                    c.drawPath(hp, p);
                    c.drawRect(6, 11, 18, 20.5f, p);
                    break;
                }
                case CHEVRON: {
                    stroke();
                    p.setStrokeWidth(3f);
                    Path cp = new Path();
                    cp.moveTo(9, 4.5f);
                    cp.lineTo(16.5f, 12);
                    cp.lineTo(9, 19.5f);
                    c.drawPath(cp, p);
                    break;
                }
                case BATTERY: {
                    stroke();
                    c.drawRoundRect(new RectF(3, 7, 19, 17), 2f, 2f, p);
                    solid();
                    c.drawRect(20, 10, 22, 14, p);
                    c.drawRect(5, 9, 13, 15, p);
                    break;
                }
                case PREV: {
                    solid();
                    c.drawRect(5, 5, 7.6f, 19, p);
                    c.drawPath(poly(19, 5, 19, 19, 8.5f, 12), p);
                    break;
                }
                case NEXT: {
                    solid();
                    c.drawRect(16.4f, 5, 19, 19, p);
                    c.drawPath(poly(5, 5, 5, 19, 15.5f, 12), p);
                    break;
                }
                case PAUSE: {
                    solid();
                    c.drawRect(6, 4.5f, 10.4f, 19.5f, p);
                    c.drawRect(13.6f, 4.5f, 18, 19.5f, p);
                    break;
                }
                case PALETTE: {
                    stroke();
                    c.drawCircle(12, 12, 9.5f, p);
                    solid();
                    c.drawCircle(8, 10, 1.5f, p);
                    c.drawCircle(12, 7, 1.5f, p);
                    c.drawCircle(16.2f, 10, 1.5f, p);
                    c.drawCircle(15.5f, 15.2f, 1.5f, p);
                    break;
                }
                case SEARCH: {
                    stroke();
                    c.drawCircle(10f, 10f, 6.4f, p);
                    c.drawLine(14.8f, 14.8f, 20.5f, 20.5f, p);
                    break;
                }
                case CLOSE: {
                    stroke();
                    c.drawLine(6f, 6f, 18f, 18f, p);
                    c.drawLine(18f, 6f, 6f, 18f, p);
                    break;
                }
                case CLOCK: {
                    stroke();
                    c.drawCircle(12, 12, 9.2f, p);
                    c.drawLine(12, 12, 12, 6.2f, p);
                    c.drawLine(12, 12, 16.2f, 14.2f, p);
                    break;
                }
                case TAP: {
                    solid();
                    c.drawCircle(12, 12, 2.6f, p);
                    stroke();
                    c.drawCircle(12, 12, 6.4f, p);
                    p.setAlpha(Math.max(70, p.getAlpha() / 2));
                    c.drawCircle(12, 12, 10f, p);
                    break;
                }
                case SPEED: {
                    stroke();
                    c.drawArc(new RectF(2.5f, 3.5f, 21.5f, 22.5f), 150, 240, false, p);
                    c.drawLine(12, 13, 16.6f, 8.2f, p);
                    solid();
                    c.drawCircle(12, 13, 1.8f, p);
                    break;
                }
                case MUTE: {
                    solid();
                    c.drawPath(poly(3, 9, 7.5f, 9, 12.5f, 5, 12.5f, 19, 7.5f, 15, 3, 15), p);
                    stroke();
                    c.drawLine(15.5f, 9.5f, 21, 15, p);
                    c.drawLine(21, 9.5f, 15.5f, 15, p);
                    break;
                }
                case PULSE: {
                    stroke();
                    Path q = new Path();
                    q.moveTo(2, 12);
                    q.lineTo(7, 12);
                    q.lineTo(9.5f, 5);
                    q.lineTo(13.5f, 19);
                    q.lineTo(16, 12);
                    q.lineTo(22, 12);
                    c.drawPath(q, p);
                    break;
                }
                default: {
                    stroke();
                    c.drawRoundRect(new RectF(2.5f, 4.5f, 21.5f, 17), 2f, 2f, p);
                    c.drawLine(8, 20.5f, 16, 20.5f, p);
                    c.drawLine(12, 17, 12, 20.5f, p);
                    break;
                }
            }
            c.restore();
        }

        @Override
        public void setAlpha(int a) {
            p.setAlpha(a);
        }

        @Override
        public void setColorFilter(ColorFilter f) {
            p.setColorFilter(f);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    // ---------------------------------------------------------------- views

    /**
     * The emblem in the middle of the lobby: a black hole with a turning accretion disc, rings, drifting sparks and the Rofpalys vortex.
     * Animates itself (about 30 pictures a second) while it is on the screen.
     */
    static final class Emblem extends View {
        private final Drawable logo;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float dp;
        private final long start = SystemClock.uptimeMillis();
        private final Matrix m = new Matrix();
        private final RectF oval = new RectF();
        private Shader halo, sweep, core, glow;
        private int shaderFor;
        private boolean live;

        Emblem(Context c) {
            super(c);
            dp = c.getResources().getDisplayMetrics().density;
            logo = mark(c, MINT);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            live = true;
            postInvalidateOnAnimation();
        }

        @Override
        protected void onDetachedFromWindow() {
            live = false;
            super.onDetachedFromWindow();
        }

        @Override
        protected void onWindowVisibilityChanged(int v) {
            super.onWindowVisibilityChanged(v);
            live = v == View.VISIBLE;
            if (live) postInvalidateOnAnimation();
        }

        private void shaders(float cx, float cy, float r) {
            int key = Math.round(r * 10);
            if (key == shaderFor && halo != null) return;
            shaderFor = key;
            halo = new RadialGradient(cx, cy, r, new int[]{0x00000000, 0x00000000, 0x55FF8A1E, 0x337C3CFF, 0x00000000},
                    new float[]{0f, 0.40f, 0.56f, 0.80f, 1f}, Shader.TileMode.CLAMP);
            sweep = new SweepGradient(cx, cy, new int[]{0x00FF8A1E, 0x44FF8A1E, 0xFFFFC04D, 0xFFFFF1D0, 0x00FF8A1E},
                    new float[]{0f, 0.35f, 0.70f, 0.80f, 1f});
            glow = new RadialGradient(cx, cy, r * 0.27f * 1.9f, 0x449FF5D8, 0x009FF5D8, Shader.TileMode.CLAMP);
            core = new RadialGradient(cx, cy, r * 0.40f, new int[]{0xFF000000, 0xFF000000, 0xFF1A0B00, 0xFFFF8A1E},
                    new float[]{0f, 0.80f, 0.93f, 1f}, Shader.TileMode.CLAMP);
        }

        @Override
        protected void onDraw(Canvas c) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float r = Math.min(getWidth(), getHeight()) / 2f - 2 * dp;
            if (r <= 20 * dp) return;
            float t = (SystemClock.uptimeMillis() - start) / 1000f;
            shaders(cx, cy, r);

            p.setStyle(Paint.Style.FILL);
            p.setShader(halo);
            c.drawCircle(cx, cy, r, p);
            p.setShader(null);

            // sparks that drift around on a tilted orbit
            p.setStyle(Paint.Style.FILL);
            c.save();
            c.rotate(-18f, cx, cy);
            for (int i = 0; i < 30; i++) {
                float f1 = (i * 0.6180339f) % 1f, f2 = (i * 0.3819660f) % 1f;
                float rad = r * (0.46f + 0.52f * f1);
                double a = i * 0.2243 + t * (0.10 + 0.34 * f2) * (i % 2 == 0 ? 1 : -1);
                float x = cx + (float) Math.cos(a) * rad, y = cy + (float) Math.sin(a) * rad * 0.34f;
                p.setColor(i % 3 == 0 ? 0xCCFFF1D0 : (i % 3 == 1 ? 0xAAFF8A1E : 0x887C3CFF));
                c.drawCircle(x, y, (0.7f + 1.5f * f2) * dp, p);
            }
            c.restore();

            // the disc, turning light (the gradient turns, the ellipse stays)
            float rot = (t * 70f) % 360f;
            m.setRotate(rot, cx, cy);
            sweep.setLocalMatrix(m);
            p.setStyle(Paint.Style.STROKE);
            p.setShader(sweep);
            c.save();
            c.rotate(-18f, cx, cy);
            oval.set(cx - r * 0.96f, cy - r * 0.28f, cx + r * 0.96f, cy + r * 0.28f);
            p.setStrokeWidth(15 * dp);
            p.setAlpha(60);
            c.drawOval(oval, p);
            p.setAlpha(255);
            p.setStrokeWidth(5.5f * dp);
            c.drawOval(oval, p);
            oval.set(cx - r * 0.80f, cy - r * 0.23f, cx + r * 0.80f, cy + r * 0.23f);
            p.setStrokeWidth(2.2f * dp);
            c.drawOval(oval, p);
            p.setShader(null);
            c.restore();

            // the hole
            p.setStyle(Paint.Style.FILL);
            p.setShader(core);
            c.drawCircle(cx, cy, r * 0.40f, p);
            p.setShader(null);

            // the front of the disc passes over the hole
            c.save();
            c.rotate(-18f, cx, cy);
            c.clipRect(cx - r, cy, cx + r, cy + r);
            p.setStyle(Paint.Style.STROKE);
            p.setShader(sweep);
            oval.set(cx - r * 0.96f, cy - r * 0.28f, cx + r * 0.96f, cy + r * 0.28f);
            p.setStrokeWidth(5.5f * dp);
            c.drawOval(oval, p);
            p.setShader(null);
            c.restore();

            // rings
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.BUTT);
            p.setColor(0xAAFF8A1E);
            p.setStrokeWidth(2f * dp);
            p.setPathEffect(new DashPathEffect(new float[]{14 * dp, 7 * dp}, 0));
            c.save();
            c.rotate(t * 14f, cx, cy);
            c.drawCircle(cx, cy, r * 0.58f, p);
            c.restore();
            p.setPathEffect(null);
            p.setColor(0x887C3CFF);
            p.setStrokeWidth(1.4f * dp);
            p.setPathEffect(new DashPathEffect(new float[]{2f * dp, 6f * dp}, 0));
            c.save();
            c.rotate(-t * 9f, cx, cy);
            c.drawCircle(cx, cy, r * 0.66f, p);
            c.restore();
            p.setPathEffect(null);
            p.setColor(0xFFFFC04D);
            p.setStrokeWidth(3f * dp);
            oval.set(cx - r * 0.50f, cy - r * 0.50f, cx + r * 0.50f, cy + r * 0.50f);
            for (int i = 0; i < 3; i++) c.drawArc(oval, t * 40f + i * 120f, 38f, false, p);

            // the vortex of Rofpalys
            float q = r * 0.27f;
            p.setStyle(Paint.Style.FILL);
            p.setShader(glow);
            c.drawCircle(cx, cy, q * 1.9f, p);
            p.setShader(null);
            c.save();
            c.rotate(t * 24f, cx, cy);
            logo.setBounds(Math.round(cx - q), Math.round(cy - q), Math.round(cx + q), Math.round(cy + q));
            logo.draw(c);
            c.restore();

            if (live) postInvalidateDelayed(33);
        }
    }

    /** The round gauge of the booster: 72 ticks, the lit ones show the percentage (from the bottom, clockwise), the number in the middle. */
    static final class Gauge extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float dp;
        private int percent;
        private String centre = "";

        Gauge(Context c) {
            super(c);
            dp = c.getResources().getDisplayMetrics().density;
            p.setStrokeCap(Paint.Cap.BUTT);
        }

        void set(int percent, String centre) {
            this.percent = Math.max(0, Math.min(100, percent));
            this.centre = centre;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float r = Math.min(getWidth(), getHeight()) / 2f - 3 * dp;
            if (r <= 0) return;
            p.setStyle(Paint.Style.STROKE);
            p.setColor(AMBER);
            p.setStrokeWidth(3f * dp);
            c.drawCircle(cx, cy, r, p);
            p.setStrokeWidth(1f * dp);
            p.setColor(EDGE);
            c.drawCircle(cx, cy, r * 1.03f, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF08060D);
            c.drawCircle(cx, cy, r * 0.97f, p);
            int n = 72;
            int on = Math.round(n * percent / 100f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(2f * dp, (float) (Math.PI * 2 * r * 0.80f / n * 0.55f)));
            for (int i = 0; i < n; i++) {
                double a = Math.PI / 2 + Math.PI * 2 * i / n;
                float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
                p.setColor(i < on ? AMBER : 0xFF3B3350);
                c.drawLine(cx + ca * r * 0.70f, cy + sa * r * 0.70f, cx + ca * r * 0.90f, cy + sa * r * 0.90f, p);
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(AMBER2);
            p.setTypeface(head());
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(r * 0.34f);
            c.drawText(centre, cx, cy + r * 0.12f, p);
        }
    }
}
