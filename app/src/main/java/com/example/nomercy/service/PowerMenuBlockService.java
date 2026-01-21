package com.example.nomercy.service;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.util.Log;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

import com.example.nomercy.AlarmActivity;
import com.example.nomercy.util.AppSettings;

import java.util.List;

/**
 * Accessibility Service для блокировки меню выключения питания.
 * Работает только когда будильник активен и функция включена в настройках.
 *
 * Как это работает:
 * 1. Отслеживает появление системного диалога (меню выключения)
 * 2. Если будильник активен и функция включена - закрывает диалог и возвращает на AlarmActivity
 */
public class PowerMenuBlockService extends AccessibilityService {
    private static final String TAG = "PowerMenuBlockService";

    // Debouncing: минимальный интервал между действиями (2 секунды)
    private static final long MIN_ACTION_INTERVAL_MS = 2000;
    private long lastActionTime = 0;

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;

        // Проверяем, нужно ли блокировать меню питания
        AppSettings appSettings = AppSettings.getInstance(this);
        if (!appSettings.isPowerMenuBlockEnabled()) {
            return;
        }

        // Проверяем, активен ли будильник
        if (!isAlarmActive()) {
            return;
        }

        // Только TYPE_WINDOW_STATE_CHANGED - новое окно появилось
        int eventType = event.getEventType();
        if (eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return;
        }

        CharSequence packageName = event.getPackageName();
        CharSequence className = event.getClassName();

        if (packageName == null) return;

        String pkg = packageName.toString();
        String cls = className != null ? className.toString() : "";

        // Игнорируем события от нашего приложения
        if (pkg.equals("com.example.nomercy")) {
            return;
        }

        // Проверяем, что это похоже на меню выключения
        boolean isPowerMenuWindow = isPowerMenuDialog(pkg, cls);

