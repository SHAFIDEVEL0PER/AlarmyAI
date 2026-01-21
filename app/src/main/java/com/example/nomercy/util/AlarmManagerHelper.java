package com.example.nomercy.util;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import com.example.nomercy.model.Alarm;
import com.example.nomercy.receiver.AlarmReceiver;

import java.util.Calendar;

public class AlarmManagerHelper {
    private static final String TAG = "AlarmManagerHelper";
    
    public static void scheduleAlarm(Context context, Alarm alarm) {
        if (!alarm.isEnabled()) {
            Log.w(TAG, "Alarm is disabled, not scheduling: " + alarm.getName());
            return;
        }
        
        Log.d(TAG, "Scheduling alarm: " + alarm.getName() + " at " + alarm.getTimeString() + 
              ", Type: " + alarm.getMissionType() + ", ID: " + alarm.getId());

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            Log.e(TAG, "Failed to get AlarmManager instance");
            return;
        }

        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra("ALARM_ID", alarm.getId());
        intent.putExtra("ALARM_NAME", alarm.getName());
        intent.putExtra("CHALLENGE_TEXT", alarm.getChallengeText());
        
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                (int) alarm.getId(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, alarm.getHour());
        calendar.set(Calendar.MINUTE, alarm.getMinute());
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        // For repeating alarms, find the next day that is enabled
        if (alarm.isRepeatAlarm()) {
            boolean[] daysOfWeek = alarm.getDaysOfWeek();
            
            int currentDay = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7; // Convert to our 0-6 format where 0 is Monday
            
            // Check if current day is selected
            if (!daysOfWeek[currentDay]) {
                boolean found = false;
                
                // Try to find the next enabled day
                for (int i = 1; i < 7; i++) {
                    int day = (currentDay + i) % 7;
                    if (daysOfWeek[day]) {
                        calendar.add(Calendar.DAY_OF_YEAR, i);
                        found = true;
                        break;
                    }
                }
                
                // If no enabled day was found, don't schedule
                if (!found) {
                    Log.w(TAG, "No days selected for repeating alarm: " + alarm.getName());
                    return;
                }
            }
        } else {
            // For one-time alarms (no days selected), if time is in the past, schedule for tomorrow
            if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
                calendar.add(Calendar.DAY_OF_YEAR, 1);
            }
        }

        Log.d(TAG, "Scheduling alarm for " + calendar.getTime().toString() + 
            " (ID: " + alarm.getId() + ", Type: " + alarm.getMissionType() + ")");

        // Используем setAlarmClock для максимальной точности
        AlarmManager.AlarmClockInfo alarmClockInfo = new AlarmManager.AlarmClockInfo(calendar.getTimeInMillis(), pendingIntent);
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                Log.d(TAG, "Using AlarmClock for exact scheduling (Android 12+)");
                alarmManager.setAlarmClock(alarmClockInfo, pendingIntent);
            } else {
                Log.w(TAG, "Permission to schedule exact alarms not granted, using approximate alarm");
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
            }
        } else {
            Log.d(TAG, "Using AlarmClock for exact scheduling");
            alarmManager.setAlarmClock(alarmClockInfo, pendingIntent);
        }
        
        Log.d(TAG, "Alarm scheduled successfully for " + alarm.getName());
    }

    public static void cancelAlarm(Context context, Alarm alarm) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            Log.e(TAG, "Failed to get AlarmManager instance");
            return;
        }

        Intent intent = new Intent(context, AlarmReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                (int) alarm.getId(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        alarmManager.cancel(pendingIntent);
        Log.d(TAG, "Canceled alarm with ID: " + alarm.getId());
    }
} 