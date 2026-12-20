// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Toast;

import org.kyto.mouse.core.Engine;

/**
 * Runs while mapping is on: keeps the app alive (foreground notification), draws the see-through layer over the game
 * (labels + pointer) and hosts the layout editor. The mapping itself runs in the privileged server.
 */
public class OverlayService extends Service {
    static final String A_START = "org.kyto.mouse.START";
    static final String A_STOP = "org.kyto.mouse.STOP";
    static final String A_PAUSE = "org.kyto.mouse.PAUSE";
    static final String A_EDIT = "org.kyto.mouse.EDIT";
    static final String A_EDIT_LATER = "org.kyto.mouse.EDIT_LATER";
    static final String A_PROFILE = "org.kyto.mouse.PROFILE";

    private static final String CHANNEL = "kyto_mapping";
    private static final int NOTE = 41;

    /** True from Start until Stop (even while it is still connecting). */
    static volatile boolean running;

    private final Handler main = new Handler(Looper.getMainLooper());
    private Backend backend;
    private WindowManager wm;
    private HudView hud;
    private EditorView editor;
    private FloatMenu floatMenu;
    private boolean mapping;       // connected and the server is told to map
    private long deadline;
    private boolean listening;

    private final Backend.Listener listener = new Backend.Listener() {
        @Override
        public void changed() {
            if (!running) return;
            if (hud != null) hud.setMode(backend.mode);
            if (mapping && !backend.connected()) {
                toast(T.s("The connection to the server was lost"));
                stopAll();
                return;
            }
            notifyNow();
        }
    };

