package com.example.workhours;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.view.KeyEvent;

public class WorkAlarmRingService extends Service {
    public static final String ACTION_START = "com.example.workhours.ALARM_START";
    public static final String ACTION_STOP = "com.example.workhours.ALARM_STOP";
    public static final String ACTION_SNOOZE = "com.example.workhours.ALARM_SNOOZE";
    public static final String EXTRA_SNOOZE_COUNT = "snooze_count";

    private static final String PREFS = "work_hours_prefs";
    private static final String CHANNEL = "work_alarm_ringing_v3";
    private static final int NOTIFICATION_ID = 7301;
    private static final long VOLUME_KEY_POLL_MS = 120L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Ringtone ringtone;
    private Vibrator vibrator;
    private AudioManager audioManager;
    private MediaSession mediaSession;
    private int currentSnoozeCount;
    private int lastAlarmVolume = -1;
    private boolean hardwareActionConsumed;
    private boolean ringing;

    private final Runnable volumeKeyMonitor = new Runnable() {
        @Override public void run() {
            if (!ringing || hardwareActionConsumed || audioManager == null) return;
            String action = prefs().getString(
                    WorkAlarmOptions.KEY_ACTION_KEY,
                    WorkAlarmOptions.DEFAULT_KEY_ACTION);
            if (!"stop".equals(action) && !"snooze".equals(action)) return;

            try {
                int current = audioManager.getStreamVolume(AudioManager.STREAM_ALARM);
                if (lastAlarmVolume >= 0 && current != lastAlarmVolume) {
                    try {
                        audioManager.setStreamVolume(
                                AudioManager.STREAM_ALARM,
                                lastAlarmVolume,
                                0);
                    } catch (Exception ignored) { }
                    handleConfiguredHardwareAction();
                    return;
                }
                lastAlarmVolume = current;
            } catch (Exception ignored) { }
            handler.postDelayed(this, VOLUME_KEY_POLL_MS);
        }
    };

    public static Intent createAlarmScreenIntent(Context context, int snoozeCount) {
        return new Intent(context, WorkAlarmActivity.class)
                .putExtra(EXTRA_SNOOZE_COUNT, snoozeCount)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }

