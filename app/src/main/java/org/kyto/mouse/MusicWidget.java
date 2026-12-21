// Kyto Mouse Pro - SPDX-License-Identifier: BSL-1.0
package org.kyto.mouse;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;
import java.util.Locale;

/**
 * The floating music player: a small round button (or, opened, a card) that floats over everything, also over a game. It shows the song
 * of the player that is playing (Rofpalys or any other) with its picture and progress, and has previous / play / next, a seek bar and
 * volume. The song information needs "notification access" (the person allows it once); without it the buttons still work.
 */
public class MusicWidget extends Service {
    private static final String A_START = "org.kyto.mouse.MW_START", A_STOP = "org.kyto.mouse.MW_STOP";
    private static final String CHANNEL = "kyto_music";
    private static final int NOTE = 7342;
    static volatile boolean running;

    private WindowManager wm;
    private WindowManager.LayoutParams lp;
    private FrameLayout root;
    private View bubble, card;
    private ImageView bubbleArt, art, playBtn;
    private TextView title, artist, time;
    private Seek seek;
    private Eq eq;
    private TextView access;
    private final Handler h = new Handler(Looper.getMainLooper());
    private MediaSessionManager msm;
    private ComponentName listener;
    private MediaController ctl;
    private boolean expanded, dragging;
    private float d;

    static boolean listenerAllowed(Context c) {
        try {
            String s = Settings.Secure.getString(c.getContentResolver(), "enabled_notification_listeners");
            return s != null && s.contains(c.getPackageName());
        } catch (Throwable t) {
            return false;
        }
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

    private final MediaController.Callback cb = new MediaController.Callback() {
        @Override
        public void onMetadataChanged(MediaMetadata m) {
            show();
        }

        @Override
        public void onPlaybackStateChanged(PlaybackState s) {
            show();
        }

        @Override
        public void onSessionDestroyed() {
            bind();
        }
    };

    private final MediaSessionManager.OnActiveSessionsChangedListener sessions = new MediaSessionManager.OnActiveSessionsChangedListener() {
        @Override
        public void onActiveSessionsChanged(List<MediaController> list) {
            bind();
        }
    };

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            progress();
            h.postDelayed(this, 500);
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
        running = true;
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        h.removeCallbacksAndMessages(null);
        try {
            if (msm != null) msm.removeOnActiveSessionsChangedListener(sessions);
        } catch (Throwable ignore) {
        }
        if (ctl != null) ctl.unregisterCallback(cb);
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
        msm = (MediaSessionManager) getSystemService(Context.MEDIA_SESSION_SERVICE);
        listener = new ComponentName(this, MusicListener.class);
        final Store st = Store.get(this);
        expanded = st.flag("mw_open", true);

        root = new FrameLayout(this);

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
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, dp(18));
        sp.topMargin = dp(6);
        c.addView(seek, sp);

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        row.addView(iconBtn(Hole.Icon.PREV, 42, new Runnable() {
            @Override
            public void run() {
                if (ctl != null) ctl.getTransportControls().skipToPrevious();
                else Music.press(MusicWidget.this, Backend.get(MusicWidget.this), "prev");
            }
        }));
        playBtn = iconBtn(Hole.Icon.PLAY, 50, new Runnable() {
            @Override
            public void run() {
                if (ctl != null) {
                    PlaybackState s = ctl.getPlaybackState();
                    if (s != null && s.getState() == PlaybackState.STATE_PLAYING) ctl.getTransportControls().pause();
                    else ctl.getTransportControls().play();
                } else {
                    Music.press(MusicWidget.this, Backend.get(MusicWidget.this), "play_pause");
                }
            }
        });
        playBtn.setBackground(box(0x44FF8A1E, Hole.AMBER, 25));
        row.addView(playBtn);
        row.addView(iconBtn(Hole.Icon.NEXT, 42, new Runnable() {
            @Override
            public void run() {
                if (ctl != null) ctl.getTransportControls().skipToNext();
                else Music.press(MusicWidget.this, Backend.get(MusicWidget.this), "next");
            }
        }));
        View gap = new View(this);
        row.addView(gap, new LinearLayout.LayoutParams(dp(10), 1));
        row.addView(iconBtn(Hole.Icon.VOLUME, 38, new Runnable() {
            @Override
            public void run() {
                Music.press(MusicWidget.this, Backend.get(MusicWidget.this), "vol_down");
            }
        }));
        row.addView(iconBtn(Hole.Icon.PLUS, 34, new Runnable() {
            @Override
            public void run() {
                Music.press(MusicWidget.this, Backend.get(MusicWidget.this), "vol_up");
            }
        }));
        row.addView(iconBtn(Hole.Icon.CHEVRON, 34, new Runnable() {
            @Override
            public void run() {
                setExpanded(false);
            }
        }));
        c.addView(row, new LinearLayout.LayoutParams(-1, -2));

