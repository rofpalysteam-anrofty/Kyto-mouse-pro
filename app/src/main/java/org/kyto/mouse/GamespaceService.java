// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.view.DisplayCutout;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import org.kyto.mouse.core.Engine;

import java.util.Locale;

/**
 * The side panels over a game. A thin bar sits at the left and right edge of the screen; swipe inward from it (or hold it) and a panel
 * slides in: on the right the tools (numbers of the phone, switches, brightness, volume), on the left the mouse (home / match,
 * pause, profiles) and the crosshair settings. Also draws the crosshair and keeps the screen on when those are switched on.
 */
public class GamespaceService extends Service implements GsTools.Host {
    private static final String A_START = "org.kyto.mouse.GS_START", A_STOP = "org.kyto.mouse.GS_STOP", A_REFRESH = "org.kyto.mouse.GS_REFRESH";
    private static final String X_PKG = "pkg", CHANNEL = "kyto_gamespace";
    private static final int NOTE = 7341;
    static volatile boolean running;

    private WindowManager wm;
    private Store store;
    private Backend backend;
    private final Handler h = new Handler(Looper.getMainLooper());
    private float d;
    private int sw, sh;
    private String pkg = "";
    private View edgeL, edgeR, cross, tint, panelRoot, banner;
    private Editor editor;
    private TextView hud;
    private int crossDx, crossDy, crossPx;
    private long startedAt;
    private GsTools.Strip strip;
    private GsTools.Grid grid;

    static void start(Context c, String pkg) {
        c.startForegroundService(new Intent(c, GamespaceService.class).setAction(A_START).putExtra(X_PKG, pkg == null ? "" : pkg));
    }

    static void stop(Context c) {
        c.startService(new Intent(c, GamespaceService.class).setAction(A_STOP));
    }

