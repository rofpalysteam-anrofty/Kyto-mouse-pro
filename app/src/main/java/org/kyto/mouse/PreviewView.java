// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import org.kyto.mouse.core.Profile;

/** Shows how the labels over the game will look with the chosen colour and clearness (two sample buttons). */
final class PreviewView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Profile.Settings st;
    private final Profile.Item a = new Profile.Item(), b = new Profile.Item();
    private final float dp;
    private final int back;

    PreviewView(Context c, Profile.Settings st, int back) {
        super(c);
        this.st = st;
        this.back = back;
        dp = c.getResources().getDisplayMetrics().density;
        a.type = "tap";
        a.key = "A";
        a.x = 0.3;
        a.y = 0.5;
        a.r = 0.3;
        b.type = "tap";
        b.key = "SPACE";
        b.x = 0.7;
        b.y = 0.5;
        b.r = 0.3;
    }

    @Override
    protected void onMeasure(int w, int h) {
        setMeasuredDimension(MeasureSpec.getSize(w), Math.round(76 * dp));
    }

    @Override
    protected void onDraw(Canvas c) {
        c.drawColor(back);
        int base = Draw.color(st.hintColor, 0xFFFFFFFF);
        Draw.item(c, paint, a, getWidth(), getHeight(), 0, 0, dp, false, st.hintAlpha, base);
        Draw.item(c, paint, b, getWidth(), getHeight(), 0, 0, dp, false, st.hintAlpha, base);
    }
}
