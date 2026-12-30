package com.voidstrap.android;

import android.content.ComponentName;
import android.content.Context;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.service.notification.NotificationListenerService;

import java.util.List;

public final class MusicListener extends NotificationListenerService {
    static MusicListener running;
    private MusicOverlay overlay;

    @Override
    public void onListenerConnected() {
        running = this;
        apply();
    }

    @Override
    public void onListenerDisconnected() {
        close();
        running = null;
    }

    @Override
    public void onDestroy() {
        close();
        running = null;
        super.onDestroy();
    }

    static boolean wanted(Context c) {
        return c.getSharedPreferences("music", MODE_PRIVATE).getBoolean("overlay", false);
    }

    static void want(Context c, boolean on) {
        c.getSharedPreferences("music", MODE_PRIVATE).edit().putBoolean("overlay", on).apply();
        if (running != null) running.apply();
    }

    private void apply() {
        if (!wanted(this)) {
            close();
        } else if (overlay == null) {
            MusicOverlay next = new MusicOverlay(this);
            if (next.show()) overlay = next;
        }
    }

    private void close() {
        if (overlay != null) overlay.hide();
        overlay = null;
    }

    static MediaController player(Context c) {
        try {
            MediaSessionManager m = (MediaSessionManager) c.getSystemService(MEDIA_SESSION_SERVICE);
            List<MediaController> all = m.getActiveSessions(new ComponentName(c, MusicListener.class));
            for (MediaController one : all) {
                PlaybackState s = one.getPlaybackState();
                if (s != null && s.getState() == PlaybackState.STATE_PLAYING) return one;
            }
            return all.isEmpty() ? null : all.get(0);
        } catch (SecurityException e) {
            return null;
        }
    }
}
