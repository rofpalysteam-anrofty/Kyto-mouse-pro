// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.core;

/** One per device: collects the mouse movement of a frame and hands keys, buttons, movement and wheel notches to the Engine. */
public final class InputRouter implements EvdevParser.Out {
    private final Engine engine;
    private int dx, dy;

    public InputRouter(Engine engine) {
        this.engine = engine;
    }

    @Override
    public void key(int code, int value) {
        if (value == 2) return;               // auto-repeat
        engine.key(code, value == 0 ? 0 : 1);
    }

    @Override
    public void rel(int code, int value) {
        if (code == EvdevParser.REL_X) dx += value;
        else if (code == EvdevParser.REL_Y) dy += value;
        else if (code == EvdevParser.REL_WHEEL && value != 0) engine.wheel(value > 0 ? 1 : -1);
    }

    @Override
    public void syn() {
        if (dx != 0 || dy != 0) {
            engine.mouseMove(dx, dy);
            dx = 0;
            dy = 0;
        }
    }
}
