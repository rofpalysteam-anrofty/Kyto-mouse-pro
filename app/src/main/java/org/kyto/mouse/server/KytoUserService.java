// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse.server;

import org.kyto.mouse.IKytoCallback;
import org.kyto.mouse.IKytoService;

/** The door that Shizuku's "user service" mode opens: the app calls IKytoService (see IKytoService.aidl), everything is done by KytoCore. */
public class KytoUserService extends IKytoService.Stub {
    private final KytoCore core = new KytoCore();

    public KytoUserService() {
    }

    @Override
    public void init(String nativeLib, int width, int height, final IKytoCallback callback) {
        core.init(nativeLib, width, height, new KytoCore.Events() {
            @Override
            public void cursor(float x, float y, boolean visible) {
                try {
                    callback.onCursor(x, y, visible);
                } catch (Throwable ignore) {
                }
            }

            @Override
            public void mode(int mode) {
                try {
                    callback.onMode(mode);
                } catch (Throwable ignore) {
                }
            }

            @Override
            public void learned(int code) {
                try {
                    callback.onLearned(code);
                } catch (Throwable ignore) {
                }
            }

            @Override
            public void log(String line) {
                try {
                    callback.onLog(line);
                } catch (Throwable ignore) {
                }
            }

            @Override
            public void devices(int mice, int keyboards) {
                try {
                    callback.onDevices(mice, keyboards);
                } catch (Throwable ignore) {
                }
            }
        });
    }

    @Override
    public void setProfile(String json) {
        core.setProfile(json);
    }

    @Override
    public void setScreen(int width, int height) {
        core.setScreen(width, height);
    }

    @Override
    public void setActive(boolean on) {
        core.setActive(on);
    }

    @Override
    public void setPaused(boolean paused) {
        core.setPaused(paused);
    }

    @Override
    public void learn(boolean on) {
        core.learn(on);
    }

    @Override
    public String status() {
        return core.status();
    }

    @Override
    public void testTap(float x, float y) {
        core.testTap(x, y);
    }

    @Override
    public void setTyping(boolean on) {
        core.setTyping(on);
    }

    @Override
    public void forceStop(String pkg) {
        core.forceStop(pkg);
    }

    @Override
    public void showTouches(boolean on) {
        core.showTouches(on);
    }

    @Override
    public void forceRotation(int rotation) {
        core.forceRotation(rotation);
    }

    @Override
    public void setLobby(boolean on) {
        core.setLobby(on);
    }

    @Override
    public void pressKey(int androidKey) {
        core.pressKey(androidKey);
    }

    @Override
    public void destroy() {
        core.destroy();
    }
}