    private final Runnable waiter = new Runnable() {
        @Override
        public void run() {
            if (!running || mapping) return;
            if (backend.connected()) {
                begin();
            } else if (System.currentTimeMillis() > deadline) {
                String why = backend.lastLog;
                toast(T.s("Could not start") + (why == null || why.isEmpty() ? "" : ": " + why));
                stopAll();
            } else {
                main.postDelayed(this, 300);
            }
        }
    };

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String a = intent == null ? A_START : intent.getAction();
        if (a == null) a = A_START;
        backend = Backend.get(this);
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);

        if (a.equals(A_STOP)) {
            stopAll();
            return START_NOT_STICKY;
        }
        if (a.equals(A_START)) {
            startNow();
        } else if (!running) {
            stopSelf();
            return START_NOT_STICKY;
        } else if (a.equals(A_PAUSE)) {
            if (mapping) backend.setPaused(backend.mode != Engine.PAUSED);
        } else if (a.equals(A_PROFILE)) {
            if (hud != null) hud.setProfile(Store.get(this).cur());
        } else if (a.equals(A_EDIT)) {
            openEditor();
        } else if (a.equals(A_EDIT_LATER)) {
            toast(T.s("Open your game now. The editor appears over it in 5 seconds."));
            main.postDelayed(new Runnable() {
                @Override
                public void run() {
                    openEditor();
                }
            }, 5000);
        }
        return START_NOT_STICKY;
    }

    // ---------------------------------------------------------------- start / stop

    private void startNow() {
        if (running && mapping) {
            notifyNow();
            return;
        }
        startForeground(NOTE, note());
        if (!Settings.canDrawOverlays(this)) {
            toast(T.s("Allow \"Display over other apps\" first"));
            stopAll();
            return;
        }
        running = true;
        backend.postChanged();
        if (!listening) {
            backend.addListener(listener);
            listening = true;
        }
        showHud();
        backend.activate();
        String m = backend.method();
        deadline = System.currentTimeMillis() + (m.equals(Backend.M_ROOT) ? 40000 : 15000);
        main.removeCallbacks(waiter);
        main.post(waiter);
    }

    private void begin() {
        int[] sz = Backend.realSize(this);
        backend.setScreen(sz[0], sz[1]);
        backend.setProfile(Store.get(this).cur());
        backend.setActive(true);
        mapping = true;
        if (Store.get(this).cur().settings.showTouches) backend.showTouches(true);
        if (Store.get(this).cur().settings.autoLandscape) {
            // like a game booster: games are played sideways, so the screen turns by itself (and goes back when mapping stops)
            @SuppressWarnings("deprecation")
            int rot = wm.getDefaultDisplay().getRotation();
            backend.forceRotation(rot == 1 || rot == 3 ? rot : 1);
            rotationForced = true;
        }
        showFloat();
        toast(T.s("Mapping is on. Press ` to pause."));
        notifyNow();
        backend.postChanged();
    }

    private void stopAll() {
        main.removeCallbacksAndMessages(null);
        closeEditor(false);
        hideFloat();
        if (backend.touchesOn) backend.showTouches(false);
        giveRotationBack();
        if (mapping) backend.setActive(false);
        mapping = false;
        running = false;
        if (listening) {
            backend.removeListener(listener);
            listening = false;
        }
        backend.cursorListener = null;
        hideHud();
        stopForeground(true);
        stopSelf();
        backend.postChanged();
    }

    @Override
    public void onDestroy() {
        if (running) {
            running = false;
            hideFloat();
            if (backend != null && backend.touchesOn) backend.showTouches(false);
            giveRotationBack();
            if (mapping) backend.setActive(false);
            mapping = false;
            hideHud();
            if (editor != null) closeEditor(false);
            backend.cursorListener = null;
            if (listening) backend.removeListener(listener);
            backend.postChanged();
        }
        super.onDestroy();
    }

    private boolean rotationForced;

    private void giveRotationBack() {
        if (rotationForced && backend != null) backend.forceRotation(-1);
        rotationForced = false;
    }

    /** The screen turned: the ball must not stay outside of it. */
    @Override
    public void onConfigurationChanged(android.content.res.Configuration cfg) {
        super.onConfigurationChanged(cfg);
        if (floatMenu != null) floatMenu.keepInside();
    }

    // ---------------------------------------------------------------- the layer over the game

    private void showHud() {
        if (hud != null) return;
        hud = new HudView(this);
        hud.setProfile(Store.get(this).cur());
        hud.sizeListener = new HudView.SizeListener() {
            @Override
            public void size(int w, int h) {
                int[] sz = Backend.realSize(OverlayService.this);
                backend.setScreen(sz[0], sz[1]);
            }
        };
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.alpha = 0.7f;   // Android 12: a see-through window above 0.8 would block the touches that go to the game
        if (Build.VERSION.SDK_INT >= 28) lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        try {
            wm.addView(hud, lp);
        } catch (Throwable t) {
            hud = null;
            toast("overlay: " + t.getMessage());
            return;
        }
        backend.cursorListener = new Backend.CursorListener() {
            @Override
            public void cursor(float x, float y, boolean visible) {
                if (hud != null) hud.setCursor(x, y, visible);
            }
        };
    }

    private void hideHud() {
        if (hud == null) return;
        try {
            wm.removeView(hud);
        } catch (Throwable ignore) {
        }
        hud = null;
    }

    // ---------------------------------------------------------------- the editor

    private void openEditor() {
        if (editor != null) return;
        if (!backend.connected()) {
            toast(T.s("The server is not ready: keys cannot be learned"));
            return;
        }
        if (floatMenu != null) floatMenu.hide();
        if (mapping) backend.setPaused(true);   // the mouse must not touch the editor while you place buttons
        final WindowManager.LayoutParams[] holder = new WindowManager.LayoutParams[1];
        final EditorView ev = new EditorView(this, backend, new EditorView.Done() {
            @Override
            public void done(boolean saved) {
                closeEditor(saved);
            }

            @Override
            public void focusable(boolean on) {
                WindowManager.LayoutParams p = holder[0];
                if (p == null || editor == null) return;
                if (on) p.flags &= ~WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
                else p.flags |= WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
                try {
                    wm.updateViewLayout(editor, p);
                } catch (Throwable ignore) {
                }
            }
        });
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        if (Build.VERSION.SDK_INT >= 28) lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        holder[0] = lp;
        try {
            wm.addView(ev, lp);
            editor = ev;
        } catch (Throwable t) {
            toast("editor: " + t.getMessage());
            if (mapping) backend.setPaused(false);
        }
    }

    private void closeEditor(boolean saved) {
        if (editor == null) return;
        EditorView ev = editor;
        editor = null;
        ev.release();
        try {
            wm.removeView(ev);
        } catch (Throwable ignore) {
        }
        if (mapping) backend.setPaused(false);
        if (hud != null) hud.setProfile(Store.get(this).cur());
        if (mapping && running) showFloat();
    }

    // ---------------------------------------------------------------- the ball and its menu

    private void showFloat() {
        if (floatMenu == null) {
            floatMenu = new FloatMenu(this, wm, backend, new FloatMenu.Host() {
                @Override
                public void onEdit() {
                    openEditor();
                }

                @Override
                public void onStop() {
                    stopAll();
                }

                @Override
                public void onProfile() {
                    if (hud != null) hud.setProfile(Store.get(OverlayService.this).cur());
                }
            });
        }
        floatMenu.show();
    }

    private void hideFloat() {
        if (floatMenu != null) {
            floatMenu.hide();
            floatMenu = null;
        }
    }

    // ---------------------------------------------------------------- notification

    private void toast(String t) {
        Toast.makeText(getApplicationContext(), t, Toast.LENGTH_LONG).show();
    }

    private PendingIntent act(String action, int code) {
        Intent i = new Intent(this, OverlayService.class).setAction(action);
        return PendingIntent.getService(this, code, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private String statusText() {
        if (!mapping) return T.s("Connecting ...");
        switch (backend.mode) {
            case Engine.GAME: return T.s("Status: mapping (game mode)");
            case Engine.LOBBY: return T.s("Status: lobby (pointer)");
            case Engine.CURSOR: return T.s("Status: pointer mode");
            case Engine.PAUSED: return T.s("Status: paused");
            case Engine.TYPING: return T.s("Status: typing with the keyboard");
            default: return T.s("Status: off");
        }
    }

    private Notification note() {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null && nm.getNotificationChannel(CHANNEL) == null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Kyto Mouse Pro", NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
        boolean paused = backend != null && backend.mode == Engine.PAUSED;
        Notification.Builder b = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("Kyto Mouse Pro")
                .setContentText(statusText())
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE))
                .addAction(new Notification.Action.Builder(null, paused ? T.s("Resume") : T.s("Pause"), act(A_PAUSE, 1)).build())
                .addAction(new Notification.Action.Builder(null, T.s("Edit layout"), act(A_EDIT, 2)).build())
                .addAction(new Notification.Action.Builder(null, T.s("Stop"), act(A_STOP, 3)).build());
        return b.build();
    }

    private void notifyNow() {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null && running) nm.notify(NOTE, note());
    }
}
