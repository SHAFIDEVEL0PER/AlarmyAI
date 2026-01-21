package com.example.nomercy.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.util.Log;
import android.app.AlarmManager;
import android.os.SystemClock;
import android.content.SharedPreferences;
import android.os.Handler;
import android.app.ActivityManager;
import android.content.ComponentName;
import android.os.UserManager;
import android.content.BroadcastReceiver;
import android.content.IntentFilter;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import java.util.List;

import com.example.nomercy.AlarmActivity;
import com.example.nomercy.R;
import com.example.nomercy.util.AppSettings;

public class AlarmService extends Service {
    private static final String TAG = "AlarmService";
    private static final String CHANNEL_ID = "AlarmServiceChannelV3";
    private static final String OLD_CHANNEL_ID = "AlarmServiceChannelV2";
    private static final int NOTIFICATION_ID = 1;

    public static final String ACTION_STOP_SOUND = "com.example.nomercy.ACTION_STOP_SOUND";
    public static final String ACTION_START_SOUND = "com.example.nomercy.ACTION_START_SOUND";
    public static final String ACTION_NOTIFY_RECHECK = "com.example.nomercy.ACTION_NOTIFY_RECHECK";
    public static final String ACTION_UPDATE_NOTIFICATION = "com.example.nomercy.ACTION_UPDATE_NOTIFICATION";
    public static final String ACTION_USER_LEAVING_FOR_CAMERA = "com.example.nomercy.ACTION_USER_LEAVING_FOR_CAMERA";
    public static final String ACTION_USER_RETURNED_FROM_CAMERA = "com.example.nomercy.ACTION_USER_RETURNED_FROM_CAMERA";
    public static final String ACTION_ALARM_DISMISSED = "com.example.nomercy.ACTION_ALARM_DISMISSED";

    private MediaPlayer mediaPlayer;
    private ToneGenerator toneGenerator; // Fallback для Direct Boot
    private Handler toneHandler; // Handler для зацикленного воспроизведения тона
    private Runnable toneRunnable; // Runnable для повтора тона
    private Vibrator vibrator;
    private boolean isVibrating = false;
    private boolean isSoundPlaying = false;
    private boolean isTonePlaying = false; // Флаг для ToneGenerator
    private boolean isUserUsingCamera = false; // Флаг: пользователь использует камеру

    private long currentAlarmId = -1;
    private String currentAlarmName = "";
    private String currentMissionType = "";
    private boolean alarmDismissedNormally = false; // Флаг: будильник отключен нормально (пользователь прошёл миссию)
    private Handler activityCheckHandler = new Handler();
    private Handler stateCheckHandler = new Handler(); // Для периодического сохранения состояния

