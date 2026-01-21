package com.example.nomercy.ui.dashboard;

import android.app.Application;
import android.util.Log;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.nomercy.data.AlarmDatabase;
import com.example.nomercy.model.Alarm;
import com.example.nomercy.util.AlarmManagerHelper;

public class DashboardViewModel extends AndroidViewModel {

    private final MutableLiveData<Alarm> mAlarm;
    private final AlarmDatabase alarmDatabase;
    private boolean isEditMode = false;

    public DashboardViewModel(Application application) {
        super(application);
        
        alarmDatabase = AlarmDatabase.getInstance(application);
        mAlarm = new MutableLiveData<>();
        
        // Set a default alarm
        mAlarm.setValue(new Alarm());
    }

    public LiveData<Alarm> getAlarm() {
        return mAlarm;
    }
    
    public void loadAlarm(long alarmId) {
        if (alarmId <= 0) {
            // New alarm
            mAlarm.setValue(new Alarm());
            isEditMode = false;
        } else {
            // Existing alarm
            Alarm alarm = alarmDatabase.getAlarmById(alarmId);
            if (alarm != null) {
                mAlarm.setValue(alarm);
                isEditMode = true;
            } else {
                mAlarm.setValue(new Alarm());
                isEditMode = false;
            }
        }
    }
    
    public long saveAlarm(String name, int hour, int minute, boolean[] daysOfWeek, String challengeText, 
                          Alarm.MissionType missionType, String photoDescription, String chatHistory) {
        return saveAlarm(name, hour, minute, daysOfWeek, challengeText, missionType, 
                        photoDescription, chatHistory, "", 3, false);
    }
    
    public long saveAlarm(String name, int hour, int minute, boolean[] daysOfWeek, String challengeText, 
                          Alarm.MissionType missionType, String photoDescription, String chatHistory,
                          String voicePhrases, int repeatCount, boolean useCustomPhrases) {
        
        Log.d("DashboardViewModel", "=== SAVING ALARM IN VIEWMODEL ===");
        Log.d("DashboardViewModel", "Parameters received:");
        Log.d("DashboardViewModel", "- name: '" + name + "'");
        Log.d("DashboardViewModel", "- missionType: " + missionType);
        Log.d("DashboardViewModel", "- chatHistory length: " + (chatHistory != null ? chatHistory.length() : "null"));
        Log.d("DashboardViewModel", "- voicePhrases: '" + voicePhrases + "'");
        Log.d("DashboardViewModel", "- voicePhrases length: " + (voicePhrases != null ? voicePhrases.length() : "null"));
        Log.d("DashboardViewModel", "- repeatCount: " + repeatCount);
        Log.d("DashboardViewModel", "- useCustomPhrases: " + useCustomPhrases);
        
        Alarm alarm = mAlarm.getValue();
        
        if (alarm == null) {
            alarm = new Alarm();
            Log.d("DashboardViewModel", "Created new Alarm object");
        } else {
            Log.d("DashboardViewModel", "Using existing Alarm object with ID: " + alarm.getId());
        }
        
        alarm.setName(name);
        alarm.setHour(hour);
        alarm.setMinute(minute);
        alarm.setDaysOfWeek(daysOfWeek);
        alarm.setChallengeText(challengeText);
        alarm.setMissionType(missionType);
        alarm.setPhotoDescription(photoDescription);
        alarm.setChatHistory(chatHistory != null ? chatHistory : "");
        alarm.setVoicePhrases(voicePhrases != null ? voicePhrases : "");
        alarm.setRepeatCount(repeatCount);
        alarm.setUseCustomPhrases(useCustomPhrases);
        
        Log.d("DashboardViewModel", "=== ALARM OBJECT AFTER SETTING VALUES ===");
        Log.d("DashboardViewModel", "- alarm.getId(): " + alarm.getId());
        Log.d("DashboardViewModel", "- alarm.getName(): '" + alarm.getName() + "'");
        Log.d("DashboardViewModel", "- alarm.getMissionType(): " + alarm.getMissionType());
        Log.d("DashboardViewModel", "- alarm.getChatHistory() length: " + (alarm.getChatHistory() != null ? alarm.getChatHistory().length() : "null"));
        Log.d("DashboardViewModel", "- alarm.getVoicePhrases(): '" + alarm.getVoicePhrases() + "'");
        Log.d("DashboardViewModel", "- alarm.getVoicePhrases() length: " + (alarm.getVoicePhrases() != null ? alarm.getVoicePhrases().length() : "null"));
        Log.d("DashboardViewModel", "- alarm.getRepeatCount(): " + alarm.getRepeatCount());
        Log.d("DashboardViewModel", "- alarm.isUseCustomPhrases(): " + alarm.isUseCustomPhrases());
        
        // Ensure alarm is enabled
        alarm.setEnabled(true);
        
        // Save to database
        Log.d("DashboardViewModel", "Calling alarmDatabase.saveAlarm(alarm)...");
        long result = alarmDatabase.saveAlarm(alarm);
        Log.d("DashboardViewModel", "Database save result: " + result + (result > 0 ? " (SUCCESS)" : " (FAILED)"));
        
        // Schedule the alarm
        if (result > 0) {
            AlarmManagerHelper.scheduleAlarm(getApplication(), alarm);
            Log.d("DashboardViewModel", "Alarm saved and scheduled with ID: " + result + 
                ", Type: " + missionType + ", Time: " + hour + ":" + minute);
        }
        
        return result;
    }
    
