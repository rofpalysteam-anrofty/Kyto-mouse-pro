// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import org.kyto.mouse.IKytoCallback;

/** What the app asks of the service that Shizuku runs with shell rights (reads the USB mouse / keyboard, injects the touches). */
interface IKytoService {
    void destroy() = 16777114;                                      // required by Shizuku (called when the service is unbound)
    void init(String nativeLib, int width, int height, IKytoCallback cb) = 1;
    void setProfile(String json) = 2;
    void setScreen(int width, int height) = 3;
    void setActive(boolean on) = 4;
    void setPaused(boolean paused) = 5;
    void learn(boolean on) = 6;
    String status() = 7;
    void testTap(float x, float y) = 8;
    void setTyping(boolean on) = 9;                                 // "type with the keyboard": keys go to the app in front
    void forceStop(String pkg) = 10;                                // task manager: stop an app
    void showTouches(boolean on) = 11;                              // Android's own "show touches" developer option
    void pressKey(int androidKey) = 12;                             // one key press (media keys, Home, Back ...)
    void forceRotation(int rotation) = 14;                          // turn the screen (1 or 3 = landscape), -1 = give the old setting back
    void setLobby(boolean on) = 13;                                 // lobby (pointer, mouse clicks) or match (mouse turns the camera)
}
