package com.example.nomercy.model;

import android.os.Parcel;
import android.os.Parcelable;

import java.util.Arrays;

public class Alarm implements Parcelable {
    
    public enum MissionType {
        GPT,
        AI_TASK,
        VIDEO_GEMINI_DIRECT,
        GEMINI_VOICE  // Голосовой ассистент Gemini Live API
    }
    
    private long id;
    private String name;
    private int hour;
    private int minute;
    private boolean[] daysOfWeek; // [0] = Monday, [6] = Sunday
    private boolean isEnabled;
    private String challengeText;
    private MissionType missionType;
    private String photoDescription;
    private String chatHistory; // JSON строка с историей чата GPT
    
    // Поля для голосовой миссии
    private String voicePhrases; // JSON массив фраз для повторения
    private int repeatCount; // Количество повторений фраз
    private boolean useCustomPhrases; // true если пользователь задает фразы сам
    
    // Поля для AI задания
    private String aiTaskDescription; // Описание задачи от пользователя
    private String aiTaskVerificationType; // Тип подтверждения выполнения (photo, text, voice, file, etc.)
    private String aiTaskSetupHistory; // История настройки задачи с GPT
    private String aiTaskExecutionPrompt; // Промпт для выполнения задачи
    
    // Поля для миссии с повторными проверками
    private int recheckDurationMinutes; // 15, 30, 60 минут

    // Поля для голосовой миссии Gemini Voice
    private String geminiVoiceMode;           // "conversation", "task", "phrases", "translation", "custom"
    private int geminiVoiceDurationMinutes;   // 5, 10, 15, 30 минут
    private String geminiVoiceSystemPrompt;   // Системный промпт для Gemini
    private String geminiVoiceTaskConfig;     // JSON конфигурация задачи
    private String geminiVoiceSetupHistory;   // История чата настройки

    public Alarm() {
        this.id = System.currentTimeMillis();
        this.name = "";
        this.hour = 8;
        this.minute = 0;
        this.daysOfWeek = new boolean[7];
        this.isEnabled = true;
        this.challengeText = "";
        this.missionType = MissionType.GPT;
        this.photoDescription = "";
        this.chatHistory = "";
        this.voicePhrases = "";
        this.repeatCount = 3;
        this.useCustomPhrases = false;
        this.aiTaskDescription = "";
        this.aiTaskVerificationType = "";
        this.aiTaskSetupHistory = "";
        this.aiTaskExecutionPrompt = "";
        this.recheckDurationMinutes = 0; // 0 - значит без повторных проверок
        this.geminiVoiceMode = "";
        this.geminiVoiceDurationMinutes = 15; // по умолчанию 15 минут
        this.geminiVoiceSystemPrompt = "";
        this.geminiVoiceTaskConfig = "";
        this.geminiVoiceSetupHistory = "";
    }
    
    public Alarm(long id, String name, int hour, int minute, boolean[] daysOfWeek, boolean isEnabled, String challengeText) {
        this.id = id;
        this.name = name;
        this.hour = hour;
        this.minute = minute;
        this.daysOfWeek = daysOfWeek;
        this.isEnabled = isEnabled;
        this.challengeText = challengeText;
        this.missionType = MissionType.GPT;
        this.photoDescription = "";
        this.chatHistory = "";
        this.voicePhrases = "";
        this.repeatCount = 3;
        this.useCustomPhrases = false;
        this.aiTaskDescription = "";
        this.aiTaskVerificationType = "";
        this.aiTaskSetupHistory = "";
        this.aiTaskExecutionPrompt = "";
        this.recheckDurationMinutes = 0;
        this.geminiVoiceMode = "";
        this.geminiVoiceDurationMinutes = 15;
        this.geminiVoiceSystemPrompt = "";
        this.geminiVoiceTaskConfig = "";
        this.geminiVoiceSetupHistory = "";
    }

