package com.example.nomercy.ui.home;

import android.app.Application;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.nomercy.data.AlarmDatabase;
import com.example.nomercy.model.Alarm;
import com.example.nomercy.util.AlarmManagerHelper;

import java.util.List;

public class HomeViewModel extends AndroidViewModel {

    private final MutableLiveData<List<Alarm>> mAlarms;
    private final AlarmDatabase alarmDatabase;

    public HomeViewModel(Application application) {
        super(application);
        
        alarmDatabase = AlarmDatabase.getInstance(application);
        mAlarms = new MutableLiveData<>();
        
        loadAlarms();
    }

    public void loadAlarms() {
        List<Alarm> alarms = alarmDatabase.getAllAlarms();
        mAlarms.postValue(alarms);
    }
    
    public LiveData<List<Alarm>> getAlarms() {
        return mAlarms;
    }
    
    public void toggleAlarmEnabled(Alarm alarm, boolean isEnabled) {
        alarm.setEnabled(isEnabled);
        alarmDatabase.updateAlarmEnabled(alarm.getId(), isEnabled);
        
        if (isEnabled) {
            AlarmManagerHelper.scheduleAlarm(getApplication(), alarm);
        } else {
            AlarmManagerHelper.cancelAlarm(getApplication(), alarm);
        }
        
        loadAlarms();
    }
    
    public void deleteAlarm(Alarm alarm) {
        AlarmManagerHelper.cancelAlarm(getApplication(), alarm);
        
        // Очищаем историю чата для GPT миссий при удалении будильника
        if (alarm.getMissionType() == Alarm.MissionType.GPT) {
            // История чата автоматически удалится вместе с записью из базы данных
            // но можно добавить дополнительную логику очистки если нужно
            android.util.Log.d("HomeViewModel", "Deleting GPT alarm with chat history for ID: " + alarm.getId());
        }
        
        alarmDatabase.deleteAlarm(alarm.getId());
        loadAlarms();
    }
}