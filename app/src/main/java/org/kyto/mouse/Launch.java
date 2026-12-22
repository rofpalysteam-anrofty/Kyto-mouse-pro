// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

/** Starting and stopping the mouse mapping and starting a game, for the screens that are not the main screen (Gamespace). */
final class Launch {
    private Launch() {
    }

    /** What is missing before the mapping can start (null when nothing is). */
    static String mappingProblem(Context c, Backend backend) {
        if (!Settings.canDrawOverlays(c)) return T.s("Allow \"Display over other apps\" first");
        String m = backend.method();
        if (m.equals(Backend.M_WIRELESS)) return T.s("Choose how to activate first (Mobile PC).");
        if ((m.equals(Backend.M_SHIZUKU) || m.equals(Backend.M_LEGACY)) && backend.shizukuState() != 3) return T.s("Shizuku is not ready");
        return null;
    }

    /** Starts the mapping. Returns null when it started (or already ran), else what is missing. */
    static String startMapping(Context c, Backend backend) {
        if (OverlayService.running) return null;
        String p = mappingProblem(c, backend);
        if (p != null) return p;
        if (backend.method().equals(Backend.M_CABLE) && !backend.connected()) backend.reconnect();
        c.startForegroundService(new Intent(c, OverlayService.class).setAction(OverlayService.A_START));
        return null;
    }

    static void stopMapping(Context c) {
        c.startService(new Intent(c, OverlayService.class).setAction(OverlayService.A_STOP));
    }

    /**
     * Opens a game: the mapping starts with the profile of that game (when it is wanted and possible), the side panels start when they
     * are switched on, then the game itself. Returns null when all went well, else a message for the person.
     */
    static String play(Context c, Backend backend, Store store, String pkg, boolean withMapping) {
        Intent li = GameLibrary.launchIntent(c, pkg);
        if (li == null) return T.s("This game is not installed");
        String problem = null;
        if (withMapping) {
            boolean changed = store.selectProfileOf(pkg);
            if (changed) backend.setProfile(store.cur());
            if (!OverlayService.running) problem = startMapping(c, backend);
            else if (changed) c.startService(new Intent(c, OverlayService.class).setAction(OverlayService.A_PROFILE));
        }
        store.noteLaunch(pkg);
        if (store.flag("boost", false)) GsTools.boost(backend, store, pkg);
        if (store.flag("panel", true) && Settings.canDrawOverlays(c)) GamespaceService.start(c, pkg);
        li.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            c.startActivity(li);
        } catch (Throwable t) {
            return String.valueOf(t.getMessage());
        }
        return problem;
    }
}
