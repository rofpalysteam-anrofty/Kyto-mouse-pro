// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import org.kyto.mouse.core.Profile;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/** Drawing of the layout items and of the pointer, shared by the labels over the game and the editor. */
final class Draw {
    static final int GREEN = 0xFF19E3B1;
    /** The colours offered for the labels and the pointer. */
    static final String[] SWATCHES = {"#FFFFFF", "#19E3B1", "#FF3B4E", "#22A7FF", "#FFD23F", "#FF7AC8", "#22E0FF", "#FF8A2B"};

    private static Bitmap custom;
    private static boolean customLoaded;

    private Draw() {
    }

    static int color(String hex, int fallback) {
        try {
            return android.graphics.Color.parseColor(hex);
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    // ---------------------------------------------------------------- the picture that replaces the pointer ("custom" style)

    static synchronized Bitmap customPointer(Context c) {
        if (!customLoaded) {
            customLoaded = true;
            File f = new File(c.getFilesDir(), "pointer.png");
            if (f.exists()) custom = BitmapFactory.decodeFile(f.getAbsolutePath());
        }
        return custom;
    }

    /** Reads the picture the person chose, shrinks it (at most 256 px) and keeps it in the app's private folder. */
    static synchronized boolean saveCustomPointer(Context c, android.net.Uri uri) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            InputStream in = c.getContentResolver().openInputStream(uri);
            if (in == null) return false;
            BitmapFactory.decodeStream(in, null, o);
            in.close();
            int sample = 1;
            while (o.outWidth / sample > 512 || o.outHeight / sample > 512) sample *= 2;
            o = new BitmapFactory.Options();
            o.inSampleSize = sample;
            in = c.getContentResolver().openInputStream(uri);
            if (in == null) return false;
            Bitmap b = BitmapFactory.decodeStream(in, null, o);
            in.close();
            if (b == null) return false;
            int max = Math.max(b.getWidth(), b.getHeight());
            if (max > 256) {
                float f = 256f / max;
                b = Bitmap.createScaledBitmap(b, Math.max(1, Math.round(b.getWidth() * f)), Math.max(1, Math.round(b.getHeight() * f)), true);
            }
            FileOutputStream out = new FileOutputStream(new File(c.getFilesDir(), "pointer.png"));
            b.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.close();
            custom = b;
            customLoaded = true;
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    // ---------------------------------------------------------------- the items

    static String shortName(String k) {
        if (k == null) return "";
        switch (k) {
            case "MOUSE_LEFT": return "LMB";
            case "MOUSE_RIGHT": return "RMB";
            case "MOUSE_MIDDLE": return "MMB";
            case "MOUSE_SIDE": return "M4";
            case "MOUSE_EXTRA": return "M5";
            case "WHEEL_UP": return "WHL+";
            case "WHEEL_DOWN": return "WHL-";
            case "LEFTSHIFT": case "RIGHTSHIFT": return "SHIFT";
            case "LEFTCTRL": case "RIGHTCTRL": return "CTRL";
            case "LEFTALT": case "RIGHTALT": return "ALT";
            case "SPACE": return "SPC";
            case "BACKSPACE": return "BKSP";
            case "CAPSLOCK": return "CAPS";
            case "PAGEUP": return "PGUP";
            case "PAGEDOWN": return "PGDN";
            default: return k.length() > 6 ? k.substring(0, 6) : k;
        }
    }

    /** Items that sit at a place on the screen (the others - macro, action, recoil - only have a key). */
    static boolean placed(String type) {
        return !(type.equals("macro") || type.equals("act") || type.equals("recoil"));
    }

    /** The smallest size that is still easy to hit with a finger in the editor. */
    static float radiusPx(Profile.Item it, int sw, int sh, float dp) {
        float rad = (float) (it.r * Math.min(sw, sh));
        String t = it.type;
        if (t.equals("tap") || t.equals("turbo") || t.equals("swipe")) rad = Math.max(rad, 22 * dp);
        return rad;
    }

    /**
     * ox, oy: where the view starts on the screen (the labels are placed in screen coordinates).
     * base: colour of the labels; a selected item is always green.
     */
    static void item(Canvas c, Paint p, Profile.Item it, int sw, int sh, float ox, float oy, float dp, boolean selected, int alpha, int base) {
        if (!placed(it.type)) return;
        float cx = (float) (it.x * sw) - ox, cy = (float) (it.y * sh) - oy;
        float rad = radiusPx(it, sw, sh, dp);
        int color = selected ? GREEN : base;
        String t = it.type;

        p.setPathEffect(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        p.setAlpha(Math.min(255, alpha / (selected ? 4 : 7)));
        c.drawCircle(cx, cy, rad, p);

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth((selected ? 3 : 2) * dp);
        p.setColor(color);
        p.setAlpha(Math.min(255, alpha));
        if (t.equals("look") || t.equals("freelook")) p.setPathEffect(new DashPathEffect(new float[]{12 * dp, 9 * dp}, 0));
        c.drawCircle(cx, cy, rad, p);
        p.setPathEffect(null);

        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        p.setAlpha(Math.min(255, alpha));
        p.setTextAlign(Paint.Align.CENTER);

        if (t.equals("stick")) {
            p.setTextSize(Math.max(12 * dp, Math.min(rad * 0.28f, 22 * dp)));
            float o = rad * 0.66f, f = p.getTextSize() * 0.35f;
            c.drawText(shortName(it.up), cx, cy - o + f, p);
            c.drawText(shortName(it.down), cx, cy + o + f, p);
            c.drawText(shortName(it.left), cx - o, cy + f, p);
            c.drawText(shortName(it.right), cx + o, cy + f, p);
        } else if (t.equals("look")) {
            p.setTextSize(14 * dp);
            c.drawText("LOOK", cx, cy + 5 * dp, p);
        } else if (t.equals("freelook")) {
            p.setTextSize(13 * dp);
            c.drawText("FREE", cx, cy - 2 * dp, p);
            p.setTextSize(Math.min(rad * 0.4f, 14 * dp));
            c.drawText(shortName(it.key), cx, cy + 14 * dp, p);
        } else if (t.equals("wheel")) {
            arrow(c, p, cx, cy - rad * 0.45f, rad * 0.22f, true);
            arrow(c, p, cx, cy + rad * 0.45f, rad * 0.22f, false);
            p.setTextSize(Math.min(rad * 0.3f, 13 * dp));
            c.drawText("WHEEL", cx, cy + p.getTextSize() * 0.35f, p);
        } else if (t.equals("aim")) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.5f * dp);
            c.drawLine(cx - rad * 0.5f, cy, cx + rad * 0.5f, cy, p);
            c.drawLine(cx, cy - rad * 0.5f, cx, cy + rad * 0.5f, p);
            p.setStyle(Paint.Style.FILL);
            p.setTextSize(Math.min(rad * 0.3f, 13 * dp));
            c.drawText("AIM " + shortName(it.key), cx, cy - rad * 0.62f, p);
        } else {
            String l = shortName(it.key);
            p.setTextSize(Math.min(rad * 0.62f, 15 * dp));
            c.drawText(l.isEmpty() ? "?" : l, cx, cy + p.getTextSize() * 0.35f, p);
            if (t.equals("tap") && "toggle".equals(it.mode)) {
                p.setTextSize(9 * dp);
                c.drawText("toggle", cx, cy + rad - 4 * dp, p);
            } else if (t.equals("turbo")) {
                p.setTextSize(9 * dp);
                c.drawText("AUTO", cx, cy + rad - 4 * dp, p);
            }
        }

        if (t.equals("swipe")) {
            float ex = (float) (it.x2 * sw) - ox, ey = (float) (it.y2 * sh) - oy;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.5f * dp);
            p.setColor(color);
            p.setAlpha(Math.min(255, alpha));
            c.drawLine(cx, cy, ex, ey, p);
            float ang = (float) Math.atan2(ey - cy, ex - cx);
            float a = 11 * dp;
            Path head = new Path();
            head.moveTo(ex, ey);
            head.lineTo(ex - a * (float) Math.cos(ang - 0.45), ey - a * (float) Math.sin(ang - 0.45));
            head.moveTo(ex, ey);
            head.lineTo(ex - a * (float) Math.cos(ang + 0.45), ey - a * (float) Math.sin(ang + 0.45));
            c.drawPath(head, p);
            c.drawCircle(ex, ey, (selected ? 13 : 8) * dp, p);
        }
        p.setTextAlign(Paint.Align.LEFT);
    }

