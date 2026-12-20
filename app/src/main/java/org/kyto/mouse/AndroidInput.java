// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.view.InputDevice;

import java.util.ArrayList;
import java.util.List;

/**
 * What Android itself says is plugged in (USB / OTG / Bluetooth mouse and keyboard). This needs no special rights, so it also works when the
 * privileged server cannot read the devices: the app can then say "Android sees your mouse, the server cannot read it yet".
 */
final class AndroidInput {
    final List<String> mice = new ArrayList<String>();
    final List<String> keyboards = new ArrayList<String>();

    private AndroidInput() {
    }

    static AndroidInput scan() {
        AndroidInput f = new AndroidInput();
        try {
            for (int id : InputDevice.getDeviceIds()) {
                InputDevice d = InputDevice.getDevice(id);
                if (d == null || d.isVirtual()) continue;
                int src = d.getSources();
                String name = d.getName();
                if ((src & InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE) {
                    f.mice.add(name);
                } else if ((src & InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD
                        && d.getKeyboardType() == InputDevice.KEYBOARD_TYPE_ALPHABETIC) {
                    f.keyboards.add(name);
                }
            }
        } catch (Throwable ignore) {
        }
        return f;
    }

    static String first(List<String> l) {
        return l.isEmpty() ? "" : l.get(0);
    }
}
