// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.util.LruCache;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The floating Rofpalys player: a small round button (or, opened, a card) that floats over everything, also over a game. It controls the
 * Rofpalys of this app only: the picture is the cover of the song that plays, the progress bar, previous / play / next and volume work on it, a tap
 * on the picture opens that song in Rofpalys, and the magnifier opens a small Rofpalys: search for a song, tap it and it plays.
 *
 * It runs in the process ":rofpalys" (like the Rofpalys page and its notification), so it reads the song straight from RofpalysPlayback and talks to
 * the page through RofpalysActivity. Because of that it must not write Store (the main process owns that file): its own small settings are in
 * their own file.
 */
public class MusicWidget extends Service {
    private static final String A_START = "org.kyto.mouse.MW_START", A_STOP = "org.kyto.mouse.MW_STOP";
    private static final String CHANNEL = "kyto_music";
    private static final int NOTE = 7342;
    /** only true inside the process ":rofpalys"; the rest of the app asks isRunning() */
    static volatile boolean running;

    private WindowManager wm;
    private WindowManager.LayoutParams lp;
    private FrameLayout root;
    private View bubble, card, seekView, rowView;
    private ImageView bubbleArt, art, playBtn;
    private TextView title, artist, time;
    private Seek seek;
    private Eq eq;
    private LinearLayout mini, results;
    private ScrollView resultsScroll;
    private EditText query;
    private SharedPreferences prefs;
    private final Handler h = new Handler(Looper.getMainLooper());
    private boolean expanded, miniOpen;
    private int savedY, seq;
    private float d;
    private ExecutorService pool;
    private final LruCache<String, Bitmap> covers = new LruCache<>(80);

    /** is the floating player on? (it lives in another process, so a static flag would not tell) */
    @SuppressWarnings("deprecation")
    static boolean isRunning(Context c) {
        try {
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            if (am == null) return false;
            for (ActivityManager.RunningServiceInfo i : am.getRunningServices(200)) {
                if (MusicWidget.class.getName().equals(i.service.getClassName())) return true;
            }
        } catch (Throwable ignore) {
        }
        return false;
    }

    /** Starts the floating player. Returns null when it started, else what is missing. */
    static String start(Context c) {
        if (!Settings.canDrawOverlays(c)) return T.s("Allow \"Display over other apps\" first");
        c.startForegroundService(new Intent(c, MusicWidget.class).setAction(A_START));
        return null;
    }

