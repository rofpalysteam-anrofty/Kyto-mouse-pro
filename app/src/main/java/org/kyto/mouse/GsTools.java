// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * The tools of Gamespace, shared by the Toolbox tab of the lobby and the side panels over the game: a grid of switches
 * (do not disturb, screenshot, record, performance ...), two sliders (brightness, volume) and the strip with the numbers of the phone.
 * What needs more rights than an app has (screenshot, record, brightness, performance) goes through the helper (see GameCmd).
 */
final class GsTools {
    interface Host {
        Context ctx();

        Backend backend();

        /** The game this is for ("" in the lobby when none is chosen). */
        String pkg();

        void toast(String s);

        /** Over a game: the panel goes away (before a screenshot). In the lobby: nothing. */
        void closePanel();
    }

    static final class Def {
        final String id;
        final int icon;
        final String label;

        Def(String id, int icon, String label) {
            this.id = id;
            this.icon = icon;
            this.label = label;
        }
    }

    static final Def[] TILES = {
            new Def("dnd", Hole.Icon.NO, "Do not disturb"),
            new Def("popup", Hole.Icon.EYE, "Block pop-ups"),
            new Def("perf", Hole.Icon.BOLT, "Performance"),
            new Def("snap", Hole.Icon.CAMERA, "Screenshot"),
            new Def("rec", Hole.Icon.RECORD, "Record"),
            new Def("clean", Hole.Icon.CLEAN, "Clean RAM"),
            new Def("rot", Hole.Icon.ROTATE, "Lock rotation"),
            new Def("cross", Hole.Icon.CROSS, "Crosshair"),
            new Def("awake", Hole.Icon.SCREEN, "Keep screen on"),
            new Def("map", Hole.Icon.MOUSE, "Mouse mapping"),
            new Def("panel", Hole.Icon.GRID, "Side panels"),
            new Def("music", Hole.Icon.MUSIC, "Floating music"),
            new Def("hud", Hole.Icon.SPEED, "Game HUD"),
            new Def("break", Hole.Icon.CLOCK, "Break reminder"),
            new Def("eye", Hole.Icon.SUN, "Eye care"),
            new Def("touches", Hole.Icon.TAP, "Show touches"),
            new Def("mute", Hole.Icon.MUTE, "Mute media"),
            new Def("wifi", Hole.Icon.SIGNAL, "Low-latency Wi-Fi"),
            new Def("boost", Hole.Icon.STAR, "Auto-boost"),
            new Def("ping", Hole.Icon.PULSE, "Ping meter"),
    };

    /** The break reminder steps in minutes (0 = off). */
    static final int[] BREAKS = {0, 30, 45, 60, 90};

    static volatile boolean recording;
    private static final Handler H = new Handler(Looper.getMainLooper());

    private GsTools() {
    }

    // ---------------------------------------------------------------- what is on

