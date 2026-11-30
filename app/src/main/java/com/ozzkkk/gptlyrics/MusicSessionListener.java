package com.ozzkkk.gptlyrics;

import android.content.ComponentName;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.content.Intent;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.service.notification.NotificationListenerService;

import java.util.List;

public class MusicSessionListener extends NotificationListenerService {
    private static final String YOUTUBE_MUSIC_PACKAGE = "com.google.android.apps.youtube.music";
    private MediaSessionManager sessionManager;
    private MediaController activeController;
    private MediaController.Callback controllerCallback;
    private boolean requestReceiverRegistered = false;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable positionTicker = new Runnable() {
        @Override public void run() { publishCurrentTrack(); }
    };
    private final BroadcastReceiver requestReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) { refreshActiveSessions(); }
    };

    @Override public void onCreate() {
        super.onCreate();
        IntentFilter filter = new IntentFilter("com.ozzkkk.gptlyrics.REQUEST_TRACK");
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(requestReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(requestReceiver, filter);
        requestReceiverRegistered = true;
    }

    @Override public void onListenerConnected() {
        super.onListenerConnected();
        sessionManager = (MediaSessionManager) getSystemService(MEDIA_SESSION_SERVICE);
        refreshActiveSessions();
        try {
            sessionManager.addOnActiveSessionsChangedListener(this::handleSessions,
                new ComponentName(this, MusicSessionListener.class), mainHandler);
        } catch (SecurityException ignored) {
            // The user may have revoked notification access while the service was running.
        }
    }

    @Override public void onListenerDisconnected() {
        releaseController();
        super.onListenerDisconnected();
    }

    private void refreshActiveSessions() {
        if (sessionManager == null) return;
        try {
            handleSessions(sessionManager.getActiveSessions(
                new ComponentName(this, MusicSessionListener.class)));
        } catch (SecurityException ignored) {
            // Notification listener permission is required to inspect media sessions.
        }
    }

    private void handleSessions(List<MediaController> controllers) {
        MediaController match = null;
        if (controllers != null) {
            for (MediaController controller : controllers) {
                if (YOUTUBE_MUSIC_PACKAGE.equals(controller.getPackageName())) {
                    match = controller;
                    break;
                }
            }
        }
        if (match == activeController) {
            publishCurrentTrack();
            return;
        }
        releaseController();
        activeController = match;
        if (activeController == null) return;

        controllerCallback = new MediaController.Callback() {
            @Override public void onMetadataChanged(MediaMetadata metadata) { publishCurrentTrack(); }
            @Override public void onPlaybackStateChanged(PlaybackState state) { publishCurrentTrack(); }
        };
        activeController.registerCallback(controllerCallback);
        publishCurrentTrack();
    }

    private void publishCurrentTrack() {
        MediaController controller = activeController;
        if (controller == null) return;
        MediaMetadata metadata = controller.getMetadata();
        if (metadata == null) return;

        String title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE);
        String artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST);
        if (artist == null || artist.trim().isEmpty()) {
            artist = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST);
        }
        PlaybackState state = controller.getPlaybackState();
        boolean playing = state != null && state.getState() == PlaybackState.STATE_PLAYING;
        long position = state == null ? 0L : Math.max(0L, state.getPosition());
        if (playing && state.getLastPositionUpdateTime() > 0L) {
            long elapsed = Math.max(0L, SystemClock.elapsedRealtime() - state.getLastPositionUpdateTime());
            position += (long) (elapsed * state.getPlaybackSpeed());
        }

        Intent intent = new Intent("com.ozzkkk.gptlyrics.TRACK_CHANGED");
        intent.setPackage(getPackageName());
        intent.putExtra("title", title);
        intent.putExtra("artist", artist);
        intent.putExtra("packageName", controller.getPackageName());
        intent.putExtra("position", position);
        intent.putExtra("playing", playing);
        sendBroadcast(intent);
        mainHandler.removeCallbacks(positionTicker);
        if (playing) mainHandler.postDelayed(positionTicker, 500L);
    }

    private void releaseController() {
        if (activeController != null && controllerCallback != null) {
            activeController.unregisterCallback(controllerCallback);
        }
        activeController = null;
        controllerCallback = null;
    }

    @Override public void onDestroy() {
        releaseController();
        mainHandler.removeCallbacks(positionTicker);
        if (requestReceiverRegistered) unregisterReceiver(requestReceiver);
        super.onDestroy();
    }
}
