package dev.mictoggle;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.os.SystemClock;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

import java.util.Locale;

/**
 * In a Claude voice call, Bluetooth headphones keep the play/pause button to themselves, but they send volume
 * steps to the phone. A volume step in one direction and then a step in the other direction
 * within PATTERN_MS presses the Mute (or Unmute) button on Claude's call notification.
 */
public class ClaudeListener extends NotificationListenerService {
    static final String TAG = "MicToggleClaude";
    static final String CLAUDE = "com.anthropic.claude";
    private static final String VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION";
    private static final String EXTRA_STREAM = "android.media.EXTRA_VOLUME_STREAM_TYPE";
    private static final String EXTRA_VALUE = "android.media.EXTRA_VOLUME_STREAM_VALUE";
    private static final String EXTRA_PREV = "android.media.EXTRA_PREV_VOLUME_STREAM_VALUE";
    private static final int STREAM_BLUETOOTH_SCO = 6;
    private static final long PATTERN_MS = 1500;
    private static final long COOLDOWN_MS = 1500;

    private int lastDir = 0;
    private long lastStepAt = 0;
    private long lastFireAt = 0;
    private boolean receiverOn = false;

    private final BroadcastReceiver volume = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            int stream = i.getIntExtra(EXTRA_STREAM, -1);
            int value = i.getIntExtra(EXTRA_VALUE, -1);
            int prev = i.getIntExtra(EXTRA_PREV, -1);
            if (stream != AudioManager.STREAM_VOICE_CALL && stream != STREAM_BLUETOOTH_SCO) return;
            if (value == prev || value < 0 || prev < 0) return;
            onStep(value > prev ? 1 : -1, stream, prev, value);
        }
    };

    @Override
    public void onListenerConnected() {
        Log.i(TAG, "listener connected");
        if (!receiverOn) {
            registerReceiver(volume, new IntentFilter(VOLUME_CHANGED), Context.RECEIVER_EXPORTED);
            receiverOn = true;
        }
    }

    @Override
    public void onListenerDisconnected() {
        Log.i(TAG, "listener disconnected");
        if (receiverOn) {
            unregisterReceiver(volume);
            receiverOn = false;
        }
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (!CLAUDE.equals(sbn.getPackageName())) return;
        Notification n = sbn.getNotification();
        StringBuilder sb = new StringBuilder();
        if (n.actions != null) for (Notification.Action a : n.actions) sb.append('[').append(a.title).append(']');
        Log.i(TAG, "claude notification id=" + sbn.getId() + " ongoing=" + sbn.isOngoing()
                + " category=" + n.category + " actions=" + sb);
    }

    private void onStep(int dir, int stream, int prev, int value) {
        long now = SystemClock.uptimeMillis();
        Log.i(TAG, "volume step stream=" + stream + " " + prev + "->" + value);
        boolean pattern = lastDir != 0 && dir == -lastDir && now - lastStepAt <= PATTERN_MS;
        lastDir = dir;
        lastStepAt = now;
        if (!pattern || now - lastFireAt < COOLDOWN_MS) return;
        lastDir = 0;
        lastFireAt = now;
        pressClaudeMute();
    }

    /** Finds Claude's call notification and presses its Mute or Unmute button. */
    private void pressClaudeMute() {
        StatusBarNotification[] all;
        try {
            all = getActiveNotifications();
        } catch (RuntimeException e) {
            Log.w(TAG, "no notifications: " + e);
            return;
        }
        if (all == null) return;
        for (StatusBarNotification sbn : all) {
            if (!CLAUDE.equals(sbn.getPackageName())) continue;
            Notification n = sbn.getNotification();
            if (n.actions == null) continue;
            for (Notification.Action a : n.actions) {
                String t = a.title == null ? "" : a.title.toString().toLowerCase(Locale.ROOT).trim();
                boolean unmute = t.startsWith("unmute");
                if (!unmute && !t.startsWith("mute")) continue;
                try {
                    a.actionIntent.send();
                } catch (PendingIntent.CanceledException e) {
                    Log.w(TAG, "mute button gone: " + e);
                    return;
                }
                // The button says what it will do: "Mute" means Claude was listening.
                boolean nowMuted = !unmute;
                Log.i(TAG, "pressed Claude [" + a.title + "] -> " + (nowMuted ? "muted" : "listening"));
                Notify.buzz(this, nowMuted);
                Speaker.say(this, nowMuted ? "Mic off" : "Mic on", null);
                return;
            }
        }
        Log.i(TAG, "pattern seen, but no Claude call with a Mute button");
    }
}