    protected Alarm(Parcel in) {
        id = in.readLong();
        name = in.readString();
        hour = in.readInt();
        minute = in.readInt();
        daysOfWeek = in.createBooleanArray();
        isEnabled = in.readByte() != 0;
        challengeText = in.readString();
        missionType = MissionType.valueOf(in.readString());
        photoDescription = in.readString();
        chatHistory = in.readString();
        voicePhrases = in.readString();
        repeatCount = in.readInt();
        useCustomPhrases = in.readByte() != 0;
        aiTaskDescription = in.readString();
        aiTaskVerificationType = in.readString();
        aiTaskSetupHistory = in.readString();
        aiTaskExecutionPrompt = in.readString();
        recheckDurationMinutes = in.readInt();
        geminiVoiceMode = in.readString();
        geminiVoiceDurationMinutes = in.readInt();
        geminiVoiceSystemPrompt = in.readString();
        geminiVoiceTaskConfig = in.readString();
        geminiVoiceSetupHistory = in.readString();
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeLong(id);
        dest.writeString(name);
        dest.writeInt(hour);
        dest.writeInt(minute);
        dest.writeBooleanArray(daysOfWeek);
        dest.writeByte((byte) (isEnabled ? 1 : 0));
        dest.writeString(challengeText);
        dest.writeString(missionType.name());
        dest.writeString(photoDescription);
        dest.writeString(chatHistory);
        dest.writeString(voicePhrases);
        dest.writeInt(repeatCount);
        dest.writeByte((byte) (useCustomPhrases ? 1 : 0));
        dest.writeString(aiTaskDescription);
        dest.writeString(aiTaskVerificationType);
        dest.writeString(aiTaskSetupHistory);
        dest.writeString(aiTaskExecutionPrompt);
        dest.writeInt(recheckDurationMinutes);
        dest.writeString(geminiVoiceMode);
        dest.writeInt(geminiVoiceDurationMinutes);
        dest.writeString(geminiVoiceSystemPrompt);
        dest.writeString(geminiVoiceTaskConfig);
        dest.writeString(geminiVoiceSetupHistory);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public static final Creator<Alarm> CREATOR = new Creator<Alarm>() {
        @Override
        public Alarm createFromParcel(Parcel in) {
            return new Alarm(in);
        }

        @Override
        public Alarm[] newArray(int size) {
            return new Alarm[size];
        }
    };
    
    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getHour() {
        return hour;
    }

    public void setHour(int hour) {
        this.hour = hour;
    }

    public int getMinute() {
        return minute;
    }

    public void setMinute(int minute) {
        this.minute = minute;
    }

    public boolean[] getDaysOfWeek() {
        return daysOfWeek;
    }

    public void setDaysOfWeek(boolean[] daysOfWeek) {
        this.daysOfWeek = daysOfWeek;
    }

    public boolean isEnabled() {
        return isEnabled;
    }

    public void setEnabled(boolean enabled) {
        isEnabled = enabled;
    }

    public String getChallengeText() {
        return challengeText;
    }

    public void setChallengeText(String challengeText) {
        this.challengeText = challengeText;
    }
    
    public MissionType getMissionType() {
        return missionType;
    }

    public void setMissionType(MissionType missionType) {
        this.missionType = missionType;
    }

    public String getPhotoDescription() {
        return photoDescription;
    }

    public void setPhotoDescription(String photoDescription) {
        this.photoDescription = photoDescription;
    }

    public String getChatHistory() {
        return chatHistory;
    }

    public void setChatHistory(String chatHistory) {
        this.chatHistory = chatHistory;
    }
    
    public String getVoicePhrases() {
        return voicePhrases;
    }

    public void setVoicePhrases(String voicePhrases) {
        this.voicePhrases = voicePhrases;
    }

    public int getRepeatCount() {
        return repeatCount;
    }

    public void setRepeatCount(int repeatCount) {
        this.repeatCount = repeatCount;
    }

    public boolean isUseCustomPhrases() {
        return useCustomPhrases;
    }

    public void setUseCustomPhrases(boolean useCustomPhrases) {
        this.useCustomPhrases = useCustomPhrases;
    }
    
    public String getAiTaskDescription() {
        return aiTaskDescription;
    }

    public void setAiTaskDescription(String aiTaskDescription) {
        this.aiTaskDescription = aiTaskDescription;
    }

    public String getAiTaskVerificationType() {
        return aiTaskVerificationType;
    }

    public void setAiTaskVerificationType(String aiTaskVerificationType) {
        this.aiTaskVerificationType = aiTaskVerificationType;
    }

    public String getAiTaskSetupHistory() {
        return aiTaskSetupHistory;
    }

    public void setAiTaskSetupHistory(String aiTaskSetupHistory) {
        this.aiTaskSetupHistory = aiTaskSetupHistory;
    }

    public String getAiTaskExecutionPrompt() {
        return aiTaskExecutionPrompt;
    }

    public void setAiTaskExecutionPrompt(String aiTaskExecutionPrompt) {
        this.aiTaskExecutionPrompt = aiTaskExecutionPrompt;
    }
    
    public int getRecheckDurationMinutes() {
        return recheckDurationMinutes;
    }

    public void setRecheckDurationMinutes(int recheckDurationMinutes) {
        this.recheckDurationMinutes = recheckDurationMinutes;
    }

    // Геттеры и сеттеры для Gemini Voice миссии
    public String getGeminiVoiceMode() {
        return geminiVoiceMode;
    }

    public void setGeminiVoiceMode(String geminiVoiceMode) {
        this.geminiVoiceMode = geminiVoiceMode;
    }

    public int getGeminiVoiceDurationMinutes() {
        return geminiVoiceDurationMinutes;
    }

    public void setGeminiVoiceDurationMinutes(int geminiVoiceDurationMinutes) {
        this.geminiVoiceDurationMinutes = geminiVoiceDurationMinutes;
    }

    public String getGeminiVoiceSystemPrompt() {
        return geminiVoiceSystemPrompt;
    }

    public void setGeminiVoiceSystemPrompt(String geminiVoiceSystemPrompt) {
        this.geminiVoiceSystemPrompt = geminiVoiceSystemPrompt;
    }

    public String getGeminiVoiceTaskConfig() {
        return geminiVoiceTaskConfig;
    }

    public void setGeminiVoiceTaskConfig(String geminiVoiceTaskConfig) {
        this.geminiVoiceTaskConfig = geminiVoiceTaskConfig;
    }

    public String getGeminiVoiceSetupHistory() {
        return geminiVoiceSetupHistory;
    }

    public void setGeminiVoiceSetupHistory(String geminiVoiceSetupHistory) {
        this.geminiVoiceSetupHistory = geminiVoiceSetupHistory;
    }

    public String getTimeString() {
        return String.format("%02d:%02d", hour, minute);
    }
    
    public String getDaysString() {
        StringBuilder sb = new StringBuilder();
        String[] shortDays = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
        
        boolean allDaysSelected = true;
        boolean noDaysSelected = true;
        
        for (boolean day : daysOfWeek) {
            if (day) {
                noDaysSelected = false;
            } else {
                allDaysSelected = false;
            }
        }
        
        if (noDaysSelected) {
            return "Once";
        }
        
        if (allDaysSelected) {
            return "Every day";
        }
        
        for (int i = 0; i < daysOfWeek.length; i++) {
            if (daysOfWeek[i]) {
                sb.append(shortDays[i]).append(", ");
            }
        }
        
        if (sb.length() > 0) {
            sb.delete(sb.length() - 2, sb.length());
        }
        
        return sb.toString();
    }
    
    public boolean isRepeatAlarm() {
        for (boolean day : daysOfWeek) {
            if (day) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String toString() {
        return "Alarm{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", hour=" + hour +
                ", minute=" + minute +
                ", daysOfWeek=" + Arrays.toString(daysOfWeek) +
                ", isEnabled=" + isEnabled +
                ", challengeText='" + challengeText + '\'' +
                ", missionType=" + missionType +
                ", photoDescription='" + photoDescription + '\'' +
                ", chatHistory='" + chatHistory + '\'' +
                ", voicePhrases='" + voicePhrases + '\'' +
                ", repeatCount=" + repeatCount +
                ", useCustomPhrases=" + useCustomPhrases +
                '}';
    }
} 