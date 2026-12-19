// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** The "activation method" screens: the list of the five ways to start the server, and the steps of each one. */
final class Activation {
    static final String[] ORDER = {Backend.M_CABLE, Backend.M_WIRELESS, Backend.M_ROOT, Backend.M_SHIZUKU, Backend.M_LEGACY};

    private final Activity act;
    private final Backend backend;
    private final Ui ui;
    private final Runnable onChange;

    Activation(Activity act, Backend backend, Runnable onChange) {
        this.act = act;
        this.backend = backend;
        this.ui = new Ui(act);
        this.onChange = onChange;
    }

    static String label(String m) {
        if (m.equals(Backend.M_CABLE)) return T.s("Cable / Computer activation");
        if (m.equals(Backend.M_WIRELESS)) return T.s("Wireless activation");
        if (m.equals(Backend.M_ROOT)) return T.s("Root activation");
        if (m.equals(Backend.M_LEGACY)) return "Shizuku (Legacy Mode)";
        return "Shizuku";
    }

    private Backend.Info info(String m) {
        if (backend.busy() && m.equals(backend.method())) return new Backend.Info(1, T.s("Connecting ..."));
        return backend.info(m);
    }

    // ---------------------------------------------------------------- the list

    void chooser() {
        LinearLayout body = ui.column();
        body.addView(ui.dim(T.s("Choose how Kyto Mouse Pro gets the rights to read the mouse and keyboard and to touch the screen. You can change it later in Settings > Activation method.")));
        body.addView(ui.gap(10));
        final Dialog[] d = new Dialog[1];
        String cur = backend.method();
        for (final String m : ORDER) {
            Backend.Info inf = info(m);
            LinearLayout row = ui.column();
            row.setBackground(ui.s.plain(m.equals(cur) ? ui.s.panel2 : ui.s.bg, m.equals(cur) ? ui.s.accent : ui.s.line));
            row.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12));
            row.setLayoutParams(ui.lp(-1, -2, 0, 4, 0, 4));
            TextView t = ui.text(label(m).toUpperCase(java.util.Locale.ROOT), 15, ui.s.text);
            t.setTypeface(ui.s.head);
            t.setLetterSpacing(0.06f);
            row.addView(t);
            row.addView(ui.status(inf.level, inf.text));
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    d[0].dismiss();
                    backend.useMethod(m);
                    onChange.run();
                    steps(m);
                }
            });
            body.addView(row);
        }
        d[0] = ui.dialog(T.s("Activation method"), body);
        d[0].setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface dialog) {
                Store.get(act).setMethod(Store.get(act).method());   // mark as chosen
                onChange.run();
            }
        });
        d[0].show();
    }

    // ---------------------------------------------------------------- the steps of one method

    void steps(final String m) {
        LinearLayout body = ui.column();
        final Ui.Status st = ui.status(0, "");
        body.addView(st);
        body.addView(ui.gap(8));

        if (m.equals(Backend.M_SHIZUKU) || m.equals(Backend.M_LEGACY)) {
            if (m.equals(Backend.M_LEGACY)) {
                body.addView(ui.dim(T.s("Legacy mode starts the server through the Shizuku shell instead of Shizuku's user service. Use it if the normal Shizuku mode does not connect on your phone.")));
                body.addView(ui.gap(8));
            }
            body.addView(ui.dim(T.s("1. Install Shizuku.\n2. Open Shizuku and start it. Android 11 or newer: turn on Wireless debugging in Developer options and follow the steps inside Shizuku. Older Android: use a computer and the command that Shizuku shows.\n3. Come back here and press Allow in Shizuku.\n4. Plug in your mouse and keyboard, then press Start.")));
            body.addView(ui.buttons(
                    ui.button(T.s("Get Shizuku"), false, new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            open("https://github.com/RikkaApps/Shizuku/releases");
                        }
                    }),
                    ui.button(T.s("Open Shizuku"), false, new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Intent i = act.getPackageManager().getLaunchIntentForPackage(Backend.SHIZUKU_PKG);
                            if (i != null) act.startActivity(i);
                            else toast(T.s("Shizuku is not installed"));
                        }
                    })));
            body.addView(ui.buttons(
                    ui.button(T.s("Allow Kyto Mouse Pro in Shizuku"), true, new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            backend.requestPermission();
                        }
                    })));
        } else if (m.equals(Backend.M_ROOT)) {
            body.addView(ui.dim(T.s("Needs a rooted phone (Magisk, KernelSU ...). Press Start server: your root manager asks once. The server keeps running until you stop it or restart the phone.")));
            body.addView(ui.buttons(
                    ui.button(T.s("Start server"), true, new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            backend.activate();
                        }
                    })));
        } else if (m.equals(Backend.M_CABLE)) {
            body.addView(ui.dim(T.s("1. Turn on Developer options (Settings > About phone > tap Build number 7 times) and turn on USB debugging.\n2. Connect the phone to your computer with the cable and allow USB debugging on the phone.\n3. On the computer open a terminal where adb is installed and run this command:")));
            body.addView(ui.gap(6));
            final String cmd = backend.adbCommand();
            TextView c = ui.text(cmd, 12, ui.s.accent2);
            c.setTypeface(ui.s.mono);
            c.setTextIsSelectable(true);
            c.setBackground(ui.s.plain(ui.s.bg, ui.s.line));
            c.setPadding(ui.dp(10), ui.dp(8), ui.dp(10), ui.dp(8));
            body.addView(c);
            body.addView(ui.gap(6));
            body.addView(ui.dim(T.s("4. When it says the server started, unplug the cable and plug in your mouse and keyboard (OTG). Then press Check connection and Start.\nAfter you restart the phone, do steps 2 and 3 again.")));
            body.addView(ui.buttons(
                    ui.button(T.s("Copy"), false, new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            ClipboardManager cm = (ClipboardManager) act.getSystemService(Context.CLIPBOARD_SERVICE);
                            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("adb", cmd));
                            toast(T.s("Copied"));
                        }
                    }),
                    ui.button(T.s("Check connection"), true, new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            backend.reconnect();
                        }
                    })));
        } else {
            body.addView(ui.dim(T.s("This method needs ADB pairing inside the app, which is not in this version. Use Shizuku instead: with Wireless debugging (Android 11 or newer) it also starts without a computer.")));
            body.addView(ui.buttons(
                    ui.button(T.s("Use Shizuku"), true, new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            backend.useMethod(Backend.M_SHIZUKU);
                            onChange.run();
                            steps(Backend.M_SHIZUKU);
                        }
                    })));
        }

        if (!m.equals(Backend.M_WIRELESS)) {
            body.addView(ui.buttons(
                    ui.button(T.s("Stop server"), false, new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            backend.stopServer();
                        }
                    }),
                    ui.button(T.s("Other method"), false, new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            chooser();
                        }
                    })));
        }

        final Dialog d = ui.dialog(label(m), body);
        final Backend.Listener l = new Backend.Listener() {
            @Override
            public void changed() {
                Backend.Info inf = info(m);
                st.set(inf.level, inf.text);
                String why = backend.lastLog;
                if (inf.level < 2 && why != null && !why.isEmpty()) st.set(inf.level, inf.text + "\n" + why);
            }
        };
        l.changed();
        backend.addListener(l);
        d.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface dialog) {
                backend.removeListener(l);
                onChange.run();
            }
        });
        d.show();
    }

    private void open(String url) {
        try {
            act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Throwable t) {
            toast(url);
        }
    }

    private void toast(String s) {
        Toast.makeText(act, s, Toast.LENGTH_SHORT).show();
    }
}
