package com.example.nomercy.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;

import com.example.nomercy.model.Alarm;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Класс для управления глобальными настройками приложения и состоянием активного будильника.
 * Используется для:
 * - Хранения настроек защиты от перезагрузки
 * - Сохранения состояния активного будильника при выключении телефона
 *
 * ВАЖНО: ВСЕ настройки хранятся в Device Encrypted storage,
 * чтобы данные были доступны сразу после загрузки устройства (до разблокировки).
 * Это необходимо для работы Direct Boot и защиты от перезагрузки.
 */
public class AppSettings {
    private static final String TAG = "AppSettings";
    private static final String DEVICE_PREFS_NAME = "nomercy_device_protected_settings";

    // Ключи для настроек
    private static final String KEY_BOOT_PROTECTION_ENABLED = "boot_protection_enabled";
    private static final String KEY_POWER_MENU_BLOCK_ENABLED = "power_menu_block_enabled";

    // Ключи для состояния активного будильника при выключении
    private static final String KEY_ALARM_WAS_ACTIVE_ON_SHUTDOWN = "alarm_was_active_on_shutdown";
    private static final String KEY_ACTIVE_ALARM_ID = "active_alarm_id_on_shutdown";
    private static final String KEY_ACTIVE_ALARM_NAME = "active_alarm_name_on_shutdown";
    private static final String KEY_ACTIVE_ALARM_MISSION_TYPE = "active_alarm_mission_type_on_shutdown";
    private static final String KEY_SHUTDOWN_TIMESTAMP = "shutdown_timestamp";
    private static final String KEY_ACTIVE_ALARM_JSON = "active_alarm_json_on_shutdown";

    // Ключ для отслеживания ожидания первой разблокировки после boot
    private static final String KEY_WAITING_FOR_FIRST_UNLOCK = "waiting_for_first_unlock_after_boot";

    // Device Encrypted storage для всех настроек (доступно до разблокировки)
    private final SharedPreferences devicePrefs;
    private static AppSettings instance;