    @Override public void onCreate() {
        super.onCreate();
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) {
            NotificationChannel c = new NotificationChannel(
                    CHANNEL,
                    WorkLanguage.text(R.string.wh_text_071),
                    NotificationManager.IMPORTANCE_HIGH);
            c.setDescription(WorkLanguage.text(R.string.wh_text_072));
            c.setSound(null, null);
            c.enableVibration(false);
            c.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            nm.createNotificationChannel(c);
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_START : intent.getAction();
        if (ACTION_STOP.equals(action)) {
            stopAlarm();
            return START_NOT_STICKY;
        }
        if (ACTION_SNOOZE.equals(action)) {
            snooze();
            return START_NOT_STICKY;
        }

        // A duplicate/manual trigger can arrive while this service is already
        // ringing. Always tear down the previous cycle before replacing its fields;
        // otherwise an old Ringtone can keep playing after its reference is lost.
        if (ringing || ringtone != null || vibrator != null || mediaSession != null) {
            ringing = false;
            handler.removeCallbacksAndMessages(null);
            stopAlarmResources();
            releaseHardwareControls();
        }

        currentSnoozeCount = intent == null
                ? 0
                : intent.getIntExtra(EXTRA_SNOOZE_COUNT, 0);
        hardwareActionConsumed = false;
        ringing = true;

        startForeground(NOTIFICATION_ID, buildNotification());
        startHardwareControls();
        startSoundAndVibration();
        scheduleAutoStop();
        return START_NOT_STICKY;
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private Notification buildNotification() {
        SharedPreferences p = prefs();
        int snoozeMinutes = p.getInt(
                WorkAlarmOptions.SNOOZE_MINUTES_KEY,
                WorkAlarmOptions.DEFAULT_SNOOZE_MINUTES);
        boolean canSnooze = p.getBoolean(
                WorkAlarmOptions.SNOOZE_ENABLED_KEY,
                WorkAlarmOptions.DEFAULT_SNOOZE_ENABLED)
                && currentSnoozeCount < p.getInt(
                        WorkAlarmOptions.SNOOZE_MAX_KEY,
                        WorkAlarmOptions.DEFAULT_SNOOZE_MAX);

        PendingIntent full = PendingIntent.getActivity(
                this,
                7302,
                createAlarmScreenIntent(this, currentSnoozeCount),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop = PendingIntent.getService(
                this,
                7303,
                new Intent(this, WorkAlarmRingService.class).setAction(ACTION_STOP),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(WorkLanguage.text(R.string.wh_text_073))
                .setContentText(WorkLanguage.text(R.string.wh_text_074))
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setAutoCancel(false)
                .setOnlyAlertOnce(true)
                .setPriority(Notification.PRIORITY_MAX)
                .setContentIntent(full)
                .setFullScreenIntent(full, true)
                .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);

        if (canSnooze) {
            PendingIntent snooze = PendingIntent.getService(
                    this,
                    7304,
                    new Intent(this, WorkAlarmRingService.class).setAction(ACTION_SNOOZE),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            b.addAction(new Notification.Action.Builder(
                    null,
                    WorkLanguage.text(R.string.wh_text_075) + snoozeMinutes + WorkLanguage.text(R.string.wh_text_076),
                    snooze).build());
        }
        b.addAction(new Notification.Action.Builder(null, WorkLanguage.text(R.string.wh_text_077), stop).build());
        return b.build();
    }

    private void startHardwareControls() {
        String action = prefs().getString(
                WorkAlarmOptions.KEY_ACTION_KEY,
                WorkAlarmOptions.DEFAULT_KEY_ACTION);
        if (!"stop".equals(action) && !"snooze".equals(action)) return;

        try {
            audioManager = getSystemService(AudioManager.class);
            if (audioManager != null) {
                lastAlarmVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM);
                handler.postDelayed(volumeKeyMonitor, VOLUME_KEY_POLL_MS);
            }
        } catch (Exception ignored) { }

        try {
            mediaSession = new MediaSession(this, "WorkAlarmHardwareKeys");
            mediaSession.setFlags(
                    MediaSession.FLAG_HANDLES_MEDIA_BUTTONS
                            | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
            mediaSession.setPlaybackState(new PlaybackState.Builder()
                    .setActions(PlaybackState.ACTION_STOP
                            | PlaybackState.ACTION_PAUSE
                            | PlaybackState.ACTION_PLAY_PAUSE
                            | PlaybackState.ACTION_SKIP_TO_NEXT
                            | PlaybackState.ACTION_SKIP_TO_PREVIOUS)
                    .setState(PlaybackState.STATE_PLAYING, 0L, 1f)
                    .build());
            mediaSession.setCallback(new MediaSession.Callback() {
                @Override public boolean onMediaButtonEvent(Intent mediaButtonIntent) {
                    KeyEvent event = mediaButtonIntent == null
                            ? null
                            : mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
                    if (event != null && event.getAction() == KeyEvent.ACTION_DOWN) {
                        int key = event.getKeyCode();
                        if (key == KeyEvent.KEYCODE_HEADSETHOOK
                                || key == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                                || key == KeyEvent.KEYCODE_MEDIA_STOP
                                || key == KeyEvent.KEYCODE_MEDIA_NEXT
                                || key == KeyEvent.KEYCODE_MEDIA_PREVIOUS) {
                            handler.post(WorkAlarmRingService.this::handleConfiguredHardwareAction);
                            return true;
                        }
                    }
                    return super.onMediaButtonEvent(mediaButtonIntent);
                }

                @Override public void onStop() {
                    handler.post(WorkAlarmRingService.this::handleConfiguredHardwareAction);
                }

                @Override public void onPause() {
                    handler.post(WorkAlarmRingService.this::handleConfiguredHardwareAction);
                }
            });
            mediaSession.setActive(true);
        } catch (Exception ignored) { }
    }

    private void handleConfiguredHardwareAction() {
        if (hardwareActionConsumed || !ringing) return;
        hardwareActionConsumed = true;
        String action = prefs().getString(
                WorkAlarmOptions.KEY_ACTION_KEY,
                WorkAlarmOptions.DEFAULT_KEY_ACTION);
        if ("stop".equals(action)) stopAlarm();
        else if ("snooze".equals(action)) snooze();
        else hardwareActionConsumed = false;
    }

    private void startSoundAndVibration() {
        SharedPreferences p = prefs();
        try {
            String saved = p.getString(WorkAlarmOptions.RINGTONE_URI_KEY, "");
            Uri uri = saved == null || saved.isEmpty()
                    ? RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    : Uri.parse(saved);
            if (uri == null) {
                uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            }
            ringtone = RingtoneManager.getRingtone(this, uri);
            if (ringtone != null) {
                ringtone.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build());
                ringtone.setLooping(true);
                int fadeSeconds = p.getInt(
                        WorkAlarmOptions.FADE_SECONDS_KEY,
                        WorkAlarmOptions.DEFAULT_FADE_SECONDS);
                if (fadeSeconds > 0) {
                    ringtone.setVolume(0.08f);
                    ringtone.play();
                    startFade(fadeSeconds);
                } else {
                    ringtone.setVolume(1f);
                    ringtone.play();
                }
            }
        } catch (Exception ignored) { }

        if (!p.getBoolean(
                WorkAlarmOptions.VIBRATE_KEY,
                WorkAlarmOptions.DEFAULT_VIBRATE)) return;
        try {
            VibratorManager vm = getSystemService(VibratorManager.class);
            vibrator = vm == null ? null : vm.getDefaultVibrator();
            if (vibrator != null && vibrator.hasVibrator()) {
                String pattern = p.getString(
                        WorkAlarmOptions.VIBRATE_PATTERN_KEY,
                        WorkAlarmOptions.DEFAULT_VIBRATE_PATTERN);
                long[] wave;
                if ("strong".equals(pattern)) wave = new long[]{0, 900, 250, 900, 250};
                else if ("pulse".equals(pattern)) wave = new long[]{0, 250, 200, 250, 700};
                else wave = new long[]{0, 700, 500, 700, 500};
                vibrator.vibrate(VibrationEffect.createWaveform(wave, 0));
            }
        } catch (Exception ignored) { }
    }

    private void startFade(int seconds) {
        final int steps = Math.max(1, seconds);
        for (int i = 1; i <= steps; i++) {
            final float volume = 0.08f + (0.92f * i / steps);
            handler.postDelayed(() -> {
                try {
                    if (ringtone != null && ringtone.isPlaying()) {
                        ringtone.setVolume(Math.min(1f, volume));
                    }
                } catch (Exception ignored) { }
            }, i * 1000L);
        }
    }

    private void scheduleAutoStop() {
        int minutes = prefs().getInt(
                WorkAlarmOptions.AUTO_STOP_MINUTES_KEY,
                WorkAlarmOptions.DEFAULT_AUTO_STOP_MINUTES);
        if (minutes > 0) {
            handler.postDelayed(this::stopAlarm, minutes * 60_000L);
        }
    }

    private void snooze() {
        SharedPreferences p = prefs();
        boolean enabled = p.getBoolean(
                WorkAlarmOptions.SNOOZE_ENABLED_KEY,
                WorkAlarmOptions.DEFAULT_SNOOZE_ENABLED);
        int max = p.getInt(
                WorkAlarmOptions.SNOOZE_MAX_KEY,
                WorkAlarmOptions.DEFAULT_SNOOZE_MAX);
        if (enabled && currentSnoozeCount < max) {
            int minutes = p.getInt(
                    WorkAlarmOptions.SNOOZE_MINUTES_KEY,
                    WorkAlarmOptions.DEFAULT_SNOOZE_MINUTES);
            WorkAlarmManager.scheduleSnooze(this, minutes, currentSnoozeCount + 1);
        }
        stopAlarm();
    }

    private void stopAlarm() {
        if (!ringing && ringtone == null && vibrator == null) {
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
            return;
        }
        ringing = false;
        handler.removeCallbacksAndMessages(null);
        stopAlarmResources();
        releaseHardwareControls();
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    @Override public void onDestroy() {
        ringing = false;
        handler.removeCallbacksAndMessages(null);
        stopAlarmResources();
        releaseHardwareControls();
        super.onDestroy();
    }

    private void releaseHardwareControls() {
        try {
            if (mediaSession != null) {
                mediaSession.setActive(false);
                mediaSession.release();
            }
        } catch (Exception ignored) { }
        mediaSession = null;
        audioManager = null;
        lastAlarmVolume = -1;
    }

    private void stopAlarmResources() {
        try {
            if (ringtone != null && ringtone.isPlaying()) ringtone.stop();
        } catch (Exception ignored) { }
        ringtone = null;
        try {
            if (vibrator != null) vibrator.cancel();
        } catch (Exception ignored) { }
        vibrator = null;
    }

    @Override public IBinder onBind(Intent intent) {
        return null;
    }
}
