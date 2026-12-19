// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.core;

/**
 * The fingers. Hands out finger numbers (slots 0..9), keeps their places and tells the Sink what to inject.
 * Action numbers are the ones of android.view.MotionEvent (DOWN 0, UP 1, MOVE 2, POINTER_DOWN 5, POINTER_UP 6).
 */
public final class Touch {
    public static final int DOWN = 0, UP = 1, MOVE = 2, POINTER_DOWN = 5, POINTER_UP = 6;
    public static final int SLOTS = 10;

    public interface Sink {
        /** ids / xs / ys have `count` fingers, ordered by id; for POINTER_DOWN / POINTER_UP `actionIndex` is the place of the finger in that order. */
        void send(int action, int actionIndex, int count, int[] ids, float[] xs, float[] ys, long downTime, long now);
    }

    private final Sink sink;
    private final Clock clock;
    private final boolean[] used = new boolean[SLOTS];
    private final float[] px = new float[SLOTS];
    private final float[] py = new float[SLOTS];
    private long downTime;
    private int count;

    public Touch(Sink sink, Clock clock) {
        this.sink = sink;
        this.clock = clock;
    }

    public synchronized int fingers() {
        return count;
    }

    /** Puts a finger down; returns its slot, or -1 when all ten are busy. */
    public synchronized int down(float x, float y) {
        int slot = -1;
        for (int k = 0; k < SLOTS; k++) if (!used[k]) { slot = k; break; }
        if (slot < 0) return -1;
        long now = clock.now();
        if (count == 0) downTime = now;
        used[slot] = true;
        px[slot] = x;
        py[slot] = y;
        count++;
        emit(count == 1 ? DOWN : POINTER_DOWN, slot, now);
        return slot;
    }

    public synchronized void move(int slot, float x, float y) {
        if (slot < 0 || slot >= SLOTS || !used[slot]) return;
        if (px[slot] == x && py[slot] == y) return;
        px[slot] = x;
        py[slot] = y;
        emit(MOVE, slot, clock.now());
    }

    public synchronized void up(int slot) {
        if (slot < 0 || slot >= SLOTS || !used[slot]) return;
        emit(count == 1 ? UP : POINTER_UP, slot, clock.now());
        used[slot] = false;
        count--;
    }

    public synchronized void releaseAll() {
        for (int k = SLOTS - 1; k >= 0; k--) if (used[k]) up(k);
    }

    private final int[] ids = new int[SLOTS];
    private final float[] xs = new float[SLOTS];
    private final float[] ys = new float[SLOTS];

    private void emit(int action, int slot, long now) {
        int n = 0, index = 0;
        for (int k = 0; k < SLOTS; k++) {
            if (!used[k]) continue;
            if (k == slot) index = n;
            ids[n] = k;
            xs[n] = px[k];
            ys[n] = py[k];
            n++;
        }
        sink.send(action, index, n, ids, xs, ys, downTime, now);
    }
}