    private AppSettings(Context context) {
        Context appContext = context.getApplicationContext();

        // Используем ТОЛЬКО Device Encrypted storage для всех настроек
        // Это гарантирует доступность при Direct Boot (до разблокировки устройства)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            Context deviceContext = appContext.createDeviceProtectedStorageContext();
            devicePrefs = deviceContext.getSharedPreferences(DEVICE_PREFS_NAME, Context.MODE_PRIVATE);
        } else {
            // Для старых версий используем обычное хранилище
            devicePrefs = appContext.getSharedPreferences(DEVICE_PREFS_NAME, Context.MODE_PRIVATE);
        }
    }

    /**
     * Получить экземпляр AppSettings (Singleton)
     */
    public static synchronized AppSettings getInstance(Context context) {
        if (instance == null) {
            instance = new AppSettings(context);
        }
        return instance;
    }

    // ==================== НАСТРОЙКИ ЗАЩИТЫ ====================

    /**
     * Включена ли защита от перезагрузки (запуск будильника сразу после boot)
     * Читается из Device Encrypted storage, чтобы быть доступной при LOCKED_BOOT_COMPLETED
     */
    public boolean isBootProtectionEnabled() {
        // Читаем из devicePrefs для доступности при Direct Boot
        return devicePrefs.getBoolean(KEY_BOOT_PROTECTION_ENABLED, false);
    }

    public void setBootProtectionEnabled(boolean enabled) {
        devicePrefs.edit().putBoolean(KEY_BOOT_PROTECTION_ENABLED, enabled).commit();
        Log.d(TAG, "Boot protection set to: " + enabled);
    }

    /**
     * Включена ли блокировка меню выключения питания
     */
    public boolean isPowerMenuBlockEnabled() {
        return devicePrefs.getBoolean(KEY_POWER_MENU_BLOCK_ENABLED, false);
    }

    public void setPowerMenuBlockEnabled(boolean enabled) {
        devicePrefs.edit().putBoolean(KEY_POWER_MENU_BLOCK_ENABLED, enabled).commit();
        Log.d(TAG, "Power menu block set to: " + enabled);
    }

    // ==================== СОСТОЯНИЕ АКТИВНОГО БУДИЛЬНИКА ====================

    /**
     * Сохраняет информацию о том, что будильник был активен при выключении телефона.
     * Вызывается из AlarmService когда обнаружено выключение или периодически для надежности.
     * Использует Device Encrypted storage для доступа в Direct Boot режиме.
     */
    public void saveActiveAlarmState(long alarmId, String alarmName, String missionType) {
        Log.d(TAG, "Saving active alarm state to Device Encrypted storage: ID=" + alarmId + ", Name=" + alarmName + ", Type=" + missionType);
        devicePrefs.edit()
                .putBoolean(KEY_ALARM_WAS_ACTIVE_ON_SHUTDOWN, true)
                .putLong(KEY_ACTIVE_ALARM_ID, alarmId)
                .putString(KEY_ACTIVE_ALARM_NAME, alarmName != null ? alarmName : "")
                .putString(KEY_ACTIVE_ALARM_MISSION_TYPE, missionType != null ? missionType : "")
                .putLong(KEY_SHUTDOWN_TIMESTAMP, System.currentTimeMillis())
                .commit(); // commit() вместо apply() для надёжности при выключении
    }

    /**
     * Проверяет, был ли будильник активен при последнем выключении
     */
    public boolean wasAlarmActiveOnShutdown() {
        boolean wasActive = devicePrefs.getBoolean(KEY_ALARM_WAS_ACTIVE_ON_SHUTDOWN, false);
        Log.d(TAG, "wasAlarmActiveOnShutdown: " + wasActive);
        if (wasActive) {
            // Проверяем, не слишком ли давно это было (максимум 24 часа)
            long shutdownTime = devicePrefs.getLong(KEY_SHUTDOWN_TIMESTAMP, 0);
            long timeSinceShutdown = System.currentTimeMillis() - shutdownTime;
            long maxTime = 24 * 60 * 60 * 1000L; // 24 часа
            Log.d(TAG, "Time since shutdown: " + (timeSinceShutdown / 1000 / 60) + " minutes");
            if (timeSinceShutdown > maxTime) {
                Log.d(TAG, "Alarm state expired (more than 24 hours ago). Clearing.");
                clearActiveAlarmState();
                return false;
            }
        }
        return wasActive;
    }

    /**
     * Получить ID будильника, который был активен при выключении
     */
    public long getActiveAlarmIdOnShutdown() {
        return devicePrefs.getLong(KEY_ACTIVE_ALARM_ID, -1);
    }

    /**
     * Получить имя будильника, который был активен при выключении
     */
    public String getActiveAlarmNameOnShutdown() {
        return devicePrefs.getString(KEY_ACTIVE_ALARM_NAME, "");
    }

    /**
     * Получить тип миссии будильника, который был активен при выключении
     */
    public String getActiveAlarmMissionTypeOnShutdown() {
        return devicePrefs.getString(KEY_ACTIVE_ALARM_MISSION_TYPE, "");
    }

    /**
     * Проверяет, нужно ли запустить будильник сразу после boot
     * (защита включена И будильник был активен при выключении)
     */
    public boolean shouldLaunchAlarmOnBoot() {
        return isBootProtectionEnabled() && wasAlarmActiveOnShutdown();
    }

    // ==================== ОЖИДАНИЕ ПЕРВОЙ РАЗБЛОКИРОВКИ ====================

    /**
     * Устанавливает флаг ожидания первой разблокировки после boot.
     * Используется для отложенного запуска AlarmActivity до разблокировки экрана.
     */
    public void setWaitingForFirstUnlock(boolean waiting) {
        devicePrefs.edit().putBoolean(KEY_WAITING_FOR_FIRST_UNLOCK, waiting).commit();
        Log.d(TAG, "Waiting for first unlock set to: " + waiting);
    }

    /**
     * Проверяет, ожидаем ли мы первую разблокировку после boot.
     * Если true - при разблокировке нужно запустить AlarmActivity.
     */
    public boolean isWaitingForFirstUnlock() {
        return devicePrefs.getBoolean(KEY_WAITING_FOR_FIRST_UNLOCK, false);
    }

    // ==================== ПОЛНОЕ СОХРАНЕНИЕ БУДИЛЬНИКА ====================

    /**
     * Сохраняет полную информацию о будильнике для восстановления после boot.
     * Сериализует Alarm в JSON и сохраняет в Device Encrypted storage.
     */
    public void saveActiveAlarmStateFull(Alarm alarm) {
        if (alarm == null) {
            Log.w(TAG, "Cannot save null alarm");
            return;
        }

        try {
            JSONObject json = new JSONObject();
            json.put("id", alarm.getId());
            json.put("name", alarm.getName() != null ? alarm.getName() : "");
            json.put("hour", alarm.getHour());
            json.put("minute", alarm.getMinute());
            json.put("isEnabled", alarm.isEnabled());
            json.put("challengeText", alarm.getChallengeText() != null ? alarm.getChallengeText() : "");
            json.put("missionType", alarm.getMissionType() != null ? alarm.getMissionType().name() : "GPT");
            json.put("photoDescription", alarm.getPhotoDescription() != null ? alarm.getPhotoDescription() : "");
            json.put("chatHistory", alarm.getChatHistory() != null ? alarm.getChatHistory() : "");
            json.put("voicePhrases", alarm.getVoicePhrases() != null ? alarm.getVoicePhrases() : "");
            json.put("repeatCount", alarm.getRepeatCount());
            json.put("useCustomPhrases", alarm.isUseCustomPhrases());
            json.put("aiTaskDescription", alarm.getAiTaskDescription() != null ? alarm.getAiTaskDescription() : "");
            json.put("aiTaskVerificationType", alarm.getAiTaskVerificationType() != null ? alarm.getAiTaskVerificationType() : "");
            json.put("aiTaskSetupHistory", alarm.getAiTaskSetupHistory() != null ? alarm.getAiTaskSetupHistory() : "");
            json.put("aiTaskExecutionPrompt", alarm.getAiTaskExecutionPrompt() != null ? alarm.getAiTaskExecutionPrompt() : "");
            json.put("recheckDurationMinutes", alarm.getRecheckDurationMinutes());
            json.put("geminiVoiceMode", alarm.getGeminiVoiceMode() != null ? alarm.getGeminiVoiceMode() : "");
            json.put("geminiVoiceDurationMinutes", alarm.getGeminiVoiceDurationMinutes());
            json.put("geminiVoiceSystemPrompt", alarm.getGeminiVoiceSystemPrompt() != null ? alarm.getGeminiVoiceSystemPrompt() : "");
            json.put("geminiVoiceTaskConfig", alarm.getGeminiVoiceTaskConfig() != null ? alarm.getGeminiVoiceTaskConfig() : "");

            // Сохраняем дни недели как JSON массив
            boolean[] days = alarm.getDaysOfWeek();
            JSONArray daysArray = new JSONArray();
            if (days != null) {
                for (boolean day : days) {
                    daysArray.put(day);
                }
            }
            json.put("daysOfWeek", daysArray);

            String jsonString = json.toString();
            Log.d(TAG, "Saving full alarm state to Device Encrypted storage: ID=" + alarm.getId());

            devicePrefs.edit()
                    .putBoolean(KEY_ALARM_WAS_ACTIVE_ON_SHUTDOWN, true)
                    .putLong(KEY_ACTIVE_ALARM_ID, alarm.getId())
                    .putString(KEY_ACTIVE_ALARM_NAME, alarm.getName() != null ? alarm.getName() : "")
                    .putString(KEY_ACTIVE_ALARM_MISSION_TYPE, alarm.getMissionType() != null ? alarm.getMissionType().name() : "")
                    .putString(KEY_ACTIVE_ALARM_JSON, jsonString)
                    .putLong(KEY_SHUTDOWN_TIMESTAMP, System.currentTimeMillis())
                    .commit();

        } catch (JSONException e) {
            Log.e(TAG, "Error serializing alarm to JSON", e);
            // Fallback: сохраняем только базовую информацию
            saveActiveAlarmState(alarm.getId(), alarm.getName(),
                    alarm.getMissionType() != null ? alarm.getMissionType().name() : "");
        }
    }

    /**
     * Восстанавливает полный объект Alarm из Device Encrypted storage.
     * Используется при boot protection когда база данных ещё недоступна.
     *
     * @return Alarm объект или null если данные недоступны
     */
    public Alarm getActiveAlarmFromShutdown() {
        String jsonString = devicePrefs.getString(KEY_ACTIVE_ALARM_JSON, null);
        if (jsonString == null || jsonString.isEmpty()) {
            Log.d(TAG, "No saved alarm JSON found");
            return null;
        }

        try {
            JSONObject json = new JSONObject(jsonString);

            Alarm alarm = new Alarm();
            alarm.setId(json.optLong("id", -1));
            alarm.setName(json.optString("name", ""));
            alarm.setHour(json.optInt("hour", 8));
            alarm.setMinute(json.optInt("minute", 0));
            alarm.setEnabled(json.optBoolean("isEnabled", true));
            alarm.setChallengeText(json.optString("challengeText", ""));

            String missionTypeStr = json.optString("missionType", "GPT");
            try {
                alarm.setMissionType(Alarm.MissionType.valueOf(missionTypeStr));
            } catch (IllegalArgumentException e) {
                // Для старых записей с удалёнными типами миссий (GPT_CHAT, VOICE_GPT)
                alarm.setMissionType(Alarm.MissionType.GPT);
            }

            alarm.setPhotoDescription(json.optString("photoDescription", ""));
            alarm.setChatHistory(json.optString("chatHistory", ""));
            alarm.setVoicePhrases(json.optString("voicePhrases", ""));
            alarm.setRepeatCount(json.optInt("repeatCount", 3));
            alarm.setUseCustomPhrases(json.optBoolean("useCustomPhrases", false));
            alarm.setAiTaskDescription(json.optString("aiTaskDescription", ""));
            alarm.setAiTaskVerificationType(json.optString("aiTaskVerificationType", ""));
            alarm.setAiTaskSetupHistory(json.optString("aiTaskSetupHistory", ""));
            alarm.setAiTaskExecutionPrompt(json.optString("aiTaskExecutionPrompt", ""));
            alarm.setRecheckDurationMinutes(json.optInt("recheckDurationMinutes", 0));
            alarm.setGeminiVoiceMode(json.optString("geminiVoiceMode", ""));
            alarm.setGeminiVoiceDurationMinutes(json.optInt("geminiVoiceDurationMinutes", 15));
            alarm.setGeminiVoiceSystemPrompt(json.optString("geminiVoiceSystemPrompt", ""));
            alarm.setGeminiVoiceTaskConfig(json.optString("geminiVoiceTaskConfig", ""));

            // Восстанавливаем дни недели
            JSONArray daysArray = json.optJSONArray("daysOfWeek");
            boolean[] days = new boolean[7];
            if (daysArray != null) {
                for (int i = 0; i < Math.min(daysArray.length(), 7); i++) {
                    days[i] = daysArray.optBoolean(i, false);
                }
            }
            alarm.setDaysOfWeek(days);

            Log.d(TAG, "Restored alarm from Device Encrypted storage: ID=" + alarm.getId() + ", Type=" + alarm.getMissionType());
            return alarm;

        } catch (JSONException e) {
            Log.e(TAG, "Error parsing alarm JSON", e);
            return null;
        }
    }

    /**
     * Очистить состояние активного будильника.
     * Вызывается после успешного запуска будильника при boot или при отключении будильника.
     */
    public void clearActiveAlarmState() {
        Log.d(TAG, "Clearing active alarm state from Device Encrypted storage");
        devicePrefs.edit()
                .putBoolean(KEY_ALARM_WAS_ACTIVE_ON_SHUTDOWN, false)
                .putBoolean(KEY_WAITING_FOR_FIRST_UNLOCK, false)
                .remove(KEY_ACTIVE_ALARM_ID)
                .remove(KEY_ACTIVE_ALARM_NAME)
                .remove(KEY_ACTIVE_ALARM_MISSION_TYPE)
                .remove(KEY_ACTIVE_ALARM_JSON)
                .remove(KEY_SHUTDOWN_TIMESTAMP)
                .commit();
    }
}
