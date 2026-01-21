package com.example.nomercy.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;
import android.os.PowerManager;

import com.example.nomercy.AlarmActivity;
import com.example.nomercy.R;
import com.example.nomercy.data.AlarmDatabase;
import com.example.nomercy.model.Alarm;
import com.example.nomercy.service.AlarmService;
import com.example.nomercy.util.AlarmManagerHelper;
import com.example.nomercy.util.AppSettings;

public class AlarmReceiver extends BroadcastReceiver {
    private static final String TAG = "AlarmReceiver";
    private static PowerManager.WakeLock wakeLock;

    @Override
    public void onReceive(Context context, Intent intent) {
        Log.d(TAG, "Alarm received!");

        // Acquire a WakeLock to keep the CPU running
        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        if (wakeLock == null) {
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "NoMercy:AlarmWakeLock");
        }
        if (!wakeLock.isHeld()) {
            wakeLock.acquire(10 * 60 * 1000L /* 10 minutes */);
            Log.d(TAG, "WakeLock acquired");
        }

        // ВАЖНО: Сначала проверяем boot event, так как при загрузке устройства
        // intent НЕ содержит ALARM_ID, и мы должны обработать это до проверки alarmId
        String action = intent.getAction();
        boolean isLockedBoot = Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action);
        boolean isNormalBoot = Intent.ACTION_BOOT_COMPLETED.equals(action);
        boolean isUserUnlocked = Intent.ACTION_USER_UNLOCKED.equals(action);

        // Обработка разблокировки устройства (после LOCKED_BOOT_COMPLETED)
        if (isUserUnlocked) {
            Log.d(TAG, "=== USER UNLOCKED EVENT RECEIVED ===");
            // Перепланируем будильники из БД (теперь доступна credential storage)
            rescheduleAlarms(context);

            // Уведомляем AlarmActivity что устройство разблокировано
            // через broadcast (если она активна)
            Intent unlockIntent = new Intent("com.example.nomercy.USER_UNLOCKED");
            context.sendBroadcast(unlockIntent);
            Log.d(TAG, "Sent USER_UNLOCKED broadcast to AlarmActivity");

            // Release WakeLock
            if (wakeLock != null && wakeLock.isHeld()) {
                wakeLock.release();
                Log.d(TAG, "WakeLock released after user unlocked");
            }
            return;
        }

        if (isLockedBoot || isNormalBoot) {
            Log.d(TAG, "=== BOOT EVENT RECEIVED ===");
            Log.d(TAG, "Action: " + action);
            Log.d(TAG, "Is Locked Boot (early): " + isLockedBoot);
            Log.d(TAG, "Is Normal Boot (after unlock): " + isNormalBoot);

            // При обычной загрузке перепланируем будильники
            if (isNormalBoot) {
                Log.d(TAG, "Normal boot completed, rescheduling alarms");
                rescheduleAlarms(context);
            }

            // Проверяем, был ли будильник активен при выключении (защита от перезагрузки)
            // Это работает и при LOCKED_BOOT_COMPLETED благодаря Device Encrypted storage
            AppSettings appSettings = AppSettings.getInstance(context);
            Log.d(TAG, "Checking boot protection enabled: " + appSettings.isBootProtectionEnabled());
            Log.d(TAG, "Checking alarm was active on shutdown: " + appSettings.wasAlarmActiveOnShutdown());

            if (appSettings.shouldLaunchAlarmOnBoot()) {
                Log.d(TAG, "=== BOOT PROTECTION TRIGGERED ===");
                Log.d(TAG, "Alarm was active when phone was shut down. Starting alarm sound.");

                long savedAlarmId = appSettings.getActiveAlarmIdOnShutdown();
                String savedAlarmName = appSettings.getActiveAlarmNameOnShutdown();
                String savedMissionType = appSettings.getActiveAlarmMissionTypeOnShutdown();

                Log.d(TAG, "Saved alarm ID: " + savedAlarmId);
                Log.d(TAG, "Saved alarm name: " + savedAlarmName);
                Log.d(TAG, "Saved mission type: " + savedMissionType);

                // КРИТИЧНО: Обновляем timestamp СРАЗУ в AlarmReceiver
                // Это гарантирует что при нескольких быстрых перезагрузках подряд
                // timestamp будет свежим даже если AlarmService не успеет запуститься
                appSettings.saveActiveAlarmState(savedAlarmId, savedAlarmName, savedMissionType);
                Log.d(TAG, "Boot protection: Updated timestamp immediately");

                // КРИТИЧНО: Устанавливаем флаг ожидания первой разблокировки
                // AlarmActivity будет запущена только после разблокировки экрана
                appSettings.setWaitingForFirstUnlock(true);
                Log.d(TAG, "Boot protection: Set waiting for first unlock flag");

                // Запускаем только AlarmService - он начнёт звук и вибрацию
                // AlarmActivity НЕ запускаем при заблокированном экране!
                // Service сам запустит Activity когда пользователь разблокирует устройство
                Intent serviceIntent = new Intent(context, AlarmService.class);
                serviceIntent.putExtra("ALARM_ID", savedAlarmId);
                serviceIntent.putExtra("ALARM_NAME", savedAlarmName);
                serviceIntent.putExtra("MISSION_TYPE", savedMissionType);
                serviceIntent.putExtra("FROM_BOOT_PROTECTION", true);

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent);
                } else {
                    context.startService(serviceIntent);
                }
                Log.d(TAG, "Boot protection: Alarm service started (sound + vibration only, waiting for unlock)");

                // Небольшая задержка чтобы Service успел запуститься и взять свой WakeLock
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    // Игнорируем
                }
            } else {
                Log.d(TAG, "Boot protection NOT triggered: either disabled or no active alarm");
            }

            // Освобождаем WakeLock после обработки boot event
            // Service уже запущен и имеет свой foreground notification
            if (wakeLock != null && wakeLock.isHeld()) {
                wakeLock.release();
                Log.d(TAG, "WakeLock released after boot event processing");
            }
            return;
        }

        // Для обычных alarm event'ов проверяем alarmId
        long alarmId = intent.getLongExtra("ALARM_ID", -1);
        String alarmName = intent.getStringExtra("ALARM_NAME");
        String challengeText = intent.getStringExtra("CHALLENGE_TEXT");

        if (alarmId == -1) {
            Log.e(TAG, "Invalid alarm ID");
            return;
        }

        // Start the alarm activity (full-screen)
        Intent alarmActivityIntent = new Intent(context, AlarmActivity.class);
        alarmActivityIntent.putExtra("ALARM_ID", alarmId);
        alarmActivityIntent.putExtra("ALARM_NAME", alarmName);
        alarmActivityIntent.putExtra("CHALLENGE_TEXT", challengeText);
        alarmActivityIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                Intent.FLAG_ACTIVITY_CLEAR_TOP |
                Intent.FLAG_ACTIVITY_SINGLE_TOP |
                Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);

        // Get alarm from database to check mission type and handle rescheduling
        AlarmDatabase db = AlarmDatabase.getInstance(context);
        Alarm alarm = db.getAlarmById(alarmId);

        // Сохраняем состояние для защиты от перезагрузки (если включена)
        // КРИТИЧНО: Сохраняем СРАЗУ, до запуска сервиса, чтобы при мгновенной перезагрузке state был сохранён
        AppSettings appSettings = AppSettings.getInstance(context);
        if (appSettings.isBootProtectionEnabled()) {
            if (alarm != null) {
                // Полное сохранение с JSON данными будильника
                appSettings.saveActiveAlarmStateFull(alarm);
                Log.d(TAG, "Saved full alarm state for boot protection: ID=" + alarm.getId());
            } else {
                // Fallback: сохраняем базовую информацию из intent если БД недоступна
                appSettings.saveActiveAlarmState(alarmId, alarmName != null ? alarmName : "", "");
                Log.d(TAG, "Saved basic alarm state for boot protection (DB unavailable): ID=" + alarmId);
            }
        }

        // Start the alarm service to play sound and vibrate
        // НЕ запускать звук для GEMINI_VOICE миссии (Gemini сам будет говорить)
        if (alarm == null || alarm.getMissionType() != Alarm.MissionType.GEMINI_VOICE) {
            Intent serviceIntent = new Intent(context, AlarmService.class);
            serviceIntent.putExtra("ALARM_ID", alarmId);
            serviceIntent.putExtra("ALARM_NAME", alarmName);
            serviceIntent.putExtra("MISSION_TYPE", alarm != null ? alarm.getMissionType().name() : "");

            // Start the service and activity
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent);
            } else {
                context.startService(serviceIntent);
            }
            Log.d(TAG, "Alarm sound service started for mission: " + (alarm != null ? alarm.getMissionType() : "unknown"));
        } else {
            Log.d(TAG, "GEMINI_VOICE mission - skipping alarm sound, Gemini will speak");
        }

        // Try to show activity immediately (in case full-screen notification is suppressed)
        try {
            context.startActivity(alarmActivityIntent);
        } catch (Exception e) {
            Log.w(TAG, "Unable to start AlarmActivity immediately: " + e.getMessage());
        }

        // Release the WakeLock once the activity is started
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
            Log.d(TAG, "WakeLock released");
        }
        
        if (alarm != null) {
            Log.d(TAG, "=== ALARM LOADED FROM DATABASE ===");
            Log.d(TAG, "Alarm ID: " + alarm.getId());
            Log.d(TAG, "Alarm name: '" + alarm.getName() + "'");
            Log.d(TAG, "Mission type: " + alarm.getMissionType());
            Log.d(TAG, "Chat history length: " + (alarm.getChatHistory() != null ? alarm.getChatHistory().length() : 0));
            Log.d(TAG, "Voice phrases before: '" + alarm.getVoicePhrases() + "'");
            Log.d(TAG, "Voice phrases length before: " + (alarm.getVoicePhrases() != null ? alarm.getVoicePhrases().length() : "null"));
            Log.d(TAG, "Repeat count: " + alarm.getRepeatCount());
            Log.d(TAG, "Use custom phrases: " + alarm.isUseCustomPhrases());
            
            // КРИТИЧНО: НЕ отключать будильник автоматически при срабатывании!
            // Будильник должен отключаться только ПОСЛЕ выполнения миссии в AlarmActivity
            Log.d(TAG, "Alarm triggered: " + alarm.getId() + ", mission must be completed to dismiss");
            
            // Сохраняем информацию о том, нужно ли отключить будильник после выполнения миссии
            boolean isOneTimeAlarm = !shouldRescheduleAlarm(alarm);
            Log.d(TAG, "Is one-time alarm: " + isOneTimeAlarm);
        }
    }
    
    private void rescheduleAlarms(Context context) {
        AlarmDatabase db = AlarmDatabase.getInstance(context);
        for (Alarm alarm : db.getAllAlarms()) {
            if (alarm.isEnabled()) {
                AlarmManagerHelper.scheduleAlarm(context, alarm);
            }
        }
    }
    
    private boolean shouldRescheduleAlarm(Alarm alarm) {
        if (!alarm.isEnabled()) {
            Log.d(TAG, "Alarm disabled, not rescheduling: " + alarm.getId());
            return false;
        }
        
        // Считаем количество выбранных дней
        int selectedDaysCount = 0;
        boolean[] daysOfWeek = alarm.getDaysOfWeek();
        Log.d(TAG, "Checking alarm ID: " + alarm.getId() + ", daysOfWeek: " + java.util.Arrays.toString(daysOfWeek));
        
        if (daysOfWeek != null) {
            for (boolean day : daysOfWeek) {
                if (day) {
                    selectedDaysCount++;
                }
            }
        }
        
        Log.d(TAG, "Selected days count: " + selectedDaysCount);
        
        // КРИТИЧНО: Если НИ ОДНОГО дня не выбрано (selectedDaysCount == 0),
        // это одноразовый будильник - НЕ перепланировать
        if (selectedDaysCount == 0) {
            Log.d(TAG, "One-time alarm (no days selected), NOT rescheduling");
            return false;
        }
        
        // Если выбран только один день - тоже НЕ перепланировать (одноразовый)
        if (selectedDaysCount == 1) {
            Log.d(TAG, "One-time alarm (single day selected), NOT rescheduling");
            return false;
        }
        
        // Перепланировать ТОЛЬКО если выбрано больше одного дня (повторяющийся)
        Log.d(TAG, "Repeating alarm (multiple days selected), WILL reschedule");
        return true;
    }
} 