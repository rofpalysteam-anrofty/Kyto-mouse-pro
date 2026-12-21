// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.server;

import android.os.IBinder;

import java.lang.reflect.Method;

/**
 * Hides Android's own mouse arrow while the mouse is grabbed (Kyto draws its own pointer, or none in a match).
 * A grabbed mouse no longer moves Android's arrow, but the arrow would stay on the screen where it was. The "input" service can be asked to
 * show no pointer icon; the way to ask differs between Android versions, so each known way is tried and the first that is accepted is used.
 * Nothing here is essential: when no way works, the arrow simply stays (the diagnostics say so).
 */
final class PointerHider {
    private static final int TYPE_NULL = 0, TYPE_ARROW = 1000;

    private final Object im;
    private Method byType;          // setPointerIconType(int)                       (Android 13 and older)
    private Method byIcon;          // setPointerIcon(icon, display, device, pointer, token)   (Android 14 and newer)
    private Object nullIcon;
    private Object arrowIcon;
    String how = "no way found";
    String lastError = "";
    private boolean hidden;

    private PointerHider(Object im) {
        this.im = im;
    }

    static PointerHider create() {
        try {
            Class<?> sm = Class.forName("android.os.ServiceManager");
            IBinder b = (IBinder) sm.getMethod("getService", String.class).invoke(null, "input");
            Class<?> stub = Class.forName("android.hardware.input.IInputManager$Stub");
            Object im = stub.getMethod("asInterface", IBinder.class).invoke(null, b);
            PointerHider h = new PointerHider(im);
            Class<?> ic = Class.forName("android.hardware.input.IInputManager");
            try {
                h.byType = ic.getMethod("setPointerIconType", int.class);
                h.how = "setPointerIconType";
            } catch (NoSuchMethodException e) {
                try {
                    Class<?> pi = Class.forName("android.view.PointerIcon");
                    h.byIcon = ic.getMethod("setPointerIcon", pi, int.class, int.class, int.class, IBinder.class);
                    h.nullIcon = pi.getMethod("getNullIcon").invoke(null);
                    h.how = "setPointerIcon";
                } catch (Throwable t) {
                    h.lastError = String.valueOf(t);
                }
            }
            return h;
        } catch (Throwable t) {
            PointerHider h = new PointerHider(null);
            h.lastError = String.valueOf(t);
            return h;
        }
    }

    /** true = no arrow, false = the normal arrow again. */
    synchronized void hide(boolean on) {
        if (on == hidden || im == null) return;
        hidden = on;
        try {
            if (byType != null) {
                byType.invoke(im, on ? TYPE_NULL : TYPE_ARROW);
            } else if (byIcon != null && on) {
                byIcon.invoke(im, nullIcon, 0, -1, 0, null);
            }
            lastError = "";
        } catch (Throwable t) {
            Throwable c = t.getCause() != null ? t.getCause() : t;
            lastError = String.valueOf(c);
        }
    }

    String describe() {
        return how + (lastError.isEmpty() ? "" : " (last error: " + lastError + ")");
    }
}
