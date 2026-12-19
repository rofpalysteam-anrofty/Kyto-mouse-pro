// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;

import org.kyto.mouse.core.Profile;

/** Drawing of the layout items and of the pointer, shared by the on-game labels and the editor. */
final class Draw {
    static final int ACCENT = 0xFF7C5CFF;
    static final int GREEN = 0xFF19E3B1;

    private Draw() {
    }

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

    /** ox, oy: where the view starts on the screen (the labels are placed in screen coordinates). */
    static void item(Canvas c, Paint p, Profile.Item it, int sw, int sh, float ox, float oy, float dp, boolean selected, int alpha) {
        if (it.type.equals("macro")) return;
        float cx = (float) (it.x * sw) - ox, cy = (float) (it.y * sh) - oy;
        float rad = (float) (it.r * Math.min(sw, sh));
        boolean tap = it.type.equals("tap");
        if (tap) rad = Math.max(rad, 22 * dp);
        int color = selected ? GREEN : 0xFFFFFFFF;

        p.setPathEffect(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(selected ? 0xFF19E3B1 : 0xFFFFFFFF);
        p.setAlpha(Math.min(255, alpha / (selected ? 4 : 6)));
        c.drawCircle(cx, cy, rad, p);

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth((selected ? 3 : 2) * dp);
        p.setColor(color);
        p.setAlpha(Math.min(255, alpha));
        if (it.type.equals("look")) p.setPathEffect(new DashPathEffect(new float[]{12 * dp, 9 * dp}, 0));
        c.drawCircle(cx, cy, rad, p);
        p.setPathEffect(null);

        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        p.setAlpha(Math.min(255, alpha));
        p.setTextAlign(Paint.Align.CENTER);
        if (it.type.equals("stick")) {
            p.setTextSize(Math.max(12 * dp, Math.min(rad * 0.28f, 22 * dp)));
            float o = rad * 0.66f, f = p.getTextSize() * 0.35f;
            c.drawText(shortName(it.up), cx, cy - o + f, p);
            c.drawText(shortName(it.down), cx, cy + o + f, p);
            c.drawText(shortName(it.left), cx - o, cy + f, p);
            c.drawText(shortName(it.right), cx + o, cy + f, p);
        } else if (it.type.equals("look")) {
            p.setTextSize(14 * dp);
            c.drawText("LOOK", cx, cy + 5 * dp, p);
        } else {
            String l = shortName(it.key);
            p.setTextSize(Math.min(rad * 0.62f, 15 * dp));
            c.drawText(l.isEmpty() ? "?" : l, cx, cy + p.getTextSize() * 0.35f, p);
            if (it.mode != null && it.mode.equals("toggle")) {
                p.setTextSize(9 * dp);
                c.drawText("toggle", cx, cy + rad - 4 * dp, p);
            }
        }
        p.setTextAlign(Paint.Align.LEFT);
    }

    static void cursor(Canvas c, Paint p, String style, int color, int alpha, float size, float x, float y, float dp) {
        p.setPathEffect(null);
        p.setColor(color);
        p.setAlpha(alpha);
        if (style.equals("dot")) {
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(x, y, size * 0.35f, p);
        } else if (style.equals("cross")) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.5f * dp);
            c.drawLine(x - size / 2, y, x + size / 2, y, p);
            c.drawLine(x, y - size / 2, x, y + size / 2, p);
        } else if (style.equals("ring")) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.5f * dp);
            c.drawCircle(x, y, size * 0.45f, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(x, y, 2 * dp, p);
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
            p.setStyle(Paint.Style.FILL);
            c.drawPath(a, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.5f * dp);
            p.setColor(0xFF000000);
            p.setAlpha(alpha);
            c.drawPath(a, p);
        }
    }
}
