package com.example.workhours;

import android.Manifest;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

public final class WorkAlarmNotification {
    private static final String CHANNEL_ID = "work_alarm_sync";
    private static final int NOTIFICATION_ID = 7201;

    private WorkAlarmNotification() { }

    public static void requestPermissionIfNeeded(Activity activity) {
        WorkAlarmPermissionActivity.request(activity);
    }

    public static boolean canPostNotifications(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static void notifyRetryRequired(Context context) {
        if (!canPostNotifications(context)) return;

        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;

        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                WorkLanguage.text(R.string.wh_text_059),
                NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription(WorkLanguage.text(R.string.wh_text_060));
        manager.createNotificationChannel(channel);

        Intent retry = new Intent(context, WorkAlarmRetryActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent retryIntent = PendingIntent.getActivity(
                context, 7203, retry,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder builder = new Notification.Builder(context, CHANNEL_ID);
        builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(WorkLanguage.text(R.string.wh_text_061))
                .setContentText(WorkLanguage.text(R.string.wh_text_062))
                .setContentIntent(retryIntent)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_REMINDER)
                .setVisibility(Notification.VISIBILITY_PUBLIC);

        manager.notify(NOTIFICATION_ID, builder.build());
    }

    public static void notifySyncResult(Context context, boolean success, boolean automatic) {
        if (!canPostNotifications(context)) return;

        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;

        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                WorkLanguage.text(R.string.wh_text_059),
                NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription(WorkLanguage.text(R.string.wh_text_063));
        manager.createNotificationChannel(channel);

        String title;
        String text;
        if (automatic) {
            title = success ? WorkLanguage.text(R.string.wh_text_064) : WorkLanguage.text(R.string.wh_text_065);
            text = success
                    ? WorkLanguage.text(R.string.wh_text_066)
                    : WorkLanguage.text(R.string.wh_text_067);
        } else {
            title = success ? WorkLanguage.text(R.string.wh_text_068) : WorkLanguage.text(R.string.wh_text_069);
            text = success
                    ? WorkLanguage.text(R.string.wh_text_066)
                    : WorkLanguage.text(R.string.wh_text_070);
        }

        Intent openApp = new Intent(context, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
                context, 0, openApp,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder builder = new Notification.Builder(context, CHANNEL_ID);
        builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_STATUS)
                .setVisibility(Notification.VISIBILITY_PUBLIC);

        manager.notify(NOTIFICATION_ID, builder.build());
    }
}
