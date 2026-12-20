// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import org.kyto.mouse.core.Engine;
import org.kyto.mouse.core.Profile;

/** The see-through layer over the game: the labels of the layout, the mouse pointer and a small note while typing. It never takes a touch. */
final class HudView extends View {
    interface SizeListener {
        void size(int w, int h);
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;
    private final int[] loc = new int[2];
    private Profile profile;
    private float cx, cy;
    private boolean cursorVisible;
    private int mode = Engine.OFF;
    SizeListener sizeListener;

    HudView(Context c) {
        super(c);
        dp = c.getResources().getDisplayMetrics().density;
    }

    void setProfile(Profile p) {
        profile = p;
        invalidate();
    }

    void setCursor(float x, float y, boolean visible) {
        cx = x;
        cy = y;
        cursorVisible = visible;
        invalidate();
    }

    void setMode(int m) {
        mode = m;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        if (sizeListener != null && w > 0 && h > 0) sizeListener.size(w, h);
    }

    @Override
    protected void onDraw(Canvas c) {
        Profile p = profile;
        if (p == null) return;
        getLocationOnScreen(loc);
        int[] sz = Backend.realSize(getContext());
        if (p.settings.hints && mode == Engine.GAME) {
            int base = Draw.color(p.settings.hintColor, 0xFFFFFFFF);
            for (Profile.Item it : p.items) Draw.item(c, paint, it, sz[0], sz[1], loc[0], loc[1], dp, false, p.settings.hintAlpha, base);
        }
        if (mode == Engine.TYPING) {
            String t = T.s("Typing: keys go to the game. ESC to leave.");
            paint.setStyle(Paint.Style.FILL);
            paint.setTextSize(13 * dp);
            paint.setTextAlign(Paint.Align.CENTER);
            float w = paint.measureText(t) + 28 * dp;
            float x = getWidth() / 2f, y = 18 * dp;
            paint.setColor(0xFF000000);
            paint.setAlpha(200);
            c.drawRoundRect(x - w / 2, y, x + w / 2, y + 30 * dp, 8 * dp, 8 * dp, paint);
            paint.setColor(Draw.GREEN);
            paint.setAlpha(255);
            c.drawText(t, x, y + 20 * dp, paint);
            paint.setTextAlign(Paint.Align.LEFT);
        }
        if (cursorVisible && mode != Engine.PAUSED) {
            int color = Draw.color(p.settings.cursorColor, 0xFFFFFFFF);
            Draw.cursor(c, paint, p.settings.cursorStyle, color, p.settings.cursorAlpha, p.settings.cursorSize * dp, cx - loc[0], cy - loc[1], dp,
                    p.settings.cursorStyle.equals("custom") ? Draw.customPointer(getContext()) : null);
        }
    }
}