        if (isPowerMenuWindow) {
            // Debouncing: не реагировать слишком часто
            long currentTime = System.currentTimeMillis();
            if (currentTime - lastActionTime < MIN_ACTION_INTERVAL_MS) {
                Log.d(TAG, "Power menu detected but debouncing. Skipping action.");
                return;
            }
            lastActionTime = currentTime;

            Log.d(TAG, "Power menu detected! Package: " + pkg + ", Class: " + cls);

            // Пытаемся закрыть диалог
            performGlobalAction(GLOBAL_ACTION_BACK);

            // Возвращаем на AlarmActivity только если она не на переднем плане
            if (!isAlarmActivityInForeground()) {
                returnToAlarmActivity();
            }
        }
    }

    /**
     * Проверяет, является ли окно диалогом меню выключения
     */
    private boolean isPowerMenuDialog(String packageName, String className) {
        // Системные пакеты и классы для меню выключения
        // Samsung: com.android.systemui / GlobalActionsDialog, GlobalActionsGridLayout
        // Stock Android: android / com.android.internal.globalactions.GlobalActionsDialog

        String classLower = className.toLowerCase();
        String pkgLower = packageName.toLowerCase();

        // Проверяем классы, специфичные для power menu
        if (classLower.contains("globalactions") ||
            classLower.contains("powermenu") ||
            classLower.contains("shutdowndialog") ||
            classLower.contains("rebootdialog")) {
            return true;
        }

        // Проверяем пакеты с характерными именами
        if (pkgLower.contains("globalactions") || pkgLower.contains("powermenu")) {
            return true;
        }

        // Для Samsung: проверяем конкретный класс
        if (packageName.equals("com.android.systemui") &&
            (className.contains("GlobalActions") || className.contains("ShutDown"))) {
            return true;
        }

        return false;
    }

    /**
     * Проверяет, находится ли AlarmActivity на переднем плане
     */
    private boolean isAlarmActivityInForeground() {
        try {
            ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            if (am == null) return false;

            List<ActivityManager.RunningTaskInfo> tasks = am.getRunningTasks(1);
            if (tasks != null && !tasks.isEmpty()) {
                ComponentName topActivity = tasks.get(0).topActivity;
                if (topActivity != null) {
                    return topActivity.getClassName().equals(AlarmActivity.class.getName());
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error checking foreground activity", e);
        }
        return false;
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        // Проверяем, нужно ли блокировать
        AppSettings appSettings = AppSettings.getInstance(this);
        if (!appSettings.isPowerMenuBlockEnabled() || !isAlarmActive()) {
            return super.onKeyEvent(event);
        }

        // Перехватываем долгое нажатие кнопки питания
        if (event.getKeyCode() == KeyEvent.KEYCODE_POWER) {
            if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() > 0) {
                Log.d(TAG, "Long power press detected while alarm is active. Blocking.");
                // Возвращаем на AlarmActivity
                returnToAlarmActivity();
                return true; // Перехватываем событие
            }
        }

        return super.onKeyEvent(event);
    }

    @Override
    public void onInterrupt() {
        Log.d(TAG, "PowerMenuBlockService interrupted");
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        Log.d(TAG, "PowerMenuBlockService connected");

        // Настраиваем service info программно для перехвата ключевых событий
        AccessibilityServiceInfo info = getServiceInfo();
        if (info != null) {
            info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
            setServiceInfo(info);
        }
    }

    /**
     * Проверяет, активен ли сейчас будильник (запущен AlarmService)
     * Использует Device Encrypted storage для Direct Boot совместимости
     */
    private boolean isAlarmActive() {
        // СНАЧАЛА проверяем Device Encrypted storage (всегда доступно, даже до разблокировки)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            Context deviceContext = createDeviceProtectedStorageContext();
            SharedPreferences devicePrefs = deviceContext.getSharedPreferences("nomercy_device_protected_settings", Context.MODE_PRIVATE);
            boolean wasActiveOnShutdown = devicePrefs.getBoolean("alarm_was_active_on_shutdown", false);
            if (wasActiveOnShutdown) {
                Log.d(TAG, "isAlarmActive: Found active alarm in Device Encrypted storage");
                return true;
            }
        }

        // Проверяем обычное хранилище ТОЛЬКО если устройство разблокировано
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            if (!isUserUnlocked()) {
                return false;
            }
        }

        try {
            SharedPreferences prefs = getSharedPreferences("AlarmServicePrefs", Context.MODE_PRIVATE);
            long activeAlarmId = prefs.getLong("active_alarm_id", -1);
            if (activeAlarmId != -1) {
                return true;
            }
        } catch (IllegalStateException e) {
            // SharedPreferences недоступны до разблокировки
            Log.d(TAG, "isAlarmActive: Credential storage not available yet");
        }

        return false;
    }

    /**
     * Проверяет, разблокировано ли устройство пользователем
     */
    private boolean isUserUnlocked() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            android.os.UserManager um = (android.os.UserManager) getSystemService(Context.USER_SERVICE);
            return um != null && um.isUserUnlocked();
        }
        return true; // До Android N считаем, что разблокировано
    }

    /**
     * Возвращает пользователя на AlarmActivity
     */
    private void returnToAlarmActivity() {
        long alarmId = -1;
        String alarmName = "";

        // СНАЧАЛА пробуем Device Encrypted storage (всегда доступно)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            Context deviceContext = createDeviceProtectedStorageContext();
            SharedPreferences devicePrefs = deviceContext.getSharedPreferences("nomercy_device_protected_settings", Context.MODE_PRIVATE);
            alarmId = devicePrefs.getLong("active_alarm_id_on_shutdown", -1);
            alarmName = devicePrefs.getString("active_alarm_name_on_shutdown", "");
            if (alarmId != -1) {
                Log.d(TAG, "returnToAlarmActivity: Using Device Encrypted storage, alarmId=" + alarmId);
            }
        }

        // Если не нашли в Device Encrypted storage и устройство разблокировано,
        // пробуем обычное хранилище
        if (alarmId == -1 && isUserUnlocked()) {
            try {
                SharedPreferences prefs = getSharedPreferences("AlarmServicePrefs", Context.MODE_PRIVATE);
                alarmId = prefs.getLong("active_alarm_id", -1);
                alarmName = prefs.getString("active_alarm_name", "");
            } catch (IllegalStateException e) {
                Log.d(TAG, "returnToAlarmActivity: Credential storage not available yet");
            }
        }

        if (alarmId != -1) {
            Intent intent = new Intent(this, AlarmActivity.class);
            intent.putExtra("ALARM_ID", alarmId);
            intent.putExtra("ALARM_NAME", alarmName);
            // ВАЖНО: Если устройство не разблокировано, передаём флаг FROM_BOOT_PROTECTION
            // чтобы AlarmActivity загружала alarm из Device Encrypted storage
            if (!isUserUnlocked()) {
                intent.putExtra("FROM_BOOT_PROTECTION", true);
                Log.d(TAG, "Device not unlocked - passing FROM_BOOT_PROTECTION flag");
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT |
                    Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            Log.d(TAG, "Returned to AlarmActivity");
        }
    }
}
