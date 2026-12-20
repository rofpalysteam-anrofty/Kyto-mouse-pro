// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.os.SystemClock;
import android.view.KeyEvent;

import org.kyto.mouse.core.AndroidKeys;

/**
 * Music control that works with any player (Rofpalys included): it sends the media keys that headphones send, so whatever player has a
 * media notification (the "active media session") answers. The volume goes straight to Android.
 */
final class Music {
    static final String ROFPALYS_PKG = "org.rofpalys.app";
    static final String ROFPALYS_RELEASES = "https://github.com/rofpalysteam-anrofty/Rofpalys-App/releases";

    private Music() {
    }

    /** What an action is called on the buttons. */
    static String label(String action) {
        switch (action == null ? "" : action) {
            case "play_pause": return T.s("Play / pause");
            case "next": return T.s("Next song");
            case "prev": return T.s("Previous song");
            case "vol_up": return T.s("Volume +");
            case "vol_down": return T.s("Volume -");
            case "mute": return T.s("Mute");
            case "stop_music": return T.s("Stop music");
            case "home": return T.s("Home");
            case "back": return T.s("Back");
            case "recents": return T.s("Recent apps");
            default: return "?";
        }
    }

    static String[] actionLabels() {
        String[] l = new String[AndroidKeys.ACTIONS.length];
        for (int i = 0; i < l.length; i++) l[i] = label(AndroidKeys.ACTIONS[i]);
        return l;
    }

    /**
     * Does the action now. Music and volume need nothing but this app; Home / Back / Recent apps need the server (it injects the key).
     * Returns false when it could not be done.
     */
    static boolean press(Context c, Backend backend, String action) {
        int key = AndroidKeys.action(action);
        if (key < 0) return false;
        AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        if (am != null) {
            if (key == AndroidKeys.MEDIA_PLAY_PAUSE || key == AndroidKeys.MEDIA_NEXT || key == AndroidKeys.MEDIA_PREVIOUS || key == AndroidKeys.MEDIA_STOP) {
                long t = SystemClock.uptimeMillis();
                am.dispatchMediaKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_DOWN, key, 0));
                am.dispatchMediaKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_UP, key, 0));
                return true;
            }
            if (key == AndroidKeys.VOLUME_UP) {
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI);
                return true;
            }
            if (key == AndroidKeys.VOLUME_DOWN) {
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI);
                return true;
            }
            if (key == AndroidKeys.VOLUME_MUTE) {
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, AudioManager.FLAG_SHOW_UI);
                return true;
            }
        }
        return backend.pressKey(key);
    }

    /** The package of the player the "Open music app" button starts: the one chosen, else Rofpalys when it is installed. */
    static String player(Context c) {
        String p = Store.get(c).musicPkg();
        if (!p.isEmpty() && GameLibrary.installed(c, p)) return p;
        if (GameLibrary.installed(c, ROFPALYS_PKG)) return ROFPALYS_PKG;
        return "";
    }

    static boolean openPlayer(Context c) {
        String p = player(c);
        if (p.isEmpty()) return false;
        Intent i = GameLibrary.launchIntent(c, p);
        if (i == null) return false;
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            c.startActivity(i);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