    static void refresh(Context c) {
        if (running) c.startService(new Intent(c, GamespaceService.class).setAction(A_REFRESH));
    }

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }

    private int dp(float v) {
        return Math.round(v * d);
    }

    // ---------------------------------------------------------------- GsTools.Host

    @Override
    public Context ctx() {
        return this;
    }

    @Override
    public Backend backend() {
        return backend;
    }

    @Override
    public String pkg() {
        return pkg;
    }

    @Override
    public void toast(String s) {
        android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_SHORT).show();
    }

    @Override
    public void closePanel() {
        close(false);
    }

    // ---------------------------------------------------------------- life

    @Override
    public int onStartCommand(Intent in, int flags, int id) {
        String a = in == null ? "" : String.valueOf(in.getAction());
        if (a.equals(A_STOP)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        startForeground(NOTE, note());
        if (!Settings.canDrawOverlays(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (store == null) {
            store = Store.get(this);
            backend = Backend.get(this);
            wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        }
        if (in != null && in.getStringExtra(X_PKG) != null && !in.getStringExtra(X_PKG).isEmpty()) pkg = in.getStringExtra(X_PKG);
        if (!running) startedAt = SystemClock.elapsedRealtime();
        running = true;
        windows();
        return START_NOT_STICKY;
    }

    @Override
    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        if (running) {
            close(false);
            stopEditor();
            windows();
            // the display may report its new size a moment after the turn, so place everything once more
            h.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (running && editor == null) windows();
                }
            }, 600);
        }
    }

    @Override
    public void onDestroy() {
        running = false;
        h.removeCallbacksAndMessages(null);
        close(false);
        stopEditor();
        remove(edgeL);
        remove(edgeR);
        remove(cross);
        remove(tint);
        remove(hud);
        remove(banner);
        edgeL = edgeR = cross = tint = banner = null;
        hud = null;
        GsTools.releaseWifi();
        super.onDestroy();
    }

    private Notification note() {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null && nm.getNotificationChannel(CHANNEL) == null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Kyto Gamespace", NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
        PendingIntent stop = PendingIntent.getService(this, 8, new Intent(this, GamespaceService.class).setAction(A_STOP), PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("Kyto Gamespace")
                .setContentText(T.s("Swipe in from the edge of the screen to open the panels"))
                .setOngoing(true)
                .setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, GamespaceActivity.class), PendingIntent.FLAG_IMMUTABLE))
                .addAction(new Notification.Action.Builder(null, T.s("Stop"), stop).build())
                .build();
    }

    private void remove(View v) {
        if (v == null || wm == null) return;
        try {
            wm.removeView(v);
        } catch (Throwable ignore) {
        }
    }

    // ---------------------------------------------------------------- edge bars, crosshair

    private WindowManager.LayoutParams params(int w, int hh, int gravity, int flags) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(w, hh, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                flags | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                        | (store.flag("awake", false) ? WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON : 0),
                PixelFormat.TRANSLUCENT);
        p.gravity = gravity;
        return p;
    }

    /**
     * A window that is placed by its top left corner on the real screen, also under a notch (x = 0, y = 0 is the corner of the display).
     * Used for what has to sit on an exact spot: the crosshair, the tint, the position editor.
     */
    private WindowManager.LayoutParams exact(int w, int hh, int x, int y, boolean touchable, boolean see) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(w, hh, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | (touchable ? 0 : WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)
                        | (store.flag("awake", false) ? WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON : 0),
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.START;
        p.x = x;
        p.y = y;
        // Android 12 and newer let a tap through a window of another app only when that window is at most 80 % opaque
        if (see) p.alpha = 0.75f;
        if (Build.VERSION.SDK_INT >= 30) p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        else if (Build.VERSION.SDK_INT >= 28) p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        return p;
    }

    /** A small window that nothing can touch (the numbers on top of the game, the break note). */
    private WindowManager.LayoutParams plain(int gravity, int y) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | (store.flag("awake", false) ? WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON : 0),
                PixelFormat.TRANSLUCENT);
        p.gravity = gravity;
        p.y = y;
        p.alpha = 0.75f;
        return p;
    }

    private void windows() {
        windowsMetrics();
        remove(edgeL);
        remove(edgeR);
        remove(cross);
        remove(tint);
        remove(hud);
        edgeL = edgeR = cross = tint = null;
        hud = null;
        h.removeCallbacks(hudTick);
        int tall = Math.round(sh * 0.40f);
        try {
            if (store.flag("edge_l", true)) {
                edgeL = new Edge(this, false);
                wm.addView(edgeL, params(dp(22), tall, Gravity.START | Gravity.CENTER_VERTICAL, WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL));
            }
            if (store.flag("edge_r", true)) {
                edgeR = new Edge(this, true);
                wm.addView(edgeR, params(dp(22), tall, Gravity.END | Gravity.CENTER_VERTICAL, WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL));
            }
            int level = store.num("eye_level", 0);
            if (level > 0) {
                // warm tint over the whole screen; the window is 75 % opaque, so the colour is made stronger by the same amount
                int a = Math.round(255 * EYE_ALPHA[Math.min(EYE_ALPHA.length - 1, level)] / 0.75f);
                tint = new View(this);
                tint.setBackgroundColor(Color.argb(Math.min(255, a), 255, 168, 56));
                wm.addView(tint, exact(-1, -1, 0, 0, false, true));
            }
            if (store.flag("cross", false)) {
                loadCross();
                crossPx = (dp(Math.max(16, store.num("cross_size", 28)) * 2 + 8) / 2) * 2;
                cross = new Cross(this);
                wm.addView(cross, crossParams());
            }
            if (store.flag("hud", false)) {
                hud = new TextView(this);
                hud.setTextSize(11.5f);
                hud.setTypeface(Hole.head());
                hud.setTextColor(Hole.TEXT);
                hud.setPadding(dp(10), dp(4), dp(10), dp(4));
                hud.setBackground(box(0xCC07040C, Hole.EDGE, 12));
                wm.addView(hud, plain(Gravity.TOP | Gravity.CENTER_HORIZONTAL, dp(6)));
                hudTick.run();
            }
        } catch (Throwable t) {
            toast(String.valueOf(t.getMessage()));
        }
        scheduleBreak();
    }

    // ---------------------------------------------------------------- crosshair place

    /** The offset of the crosshair from the middle: for this game when it has one, else for all games. */
    private void loadCross() {
        int gx = store.num("cross_dx", 0), gy = store.num("cross_dy", 0);
        crossDx = pkg.isEmpty() ? gx : store.num("cross_dx_" + pkg, gx);
        crossDy = pkg.isEmpty() ? gy : store.num("cross_dy_" + pkg, gy);
    }

    /** The middle of the screen in pixels (or of the part that is not under a notch), plus the offset. */
    private float[] crossCentre() {
        float l = 0, t = 0, r = sw, b = sh;
        if (store.num("cross_mode", 0) == 1 && Build.VERSION.SDK_INT >= 29) {
            try {
                DisplayCutout dc = wm.getDefaultDisplay().getCutout();
                if (dc != null) {
                    l = dc.getSafeInsetLeft();
                    t = dc.getSafeInsetTop();
                    r = sw - dc.getSafeInsetRight();
                    b = sh - dc.getSafeInsetBottom();
                }
            } catch (Throwable ignore) {
            }
        }
        return new float[]{(l + r) / 2f + crossDx, (t + b) / 2f + crossDy};
    }

    private WindowManager.LayoutParams crossParams() {
        float[] c = crossCentre();
        return exact(crossPx, crossPx, Math.round(c[0]) - crossPx / 2, Math.round(c[1]) - crossPx / 2, false, true);
    }

    private void moveCross() {
        if (cross == null) return;
        try {
            wm.updateViewLayout(cross, crossParams());
        } catch (Throwable ignore) {
        }
    }

    /** The thin bar at the edge of the screen. */
    private final class Edge extends View {
        private final boolean right;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float downX;
        private boolean fired;
        private final Runnable hold = new Runnable() {
            @Override
            public void run() {
                if (!fired) {
                    fired = true;
                    open(right);
                }
            }
        };

        Edge(Context c, boolean right) {
            super(c);
            this.right = right;
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), hh = getHeight();
            float pw = dp(4), ph = Math.min(hh * 0.5f, dp(70));
            float x0 = right ? w - pw - dp(2) : dp(2);
            p.setColor(0x99FF8A1E);
            c.drawRoundRect(new RectF(x0, (hh - ph) / 2f, x0 + pw, (hh + ph) / 2f), pw / 2, pw / 2, p);
            p.setColor(0x55FFF1D0);
            float cx = right ? x0 - dp(5) : x0 + pw + dp(5);
            c.drawCircle(cx, hh / 2f, dp(1.6f), p);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = e.getRawX();
                    fired = false;
                    h.postDelayed(hold, 450);
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dx = e.getRawX() - downX;
                    float inward = right ? -dx : dx;
                    if (!fired && inward > dp(34)) {
                        fired = true;
                        h.removeCallbacks(hold);
                        open(right);
                    }
                    return true;
                }
                default:
                    h.removeCallbacks(hold);
                    return true;
            }
        }
    }

    private static final int[] CROSS_COLORS = {0xFFFFFFFF, 0xFFFF3B3B, 0xFF35E08A, 0xFF59E1FF, 0xFFFFC04D, 0xFFFF5CE1};

    /** The crosshair in the middle of the screen: dot, cross, circle or cross with a gap. */
    private final class Cross extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Cross(Context c) {
            super(c);
        }

        @Override
        protected void onDraw(Canvas c) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float r = dp(Math.max(16, store.num("cross_size", 28))) / 2f;
            int col = CROSS_COLORS[Math.max(0, Math.min(CROSS_COLORS.length - 1, store.num("cross_color", 1)))];
            int style = store.num("cross_style", 0);
            p.setColor(col);
            p.setStrokeWidth(dp(2));
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(cx, cy, dp(style == 0 ? 3.2f : 1.6f), p);
            p.setStyle(Paint.Style.STROKE);
            if (style == 1 || style == 3) {
                float gap = style == 3 ? r * 0.34f : 0;
                c.drawLine(cx - r, cy, cx - gap, cy, p);
                c.drawLine(cx + gap, cy, cx + r, cy, p);
                c.drawLine(cx, cy - r, cx, cy - gap, p);
                c.drawLine(cx, cy + gap, cx, cy + r, p);
            } else if (style == 2) {
                c.drawCircle(cx, cy, r * 0.7f, p);
            }
        }
    }

    // ---------------------------------------------------------------- numbers on top, eye care, break reminder

    private static final float[] EYE_ALPHA = {0f, 0.10f, 0.20f, 0.30f};

    private final Runnable hudTick = new Runnable() {
        @Override
        public void run() {
            if (hud == null) return;
            GsStats s = GsStats.read(GamespaceService.this);
            StringBuilder b = new StringBuilder();
            b.append(android.text.format.DateFormat.format("HH:mm", System.currentTimeMillis()));
            if (s.battery >= 0) b.append("  \u00B7  ").append(s.battery).append(s.charging ? "%+" : "%");
            if (s.tempC >= 0) b.append("  \u00B7  ").append(Math.round(s.tempC)).append("\u00B0C");
            b.append("  \u00B7  RAM ").append(s.ramPct).append('%');
            if (s.kbPerSec >= 0) b.append("  \u00B7  ").append(s.kbPerSec).append(" KB/s");
            if (GsPing.running()) b.append("  \u00B7  ").append(GsPing.ms >= 0 ? GsPing.ms + " ms" : "-- ms");
            hud.setText(b);
            h.postDelayed(this, 1000);
        }
    };

    private final Runnable breaker = new Runnable() {
        @Override
        public void run() {
            int played = (int) ((SystemClock.elapsedRealtime() - startedAt) / 60000L);
            showNote(T.s("Time for a break") + " (" + played + " " + T.s("min") + ")");
            try {
                Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                if (v != null) v.vibrate(VibrationEffect.createWaveform(new long[]{0, 250, 120, 250}, -1));
            } catch (Throwable ignore) {
            }
            scheduleBreak();
        }
    };

    private final Runnable hideNote = new Runnable() {
        @Override
        public void run() {
            remove(banner);
            banner = null;
        }
    };

    /** The next break note comes when the time since the game opened is a whole number of intervals. */
    private void scheduleBreak() {
        h.removeCallbacks(breaker);
        int min = store.num("break_min", 0);
        if (min <= 0) return;
        long every = min * 60000L, now = SystemClock.elapsedRealtime();
        long next = startedAt + ((now - startedAt) / every + 1) * every;
        h.postDelayed(breaker, Math.max(1000L, next - now));
    }

    private void showNote(String text) {
        h.removeCallbacks(hideNote);
        remove(banner);
        banner = null;
        TextView t = label(text, 13.5f, Hole.AMBER2, true);
        t.setPadding(dp(14), dp(7), dp(14), dp(7));
        t.setBackground(box(0xEE07040C, Hole.AMBER, 14));
        try {
            wm.addView(t, plain(Gravity.TOP | Gravity.CENTER_HORIZONTAL, dp(48)));
            banner = t;
            h.postDelayed(hideNote, 7000);
        } catch (Throwable ignore) {
        }
    }

    // ---------------------------------------------------------------- the crosshair position editor

    private void stopEditor() {
        Editor e = editor;
        editor = null;
        if (e != null) remove(e.root);
    }

    /** Opens the editor: drag the crosshair, or nudge it with the arrows, then save it for this game or for all games. */
    private void editCross() {
        close(false);
        if (editor != null) return;
        store.setFlag("cross", true);
        windows();
        editor = new Editor();
        try {
            wm.addView(editor.root, exact(-1, -1, 0, 0, true, false));
            editor.place();
        } catch (Throwable t) {
            editor = null;
            toast(String.valueOf(t.getMessage()));
        }
    }

    private final class Editor {
        final FrameLayout root = new FrameLayout(GamespaceService.this);
        final LinearLayout panel = new LinearLayout(GamespaceService.this);
        TextView readout, stepBtn, modeBtn;
        final int origX = crossDx, origY = crossDy;
        int step = 1, baseX, baseY;
        float downX, downY;

        Editor() {
            root.setBackgroundColor(0x26000000);
            root.setOnTouchListener(new View.OnTouchListener() {
                @Override
                public boolean onTouch(View v, MotionEvent e) {
                    switch (e.getActionMasked()) {
                        case MotionEvent.ACTION_DOWN:
                            downX = e.getRawX();
                            downY = e.getRawY();
                            baseX = crossDx;
                            baseY = crossDy;
                            return true;
                        case MotionEvent.ACTION_MOVE:
                            crossDx = baseX + Math.round(e.getRawX() - downX);
                            crossDy = baseY + Math.round(e.getRawY() - downY);
                            changed();
                            return true;
                        case MotionEvent.ACTION_UP:
                        case MotionEvent.ACTION_CANCEL:
                            place();
                            return true;
                        default:
                            return true;
                    }
                }
            });
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setBackground(box(0xF20B0814, Hole.EDGE, 14));
            panel.setPadding(dp(10), dp(8), dp(10), dp(8));
            panel.setClickable(true);
            panel.addView(label(T.s("Crosshair position").toUpperCase(Locale.ROOT), 12.5f, Hole.AMBER2, true));
            readout = label("", 11.5f, Hole.TEXT, false);
            panel.addView(readout);

            LinearLayout arrows = new LinearLayout(GamespaceService.this);
            arrows.addView(button("\u2190", false, nudge(-1, 0)), weight());
            arrows.addView(button("\u2191", false, nudge(0, -1)), weight());
            arrows.addView(button("\u2193", false, nudge(0, 1)), weight());
            arrows.addView(button("\u2192", false, nudge(1, 0)), weight());
            stepBtn = button("1 px", false, new Runnable() {
                @Override
                public void run() {
                    step = step == 1 ? 5 : (step == 5 ? 20 : 1);
                    stepBtn.setText((step + " px").toUpperCase(Locale.ROOT));
                }
            });
            arrows.addView(stepBtn, weight());
            panel.addView(arrows);

            LinearLayout row2 = new LinearLayout(GamespaceService.this);
            row2.addView(button(T.s("Reset"), false, new Runnable() {
                @Override
                public void run() {
                    crossDx = 0;
                    crossDy = 0;
                    changed();
                    place();
                }
            }), weight());
            modeBtn = button(modeText(), false, new Runnable() {
                @Override
                public void run() {
                    store.setNum("cross_mode", store.num("cross_mode", 0) == 1 ? 0 : 1);
                    modeBtn.setText(modeText().toUpperCase(Locale.ROOT));
                    changed();
                    place();
                }
            });
            row2.addView(modeBtn, weight());
            panel.addView(row2);

            LinearLayout row3 = new LinearLayout(GamespaceService.this);
            row3.addView(button(pkg.isEmpty() ? T.s("Save") : T.s("This game"), true, new Runnable() {
                @Override
                public void run() {
                    save(false);
                }
            }), weight());
            row3.addView(button(T.s("All games"), true, new Runnable() {
                @Override
                public void run() {
                    save(true);
                }
            }), weight());
            panel.addView(row3);
            panel.addView(button(T.s("Cancel"), false, new Runnable() {
                @Override
                public void run() {
                    crossDx = origX;
                    crossDy = origY;
                    changed();
                    finish();
                }
            }), new LinearLayout.LayoutParams(-1, -2));
            root.addView(panel, new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
            changed();
        }

        String modeText() {
            return store.num("cross_mode", 0) == 1 ? T.s("Middle: safe area") : T.s("Middle: screen");
        }

        Runnable nudge(final int dx, final int dy) {
            return new Runnable() {
                @Override
                public void run() {
                    crossDx += dx * step;
                    crossDy += dy * step;
                    changed();
                    place();
                }
            };
        }

        void changed() {
            crossDx = Math.max(-sw / 2, Math.min(sw / 2, crossDx));
            crossDy = Math.max(-sh / 2, Math.min(sh / 2, crossDy));
            moveCross();
            readout.setText(T.s("Drag or use the arrows") + "   X " + (crossDx > 0 ? "+" : "") + crossDx + "  Y " + (crossDy > 0 ? "+" : "") + crossDy);
        }

        /** The panel goes to the side (or the edge) that is away from the crosshair. */
        void place() {
            float[] c = crossCentre();
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2);
            if (sw > sh) {
                lp.width = Math.min(dp(300), Math.round(sw * 0.45f));
                lp.gravity = (c[0] > sw * 0.6f ? Gravity.START : Gravity.END) | Gravity.CENTER_VERTICAL;
                lp.setMargins(dp(12), 0, dp(12), 0);
            } else {
                lp.width = sw - dp(24);
                lp.gravity = (c[1] > sh * 0.55f ? Gravity.TOP : Gravity.BOTTOM) | Gravity.CENTER_HORIZONTAL;
                lp.setMargins(0, dp(44), 0, dp(24));
            }
            panel.setLayoutParams(lp);
        }

        void save(boolean all) {
            if (all || pkg.isEmpty()) {
                store.setNum("cross_dx", crossDx);
                store.setNum("cross_dy", crossDy);
                for (String g : store.games()) {
                    store.setNum("cross_dx_" + g, crossDx);
                    store.setNum("cross_dy_" + g, crossDy);
                }
            }
            if (!pkg.isEmpty()) {
                store.setNum("cross_dx_" + pkg, crossDx);
                store.setNum("cross_dy_" + pkg, crossDy);
            }
            finish();
        }

        void finish() {
            stopEditor();
            windows();
        }
    }

    // ---------------------------------------------------------------- the panels

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (panelRoot == null) return;
            if (strip != null) strip.update();
            if (grid != null) grid.refresh();
            h.postDelayed(this, 1000);
        }
    };

    private void open(boolean right) {
        if (panelRoot != null) close(false);
        windowsMetrics();
        final FrameLayout r = new FrameLayout(this);
        r.setBackgroundColor(0x77000000);
        r.setClickable(true);
        r.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                close(true);
            }
        });
        View panel = right ? rightPanel() : leftPanel();
        panel.setClickable(true);
        int pw = Math.min(dp(right ? 350 : 310), Math.round(sw * 0.6f));
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(pw, -1, right ? Gravity.END : Gravity.START);
        r.addView(panel, pp);
        panel.setTranslationX(right ? pw : -pw);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(-1, -1, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        try {
            wm.addView(r, lp);
        } catch (Throwable t) {
            toast(String.valueOf(t.getMessage()));
            return;
        }
        panelRoot = r;
        panel.animate().translationX(0).setDuration(220).start();
        h.post(ticker);
    }

    private void windowsMetrics() {
        d = getResources().getDisplayMetrics().density;
        android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(dm);
        sw = dm.widthPixels;
        sh = dm.heightPixels;
    }

    private void close(boolean animate) {
        final View r = panelRoot;
        if (r == null) return;
        panelRoot = null;
        strip = null;
        grid = null;
        h.removeCallbacks(ticker);
        if (animate && r instanceof FrameLayout && ((FrameLayout) r).getChildCount() > 0) {
            View panel = ((FrameLayout) r).getChildAt(0);
            boolean right = ((FrameLayout.LayoutParams) panel.getLayoutParams()).gravity == Gravity.END;
            panel.animate().translationX(right ? panel.getWidth() : -panel.getWidth()).setDuration(170).withEndAction(new Runnable() {
                @Override
                public void run() {
                    remove(r);
                }
            }).start();
        } else {
            remove(r);
        }
    }

    private TextView label(String t, float sp, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(sp);
        v.setTextColor(color);
        if (bold) v.setTypeface(Hole.head());
        return v;
    }

    private GradientDrawable box(int fill, int stroke, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(radiusDp));
        g.setColor(fill);
        g.setStroke(Math.max(1, dp(1.3f)), stroke);
        return g;
    }

    private TextView button(String text, boolean on, final Runnable click) {
        TextView t = label(text.toUpperCase(Locale.ROOT), 12.5f, on ? Hole.INK : Hole.AMBER2, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(8), dp(9), dp(8), dp(9));
        t.setBackground(on ? box(Hole.AMBER, Hole.AMBER, 10) : box(0xFF14101F, Hole.EDGE, 10));
        t.setClickable(true);
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                click.run();
            }
        });
        return t;
    }

    private LinearLayout.LayoutParams weight() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.setMargins(dp(3), dp(3), dp(3), dp(3));
        return p;
    }

    private View frame(LinearLayout content, String title, int icon) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xF70B0814, 0xF7060409});
        g.setStroke(Math.max(1, dp(1.5f)), Hole.EDGE);
        col.setBackground(g);
        col.setPadding(dp(12), dp(10), dp(12), dp(8));
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageDrawable(Hole.mark(this, Hole.MINT));
        head.addView(logo, new LinearLayout.LayoutParams(dp(26), dp(26)));
        TextView tt = label(title.toUpperCase(Locale.ROOT), 15, Hole.AMBER2, true);
        tt.setLetterSpacing(0.08f);
        tt.setPadding(dp(8), 0, 0, 0);
        head.addView(tt, new LinearLayout.LayoutParams(0, -2, 1));
        if (!pkg.isEmpty()) {
            TextView gn = label(GameLibrary.label(this, pkg), 11.5f, Hole.DIM, false);
            gn.setSingleLine(true);
            gn.setMaxWidth(dp(120));
            gn.setEllipsize(android.text.TextUtils.TruncateAt.END);
            head.addView(gn);
        }
        col.addView(head, new LinearLayout.LayoutParams(-1, -2));
        View line = new View(this);
        line.setBackgroundColor(Hole.EDGE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
        lp.setMargins(0, dp(8), 0, dp(6));
        col.addView(line, lp);
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(content, new ScrollView.LayoutParams(-1, -2));
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        return col;
    }

    // ---- right: the tools

    private View rightPanel() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        strip = new GsTools.Strip(this, 13);
        c.addView(strip.view, new LinearLayout.LayoutParams(-1, -2));
        View sp = new View(this);
        c.addView(sp, new LinearLayout.LayoutParams(-1, dp(8)));
        grid = new GsTools.Grid(this, 4, 54, 10.5f);
        c.addView(grid.view, new LinearLayout.LayoutParams(-1, -2));
        View sp2 = new View(this);
        c.addView(sp2, new LinearLayout.LayoutParams(-1, dp(6)));
        c.addView(GsTools.sliders(this), new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row = new LinearLayout(this);
        row.addView(button(T.s("Gamespace"), false, new Runnable() {
            @Override
            public void run() {
                close(false);
                startActivity(new Intent(GamespaceService.this, GamespaceActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            }
        }), weight());
        row.addView(button(T.s("Back"), true, new Runnable() {
            @Override
            public void run() {
                close(true);
            }
        }), weight());
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
        rp.topMargin = dp(8);
        c.addView(row, rp);
        return frame(c, T.s("Gamespace"), Hole.Icon.STAR);
    }

    // ---- left: the mouse and the crosshair

    private void section(LinearLayout c, String text) {
        TextView t = label(text.toUpperCase(Locale.ROOT), 11.5f, Hole.DIM, true);
        t.setLetterSpacing(0.1f);
        t.setPadding(dp(2), dp(10), 0, dp(3));
        c.addView(t);
    }

    private View leftPanel() {
        final LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);

        section(c, T.s("Mouse mode"));
        LinearLayout modes = new LinearLayout(this);
        boolean lobby = backend.mode == Engine.LOBBY;
        boolean match = backend.mode == Engine.GAME;
        modes.addView(button(T.s("Home"), lobby, new Runnable() {
            @Override
            public void run() {
                backend.setLobby(true);
                close(true);
            }
        }), weight());
        modes.addView(button(T.s("Match"), match, new Runnable() {
            @Override
            public void run() {
                backend.setLobby(false);
                close(true);
            }
        }), weight());
        c.addView(modes);
        if (!OverlayService.running) {
            TextView n = label(T.s("The mouse mapping is not running. Start it with the Mouse mapping switch."), 11.5f, Hole.DIM, false);
            n.setPadding(dp(2), dp(4), 0, 0);
            c.addView(n);
        }

        LinearLayout row = new LinearLayout(this);
        row.addView(button(backend.mode == Engine.PAUSED ? T.s("Resume") : T.s("Pause"), false, new Runnable() {
            @Override
            public void run() {
                startService(new Intent(GamespaceService.this, OverlayService.class).setAction(OverlayService.A_PAUSE));
                close(true);
            }
        }), weight());
        row.addView(button(T.s("Edit layout"), false, new Runnable() {
            @Override
            public void run() {
                close(false);
                startService(new Intent(GamespaceService.this, OverlayService.class).setAction(OverlayService.A_EDIT));
            }
        }), weight());
        c.addView(row);

        section(c, T.s("Profile"));
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < store.profiles.size(); i++) {
            final int idx = i;
            chips.addView(button(store.profiles.get(i).name, store.current == i, new Runnable() {
                @Override
                public void run() {
                    store.current = idx;
                    store.save();
                    backend.setProfile(store.cur());
                    if (OverlayService.running) startService(new Intent(GamespaceService.this, OverlayService.class).setAction(OverlayService.A_PROFILE));
                    close(true);
                }
            }), new LinearLayout.LayoutParams(-1, -2));
        }
        c.addView(chips);

        section(c, T.s("Crosshair"));
        LinearLayout styles = new LinearLayout(this);
        String[] names = {T.s("Dot"), T.s("Cross"), T.s("Circle"), T.s("Gap")};
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            styles.addView(button(names[i], store.flag("cross", false) && store.num("cross_style", 0) == i, new Runnable() {
                @Override
                public void run() {
                    store.setFlag("cross", true);
                    store.setNum("cross_style", idx);
                    windows();
                    close(false);
                    open(false);
                }
            }), weight());
        }
        c.addView(styles);
        LinearLayout colors = new LinearLayout(this);
        colors.setGravity(Gravity.CENTER);
        for (int i = 0; i < CROSS_COLORS.length; i++) {
            final int idx = i;
            View dot = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(CROSS_COLORS[i]);
            g.setStroke(dp(store.num("cross_color", 1) == i ? 3 : 1), store.num("cross_color", 1) == i ? Hole.AMBER2 : 0xFF444444);
            dot.setBackground(g);
            dot.setClickable(true);
            dot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    store.setNum("cross_color", idx);
                    store.setFlag("cross", true);
                    windows();
                    close(false);
                    open(false);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(30), dp(30));
            lp.setMargins(dp(5), dp(8), dp(5), dp(4));
            colors.addView(dot, lp);
        }
        c.addView(colors);
        SeekBar size = new SeekBar(this);
        size.setMax(60);
        size.setProgress(Math.max(0, store.num("cross_size", 28) - 16));
        size.setProgressTintList(ColorStateList.valueOf(Hole.AMBER));
        size.setThumbTintList(ColorStateList.valueOf(Hole.AMBER2));
        size.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean user) {
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
                store.setNum("cross_size", 16 + s.getProgress());
                store.setFlag("cross", true);
                windows();
            }
        });
        c.addView(size, new LinearLayout.LayoutParams(-1, -2));
        c.addView(button(T.s("Crosshair position"), false, new Runnable() {
            @Override
            public void run() {
                editCross();
            }
        }), new LinearLayout.LayoutParams(-1, -2));
        c.addView(button(store.flag("cross", false) ? T.s("Hide crosshair") : T.s("Show crosshair"), false, new Runnable() {
            @Override
            public void run() {
                store.setFlag("cross", !store.flag("cross", false));
                windows();
                close(true);
            }
        }), new LinearLayout.LayoutParams(-1, -2));

        section(c, T.s("Edge bars"));
        LinearLayout edges = new LinearLayout(this);
        edges.addView(button(T.s("Left bar"), store.flag("edge_l", true), new Runnable() {
            @Override
            public void run() {
                store.setFlag("edge_l", !store.flag("edge_l", true));
                windows();
                close(true);
            }
        }), weight());
        edges.addView(button(T.s("Right bar"), store.flag("edge_r", true), new Runnable() {
            @Override
            public void run() {
                store.setFlag("edge_r", !store.flag("edge_r", true));
                windows();
                close(true);
            }
        }), weight());
        c.addView(edges);

        LinearLayout row2 = new LinearLayout(this);
        row2.addView(button(T.s("Stop panels"), false, new Runnable() {
            @Override
            public void run() {
                stopSelf();
            }
        }), weight());
        row2.addView(button(T.s("Back"), true, new Runnable() {
            @Override
            public void run() {
                close(true);
            }
        }), weight());
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
        rp.topMargin = dp(12);
        c.addView(row2, rp);
        return frame(c, T.s("Mouse Pro"), Hole.Icon.MOUSE);
    }
}
