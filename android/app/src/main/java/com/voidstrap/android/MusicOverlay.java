package com.voidstrap.android;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

final class MusicOverlay {
    private final Context context;
    private final WindowManager windows;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::update;
    private LinearLayout root;
    private LinearLayout panel;
    private TextView title;
    private TextView artist;
    private TextView play;
    private WindowManager.LayoutParams place;

    MusicOverlay(Context context) {
        this.context = context;
        windows = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
    }

    boolean show() {
        if (!Settings.canDrawOverlays(context)) return false;
        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(Color.argb(230, 18, 18, 18));
        shape.setCornerRadius(dp(28));
        root.setBackground(shape);

        TextView note = button("\u266B");
        note.setTextColor(Color.rgb(30, 215, 96));
        root.addView(note);

        panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.HORIZONTAL);
        panel.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);
        title = line(14, Color.WHITE);
        artist = line(12, Color.LTGRAY);
        texts.addView(title);
        texts.addView(artist);
        panel.addView(texts, new LinearLayout.LayoutParams(dp(130), LinearLayout.LayoutParams.WRAP_CONTENT));
        TextView previous = button("\u23EE");
        play = button("\u25B6");
        TextView next = button("\u23ED");
        previous.setOnClickListener(v -> control(-1));
        play.setOnClickListener(v -> control(0));
        next.setOnClickListener(v -> control(1));
        panel.addView(previous);
        panel.addView(play);
        panel.addView(next);
        panel.setVisibility(View.GONE);
        root.addView(panel);

        int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
        place = new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        place.gravity = Gravity.TOP | Gravity.START;
        place.x = dp(12);
        place.y = dp(80);
        drag(note);
        windows.addView(root, place);
        update();
        return true;
    }

    void hide() {
        handler.removeCallbacks(tick);
        if (root != null) windows.removeView(root);
        root = null;
    }

    private void control(int action) {
        MediaController player = MusicListener.player(context);
        if (player == null) return;
        MediaController.TransportControls keys = player.getTransportControls();
        if (action < 0) keys.skipToPrevious();
        else if (action > 0) keys.skipToNext();
        else if (playing(player)) keys.pause();
        else keys.play();
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, 250);
    }

    static boolean playing(MediaController player) {
        PlaybackState state = player.getPlaybackState();
        return state != null && state.getState() == PlaybackState.STATE_PLAYING;
    }

    private void update() {
        handler.removeCallbacks(tick);
        if (root == null || panel.getVisibility() != View.VISIBLE) return;
        MediaController player = MusicListener.player(context);
        MediaMetadata data = player == null ? null : player.getMetadata();
        CharSequence name = data == null ? null : data.getText(MediaMetadata.METADATA_KEY_TITLE);
        CharSequence by = data == null ? null : data.getText(MediaMetadata.METADATA_KEY_ARTIST);
        title.setText(name == null ? "Nothing playing" : name);
        artist.setText(by == null ? "" : by);
        play.setText(player != null && playing(player) ? "\u23F8" : "\u25B6");
        handler.postDelayed(tick, 1000);
    }

    private void drag(View handle) {
        int slop = ViewConfiguration.get(context).getScaledTouchSlop();
        float[] from = new float[4];
        boolean[] moved = new boolean[1];
        handle.setOnTouchListener((v, e) -> {
            if (root == null) return false;
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                from[0] = e.getRawX();
                from[1] = e.getRawY();
                from[2] = place.x;
                from[3] = place.y;
                moved[0] = false;
            } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
                float x = e.getRawX() - from[0];
                float y = e.getRawY() - from[1];
                if (Math.abs(x) > slop || Math.abs(y) > slop) moved[0] = true;
                if (moved[0]) {
                    place.x = (int) (from[2] + x);
                    place.y = (int) (from[3] + y);
                    windows.updateViewLayout(root, place);
                }
            } else if (e.getAction() == MotionEvent.ACTION_UP && !moved[0]) {
                panel.setVisibility(panel.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
                update();
            }
            return true;
        });
    }

    private TextView button(String text) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(20);
        view.setTextColor(Color.WHITE);
        view.setGravity(Gravity.CENTER);
        view.setMinWidth(dp(44));
        view.setMinHeight(dp(44));
        return view;
    }

    private TextView line(int size, int color) {
        TextView view = new TextView(context);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setSingleLine(true);
        view.setEllipsize(TextUtils.TruncateAt.END);
        return view;
    }

    private int dp(int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
