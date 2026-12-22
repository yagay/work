package com.example.workhours;

import android.app.Activity;
import android.app.NotificationManager;
import android.os.Bundle;
import android.widget.Toast;

public class WorkAlarmRetryActivity extends LocalizedActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        boolean success = WorkAlarmManager.forceSyncNextWeek(this);
        if (success) {
            NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (manager != null) manager.cancel(7201);
            Toast.makeText(this, WorkLanguage.text(R.string.wh_text_394), Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, WorkLanguage.text(R.string.wh_text_395), Toast.LENGTH_LONG).show();
            WorkAlarmNotification.notifyRetryRequired(this);
        }
        finish();
    }
}
