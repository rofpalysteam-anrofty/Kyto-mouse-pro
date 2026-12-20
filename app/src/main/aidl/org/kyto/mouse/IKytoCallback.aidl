// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

/** What the service tells the app (one way, never waits). */
oneway interface IKytoCallback {
    void onCursor(float x, float y, boolean visible);
    void onMode(int mode);
    void onLearned(int code);
    void onLog(String line);
    void onDevices(int mice, int keyboards);
}