    public long saveCompleteAlarm(Alarm alarm) {
        // Убедимся, что будильник включен
        alarm.setEnabled(true);

        // Сохраняем в БД
        long result = alarmDatabase.saveAlarm(alarm);

        // Устанавливаем будильник
        if (result > 0) {
            AlarmManagerHelper.scheduleAlarm(getApplication(), alarm);
        }
        
        return result;
    }
    
    public long saveAiTaskAlarm(String name, int hour, int minute, boolean[] daysOfWeek,
                                Alarm.MissionType missionType, String aiTaskDescription,
                                String aiTaskVerificationType, String aiTaskSetupHistory,
                                String aiTaskExecutionPrompt) {
        
        Log.d("DashboardViewModel", "=== SAVING AI TASK ALARM IN VIEWMODEL ===");
        Log.d("DashboardViewModel", "Parameters received:");
        Log.d("DashboardViewModel", "- name: '" + name + "'");
        Log.d("DashboardViewModel", "- missionType: " + missionType);
        Log.d("DashboardViewModel", "- aiTaskDescription: '" + aiTaskDescription + "'");
        Log.d("DashboardViewModel", "- aiTaskVerificationType: '" + aiTaskVerificationType + "'");
        Log.d("DashboardViewModel", "- aiTaskSetupHistory length: " + (aiTaskSetupHistory != null ? aiTaskSetupHistory.length() : "null"));
        Log.d("DashboardViewModel", "- aiTaskExecutionPrompt length: " + (aiTaskExecutionPrompt != null ? aiTaskExecutionPrompt.length() : "null"));
        
        Alarm alarm = mAlarm.getValue();
        
        if (alarm == null) {
            alarm = new Alarm();
            Log.d("DashboardViewModel", "Created new Alarm object for AI Task");
        } else {
            Log.d("DashboardViewModel", "Using existing Alarm object with ID: " + alarm.getId());
        }
        
        alarm.setName(name);
        alarm.setHour(hour);
        alarm.setMinute(minute);
        alarm.setDaysOfWeek(daysOfWeek);
        alarm.setChallengeText("");
        alarm.setMissionType(missionType);
        alarm.setPhotoDescription("");
        alarm.setChatHistory("");
        alarm.setVoicePhrases("");
        alarm.setRepeatCount(0);
        alarm.setUseCustomPhrases(false);
        
        // Set AI Task specific fields
        alarm.setAiTaskDescription(aiTaskDescription != null ? aiTaskDescription : "");
        alarm.setAiTaskVerificationType(aiTaskVerificationType != null ? aiTaskVerificationType : "");
        alarm.setAiTaskSetupHistory(aiTaskSetupHistory != null ? aiTaskSetupHistory : "");
        alarm.setAiTaskExecutionPrompt(aiTaskExecutionPrompt != null ? aiTaskExecutionPrompt : "");
        
        Log.d("DashboardViewModel", "=== AI TASK ALARM OBJECT AFTER SETTING VALUES ===");
        Log.d("DashboardViewModel", "- alarm.getId(): " + alarm.getId());
        Log.d("DashboardViewModel", "- alarm.getName(): '" + alarm.getName() + "'");
        Log.d("DashboardViewModel", "- alarm.getMissionType(): " + alarm.getMissionType());
        Log.d("DashboardViewModel", "- alarm.getAiTaskDescription(): '" + alarm.getAiTaskDescription() + "'");
        Log.d("DashboardViewModel", "- alarm.getAiTaskVerificationType(): '" + alarm.getAiTaskVerificationType() + "'");
        
        // Ensure alarm is enabled
        alarm.setEnabled(true);
        
        // Save to database
        Log.d("DashboardViewModel", "Calling alarmDatabase.saveAlarm(alarm) for AI Task...");
        long result = alarmDatabase.saveAlarm(alarm);
        Log.d("DashboardViewModel", "Database save result: " + result + (result > 0 ? " (SUCCESS)" : " (FAILED)"));
        
        // Schedule the alarm
        if (result > 0) {
            AlarmManagerHelper.scheduleAlarm(getApplication(), alarm);
            Log.d("DashboardViewModel", "AI Task alarm saved and scheduled with ID: " + result + 
                ", Time: " + hour + ":" + minute);
        }
        
        return result;
    }
    
    public boolean isEditMode() {
        return isEditMode;
    }
}