        access = new TextView(this);
        access.setTextColor(Hole.AMBER2);
        access.setTextSize(11.5f);
        access.setGravity(Gravity.CENTER);
        access.setText(T.s("Tap here to allow notification access (to see the song)"));
        access.setPadding(0, dp(4), 0, 0);
        access.setClickable(true);
        access.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                } catch (Throwable ignore) {
                }
            }
        });
        c.addView(access);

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
                            Store.get(MusicWidget.this).setNum("mw_x", lp.x);
                            Store.get(MusicWidget.this).setNum("mw_y", lp.y);
                        } else if (v == bubble) {
                            setExpanded(true);
                        } else if (v == art) {
                            if (ctl == null && !Music.openPlayer(MusicWidget.this)) access.performClick();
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
        lp.x = st.num("mw_x", dp(14));
        lp.y = st.num("mw_y", dp(70));
        try {
            wm.addView(root, lp);
        } catch (Throwable t) {
            stopSelf();
            return;
        }
        setExpanded(expanded);
        try {
            msm.addOnActiveSessionsChangedListener(sessions, listener);
        } catch (Throwable ignore) {
        }
        bind();
        h.post(tick);
    }

    private void setExpanded(boolean on) {
        expanded = on;
        Store.get(this).setFlag("mw_open", on);
        card.setVisibility(on ? View.VISIBLE : View.GONE);
        bubble.setVisibility(on ? View.GONE : View.VISIBLE);
        show();
    }

    // ---------------------------------------------------------------- the song

    private void bind() {
        MediaController pick = null;
        boolean allowed = listenerAllowed(this);
        if (allowed) {
            try {
                List<MediaController> l = msm.getActiveSessions(listener);
                String pref = Store.get(this).musicPkg();
                for (MediaController m : l) {
                    PlaybackState s = m.getPlaybackState();
                    if (s != null && s.getState() == PlaybackState.STATE_PLAYING) {
                        pick = m;
                        break;
                    }
                }
                if (pick == null && !pref.isEmpty()) {
                    for (MediaController m : l) if (m.getPackageName().equals(pref)) pick = m;
                }
                if (pick == null && !l.isEmpty()) pick = l.get(0);
            } catch (Throwable ignore) {
            }
        }
        if (ctl != null && (pick == null || !pick.getSessionToken().equals(ctl.getSessionToken()))) {
            ctl.unregisterCallback(cb);
            ctl = null;
        }
        if (pick != null && ctl == null) {
            ctl = pick;
            ctl.registerCallback(cb, h);
        }
        access.setVisibility(allowed ? View.GONE : View.VISIBLE);
        show();
    }

    private Bitmap artOf(MediaMetadata m) {
        if (m == null) return null;
        Bitmap b = m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        if (b == null) b = m.getBitmap(MediaMetadata.METADATA_KEY_ART);
        if (b == null) b = m.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
        return b;
    }

    private void show() {
        if (root == null) return;
        MediaMetadata m = ctl != null ? ctl.getMetadata() : null;
        PlaybackState s = ctl != null ? ctl.getPlaybackState() : null;
        boolean playing = s != null && s.getState() == PlaybackState.STATE_PLAYING;
        CharSequence t = m != null ? m.getText(MediaMetadata.METADATA_KEY_TITLE) : null;
        CharSequence a = m != null ? m.getText(MediaMetadata.METADATA_KEY_ARTIST) : null;
        title.setText(t != null ? t : T.s("No music playing"));
        artist.setText(a != null ? a : (ctl != null ? ctl.getPackageName() : T.s("Tap the picture to open the music app")));
        Bitmap b = artOf(m);
        if (b != null) {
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

    private long position() {
        PlaybackState s = ctl != null ? ctl.getPlaybackState() : null;
        if (s == null) return 0;
        long pos = s.getPosition();
        if (s.getState() == PlaybackState.STATE_PLAYING) {
            pos += (long) ((SystemClock.elapsedRealtime() - s.getLastPositionUpdateTime()) * s.getPlaybackSpeed());
        }
        return pos;
    }

    private void progress() {
        if (root == null || !expanded) return;
        MediaMetadata m = ctl != null ? ctl.getMetadata() : null;
        long dur = m != null ? m.getLong(MediaMetadata.METADATA_KEY_DURATION) : 0;
        long pos = Math.min(position(), dur > 0 ? dur : Long.MAX_VALUE);
        seek.set(dur > 0 ? pos / (float) dur : 0f, dur);
        time.setText(dur > 0 ? clock(pos) + " / " + clock(dur) : (ctl != null ? clock(pos) : ""));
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
            if (dur <= 0 || ctl == null) return true;
            float f = Math.max(0f, Math.min(1f, e.getX() / Math.max(1, getWidth())));
            if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                ctl.getTransportControls().seekTo((long) (f * dur));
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
