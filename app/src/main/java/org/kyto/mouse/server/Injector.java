// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.server;

import android.os.IBinder;
import android.view.InputDevice;
import android.view.InputEvent;
import android.view.KeyEvent;
import android.view.MotionEvent;

import android.os.SystemClock;

import org.kyto.mouse.core.AndroidKeys;
import org.kyto.mouse.core.Touch;

import java.lang.reflect.Method;

/**
 * Puts touches on the screen. Runs in the process that Shizuku starts (shell rights, which is what lets it inject input events into other apps).
 * The "input" system service is reached by reflection - the same way scrcpy does it - and the first way that works is used.
 */
final class Injector implements Touch.Sink {
    private final Object target;
    private final Method method;
    private final int arity;
    final String how;
    private int failed;
    String lastError = "";

    private Injector(Object target, Method method, int arity, String how) {
        this.target = target;
        this.method = method;
        this.arity = arity;
        this.how = how;
    }

    static Injector create() throws Exception {
        StringBuilder tried = new StringBuilder();
        try {
            Class<?> c = Class.forName("android.hardware.input.InputManagerGlobal");
            Object inst = c.getMethod("getInstance").invoke(null);
            Method m = c.getMethod("injectInputEvent", InputEvent.class, int.class);
            return new Injector(inst, m, 2, "InputManagerGlobal");
        } catch (Throwable t) {
            tried.append("InputManagerGlobal: ").append(t).append('\n');
        }
        try {
            Class<?> c = Class.forName("android.hardware.input.InputManager");
            Object inst = c.getMethod("getInstance").invoke(null);
            Method m = c.getMethod("injectInputEvent", InputEvent.class, int.class);
            return new Injector(inst, m, 2, "InputManager");
        } catch (Throwable t) {
            tried.append("InputManager: ").append(t).append('\n');
        }
        try {
            Class<?> sm = Class.forName("android.os.ServiceManager");
            IBinder b = (IBinder) sm.getMethod("getService", String.class).invoke(null, "input");
            Class<?> stub = Class.forName("android.hardware.input.IInputManager$Stub");
            Object im = stub.getMethod("asInterface", IBinder.class).invoke(null, b);
            Class<?> ic = Class.forName("android.hardware.input.IInputManager");
            try {
                return new Injector(im, ic.getMethod("injectInputEvent", InputEvent.class, int.class), 2, "IInputManager");
            } catch (NoSuchMethodException e) {
                return new Injector(im, ic.getMethod("injectInputEventToTarget", InputEvent.class, int.class, int.class), 3, "IInputManager.toTarget");
            }
        } catch (Throwable t) {
            tried.append("IInputManager: ").append(t).append('\n');
        }
        throw new Exception(tried.toString().trim());
    }

    @Override
    public void send(int action, int actionIndex, int count, int[] ids, float[] xs, float[] ys, long downTime, long now) {
        MotionEvent.PointerProperties[] props = new MotionEvent.PointerProperties[count];
        MotionEvent.PointerCoords[] coords = new MotionEvent.PointerCoords[count];
        for (int k = 0; k < count; k++) {
            props[k] = new MotionEvent.PointerProperties();
            props[k].id = ids[k];
            props[k].toolType = MotionEvent.TOOL_TYPE_FINGER;
            coords[k] = new MotionEvent.PointerCoords();
            coords[k].x = xs[k];
            coords[k].y = ys[k];
            coords[k].pressure = 1f;
            coords[k].size = 1f;
        }
        int act = action;
        if (action == Touch.POINTER_DOWN || action == Touch.POINTER_UP) act = action | (actionIndex << MotionEvent.ACTION_POINTER_INDEX_SHIFT);
        MotionEvent ev = null;
        try {
            ev = MotionEvent.obtain(downTime, now, act, count, props, coords, 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0);
            inject(ev);
        } catch (Throwable t) {
            failed++;
            Throwable c = t.getCause() != null ? t.getCause() : t;
            lastError = String.valueOf(c);
        } finally {
            if (ev != null) ev.recycle();
        }
    }

    private void inject(InputEvent ev) throws Exception {
        Object r = arity == 2 ? method.invoke(target, ev, 0) : method.invoke(target, ev, 0, -1);
        if (r instanceof Boolean && !((Boolean) r)) {
            failed++;
            lastError = "the system refused an event (returned false)";
        }
    }

    private int meta;

    /** A key (Android key number) goes down or up, in the app that is in front. Shift / Alt / Ctrl are remembered so letters come out right. */
    synchronized void key(int code, boolean down) {
        int m = AndroidKeys.meta(code);
        if (m != 0) {
            if (down) meta |= m;
            else meta &= ~m;
        }
        long now = SystemClock.uptimeMillis();
        try {
            // device -1 is the "virtual keyboard", like the "input keyevent" command uses
            inject(new KeyEvent(now, now, down ? KeyEvent.ACTION_DOWN : KeyEvent.ACTION_UP, code, 0, meta, -1, 0, 0, InputDevice.SOURCE_KEYBOARD));
        } catch (Throwable t) {
            failed++;
            Throwable c = t.getCause() != null ? t.getCause() : t;
            lastError = String.valueOf(c);
        }
    }

    int failures() {
        return failed;
    }
}