    private static void arrow(Canvas c, Paint p, float x, float y, float s, boolean up) {
        Path a = new Path();
        float d = up ? -1 : 1;
        a.moveTo(x, y + d * s);
        a.lineTo(x - s, y - d * s);
        a.lineTo(x + s, y - d * s);
        a.close();
        p.setStyle(Paint.Style.FILL);
        c.drawPath(a, p);
    }

    // ---------------------------------------------------------------- the pointer

    static void cursor(Canvas c, Paint p, String style, int color, int alpha, float size, float x, float y, float dp, Bitmap img) {
        p.setPathEffect(null);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeCap(Paint.Cap.ROUND);
        int shadow = Math.min(alpha, 255) * 90 / 255;
        if (style.equals("custom") && img != null) {
            float w = size, h = size * img.getHeight() / Math.max(1, img.getWidth());
            p.setStyle(Paint.Style.FILL);
            p.setColor(color);
            p.setAlpha(alpha);
            c.drawBitmap(img, null, new RectF(x, y, x + w, y + h), p);
        } else if (style.equals("dot")) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF000000);
            p.setAlpha(shadow);
            c.drawCircle(x + dp, y + 1.5f * dp, size * 0.3f, p);
            p.setColor(color);
            p.setAlpha(alpha);
            c.drawCircle(x, y, size * 0.3f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.2f * dp);
            p.setColor(0xFF000000);
            p.setAlpha(alpha * 160 / 255);
            c.drawCircle(x, y, size * 0.3f, p);
        } else if (style.equals("cross")) {
            for (int pass = 0; pass < 2; pass++) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(pass == 0 ? 4f * dp : 2f * dp);
                p.setColor(pass == 0 ? 0xFF000000 : color);
                p.setAlpha(pass == 0 ? shadow : alpha);
                float g = size * 0.14f;
                c.drawLine(x - size / 2, y, x - g, y, p);
                c.drawLine(x + g, y, x + size / 2, y, p);
                c.drawLine(x, y - size / 2, x, y - g, p);
                c.drawLine(x, y + g, x, y + size / 2, p);
            }
        } else if (style.equals("ring")) {
            for (int pass = 0; pass < 2; pass++) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(pass == 0 ? 4f * dp : 2f * dp);
                p.setColor(pass == 0 ? 0xFF000000 : color);
                p.setAlpha(pass == 0 ? shadow : alpha);
                c.drawCircle(x, y, size * 0.42f, p);
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(color);
            p.setAlpha(alpha);
            c.drawCircle(x, y, Math.max(1.5f * dp, size * 0.07f), p);
        } else {
            Path a = new Path();
            a.moveTo(x, y);
            a.lineTo(x, y + size);
            a.lineTo(x + size * 0.28f, y + size * 0.78f);
            a.lineTo(x + size * 0.5f, y + size * 1.12f);
            a.lineTo(x + size * 0.66f, y + size * 1.04f);
            a.lineTo(x + size * 0.45f, y + size * 0.72f);
            a.lineTo(x + size * 0.78f, y + size * 0.72f);
            a.close();
            Path sh = new Path();
            a.offset(0, 0, sh);
            sh.offset(1.2f * dp, 1.8f * dp);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF000000);
            p.setAlpha(shadow);
            c.drawPath(sh, p);
            p.setColor(color);
            p.setAlpha(alpha);
            c.drawPath(a, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f * dp, size * 0.05f));
            p.setColor(0xFF000000);
            p.setAlpha(alpha);
            c.drawPath(a, p);
        }
    }
}