    // Receiver для отслеживания первой разблокировки экрана после boot
    private BroadcastReceiver userPresentReceiver = null;
    private boolean isWaitingForUnlock = false; // Флаг: ожидаем разблокировку для запуска Activity

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "AlarmService created");
        
        // Get the vibrator service
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorManager vibratorManager = (VibratorManager) getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            vibrator = vibratorManager.getDefaultVibrator();
        } else {
            vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        }

        // Create notification channel for foreground service
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG, "AlarmService started");
        
        // Проверяем что intent не null (может произойти при перезапуске системой)
        if (intent == null) {
            Log.w(TAG, "AlarmService started with null intent - attempting to recover");
            // Попробуем восстановить из последнего известного Intent'а, если возможно
            // В данном случае, просто остановим, чтобы не играть бесконечно
            stopSelf();
            return START_NOT_STICKY;
        }

        String action = intent.getAction();
        if (action != null) {
            switch (action) {
                case ACTION_STOP_SOUND:
                    stopAlarmSound();
                    // Останавливаем периодическую проверку активности, чтобы уведомления
                    // не обновлялись и не вызывали системную вибрацию
                    activityCheckHandler.removeCallbacksAndMessages(null);
                    return START_STICKY;
                case ACTION_START_SOUND:
                    playAlarmSound();
                    startVibration();
                    // Восстанавливаем проверку активности (для recheck сценариев)
                    startActivityCheck();
                    return START_STICKY;
                case ACTION_NOTIFY_RECHECK:
                    notifyRecheck();
                    return START_STICKY;
                case ACTION_UPDATE_NOTIFICATION:
                    // Обновляем уведомление с full-screen intent
                    long updateAlarmId = intent.getLongExtra("ALARM_ID", -1);
                    String updateAlarmName = intent.getStringExtra("ALARM_NAME");
                    if (updateAlarmId != -1) {
                        updateNotification(updateAlarmId, updateAlarmName);
                    }
                    return START_STICKY;
                case ACTION_USER_LEAVING_FOR_CAMERA:
                    // Пользователь открывает камеру - приостанавливаем проверку активности
                    isUserUsingCamera = true;
                    Log.d(TAG, "User is using camera - pausing activity check");
                    return START_STICKY;
                case ACTION_USER_RETURNED_FROM_CAMERA:
                    // Пользователь вернулся из камеры - возобновляем проверку
                    isUserUsingCamera = false;
                    Log.d(TAG, "User returned from camera - resuming activity check");
                    return START_STICKY;
                case ACTION_ALARM_DISMISSED:
                    // Будильник отключен нормально (пользователь прошёл миссию)
                    alarmDismissedNormally = true;
                    Log.d(TAG, "Alarm dismissed normally - clearing boot protection state");
                    // Очищаем состояние защиты от перезагрузки
                    AppSettings.getInstance(this).clearActiveAlarmState();
                    return START_STICKY;
            }
        }
        
        // Get alarm data
        long alarmId = intent.getLongExtra("ALARM_ID", -1);
        String alarmName = intent.getStringExtra("ALARM_NAME");
        String missionType = intent.getStringExtra("MISSION_TYPE");

        // Store current alarm data
        currentAlarmId = alarmId;
        currentAlarmName = alarmName;
        currentMissionType = missionType != null ? missionType : "";
        alarmDismissedNormally = false; // Сбрасываем флаг при запуске

        // Save to SharedPreferences for MainActivity access
        // Проверяем, разблокировано ли устройство перед записью в обычные SharedPreferences
        if (isUserUnlocked()) {
            try {
                SharedPreferences prefs = getSharedPreferences("AlarmServicePrefs", Context.MODE_PRIVATE);
                prefs.edit()
                    .putLong("active_alarm_id", alarmId)
                    .putString("active_alarm_name", alarmName != null ? alarmName : "")
                    .putString("active_alarm_mission_type", currentMissionType)
                    .apply();
            } catch (IllegalStateException e) {
                Log.w(TAG, "Cannot save to credential storage - device not unlocked yet");
            }
        } else {
            Log.d(TAG, "Device not unlocked - skipping credential storage write");
        }

        // Проверяем, нужно ли ожидать разблокировку экрана для запуска Activity
        boolean isFromBootProtection = intent.getBooleanExtra("FROM_BOOT_PROTECTION", false);
        AppSettings appSettings = AppSettings.getInstance(this);
        // КРИТИЧНО: Проверяем флаг в AppSettings напрямую, потому что:
        // 1. FROM_BOOT_PROTECTION может не быть передан при перезапуске сервиса системой
        // 2. Флаг isWaitingForFirstUnlock устанавливается ТОЛЬКО при boot protection
        // 3. Он сбрасывается после разблокировки экрана
        boolean shouldWaitForUnlock = appSettings.isWaitingForFirstUnlock();

        // КРИТИЧНО: Сначала создаём notification и запускаем foreground service
        // чтобы система не убила процесс
        Intent notificationIntent = new Intent(this, AlarmActivity.class);
        notificationIntent.putExtra("ALARM_ID", alarmId);
        notificationIntent.putExtra("FROM_BOOT_PROTECTION", isFromBootProtection);
        PendingIntent pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );

        NotificationCompat.Builder notificationBuilder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Alarm Ringing")
                .setContentText(shouldWaitForUnlock ? "Unlock to dismiss" : "Tap to open")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true);

        // КРИТИЧНО: НЕ устанавливаем fullScreenIntent если ждём разблокировку!
        // fullScreenIntent автоматически запускает Activity на заблокированном экране
        if (!shouldWaitForUnlock) {
            notificationBuilder.setFullScreenIntent(pendingIntent, true);
            Log.d(TAG, "Notification created WITH fullScreenIntent");
        } else {
            Log.d(TAG, "Notification created WITHOUT fullScreenIntent (waiting for unlock)");
        }

        Notification notification = notificationBuilder.build();

        // Start as a foreground service ПЕРВЫМ ДЕЛОМ
        startForeground(NOTIFICATION_ID, notification);

        // КРИТИЧНО: Начинаем звук и вибрацию СРАЗУ после startForeground
        if (!isSoundPlaying) {
            playAlarmSound();
            startVibration();
        }

        // Логируем состояние для отладки
        Log.d(TAG, "shouldWaitForUnlock=" + shouldWaitForUnlock +
              ", isFromBootProtection=" + isFromBootProtection +
              ", isUserUnlocked=" + isUserUnlocked());

        // Обработка режима ожидания разблокировки
        if (shouldWaitForUnlock) {
            // Это boot protection режим - ждём разблокировку экрана
            Log.d(TAG, "Boot protection mode: waiting for screen unlock to launch Activity");
            isWaitingForUnlock = true;
            registerUserPresentReceiver();
            // НЕ запускаем startActivityCheck() - Activity не нужна пока экран заблокирован
        } else {
            // Обычный запуск - Activity уже должна быть запущена или запустится
            // Start periodic check to ensure AlarmActivity stays visible
            isWaitingForUnlock = false; // Сбрасываем на всякий случай
            startActivityCheck();
        }

        // Сохраняем состояние для защиты от перезагрузки (если включена)
        // Делаем это ПОСЛЕ начала звука, чтобы не задерживать
        // ВАЖНО: Обновляем state и при boot запуске тоже, чтобы:
        // 1. Обновить timestamp (иначе при нескольких перезагрузках он устареет)
        // 2. Запустить периодическое обновление для защиты от следующей перезагрузки
        if (appSettings.isBootProtectionEnabled()) {
            appSettings.saveActiveAlarmState(alarmId, alarmName, currentMissionType);
            // Запускаем периодическое обновление состояния (на случай принудительного выключения)
            startPeriodicStateUpdate();
        }
        
        // Make the service "sticky"
        return START_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        // КРИТИЧНО: Принудительно остановить звук MediaPlayer
        try {
            if (mediaPlayer != null) {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                }
                mediaPlayer.reset();
                mediaPlayer.release();
                mediaPlayer = null;
            }
        } catch (Exception e) {
            Log.e(TAG, "Error stopping MediaPlayer", e);
            // Принудительно обнулить MediaPlayer даже при ошибке
            mediaPlayer = null;
        }

        // Останавливаем ToneGenerator
        stopToneAlarm();

        // Stop vibration
        try {
            if (vibrator != null && isVibrating) {
                vibrator.cancel();
                isVibrating = false;
            }
        } catch (Exception e) {
            Log.e(TAG, "Error stopping vibrator", e);
        }

        // Stop activity check and reset camera flag
        activityCheckHandler.removeCallbacksAndMessages(null);
        stateCheckHandler.removeCallbacksAndMessages(null);
        isUserUsingCamera = false;

        // Отменяем регистрацию receiver'а разблокировки экрана
        unregisterUserPresentReceiver();

        // Clear SharedPreferences для MainActivity (только если устройство разблокировано)
        if (isUserUnlocked()) {
            try {
                SharedPreferences prefs = getSharedPreferences("AlarmServicePrefs", Context.MODE_PRIVATE);
                prefs.edit().clear().apply();
            } catch (IllegalStateException e) {
                Log.w(TAG, "Cannot clear credential storage - device not unlocked yet");
            }
        }

        // Очищаем состояние защиты от перезагрузки ТОЛЬКО если будильник был отключен нормально
        if (alarmDismissedNormally) {
            AppSettings.getInstance(this).clearActiveAlarmState();
            Log.d(TAG, "AlarmService destroyed - alarm was dismissed normally, cleared boot protection state");
        } else {
            // Будильник был убит принудительно - НЕ очищаем состояние защиты
            Log.d(TAG, "AlarmService destroyed - alarm NOT dismissed normally, keeping boot protection state");
        }

        Log.d(TAG, "AlarmService destroyed");
    }
    
    // Метод для остановки звука и вибрации
    public void stopAlarmSound() {
        Log.d(TAG, "Stopping alarm sound and vibration");
        isSoundPlaying = false;

        // Останавливаем MediaPlayer
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                }
                mediaPlayer.prepare();
            } catch (Exception e) {
                Log.e(TAG, "Error stopping/preparing media player", e);
            }
        }

        // Останавливаем ToneGenerator
        stopToneAlarm();

        // КРИТИЧНО: Всегда останавливаем вибрацию, независимо от флага isVibrating
        // (флаг может быть не синхронизирован)
        if (vibrator != null) {
            try {
                vibrator.cancel();
                Log.d(TAG, "Vibration cancelled");
            } catch (Exception e) {
                Log.e(TAG, "Error cancelling vibrator", e);
            }
            isVibrating = false;
        }
    }
    
    // Метод для короткой вибрации-уведомления
    public void notifyRecheck() {
        if (vibrator != null && vibrator.hasVibrator()) {
            long[] pattern = {0, 200, 200, 200}; // короткая двойная вибрация
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1));
            } else {
                vibrator.vibrate(pattern, -1);
            }
        }
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        Log.d(TAG, "Task removed - restarting AlarmActivity to ensure alarm continues.");

        // Если есть активный будильник, перезапускаем AlarmActivity
        // НО: если мы ждём разблокировки экрана - НЕ запускаем Activity
        if (currentAlarmId != -1 && !isWaitingForUnlock) {
            // Создаем интент для запуска AlarmActivity
            Intent restartActivityIntent = new Intent(getApplicationContext(), AlarmActivity.class);
            restartActivityIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                                 Intent.FLAG_ACTIVITY_SINGLE_TOP |
                                 Intent.FLAG_ACTIVITY_CLEAR_TOP);
            restartActivityIntent.putExtra("ALARM_ID", currentAlarmId);
            restartActivityIntent.putExtra("ALARM_NAME", currentAlarmName);

            // ВАЖНО: Если устройство не разблокировано, передаём флаг FROM_BOOT_PROTECTION
            // чтобы AlarmActivity загружала alarm из Device Encrypted storage
            if (!isUserUnlocked()) {
                restartActivityIntent.putExtra("FROM_BOOT_PROTECTION", true);
                Log.d(TAG, "Device not unlocked - passing FROM_BOOT_PROTECTION flag");
            }

            // Запускаем активность напрямую
            startActivity(restartActivityIntent);

            Log.d(TAG, "Restarted AlarmActivity with alarm ID: " + currentAlarmId);
        } else if (isWaitingForUnlock) {
            Log.d(TAG, "Task removed but waiting for unlock - NOT starting Activity yet");
        }
        
        // Также перезапускаем сервис для надежности
        Intent restartServiceIntent = new Intent(getApplicationContext(), this.getClass());
        restartServiceIntent.setPackage(getPackageName());
        if (currentAlarmId != -1) {
            restartServiceIntent.putExtra("ALARM_ID", currentAlarmId);
            restartServiceIntent.putExtra("ALARM_NAME", currentAlarmName);
            restartServiceIntent.putExtra("MISSION_TYPE", currentMissionType);
            // КРИТИЧНО: Передаём FROM_BOOT_PROTECTION если ожидаем разблокировку,
            // чтобы при перезапуске сервис снова зарегистрировал receiver
            if (isWaitingForUnlock) {
                restartServiceIntent.putExtra("FROM_BOOT_PROTECTION", true);
                Log.d(TAG, "Passing FROM_BOOT_PROTECTION=true to restarted service (waiting for unlock)");
            }
        }

        // Используем AlarmManager для надежного перезапуска через 1 секунду
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        PendingIntent pendingIntent = PendingIntent.getService(this, 1, restartServiceIntent,
                PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE);
        alarmManager.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + 1000, pendingIntent);
        
        super.onTaskRemoved(rootIntent);
    }
    
    private void schedulePeriodicRestart() {
        // Schedule service to restart itself every 30 seconds
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, AlarmService.class);
        PendingIntent pendingIntent = PendingIntent.getService(this, 9999, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        
        long triggerTime = System.currentTimeMillis() + 30000; // 30 seconds
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
        
        Log.d(TAG, "Scheduled periodic service restart");
    }
    
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = getSystemService(NotificationManager.class);

            // Удаляем старый канал с вибрацией
            if (manager != null) {
                manager.deleteNotificationChannel(OLD_CHANNEL_ID);
            }

            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Alarm Service Channel (FullScreen)",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Channel for Alarm Service");
            // Отключаем вибрацию в канале - вибрация управляется программно через Vibrator
            // чтобы можно было останавливать её независимо от уведомлений
            channel.enableVibration(false);
            channel.setBypassDnd(true);

            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
    
    private void playAlarmSound() {
        if (isSoundPlaying || (mediaPlayer != null && mediaPlayer.isPlaying())) {
            Log.d(TAG, "Alarm sound is already playing.");
            return;
        }

        // Проверяем, разблокировано ли устройство
        boolean userUnlocked = isUserUnlocked();
        Log.d(TAG, "Playing alarm sound. User unlocked: " + userUnlocked);

        try {
            // Setup media player if it's null or released
            if (mediaPlayer == null) {
                mediaPlayer = new MediaPlayer();

                // Set audio attributes BEFORE setDataSource
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    AudioAttributes attributes = new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build();
                    mediaPlayer.setAudioAttributes(attributes);
                } else {
                    mediaPlayer.setAudioStreamType(AudioManager.STREAM_ALARM);
                }

                boolean soundLoaded = false;

                // Попытка 1: Системный рингтон (работает только когда устройство разблокировано)
                if (userUnlocked) {
                    Uri alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
                    if (alarmSound == null) {
                        alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
                    }

                    if (alarmSound != null) {
                        try {
                            mediaPlayer.setDataSource(this, alarmSound);
                            mediaPlayer.setLooping(true);
                            mediaPlayer.prepare();
                            soundLoaded = true;
                            Log.d(TAG, "Loaded alarm sound from system: " + alarmSound);
                        } catch (Exception e) {
                            Log.w(TAG, "Failed to load system alarm sound: " + e.getMessage());
                            mediaPlayer.reset();
                            // Восстанавливаем audio attributes после reset
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                                AudioAttributes attributes = new AudioAttributes.Builder()
                                        .setUsage(AudioAttributes.USAGE_ALARM)
                                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                        .build();
                                mediaPlayer.setAudioAttributes(attributes);
                            }
                        }
                    }
                } else {
                    Log.d(TAG, "Direct Boot mode - skipping system ringtone, trying raw resources");
                }

                // Попытка 2: Встроенный звук из ресурсов (работает в Direct Boot!)
                if (!soundLoaded) {
                    try {
                        // Пробуем загрузить встроенный звук
                        int rawResId = getResources().getIdentifier("alarm_sound", "raw", getPackageName());
                        if (rawResId != 0) {
                            Uri rawUri = Uri.parse("android.resource://" + getPackageName() + "/" + rawResId);
                            mediaPlayer.setDataSource(this, rawUri);
                            mediaPlayer.setLooping(true);
                            mediaPlayer.prepare();
                            soundLoaded = true;
                            Log.d(TAG, "Loaded alarm sound from raw resources (Direct Boot compatible)");
                        } else {
                            Log.d(TAG, "No raw/alarm_sound resource found");
                        }
                    } catch (Exception e) {
                        Log.w(TAG, "Failed to load raw alarm sound: " + e.getMessage());
                        mediaPlayer.reset();
                    }
                }

                // Если звук не загружен - пробуем ToneGenerator как последний fallback
                if (!soundLoaded) {
                    Log.w(TAG, "Could not load any alarm sound - trying ToneGenerator as fallback");
                    mediaPlayer.release();
                    mediaPlayer = null;

                    // Попытка 3: ToneGenerator (крайний случай)
                    if (startToneAlarm()) {
                        isSoundPlaying = true;
                        Log.d(TAG, "ToneGenerator alarm started as fallback");
                        return;
                    }

                    // Если и ToneGenerator не работает - усиленная вибрация
                    startIntenseVibration();
                    isSoundPlaying = false;
                    return;
                }
            }

            // Start
            mediaPlayer.start();
            isSoundPlaying = true;
            Log.d(TAG, "Alarm sound started successfully with MediaPlayer");

        } catch (Exception e) {
            Log.e(TAG, "Error playing alarm sound", e);
            isSoundPlaying = false;
            // При ошибке - пробуем ToneGenerator
            if (!startToneAlarm()) {
                // Если и ToneGenerator не работает - усиленная вибрация
                startIntenseVibration();
            }
        }
    }

    /**
     * Запускает сигнал будильника через ToneGenerator.
     * Используется как fallback когда MediaPlayer недоступен (Direct Boot).
     * @return true если удалось запустить
     */
    private boolean startToneAlarm() {
        try {
            // Останавливаем предыдущий, если есть
            stopToneAlarm();

            toneGenerator = new ToneGenerator(AudioManager.STREAM_ALARM, ToneGenerator.MAX_VOLUME);
            toneHandler = new Handler(getMainLooper());
            isTonePlaying = true;

            // Создаём runnable для зацикленного воспроизведения
            toneRunnable = new Runnable() {
                @Override
                public void run() {
                    if (isTonePlaying && toneGenerator != null) {
                        // Воспроизводим тон CDMA_ALERT_CALL_GUARD - это громкий сигнал будильника
                        toneGenerator.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 1000);
                        // Повторяем через 1.2 секунды
                        toneHandler.postDelayed(this, 1200);
                    }
                }
            };

            // Запускаем первый тон
            toneHandler.post(toneRunnable);
            Log.d(TAG, "ToneGenerator alarm started");
            return true;

        } catch (Exception e) {
            Log.e(TAG, "Failed to start ToneGenerator alarm", e);
            return false;
        }
    }

    /**
     * Останавливает сигнал ToneGenerator
     */
    private void stopToneAlarm() {
        isTonePlaying = false;
        if (toneHandler != null) {
            toneHandler.removeCallbacksAndMessages(null);
            toneHandler = null;
        }
        if (toneGenerator != null) {
            try {
                toneGenerator.stopTone();
                toneGenerator.release();
            } catch (Exception e) {
                Log.e(TAG, "Error stopping ToneGenerator", e);
            }
            toneGenerator = null;
        }
    }

    /**
     * Усиленная вибрация для случаев когда звук недоступен
     */
    private void startIntenseVibration() {
        Log.d(TAG, "Starting intense vibration (no sound available)");
        if (vibrator != null && vibrator.hasVibrator()) {
            // Более агрессивный паттерн вибрации
            long[] pattern = {0, 800, 200, 800, 200, 800, 400};

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
            } else {
                vibrator.vibrate(pattern, 0);
            }

            isVibrating = true;
        }
    }
    
    private void startVibration() {
        if (vibrator != null && vibrator.hasVibrator()) {
            // Define vibration pattern: wait 0ms, vibrate 500ms, wait 500ms, repeat
            long[] pattern = {0, 500, 500};
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
            } else {
                vibrator.vibrate(pattern, 0);
            }
            
            isVibrating = true;
        }
    }
    
    private void updateNotification(long alarmId, String alarmName) {
        Log.d(TAG, "Updating notification with full-screen intent");
        
        // Create a new notification with full-screen intent
        Intent notificationIntent = new Intent(this, AlarmActivity.class);
        notificationIntent.putExtra("ALARM_ID", alarmId);
        notificationIntent.putExtra("ALARM_NAME", alarmName);
        notificationIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | 
                                   Intent.FLAG_ACTIVITY_SINGLE_TOP |
                                   Intent.FLAG_ACTIVITY_CLEAR_TOP);
        
        PendingIntent pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent, 
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Alarm Ringing")
                .setContentText(alarmName != null ? alarmName : "Tap to open")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)
                // Full-screen intent заставит ОС снова показать AlarmActivity
                .setFullScreenIntent(pendingIntent, true)
                .build();
        
        // Update the notification
        NotificationManager notificationManager = 
            (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager != null) {
            notificationManager.notify(NOTIFICATION_ID, notification);
            Log.d(TAG, "Notification updated with full-screen intent");
        }
    }
    
    private void startActivityCheck() {
        Runnable checkRunnable = new Runnable() {
            @Override
            public void run() {
                if (currentAlarmId != -1) {
                    // Если пользователь использует камеру - не перезапускаем активность
                    if (isUserUsingCamera) {
                        Log.d(TAG, "Service check: User is using camera - skipping activity check");
                        // Планируем следующую проверку
                        activityCheckHandler.postDelayed(this, 5000);
                        return;
                    }

                    // Периодически обновляем уведомление для возврата активности
                    updateNotification(currentAlarmId, currentAlarmName);

                    // Проверяем, что активность действительно не на переднем плане
                    try {
                        ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
                        if (am != null) {
                            List<ActivityManager.AppTask> appTasks = am.getAppTasks();
                            boolean isAlarmActivityOnTop = false;

                            if (!appTasks.isEmpty()) {
                                ActivityManager.RecentTaskInfo taskInfo = appTasks.get(0).getTaskInfo();
                                if (taskInfo.topActivity != null) {
                                    isAlarmActivityOnTop = taskInfo.topActivity.getClassName()
                                            .equals(AlarmActivity.class.getName());
                                }
                            }

                            if (!isAlarmActivityOnTop && !isUserUsingCamera) {
                                // Активность не на переднем плане - запускаем её
                                Intent intent = new Intent(AlarmService.this, AlarmActivity.class);
                                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                                               Intent.FLAG_ACTIVITY_REORDER_TO_FRONT |
                                               Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS |
                                               Intent.FLAG_ACTIVITY_SINGLE_TOP);
                                intent.putExtra("ALARM_ID", currentAlarmId);
                                intent.putExtra("ALARM_NAME", currentAlarmName);
                                startActivity(intent);
                                Log.d(TAG, "Service check: AlarmActivity not on top, launching it");
                            }
                        }
                    } catch (SecurityException e) {
                        Log.w(TAG, "Cannot check app tasks: " + e.getMessage());
                    } catch (Exception e) {
                        Log.e(TAG, "Error in activity check: " + e.getMessage());
                    }

                    // Планируем следующую проверку через 5 секунд
                    activityCheckHandler.postDelayed(this, 5000);
                }
            }
        };

        // Запускаем проверку через 2 секунды после старта
        activityCheckHandler.postDelayed(checkRunnable, 2000);
    }

    /**
     * Запускает периодическое обновление состояния активного будильника для защиты от перезагрузки.
     * Обновляет timestamp каждые 30 секунд, чтобы система знала что будильник активен.
     */
    private void startPeriodicStateUpdate() {
        Runnable stateUpdateRunnable = new Runnable() {
            @Override
            public void run() {
                if (currentAlarmId != -1 && !alarmDismissedNormally) {
                    AppSettings appSettings = AppSettings.getInstance(AlarmService.this);
                    if (appSettings.isBootProtectionEnabled()) {
                        appSettings.saveActiveAlarmState(currentAlarmId, currentAlarmName, currentMissionType);
                        Log.d(TAG, "Periodic state update: alarm " + currentAlarmId + " is still active");
                    }
                    // Следующее обновление через 30 секунд
                    stateCheckHandler.postDelayed(this, 30000);
                }
            }
        };

        // Запускаем через 30 секунд
        stateCheckHandler.postDelayed(stateUpdateRunnable, 30000);
    }

    /**
     * Проверяет, разблокировано ли устройство пользователем
     * Необходимо для Direct Boot совместимости
     */
    private boolean isUserUnlocked() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            android.os.UserManager um = (android.os.UserManager) getSystemService(Context.USER_SERVICE);
            return um != null && um.isUserUnlocked();
        }
        return true; // До Android N считаем, что разблокировано
    }

    /**
     * Регистрирует BroadcastReceiver для отслеживания разблокировки экрана.
     * Используется после boot для запуска AlarmActivity при первой разблокировке.
     */
    private void registerUserPresentReceiver() {
        if (userPresentReceiver != null) {
            Log.d(TAG, "User present receiver already registered");
            return;
        }

        userPresentReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                Log.d(TAG, "User present receiver got action: " + action);

                if (Intent.ACTION_USER_PRESENT.equals(action)) {
                    Log.d(TAG, "=== USER UNLOCKED SCREEN - LAUNCHING ALARM ACTIVITY ===");
                    onUserUnlockedScreen();
                }
            }
        };

        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_USER_PRESENT);

        // КРИТИЧНО: ACTION_USER_PRESENT приходит от SystemUI (другое приложение),
        // поэтому ОБЯЗАТЕЛЬНО нужен RECEIVER_EXPORTED, иначе broadcast не доходит!
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(userPresentReceiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(userPresentReceiver, filter);
        }

        Log.d(TAG, "Registered user present receiver with RECEIVER_EXPORTED - waiting for screen unlock");
    }

    /**
     * Отменяет регистрацию BroadcastReceiver для разблокировки экрана.
     */
    private void unregisterUserPresentReceiver() {
        if (userPresentReceiver != null) {
            try {
                unregisterReceiver(userPresentReceiver);
                Log.d(TAG, "Unregistered user present receiver");
            } catch (IllegalArgumentException e) {
                Log.w(TAG, "User present receiver was not registered: " + e.getMessage());
            }
            userPresentReceiver = null;
        }
        isWaitingForUnlock = false;
    }

    /**
     * Вызывается когда пользователь разблокировал экран после boot.
     * Запускает AlarmActivity и очищает флаг ожидания.
     */
    private void onUserUnlockedScreen() {
        if (!isWaitingForUnlock) {
            Log.d(TAG, "Not waiting for unlock - ignoring");
            return;
        }

        Log.d(TAG, "User unlocked screen - launching AlarmActivity NOW");

        // Сбрасываем флаг ожидания
        isWaitingForUnlock = false;
        AppSettings appSettings = AppSettings.getInstance(this);
        appSettings.setWaitingForFirstUnlock(false);

        // Отменяем регистрацию receiver'а
        unregisterUserPresentReceiver();

        // Запускаем AlarmActivity
        if (currentAlarmId != -1) {
            Intent alarmActivityIntent = new Intent(this, AlarmActivity.class);
            alarmActivityIntent.putExtra("ALARM_ID", currentAlarmId);
            alarmActivityIntent.putExtra("ALARM_NAME", currentAlarmName);
            alarmActivityIntent.putExtra("FROM_BOOT_PROTECTION", true);
            alarmActivityIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                    Intent.FLAG_ACTIVITY_CLEAR_TOP |
                    Intent.FLAG_ACTIVITY_SINGLE_TOP);

            try {
                startActivity(alarmActivityIntent);
                Log.d(TAG, "AlarmActivity launched after screen unlock");

                // Обновляем notification с fullScreenIntent (теперь можно)
                updateNotification(currentAlarmId, currentAlarmName);

                // Теперь запускаем проверку активности
                startActivityCheck();

            } catch (Exception e) {
                Log.e(TAG, "Failed to start AlarmActivity after unlock: " + e.getMessage());
            }
        } else {
            Log.e(TAG, "Cannot launch AlarmActivity - no alarm ID");
        }
    }
} 