    static void stop(Context c) {
        c.startService(new Intent(c, MusicWidget.class).setAction(A_STOP));
    }

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }

    private int dp(float v) {
        return Math.round(v * d);
    }

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            progress();
            h.postDelayed(this, 500);
        }
    };

    /** the song changed (told from the thread of the page): show it on the main thread */
    private final Runnable changed = new Runnable() {
        @Override
        public void run() {
            show();
        }
    };

    @Override
    public int onStartCommand(Intent in, int flags, int id) {
        if (in != null && A_STOP.equals(in.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        startForeground(NOTE, note());
        if (!Settings.canDrawOverlays(this)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (root == null) build();
        running = root != null;
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        RofpalysPlayback.stateListener = null;
        h.removeCallbacksAndMessages(null);
        if (pool != null) pool.shutdownNow();
        if (root != null && wm != null) {
            try {
                wm.removeView(root);
            } catch (Throwable ignore) {
            }
        }
        root = null;
        super.onDestroy();
    }

    private Notification note() {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null && nm.getNotificationChannel(CHANNEL) == null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Floating music", NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
        PendingIntent stop = PendingIntent.getService(this, 9, new Intent(this, MusicWidget.class).setAction(A_STOP), PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(T.s("Floating music"))
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(null, T.s("Stop"), stop).build())
                .build();
    }

    // ---------------------------------------------------------------- the window

    private GradientDrawable box(int fill, int stroke, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(radiusDp));
        g.setColor(fill);
        g.setStroke(Math.max(1, dp(1.5f)), stroke);
        return g;
    }

    private ImageView iconBtn(int kind, int sizeDp, final Runnable click) {
        ImageView v = new ImageView(this);
        v.setImageDrawable(new Hole.Icon(kind, Hole.TEXT));
        v.setPadding(dp(sizeDp * 0.22f), dp(sizeDp * 0.22f), dp(sizeDp * 0.22f), dp(sizeDp * 0.22f));
        v.setClickable(true);
        v.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                click.run();
            }
        });
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return v;
    }

    private void build() {
        d = getResources().getDisplayMetrics().density;
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        prefs = getSharedPreferences("rofpalys_widget", MODE_PRIVATE);
        pool = Executors.newFixedThreadPool(2);
        expanded = prefs.getBoolean("open", true);

        root = new FrameLayout(this) {
            @Override
            public boolean dispatchKeyEvent(KeyEvent e) {
                if (miniOpen && e.getKeyCode() == KeyEvent.KEYCODE_BACK) {      // Back closes the small Rofpalys (the window has the keyboard focus while it is open)
                    if (e.getAction() == KeyEvent.ACTION_UP) closeMini();
                    return true;
                }
                return super.dispatchKeyEvent(e);
            }
        };

        // the round button
        bubble = new FrameLayout(this);
        bubble.setBackground(box(0xFF0B0813, Hole.AMBER, 30));
        bubbleArt = new ImageView(this);
        bubbleArt.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bubbleArt.setPadding(dp(4), dp(4), dp(4), dp(4));
        ((FrameLayout) bubble).addView(bubbleArt, new FrameLayout.LayoutParams(dp(54), dp(54)));
        root.addView(bubble, new FrameLayout.LayoutParams(dp(54), dp(54)));

        // the card
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(box(0xF00B0813, Hole.AMBER, 16));
        c.setPadding(dp(10), dp(10), dp(10), dp(8));
        card = c;

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        art = new ImageView(this);
        art.setScaleType(ImageView.ScaleType.CENTER_CROP);
        art.setBackground(box(0xFF14101F, Hole.EDGE, 10));
        art.setClipToOutline(true);
        art.setPadding(dp(2), dp(2), dp(2), dp(2));
        top.addView(art, new LinearLayout.LayoutParams(dp(64), dp(64)));
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(dp(10), 0, dp(6), 0);
        title = new TextView(this);
        title.setTextColor(Hole.TEXT);
        title.setTextSize(14.5f);
        title.setTypeface(Hole.head());
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.MARQUEE);
        title.setMarqueeRepeatLimit(-1);
        title.setSelected(true);
        tx.addView(title);
        artist = new TextView(this);
        artist.setTextColor(Hole.DIM);
        artist.setTextSize(12);
        artist.setSingleLine(true);
        artist.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tx.addView(artist);
        time = new TextView(this);
        time.setTextColor(Hole.AMBER2);
        time.setTextSize(11);
        time.setPadding(0, dp(2), 0, 0);
        tx.addView(time);
        top.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        eq = new Eq(this);
        top.addView(eq, new LinearLayout.LayoutParams(dp(26), dp(26)));
        c.addView(top, new LinearLayout.LayoutParams(dp(300), -2));

        seek = new Seek(this);
        seekView = seek;
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, dp(18));
        sp.topMargin = dp(6);
        c.addView(seek, sp);

        LinearLayout row = new LinearLayout(this);
        rowView = row;
        row.setGravity(Gravity.CENTER);
        row.addView(iconBtn(Hole.Icon.PREV, 40, new Runnable() {
            @Override
            public void run() {
                if (!RofpalysPlayback.command("prev")) openRofpalys(null, null);
            }
        }));
        playBtn = iconBtn(Hole.Icon.PLAY, 50, new Runnable() {
            @Override
            public void run() {
                if (!RofpalysPlayback.command("toggle")) openRofpalys(null, null);
            }
        });
        playBtn.setBackground(box(0x44FF8A1E, Hole.AMBER, 25));
        row.addView(playBtn);
        row.addView(iconBtn(Hole.Icon.NEXT, 40, new Runnable() {
            @Override
            public void run() {
                if (!RofpalysPlayback.command("next")) openRofpalys(null, null);
            }
        }));
        row.addView(iconBtn(Hole.Icon.SEARCH, 38, new Runnable() {
            @Override
            public void run() {
                openMini();
            }
        }), withLeft(6));
        row.addView(iconBtn(Hole.Icon.VOLUME, 36, new Runnable() {
            @Override
            public void run() {
                volume(-1);
            }
        }), withLeft(4));
        row.addView(iconBtn(Hole.Icon.PLUS, 32, new Runnable() {
            @Override
            public void run() {
                volume(1);
            }
        }));
        row.addView(iconBtn(Hole.Icon.CHEVRON, 32, new Runnable() {
            @Override
            public void run() {
                setExpanded(false);
            }
        }));
        c.addView(row, new LinearLayout.LayoutParams(-1, -2));

        mini = buildMini();
        mini.setVisibility(View.GONE);
        c.addView(mini, new LinearLayout.LayoutParams(dp(300), -2));

        root.addView(card, new FrameLayout.LayoutParams(-2, -2));

        // dragging: by the round button, and by the picture and the text of the card
        View.OnTouchListener drag = new View.OnTouchListener() {
            private float sx, sy;
            private int ox, oy;
            private boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        sx = e.getRawX();
                        sy = e.getRawY();
                        ox = lp.x;
                        oy = lp.y;
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        if (Math.abs(e.getRawX() - sx) + Math.abs(e.getRawY() - sy) > dp(6)) moved = true;
                        if (moved) {
                            lp.x = Math.max(0, ox + Math.round(e.getRawX() - sx));
                            lp.y = Math.max(0, oy + Math.round(e.getRawY() - sy));
                            try {
                                wm.updateViewLayout(root, lp);
                            } catch (Throwable ignore) {
                            }
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (moved) {
                            if (!miniOpen) prefs.edit().putInt("x", lp.x).putInt("y", lp.y).apply();
                        } else if (v == bubble) {
                            setExpanded(true);
                        } else if (v == art) {
                            // the picture: the song that plays, opened in Rofpalys (no song yet: Rofpalys itself)
                            openRofpalys(RofpalysPlayback.sTitle.isEmpty() ? null : "now", null);
                        }
                        return true;
                    default:
                        return true;
                }
            }
        };
        bubble.setOnTouchListener(drag);
        art.setOnTouchListener(drag);
        tx.setOnTouchListener(drag);

        lp = new WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING;
        lp.x = prefs.getInt("x", dp(14));
        lp.y = prefs.getInt("y", dp(70));
        try {
            wm.addView(root, lp);
        } catch (Throwable t) {
            root = null;
            stopSelf();
            return;
        }
        setExpanded(expanded);
        RofpalysPlayback.stateListener = new Runnable() {
            @Override
            public void run() {
                h.post(changed);
            }
        };
        h.post(tick);
    }

    private LinearLayout.LayoutParams withLeft(float leftDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.leftMargin = dp(leftDp);
        return p;
    }

    private void setExpanded(boolean on) {
        if (!on && miniOpen) closeMini();
        expanded = on;
        prefs.edit().putBoolean("open", on).apply();
        card.setVisibility(on ? View.VISIBLE : View.GONE);
        bubble.setVisibility(on ? View.GONE : View.VISIBLE);
        show();
    }

    private void volume(int dir) {
        try {
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            if (am != null) am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir > 0 ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI);
        } catch (Throwable ignore) {
        }
    }

    /** Opens Rofpalys (its own screen): route "now" shows the song that plays, "search" the search page (with q). */
    private void openRofpalys(String route, String q) {
        Intent i = new Intent(this, RofpalysActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (route != null) i.putExtra("route", route);
        if (q != null) i.putExtra("q", q);
        try {
            startActivity(i);
        } catch (Throwable ignore) {
        }
        if (miniOpen) closeMini();
    }

    // ---------------------------------------------------------------- the small Rofpalys: search a song, tap it, it plays

    private final Runnable doSearch = new Runnable() {
        @Override
        public void run() {
            search(query.getText().toString().trim());
        }
    };

    private LinearLayout buildMini() {
        LinearLayout m = new LinearLayout(this);
        m.setOrientation(LinearLayout.VERTICAL);

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        query = new EditText(this);
        query.setHint(T.s("Search songs"));
        query.setHintTextColor(Hole.DIM);
        query.setTextColor(Hole.TEXT);
        query.setTextSize(14);
        query.setSingleLine(true);
        query.setInputType(InputType.TYPE_CLASS_TEXT);
        query.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        query.setBackground(box(0xFF14101F, Hole.EDGE, 10));
        query.setPadding(dp(10), 0, dp(10), 0);
        query.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                h.removeCallbacks(doSearch);
                h.postDelayed(doSearch, 280);
            }
        });
        query.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int action, KeyEvent ev) {
                if (action == EditorInfo.IME_ACTION_SEARCH) {
                    hideIme();
                    h.removeCallbacks(doSearch);
                    doSearch.run();
                    return true;
                }
                return false;
            }
        });
        bar.addView(query, new LinearLayout.LayoutParams(0, dp(40), 1));
        bar.addView(iconBtn(Hole.Icon.CLOSE, 38, new Runnable() {
            @Override
            public void run() {
                closeMini();
            }
        }), withLeft(4));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = dp(8);
        m.addView(bar, bp);

        resultsScroll = new ScrollView(this);
        resultsScroll.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) hideIme();
                return false;
            }
        });
        results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        resultsScroll.addView(results, new FrameLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, dp(180));
        rp.topMargin = dp(6);
        m.addView(resultsScroll, rp);

        TextView open = new TextView(this);
        open.setText(T.s("Open Rofpalys"));
        open.setTextColor(Hole.AMBER2);
        open.setTextSize(12.5f);
        open.setTypeface(Hole.head());
        open.setGravity(Gravity.END);
        open.setPadding(dp(8), dp(8), dp(8), dp(2));
        open.setClickable(true);
        open.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openRofpalys("search", query.getText().toString());
            }
        });
        m.addView(open, new LinearLayout.LayoutParams(-1, -2));
        return m;
    }

    private void hideIme() {
        try {
            InputMethodManager im = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (im != null && query != null) im.hideSoftInputFromWindow(query.getWindowToken(), 0);
        } catch (Throwable ignore) {
        }
    }

    private void openMini() {
        if (miniOpen || root == null) return;
        miniOpen = true;
        DisplayMetrics dm = getResources().getDisplayMetrics();
        savedY = lp.y;
        seekView.setVisibility(View.GONE);
        rowView.setVisibility(View.GONE);
        mini.setVisibility(View.VISIBLE);
        int room = dm.heightPixels - dp(8) - dp(182) - dp(8);                   // what is left under the top of the card, the search field and the link
        resultsScroll.getLayoutParams().height = Math.max(dp(90), Math.min(dp(250), room));
        resultsScroll.requestLayout();
        lp.y = dp(8);
        lp.x = Math.max(0, Math.min(lp.x, dm.widthPixels - dp(320)));
        // the keyboard needs a window that can have the focus (the game may notice that it lost it, for as long as this is open)
        lp.flags &= ~WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        try {
            wm.updateViewLayout(root, lp);
        } catch (Throwable ignore) {
        }
        h.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!miniOpen) return;
                query.requestFocus();
                try {
                    InputMethodManager im = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (im != null) im.showSoftInput(query, 0);
                } catch (Throwable ignore) {
                }
            }
        }, 150);
        search(query.getText().toString().trim());
    }

    private void closeMini() {
        if (!miniOpen) return;
        miniOpen = false;
        hideIme();
        h.removeCallbacks(doSearch);
        seq++;
        mini.setVisibility(View.GONE);
        seekView.setVisibility(View.VISIBLE);
        rowView.setVisibility(View.VISIBLE);
        lp.flags |= WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        lp.y = savedY;
        try {
            wm.updateViewLayout(root, lp);
        } catch (Throwable ignore) {
        }
    }

    private void addNote(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(Hole.DIM);
        t.setTextSize(12.5f);
        t.setPadding(dp(6), dp(10), dp(6), dp(10));
        results.addView(t);
    }

    /** asks the page of Rofpalys (it knows the songs); the answer comes back as a list of {id, title, artist} */
    private void search(final String q) {
        final int my = ++seq;
        results.removeAllViews();
        if (q.isEmpty()) return;
        RofpalysActivity a = RofpalysActivity.current;
        if (a == null || !a.onServerPage()) {
            addNote(T.s("Open Rofpalys, sign in and play a song first."));
            return;
        }
        String js = "(function(){try{var r=RW.lib.search(" + JSONObject.quote(q) + ",30).songs||[];return JSON.stringify(r.map(function(s){return{id:s.id,title:s.title,artist:s.artist||''}}));}catch(e){return '[]';}})()";
        a.eval(js, new ValueCallback<String>() {
            @Override
            public void onReceiveValue(String v) {
                if (my != seq || root == null) return;
                showResults(q, v);
            }
        });
    }

    private void showResults(String q, String raw) {
        results.removeAllViews();
        final List<String> ids = new ArrayList<>();
        List<String[]> info = new ArrayList<>();
        try {
            Object o = new JSONTokener(raw == null ? "[]" : raw).nextValue();           // the result of the script comes back as a quoted string
            JSONArray ja = new JSONArray(o instanceof String ? (String) o : "[]");
            for (int i = 0; i < ja.length(); i++) {
                JSONObject s = ja.getJSONObject(i);
                String id = s.optString("id", "");
                if (id.isEmpty()) continue;
                ids.add(id);
                info.add(new String[]{s.optString("title", ""), s.optString("artist", "")});
            }
        } catch (Exception ignore) {
            // no answer we can read: shown as "no songs found"
        }
        if (ids.isEmpty()) {
            addNote(T.s("No songs found"));
            return;
        }
        for (int i = 0; i < ids.size(); i++) results.addView(resultRow(ids, i, info.get(i)[0], info.get(i)[1], q));
    }

    private View resultRow(final List<String> ids, final int index, String t, String ar, final String q) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(4), dp(4), dp(4), dp(4));
        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setBackground(box(0xFF14101F, Hole.EDGE, 8));
        iv.setClipToOutline(true);
        r.addView(iv, new LinearLayout.LayoutParams(dp(42), dp(42)));
        loadCover(ids.get(index), iv);
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(dp(10), 0, dp(4), 0);
        TextView tt = new TextView(this);
        tt.setText(t);
        tt.setTextColor(Hole.TEXT);
        tt.setTextSize(13.5f);
        tt.setTypeface(Hole.head());
        tt.setSingleLine(true);
        tt.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tx.addView(tt);
        TextView aa = new TextView(this);
        aa.setText(ar);
        aa.setTextColor(Hole.DIM);
        aa.setTextSize(11.5f);
        aa.setSingleLine(true);
        aa.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tx.addView(aa);
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
        r.setTag(tt);
        r.setClickable(true);
        r.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                playResult(ids, index, q);
            }
        });
        return r;
    }

    /** plays the tapped song, with the other results after it (like tapping it in the search page of Rofpalys) */
    private void playResult(List<String> ids, int index, String q) {
        RofpalysActivity a = RofpalysActivity.current;
        if (a == null) return;
        String js = "(function(){try{RW.player.playList(" + new JSONArray(ids) + "," + index + ",{name:" + JSONObject.quote(q)
                + ",href:'#/search/'+encodeURIComponent(" + JSONObject.quote(q) + ")});}catch(e){}})()";
        a.eval(js, null);
        hideIme();
        for (int k = 0; k < results.getChildCount(); k++) {
            Object tag = results.getChildAt(k).getTag();
            if (tag instanceof TextView) ((TextView) tag).setTextColor(k == index ? Hole.AMBER2 : Hole.TEXT);
        }
    }

    /** the small cover of a song from the server of Rofpalys (with the cookie of the signed-in page) */
    private void loadCover(final String id, final ImageView iv) {
        Bitmap have = covers.get(id);
        if (have != null) {
            iv.setImageBitmap(have);
            return;
        }
        iv.setTag(id);
        RofpalysActivity a = RofpalysActivity.current;
        if (a == null || pool == null) return;
        final String base = a.serverOrigin();
        if (base.isEmpty()) return;
        final String cookie = CookieManager.getInstance().getCookie(base);
        try {
            pool.execute(new Runnable() {
                @Override
                public void run() {
                    HttpURLConnection cn = null;
                    try {
                        cn = (HttpURLConnection) new URL(base + "/api/cover/" + URLEncoder.encode(id, "UTF-8") + "?s=96").openConnection();
                        cn.setConnectTimeout(4000);
                        cn.setReadTimeout(6000);
                        if (cookie != null) cn.setRequestProperty("Cookie", cookie);
                        InputStream in = cn.getInputStream();
                        final Bitmap b = BitmapFactory.decodeStream(in);
                        in.close();
                        if (b == null) return;
                        covers.put(id, b);
                        h.post(new Runnable() {
                            @Override
                            public void run() {
                                if (id.equals(iv.getTag())) iv.setImageBitmap(b);
                            }
                        });
                    } catch (Throwable ignore) {
                        // no cover: the dark square stays
                    } finally {
                        if (cn != null) cn.disconnect();
                    }
                }
            });
        } catch (Throwable ignore) {
            // the service is closing
        }
    }

    // ---------------------------------------------------------------- the song

    private void show() {
        if (root == null) return;
        String t = RofpalysPlayback.sTitle;
        boolean has = !t.isEmpty();
        boolean playing = has && RofpalysPlayback.sPlaying;
        title.setText(has ? t : T.s("No music playing"));
        artist.setText(has ? RofpalysPlayback.sArtist : T.s("Tap the picture to open Rofpalys"));
        Bitmap b = RofpalysPlayback.artBitmap;
        if (has && b != null && RofpalysPlayback.sId.equals(RofpalysPlayback.artSong)) {
            art.setImageBitmap(b);
            bubbleArt.setImageBitmap(roundCrop(b));
        } else {
            Drawable logo = Hole.mark(this, Hole.MINT);
            art.setImageDrawable(logo);
            bubbleArt.setImageDrawable(logo);
        }
        playBtn.setImageDrawable(new Hole.Icon(playing ? Hole.Icon.PAUSE : Hole.Icon.PLAY, Hole.AMBER2));
        eq.setPlaying(playing);
        progress();
    }

    private Bitmap roundCrop(Bitmap src) {
        int n = dp(46);
        Bitmap out = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        c.drawCircle(n / 2f, n / 2f, n / 2f, p);
        p.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN));
        int side = Math.min(src.getWidth(), src.getHeight());
        android.graphics.Rect from = new android.graphics.Rect((src.getWidth() - side) / 2, (src.getHeight() - side) / 2,
                (src.getWidth() + side) / 2, (src.getHeight() + side) / 2);
        c.drawBitmap(src, from, new android.graphics.Rect(0, 0, n, n), p);
        return out;
    }

    private static String clock(long ms) {
        long s = Math.max(0, ms / 1000);
        return String.format(Locale.US, "%d:%02d", s / 60, s % 60);
    }

    /** the place in the song: the one the page told, moved on by the time that passed while it plays */
    private long position() {
        long pos = RofpalysPlayback.sPos;
        if (RofpalysPlayback.sPlaying) pos += SystemClock.elapsedRealtime() - RofpalysPlayback.sPosAt;
        return pos;
    }

    private void progress() {
        if (root == null || !expanded || miniOpen) return;
        long dur = RofpalysPlayback.sDur;
        boolean has = !RofpalysPlayback.sTitle.isEmpty();
        long pos = Math.max(0, Math.min(position(), dur > 0 ? dur : Long.MAX_VALUE));
        seek.set(dur > 0 ? pos / (float) dur : 0f, dur);
        time.setText(has && dur > 0 ? clock(pos) + " / " + clock(dur) : "");
    }

    // ---------------------------------------------------------------- small views

    /** The thin progress bar: touch it to jump in the song. */
    private final class Seek extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float frac;
        private long dur;

        Seek(Context c) {
            super(c);
        }

        void set(float f, long duration) {
            frac = Math.max(0f, Math.min(1f, f));
            dur = duration;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            float y = getHeight() / 2f, h2 = dp(2.5f), w = getWidth();
            p.setColor(0xFF3B3350);
            c.drawRoundRect(0, y - h2, w, y + h2, h2, h2, p);
            p.setColor(Hole.AMBER);
            c.drawRoundRect(0, y - h2, w * frac, y + h2, h2, h2, p);
            c.drawCircle(w * frac, y, dp(5), p);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (dur <= 0) return true;
            float f = Math.max(0f, Math.min(1f, e.getX() / Math.max(1, getWidth())));
            if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                RofpalysPlayback.sPos = (long) (f * dur);                    // show the new place at once; the page seeks and tells us again
                RofpalysPlayback.sPosAt = SystemClock.elapsedRealtime();
                RofpalysPlayback.command(String.format(Locale.US, "seek:%.1f", f * dur / 1000.0));
            } else if (e.getActionMasked() == MotionEvent.ACTION_DOWN || e.getActionMasked() == MotionEvent.ACTION_MOVE) {
                set(f, dur);
            }
            return true;
        }
    }

    /** Four bars that jump while a song plays. */
    private final class Eq extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean playing;

        Eq(Context c) {
            super(c);
        }

        void setPlaying(boolean on) {
            playing = on;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            float t = SystemClock.uptimeMillis() / 1000f;
            float w = getWidth(), hh = getHeight();
            p.setColor(playing ? Hole.AMBER : Hole.EDGE);
            for (int i = 0; i < 4; i++) {
                float f = playing ? 0.30f + 0.70f * (0.5f + 0.5f * (float) Math.sin(t * (4f + i * 1.7f) + i)) : 0.22f;
                float x = w * (0.08f + i * 0.24f), bw = w * 0.15f;
                c.drawRoundRect(x, hh * (1 - f), x + bw, hh, bw / 2, bw / 2, p);
            }
            if (playing && isAttachedToWindow()) postInvalidateDelayed(50);
        }
    }
}
