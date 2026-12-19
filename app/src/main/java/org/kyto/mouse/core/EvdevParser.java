// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.core;

/** Cuts the bytes of /dev/input/eventN into events (struct input_event: time, type, code, value). */
public final class EvdevParser {
    public static final int EV_SYN = 0, EV_KEY = 1, EV_REL = 2;
    public static final int REL_X = 0, REL_Y = 1, REL_WHEEL = 8;

    public interface Out {
        void key(int code, int value);

        void rel(int code, int value);

        void syn();
    }

    private final int size, off;
    private final byte[] carry = new byte[32];
    private int carryLen;

    /** 64-bit processes get 24-byte events (8+8 time), 32-bit ones 16-byte events. */
    public EvdevParser(boolean is64) {
        size = is64 ? 24 : 16;
        off = is64 ? 16 : 8;
    }

    public int eventSize() {
        return size;
    }

    public void feed(byte[] buf, int len, Out out) {
        int p = 0;
        while (p < len) {
            int take = Math.min(size - carryLen, len - p);
            System.arraycopy(buf, p, carry, carryLen, take);
            carryLen += take;
            p += take;
            if (carryLen < size) break;
            carryLen = 0;
            int type = (carry[off] & 0xff) | ((carry[off + 1] & 0xff) << 8);
            int code = (carry[off + 2] & 0xff) | ((carry[off + 3] & 0xff) << 8);
            int value = (carry[off + 4] & 0xff) | ((carry[off + 5] & 0xff) << 8) | ((carry[off + 6] & 0xff) << 16) | ((carry[off + 7] & 0xff) << 24);
            if (type == EV_KEY) out.key(code, value);
            else if (type == EV_REL) out.rel(code, value);
            else if (type == EV_SYN && code == 0) out.syn();
        }
    }
}