    static boolean dndOn(Context c) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            return nm != null && nm.getCurrentInterruptionFilter() != NotificationManager.INTERRUPTION_FILTER_ALL
                    && nm.getCurrentInterruptionFilter() != NotificationManager.INTERRUPTION_FILTER_UNKNOWN;
        } catch (Throwable t) {
            return false;
        }
    }

    static boolean popupsBlocked(Context c) {
        try {
            return Settings.Global.getInt(c.getContentResolver(), "heads_up_notifications_enabled", 1) == 0;
        } catch (Throwable t) {
            return false;
        }
    }

    static boolean rotationLocked(Context c) {
        try {
            return Settings.System.getInt(c.getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, 1) == 0;
        } catch (Throwable t) {
            return false;
        }
    }

    static int brightness(Context c) {
        try {
            return Settings.System.getInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128);
        } catch (Throwable t) {
            return 128;
        }
    }

    static boolean touchesOn(Context c) {
        try {
            return Settings.System.getInt(c.getContentResolver(), "show_touches", 0) == 1;
        } catch (Throwable t) {
            return false;
        }
    }

    static boolean muted(Context c) {
        try {
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            return am != null && am.isStreamMute(AudioManager.STREAM_MUSIC);
        } catch (Throwable t) {
            return false;
        }
    }

    // the Wi-Fi lock: asks the Wi-Fi chip to keep the connection ready (a lower delay) while the screen is on; what it does depends on the phone
    private static WifiManager.WifiLock wifiLock;

    static synchronized boolean wifiHeld() {
        return wifiLock != null && wifiLock.isHeld();
    }

    @SuppressWarnings("deprecation")
    private static synchronized boolean wifiOn(Context c) {
        try {
            WifiManager w = (WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (w == null) return false;
            int mode = Build.VERSION.SDK_INT >= 29 ? WifiManager.WIFI_MODE_FULL_LOW_LATENCY : WifiManager.WIFI_MODE_FULL_HIGH_PERF;
            wifiLock = w.createWifiLock(mode, "kyto:gamespace");
            wifiLock.setReferenceCounted(false);
            wifiLock.acquire();
            return wifiLock.isHeld();
        } catch (Throwable t) {
            wifiLock = null;
            return false;
        }
    }

    static synchronized void releaseWifi() {
        try {
            if (wifiLock != null && wifiLock.isHeld()) wifiLock.release();
        } catch (Throwable ignore) {
        }
        wifiLock = null;
    }

    /** What "auto-boost" does as a game starts: clean the memory, performance mode, do not disturb (all need the helper to run). */
    static void boost(Backend b, Store st, String pkg) {
        if (b == null || !b.connected()) return;
        b.forceStop("kyto:kill-all");
        b.forceStop("kyto:perf:on");
        st.setFlag("perf", true);
        if (pkg != null && !pkg.isEmpty()) b.forceStop("kyto:gamemode:performance:" + pkg);
        b.forceStop("kyto:dnd:on");
    }

    private static void overlayHint(Host h, boolean on) {
        if (GamespaceService.running) GamespaceService.refresh(h.ctx());
        else if (on) h.toast(T.s("This shows when you open a game from Gamespace (or switch on Side panels)."));
    }

    static boolean isOn(Host h, String id) {
        Context c = h.ctx();
        Store st = Store.get(c);
        switch (id) {
            case "dnd": return dndOn(c);
            case "popup": return popupsBlocked(c);
            case "perf": return st.flag("perf", false);
            case "rec": return recording;
            case "rot": return rotationLocked(c);
            case "cross": return st.flag("cross", false);
            case "awake": return st.flag("awake", false);
            case "map": return OverlayService.running;
            case "panel": return GamespaceService.running;
            case "music": return MusicWidget.isRunning(c);
            case "hud": return st.flag("hud", false);
            case "break": return st.num("break_min", 0) > 0;
            case "eye": return st.num("eye_level", 0) > 0;
            case "touches": return touchesOn(c);
            case "mute": return muted(c);
            case "wifi": return wifiHeld();
            case "boost": return st.flag("boost", false);
            case "ping": return GsPing.running();
            default: return false;
        }
    }

    // ---------------------------------------------------------------- what a tap does

    private static boolean needServer(Host h) {
        if (h.backend().connected()) return true;
        h.toast(T.s("The server is not running.") + " " + T.s("Start it in Mobile PC (Game tab)."));
        return false;
    }

    private static void cmd(Host h, String c) {
        h.backend().forceStop(c);
    }

    static void tap(final Host h, String id, final Runnable after) {
        final Context c = h.ctx();
        final Store st = Store.get(c);
        switch (id) {
            case "dnd": {
                try {
                    NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
                    boolean on = dndOn(c);
                    if (nm != null && nm.isNotificationPolicyAccessGranted()) {
                        nm.setInterruptionFilter(on ? NotificationManager.INTERRUPTION_FILTER_ALL : NotificationManager.INTERRUPTION_FILTER_PRIORITY);
                    } else if (h.backend().connected()) {
                        cmd(h, on ? "kyto:dnd:off" : "kyto:dnd:on");
                    } else {
                        h.toast(T.s("Start the server, or allow Do not disturb access for this app."));
                        c.startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    }
                } catch (Throwable t) {
                    h.toast(String.valueOf(t.getMessage()));
                }
                break;
            }
            case "popup": {
                if (!needServer(h)) return;
                cmd(h, popupsBlocked(c) ? "kyto:headsup:on" : "kyto:headsup:off");
                break;
            }
            case "perf": {
                if (!needServer(h)) return;
                boolean on = !st.flag("perf", false);
                st.setFlag("perf", on);
                cmd(h, on ? "kyto:perf:on" : "kyto:perf:off");
                if (!h.pkg().isEmpty()) cmd(h, "kyto:gamemode:" + (on ? "performance" : "standard") + ":" + h.pkg());
                h.toast(on ? T.s("Performance mode on (depends on the phone)") : T.s("Performance mode off"));
                break;
            }
            case "snap": {
                if (!needServer(h)) return;
                h.closePanel();
                H.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        cmd(h, "kyto:snap");
                        h.toast(T.s("Screenshot saved in Pictures/KytoGamespace"));
                    }
                }, 700);
                break;
            }
            case "rec": {
                if (!needServer(h)) return;
                if (!recording) {
                    recording = true;
                    h.closePanel();
                    cmd(h, "kyto:rec:start");
                    h.toast(T.s("Recording (3 minutes at most). Open this tool again to stop."));
                } else {
                    recording = false;
                    cmd(h, "kyto:rec:stop");
                    h.toast(T.s("Recording saved in Movies/KytoGamespace"));
                }
                break;
            }
            case "clean": {
                if (!needServer(h)) return;
                final long before = GsStats.read(c).ramFree;
                cmd(h, "kyto:kill-all");
                h.toast(T.s("Cleaning ..."));
                H.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        long gain = Math.max(0, GsStats.read(c).ramFree - before);
                        h.toast(T.s("RAM cleaned") + ": +" + Math.round(gain / 1048576.0) + " MB");
                        if (after != null) after.run();
                    }
                }, 2500);
                break;
            }
            case "rot": {
                if (!needServer(h)) return;
                cmd(h, rotationLocked(c) ? "kyto:rot:on" : "kyto:rot:off");
                break;
            }
            case "cross": {
                boolean on = !st.flag("cross", false);
                st.setFlag("cross", on);
                if (GamespaceService.running) GamespaceService.refresh(c);
                else if (on) h.toast(T.s("The crosshair shows when you open a game from Gamespace (or switch on Side panels)."));
                break;
            }
            case "awake": {
                boolean on = !st.flag("awake", false);
                st.setFlag("awake", on);
                if (GamespaceService.running) GamespaceService.refresh(c);
                else if (on) h.toast(T.s("The screen stays on while a game is open from Gamespace (or Side panels is on)."));
                break;
            }
            case "map": {
                if (OverlayService.running) {
                    Launch.stopMapping(c);
                } else {
                    String p = Launch.startMapping(c, h.backend());
                    if (p != null) {
                        h.toast(p);
                        c.startActivity(new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    }
                }
                break;
            }
            case "panel": {
                if (GamespaceService.running) {
                    GamespaceService.stop(c);
                } else if (!Settings.canDrawOverlays(c)) {
                    h.toast(T.s("Allow \"Display over other apps\" first"));
                    c.startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:" + c.getPackageName()))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                } else {
                    GamespaceService.start(c, h.pkg());
                }
                break;
            }
            case "music": {
                if (MusicWidget.isRunning(c)) MusicWidget.stop(c);
                else {
                    String p = MusicWidget.start(c);
                    if (p != null) h.toast(p);
                }
                break;
            }
            case "hud": {
                boolean on = !st.flag("hud", false);
                st.setFlag("hud", on);
                overlayHint(h, on);
                break;
            }
            case "break": {
                int cur = st.num("break_min", 0), at = 0;
                for (int i = 0; i < BREAKS.length; i++) if (BREAKS[i] == cur) at = i;
                int next = BREAKS[(at + 1) % BREAKS.length];
                st.setNum("break_min", next);
                h.toast(next == 0 ? T.s("Break reminder off") : T.s("Break reminder every") + " " + next + " " + T.s("min"));
                overlayHint(h, false);
                break;
            }
            case "eye": {
                int next = (st.num("eye_level", 0) + 1) % 4;
                st.setNum("eye_level", next);
                h.toast(next == 0 ? T.s("Eye care off") : T.s("Eye care") + " " + next + "/3");
                overlayHint(h, false);
                break;
            }
            case "touches": {
                if (!needServer(h)) return;
                cmd(h, touchesOn(c) ? "kyto:touches:off" : "kyto:touches:on");
                break;
            }
            case "mute": {
                try {
                    AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
                    if (am != null) am.adjustStreamVolume(AudioManager.STREAM_MUSIC, muted(c) ? AudioManager.ADJUST_UNMUTE : AudioManager.ADJUST_MUTE, 0);
                } catch (Throwable t) {
                    h.toast(String.valueOf(t.getMessage()));
                }
                break;
            }
            case "wifi": {
                if (wifiHeld()) {
                    releaseWifi();
                    h.toast(T.s("Low-latency Wi-Fi off"));
                } else if (wifiOn(c)) {
                    h.toast(T.s("Low-latency Wi-Fi on (depends on the phone and the Wi-Fi, works while the screen is on)"));
                } else {
                    h.toast(T.s("Wi-Fi is not available"));
                }
                break;
            }
            case "boost": {
                boolean on = !st.flag("boost", false);
                st.setFlag("boost", on);
                h.toast(on ? T.s("Auto-boost on: when a game opens from Gamespace, RAM is cleaned and performance mode and do not disturb start (needs the server)") : T.s("Auto-boost off"));
                break;
            }
            case "ping": {
                boolean on = !GsPing.running();
                GsPing.set(on);
                h.toast(on ? T.s("Ping meter on (a short connection to a public server every few seconds)") : T.s("Ping meter off"));
                break;
            }
            default:
                break;
        }
        if (after != null) H.postDelayed(after, 700);
    }

    // ---------------------------------------------------------------- views

    private static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /** The grid of switches. refresh() repaints them (on / off) after something changed. */
    static final class Grid {
        final LinearLayout view;
        private final List<Object[]> tiles = new ArrayList<Object[]>();
        private final Host host;

        Grid(final Host host, int columns, float boxDp, float textSp) {
            this.host = host;
            final Context c = host.ctx();
            view = new LinearLayout(c);
            view.setOrientation(LinearLayout.VERTICAL);
            LinearLayout row = null;
            int n = 0;
            for (final Def d : TILES) {
                if (n % columns == 0) {
                    row = new LinearLayout(c);
                    view.addView(row, new LinearLayout.LayoutParams(-1, -2));
                }
                n++;
                LinearLayout cell = new LinearLayout(c);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                cell.setPadding(dp(c, 3), dp(c, 5), dp(c, 3), dp(c, 3));
                FrameLayout box = new FrameLayout(c);
                ImageView ic = new ImageView(c);
                box.addView(ic, new FrameLayout.LayoutParams(dp(c, boxDp * 0.52f), dp(c, boxDp * 0.52f), Gravity.CENTER));
                cell.addView(box, new LinearLayout.LayoutParams(dp(c, boxDp), dp(c, boxDp)));
                TextView t = new TextView(c);
                t.setText(T.s(d.label));
                t.setTextSize(textSp);
                t.setTextColor(Hole.TEXT);
                t.setGravity(Gravity.CENTER);
                t.setMaxLines(2);
                t.setPadding(0, dp(c, 3), 0, 0);
                cell.addView(t, new LinearLayout.LayoutParams(dp(c, boxDp + 12), -2));
                cell.setClickable(true);
                cell.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        tap(host, d.id, new Runnable() {
                            @Override
                            public void run() {
                                refresh();
                            }
                        });
                        refresh();
                    }
                });
                row.addView(cell, new LinearLayout.LayoutParams(0, -2, 1));
                tiles.add(new Object[]{d, box, ic, t});
            }
            // empty cells so the last row keeps the same widths
            if (row != null) {
                while (n % columns != 0) {
                    row.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1));
                    n++;
                }
            }
            refresh();
        }

        void refresh() {
            Context c = host.ctx();
            for (Object[] o : tiles) {
                Def d = (Def) o[0];
                boolean on = isOn(host, d.id);
                GradientDrawable g = new GradientDrawable();
                g.setCornerRadius(dp(c, 12));
                g.setColor(on ? 0x44FF8A1E : 0xFF14101F);
                g.setStroke(Math.max(1, dp(c, 1.4f)), on ? Hole.AMBER : Hole.EDGE);
                ((View) o[1]).setBackground(g);
                ((ImageView) o[2]).setImageDrawable(new Hole.Icon(d.icon, on ? Hole.AMBER2 : Hole.TEXT));
                String label = T.s(d.label);
                if (d.id.equals("rec") && recording) label = T.s("Stop recording");
                if (d.id.equals("break") && Store.get(c).num("break_min", 0) > 0) label += " " + Store.get(c).num("break_min", 0) + " " + T.s("min");
                if (d.id.equals("eye") && Store.get(c).num("eye_level", 0) > 0) label += " " + Store.get(c).num("eye_level", 0) + "/3";
                ((TextView) o[3]).setText(label);
                ((TextView) o[3]).setTextColor(on ? Hole.AMBER2 : Hole.TEXT);
            }
        }
    }

    private static SeekBar bar(Context c, int max, int value) {
        SeekBar s = new SeekBar(c);
        s.setMax(max);
        s.setProgress(value);
        s.setProgressTintList(ColorStateList.valueOf(Hole.AMBER));
        s.setThumbTintList(ColorStateList.valueOf(Hole.AMBER2));
        s.setProgressBackgroundTintList(ColorStateList.valueOf(0xFF3B3350));
        return s;
    }

    /** Brightness and volume, one under the other. */
    static View sliders(final Host h) {
        final Context c = h.ctx();
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);

        LinearLayout r1 = new LinearLayout(c);
        r1.setGravity(Gravity.CENTER_VERTICAL);
        ImageView i1 = new ImageView(c);
        i1.setImageDrawable(new Hole.Icon(Hole.Icon.SUN, Hole.AMBER2));
        r1.addView(i1, new LinearLayout.LayoutParams(dp(c, 24), dp(c, 24)));
        SeekBar b = bar(c, 255, brightness(c));
        final long[] last = {0};
        b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean user) {
                if (!user || !h.backend().connected()) return;
                long now = android.os.SystemClock.uptimeMillis();
                if (now - last[0] < 180) return;
                last[0] = now;
                cmd(h, "kyto:bright:" + Math.max(1, p));
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
                if (!h.backend().connected()) h.toast(T.s("The server is not running.") + " " + T.s("Start it in Mobile PC (Game tab)."));
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
                if (h.backend().connected()) cmd(h, "kyto:bright:" + Math.max(1, s.getProgress()));
            }
        });
        r1.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
        col.addView(r1, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout r2 = new LinearLayout(c);
        r2.setGravity(Gravity.CENTER_VERTICAL);
        ImageView i2 = new ImageView(c);
        i2.setImageDrawable(new Hole.Icon(Hole.Icon.VOLUME, Hole.AMBER2));
        r2.addView(i2, new LinearLayout.LayoutParams(dp(c, 24), dp(c, 24)));
        final AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        int max = am != null ? am.getStreamMaxVolume(AudioManager.STREAM_MUSIC) : 15;
        int cur = am != null ? am.getStreamVolume(AudioManager.STREAM_MUSIC) : 0;
        SeekBar v = bar(c, Math.max(1, max), cur);
        v.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean user) {
                if (user && am != null) {
                    try {
                        am.setStreamVolume(AudioManager.STREAM_MUSIC, p, 0);
                    } catch (Throwable ignore) {
                    }
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
            }
        });
        r2.addView(v, new LinearLayout.LayoutParams(0, -2, 1));
        col.addView(r2, new LinearLayout.LayoutParams(-1, -2));
        return col;
    }

    /** The strip with temperature, network speed, free RAM and battery. update() puts in fresh numbers. */
    static final class Strip {
        final LinearLayout view;
        private final TextView temp, net, ram, bat, ping;
        private final View pingCol;
        private final Context c;

        Strip(Context c, float textSp) {
            this.c = c;
            view = new LinearLayout(c);
            view.setGravity(Gravity.CENTER_VERTICAL);
            TextView[] t = new TextView[1];
            temp = cell(view, Hole.Icon.THERMO, textSp);
            net = cell(view, Hole.Icon.SIGNAL, textSp);
            ram = cell(view, Hole.Icon.CHIP, textSp);
            bat = cell(view, Hole.Icon.BATTERY, textSp);
            ping = cell(view, Hole.Icon.PULSE, textSp);
            pingCol = (View) ping.getParent();
            update();
        }

        private TextView cell(LinearLayout parent, int icon, float sp) {
            LinearLayout col = new LinearLayout(c);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            ImageView iv = new ImageView(c);
            iv.setImageDrawable(new Hole.Icon(icon, Hole.TEXT));
            col.addView(iv, new LinearLayout.LayoutParams(dp(c, 18), dp(c, 18)));
            TextView t = new TextView(c);
            t.setTextSize(sp);
            t.setTypeface(Hole.head());
            t.setTextColor(Hole.TEXT);
            t.setGravity(Gravity.CENTER);
            col.addView(t, new LinearLayout.LayoutParams(-2, -2));
            parent.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
            return t;
        }

        void update() {
            GsStats s = GsStats.read(c);
            temp.setText(s.tempC < 0 ? "--" : Math.round(s.tempC) + "\u00B0C");
            temp.setTextColor(s.tempColor());
            net.setText(s.kbPerSec < 0 ? "--" : s.kbPerSec + " KB/s");
            ram.setText(s.ramPct + "%");
            ram.setTextColor(s.ramColor());
            bat.setText(s.battery < 0 ? "--" : s.battery + "%" + (s.charging ? "+" : ""));
            bat.setTextColor(s.battery >= 0 && s.battery <= 15 && !s.charging ? Hole.RED : Hole.TEXT);
            boolean p = GsPing.running();
            pingCol.setVisibility(p ? View.VISIBLE : View.GONE);
            int ms = GsPing.ms;
            ping.setText(ms < 0 ? "--" : ms + " ms");
            ping.setTextColor(ms < 0 ? Hole.DIM : (ms <= 60 ? Hole.GREEN : (ms <= 120 ? Hole.YELLOW : Hole.RED)));
        }
    }
}
