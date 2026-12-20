// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

/** A live connection to the privileged server, however it was started. No method throws. */
interface Link {
    void setProfile(String json);

    void setScreen(int w, int h);

    void setActive(boolean on);

    void setPaused(boolean paused);

    void learn(boolean on);

    void testTap(float x, float y);

    void setTyping(boolean on);

    void setLobby(boolean on);

    void forceRotation(int rotation);

    void forceStop(String pkg);

    void showTouches(boolean on);

    void pressKey(int androidKey);

    /** Waits for the answer: call from a thread. */
    String status();

    /** Stops the server process itself. */
    void quit();

    /** Only lets go of the connection, the server keeps running. */
    void close();
}
