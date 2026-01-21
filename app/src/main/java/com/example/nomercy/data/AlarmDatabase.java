package com.example.nomercy.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.example.nomercy.model.Alarm;

import java.util.ArrayList;
import java.util.List;

public class AlarmDatabase extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "alarms.db";
    // Bump DB version to 8 for Gemini Voice mission fields
    private static final int DATABASE_VERSION = 8;

    private static final String TABLE_ALARMS = "alarms";
    private static final String COLUMN_ID = "id";
    private static final String COLUMN_NAME = "name";
    private static final String COLUMN_HOUR = "hour";
    private static final String COLUMN_MINUTE = "minute";
    private static final String COLUMN_DAYS = "days";
    private static final String COLUMN_ENABLED = "enabled";
    private static final String COLUMN_CHALLENGE_TEXT = "challenge_text";
    private static final String COLUMN_MISSION_TYPE = "mission_type";
    private static final String COLUMN_PHOTO_DESCRIPTION = "photo_description";
    private static final String COLUMN_CHAT_HISTORY = "chat_history";
    private static final String COLUMN_VOICE_PHRASES = "voice_phrases";
    private static final String COLUMN_REPEAT_COUNT = "repeat_count";
    private static final String COLUMN_USE_CUSTOM_PHRASES = "use_custom_phrases";
    private static final String COLUMN_AI_TASK_DESCRIPTION = "ai_task_description";
    private static final String COLUMN_AI_TASK_VERIFICATION_TYPE = "ai_task_verification_type";
    private static final String COLUMN_AI_TASK_SETUP_HISTORY = "ai_task_setup_history";
    private static final String COLUMN_AI_TASK_EXECUTION_PROMPT = "ai_task_execution_prompt";
    private static final String COLUMN_RECHECK_DURATION_MINUTES = "recheck_duration_minutes";

    // Колонки для Gemini Voice миссии
    private static final String COLUMN_GEMINI_VOICE_MODE = "gemini_voice_mode";
    private static final String COLUMN_GEMINI_VOICE_DURATION = "gemini_voice_duration";
    private static final String COLUMN_GEMINI_VOICE_SYSTEM_PROMPT = "gemini_voice_system_prompt";
    private static final String COLUMN_GEMINI_VOICE_TASK_CONFIG = "gemini_voice_task_config";
    private static final String COLUMN_GEMINI_VOICE_SETUP_HISTORY = "gemini_voice_setup_history";

    private static AlarmDatabase instance;

    private AlarmDatabase(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    public static synchronized AlarmDatabase getInstance(Context context) {
        if (instance == null) {
            instance = new AlarmDatabase(context.getApplicationContext());
        }
        return instance;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTableQuery = "CREATE TABLE " + TABLE_ALARMS + " (" +
                COLUMN_ID + " INTEGER PRIMARY KEY, " +
                COLUMN_NAME + " TEXT, " +
                COLUMN_HOUR + " INTEGER, " +
                COLUMN_MINUTE + " INTEGER, " +
                COLUMN_DAYS + " TEXT, " +
                COLUMN_ENABLED + " INTEGER, " +
                COLUMN_CHALLENGE_TEXT + " TEXT, " +
                COLUMN_MISSION_TYPE + " TEXT DEFAULT 'GPT', " +
                COLUMN_PHOTO_DESCRIPTION + " TEXT DEFAULT '', " +
                COLUMN_CHAT_HISTORY + " TEXT DEFAULT '', " +
                COLUMN_VOICE_PHRASES + " TEXT DEFAULT '', " +
                COLUMN_REPEAT_COUNT + " INTEGER DEFAULT 3, " +
                COLUMN_USE_CUSTOM_PHRASES + " INTEGER DEFAULT 0, " +
                COLUMN_AI_TASK_DESCRIPTION + " TEXT DEFAULT '', " +
                COLUMN_AI_TASK_VERIFICATION_TYPE + " TEXT DEFAULT '', " +
                COLUMN_AI_TASK_SETUP_HISTORY + " TEXT DEFAULT '', " +
                COLUMN_AI_TASK_EXECUTION_PROMPT + " TEXT DEFAULT '', " +
                COLUMN_RECHECK_DURATION_MINUTES + " INTEGER DEFAULT 0, " +
                COLUMN_GEMINI_VOICE_MODE + " TEXT DEFAULT '', " +
                COLUMN_GEMINI_VOICE_DURATION + " INTEGER DEFAULT 15, " +
                COLUMN_GEMINI_VOICE_SYSTEM_PROMPT + " TEXT DEFAULT '', " +
                COLUMN_GEMINI_VOICE_TASK_CONFIG + " TEXT DEFAULT '', " +
                COLUMN_GEMINI_VOICE_SETUP_HISTORY + " TEXT DEFAULT ''" +
                ")";
        db.execSQL(createTableQuery);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            // Добавляем новые колонки для GPT миссий
            db.execSQL("ALTER TABLE " + TABLE_ALARMS + " ADD COLUMN " + COLUMN_MISSION_TYPE + " TEXT DEFAULT 'GPT'");
            db.execSQL("ALTER TABLE " + TABLE_ALARMS + " ADD COLUMN " + COLUMN_PHOTO_DESCRIPTION + " TEXT DEFAULT ''");
        }
        if (oldVersion < 3) {
            // Добавляем колонку для истории чата GPT
            db.execSQL("ALTER TABLE " + TABLE_ALARMS + " ADD COLUMN " + COLUMN_CHAT_HISTORY + " TEXT DEFAULT ''");
        }
        if (oldVersion < 4) {
            // Добавляем колонки для голосовых миссий
            db.execSQL("ALTER TABLE " + TABLE_ALARMS + " ADD COLUMN " + COLUMN_VOICE_PHRASES + " TEXT DEFAULT ''");
            db.execSQL("ALTER TABLE " + TABLE_ALARMS + " ADD COLUMN " + COLUMN_REPEAT_COUNT + " INTEGER DEFAULT 3");
            db.execSQL("ALTER TABLE " + TABLE_ALARMS + " ADD COLUMN " + COLUMN_USE_CUSTOM_PHRASES + " INTEGER DEFAULT 0");
        }
        if (oldVersion < 5) {
            // Добавляем колонки для AI заданий
            db.execSQL("ALTER TABLE " + TABLE_ALARMS + " ADD COLUMN " + COLUMN_AI_TASK_DESCRIPTION + " TEXT DEFAULT ''");
            db.execSQL("ALTER TABLE " + TABLE_ALARMS + " ADD COLUMN " + COLUMN_AI_TASK_VERIFICATION_TYPE + " TEXT DEFAULT ''");
            db.execSQL("ALTER TABLE " + TABLE_ALARMS + " ADD COLUMN " + COLUMN_AI_TASK_SETUP_HISTORY + " TEXT DEFAULT ''");
            db.execSQL("ALTER TABLE " + TABLE_ALARMS + " ADD COLUMN " + COLUMN_AI_TASK_EXECUTION_PROMPT + " TEXT DEFAULT ''");
        }
        if (oldVersion < 7) {
            // Добавляем колонку для длительности повторных проверок
            db.execSQL("ALTER TABLE " + TABLE_ALARMS + " ADD COLUMN " + COLUMN_RECHECK_DURATION_MINUTES + " INTEGER DEFAULT 0");
        }
        if (oldVersion < 8) {
            // Добавляем колонки для Gemini Voice миссии
            db.execSQL("ALTER TABLE " + TABLE_ALARMS + " ADD COLUMN " + COLUMN_GEMINI_VOICE_MODE + " TEXT DEFAULT ''");
            db.execSQL("ALTER TABLE " + TABLE_ALARMS + " ADD COLUMN " + COLUMN_GEMINI_VOICE_DURATION + " INTEGER DEFAULT 15");
            db.execSQL("ALTER TABLE " + TABLE_ALARMS + " ADD COLUMN " + COLUMN_GEMINI_VOICE_SYSTEM_PROMPT + " TEXT DEFAULT ''");
            db.execSQL("ALTER TABLE " + TABLE_ALARMS + " ADD COLUMN " + COLUMN_GEMINI_VOICE_TASK_CONFIG + " TEXT DEFAULT ''");
            db.execSQL("ALTER TABLE " + TABLE_ALARMS + " ADD COLUMN " + COLUMN_GEMINI_VOICE_SETUP_HISTORY + " TEXT DEFAULT ''");
        }
        // Future migrations can be added here for versions >=9
    }

    @Override
    public void onDowngrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Gracefully handle downgrade by recreating the schema if needed
        Log.w("AlarmDatabase", "Database downgrade from " + oldVersion + " to " + newVersion + ". Recreating schema to maintain compatibility.");
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ALARMS);
        onCreate(db);
    }

    public long saveAlarm(Alarm alarm) {
        Log.d("AlarmDatabase", "=== SAVING ALARM TO DATABASE ===");
        Log.d("AlarmDatabase", "Alarm ID: " + alarm.getId());
        Log.d("AlarmDatabase", "Name: '" + alarm.getName() + "'");
        Log.d("AlarmDatabase", "Time: " + alarm.getHour() + ":" + alarm.getMinute());
        Log.d("AlarmDatabase", "Mission type: " + alarm.getMissionType());
        Log.d("AlarmDatabase", "Challenge text: '" + alarm.getChallengeText() + "'");
        Log.d("AlarmDatabase", "Photo description: '" + alarm.getPhotoDescription() + "'");
        Log.d("AlarmDatabase", "Chat history length: " + (alarm.getChatHistory() != null ? alarm.getChatHistory().length() : 0));
        Log.d("AlarmDatabase", "Voice phrases: '" + alarm.getVoicePhrases() + "'");
        Log.d("AlarmDatabase", "Voice phrases length: " + (alarm.getVoicePhrases() != null ? alarm.getVoicePhrases().length() : "null"));
        Log.d("AlarmDatabase", "Repeat count: " + alarm.getRepeatCount());
        Log.d("AlarmDatabase", "Use custom phrases: " + alarm.isUseCustomPhrases());
        
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put(COLUMN_ID, alarm.getId());
        values.put(COLUMN_NAME, alarm.getName());
        values.put(COLUMN_HOUR, alarm.getHour());
        values.put(COLUMN_MINUTE, alarm.getMinute());
        values.put(COLUMN_DAYS, booleanArrayToString(alarm.getDaysOfWeek()));
        values.put(COLUMN_ENABLED, alarm.isEnabled() ? 1 : 0);
        values.put(COLUMN_CHALLENGE_TEXT, alarm.getChallengeText());
        values.put(COLUMN_MISSION_TYPE, alarm.getMissionType().name());
        values.put(COLUMN_PHOTO_DESCRIPTION, alarm.getPhotoDescription());
        values.put(COLUMN_CHAT_HISTORY, alarm.getChatHistory());
        values.put(COLUMN_VOICE_PHRASES, alarm.getVoicePhrases());
        values.put(COLUMN_REPEAT_COUNT, alarm.getRepeatCount());
        values.put(COLUMN_USE_CUSTOM_PHRASES, alarm.isUseCustomPhrases() ? 1 : 0);
        values.put(COLUMN_AI_TASK_DESCRIPTION, alarm.getAiTaskDescription());
        values.put(COLUMN_AI_TASK_VERIFICATION_TYPE, alarm.getAiTaskVerificationType());
        values.put(COLUMN_AI_TASK_SETUP_HISTORY, alarm.getAiTaskSetupHistory());
        values.put(COLUMN_AI_TASK_EXECUTION_PROMPT, alarm.getAiTaskExecutionPrompt());
        values.put(COLUMN_RECHECK_DURATION_MINUTES, alarm.getRecheckDurationMinutes());
        values.put(COLUMN_GEMINI_VOICE_MODE, alarm.getGeminiVoiceMode());
        values.put(COLUMN_GEMINI_VOICE_DURATION, alarm.getGeminiVoiceDurationMinutes());
        values.put(COLUMN_GEMINI_VOICE_SYSTEM_PROMPT, alarm.getGeminiVoiceSystemPrompt());
        values.put(COLUMN_GEMINI_VOICE_TASK_CONFIG, alarm.getGeminiVoiceTaskConfig());
        values.put(COLUMN_GEMINI_VOICE_SETUP_HISTORY, alarm.getGeminiVoiceSetupHistory());

        Log.d("AlarmDatabase", "ContentValues prepared:");
        Log.d("AlarmDatabase", "- " + COLUMN_VOICE_PHRASES + ": '" + alarm.getVoicePhrases() + "'");
        Log.d("AlarmDatabase", "- " + COLUMN_CHAT_HISTORY + ": " + (alarm.getChatHistory() != null ? alarm.getChatHistory().length() + " chars" : "null"));
        Log.d("AlarmDatabase", "- " + COLUMN_REPEAT_COUNT + ": " + alarm.getRepeatCount());
        Log.d("AlarmDatabase", "- " + COLUMN_USE_CUSTOM_PHRASES + ": " + (alarm.isUseCustomPhrases() ? 1 : 0));

        long result = db.insertWithOnConflict(TABLE_ALARMS, null, values, 
                SQLiteDatabase.CONFLICT_REPLACE);
        db.close();
        
        Log.d("AlarmDatabase", "Insert result: " + result + (result > 0 ? " (SUCCESS)" : " (FAILED)"));
        
        return result;
    }

    public List<Alarm> getAllAlarms() {
        List<Alarm> alarms = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();

        String[] columns = {
                COLUMN_ID,
                COLUMN_NAME,
                COLUMN_HOUR,
                COLUMN_MINUTE,
                COLUMN_DAYS,
                COLUMN_ENABLED,
                COLUMN_CHALLENGE_TEXT,
                COLUMN_MISSION_TYPE,
                COLUMN_PHOTO_DESCRIPTION,
                COLUMN_CHAT_HISTORY,
                COLUMN_VOICE_PHRASES,
                COLUMN_REPEAT_COUNT,
                COLUMN_USE_CUSTOM_PHRASES,
                COLUMN_AI_TASK_DESCRIPTION,
                COLUMN_AI_TASK_VERIFICATION_TYPE,
                COLUMN_AI_TASK_SETUP_HISTORY,
                COLUMN_AI_TASK_EXECUTION_PROMPT,
                COLUMN_RECHECK_DURATION_MINUTES,
                COLUMN_GEMINI_VOICE_MODE,
                COLUMN_GEMINI_VOICE_DURATION,
                COLUMN_GEMINI_VOICE_SYSTEM_PROMPT,
                COLUMN_GEMINI_VOICE_TASK_CONFIG,
                COLUMN_GEMINI_VOICE_SETUP_HISTORY
        };

        Cursor cursor = db.query(TABLE_ALARMS, columns, null, null, null, null,
                COLUMN_HOUR + ", " + COLUMN_MINUTE);

        if (cursor != null && cursor.moveToFirst()) {
            do {
                Alarm alarm = new Alarm();
                alarm.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)));
                alarm.setName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NAME)));
                alarm.setHour(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_HOUR)));
                alarm.setMinute(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_MINUTE)));
                alarm.setDaysOfWeek(stringToBooleanArray(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DAYS))));
                alarm.setEnabled(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ENABLED)) == 1);
                alarm.setChallengeText(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CHALLENGE_TEXT)));
                
                // Обработка новых полей с безопасными значениями по умолчанию
                String missionTypeStr = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_MISSION_TYPE));
                if (missionTypeStr == null || missionTypeStr.isEmpty()) {
                    alarm.setMissionType(Alarm.MissionType.GPT);
                } else {
                    try {
                        alarm.setMissionType(Alarm.MissionType.valueOf(missionTypeStr));
                    } catch (IllegalArgumentException e) {
                        // Для старых записей с удалёнными типами миссий (GPT_CHAT, VOICE_GPT)
                        alarm.setMissionType(Alarm.MissionType.GPT);
                    }
                }
                
                String photoDescription = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PHOTO_DESCRIPTION));
                alarm.setPhotoDescription(photoDescription != null ? photoDescription : "");
                
                String chatHistory = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CHAT_HISTORY));
                alarm.setChatHistory(chatHistory != null ? chatHistory : "");
                
                // Чтение полей голосовой миссии (с безопасными значениями по умолчанию)
                try {
                    String voicePhrases = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_VOICE_PHRASES));
                    alarm.setVoicePhrases(voicePhrases != null ? voicePhrases : "");
                    
                    alarm.setRepeatCount(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_REPEAT_COUNT)));
                    alarm.setUseCustomPhrases(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_USE_CUSTOM_PHRASES)) == 1);
                } catch (Exception e) {
                    // Колонки могут отсутствовать в старых версиях БД
                    alarm.setVoicePhrases("");
                    alarm.setRepeatCount(3);
                    alarm.setUseCustomPhrases(false);
                }
                
                // Чтение полей AI задания (с безопасными значениями по умолчанию)
                try {
                    String aiTaskDescription = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_AI_TASK_DESCRIPTION));
                    alarm.setAiTaskDescription(aiTaskDescription != null ? aiTaskDescription : "");
                    
                    String aiTaskVerificationType = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_AI_TASK_VERIFICATION_TYPE));
                    alarm.setAiTaskVerificationType(aiTaskVerificationType != null ? aiTaskVerificationType : "");
                    
                    String aiTaskSetupHistory = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_AI_TASK_SETUP_HISTORY));
                    alarm.setAiTaskSetupHistory(aiTaskSetupHistory != null ? aiTaskSetupHistory : "");
                    
                    String aiTaskExecutionPrompt = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_AI_TASK_EXECUTION_PROMPT));
                    alarm.setAiTaskExecutionPrompt(aiTaskExecutionPrompt != null ? aiTaskExecutionPrompt : "");
                } catch (Exception e) {
                    // Колонки могут отсутствовать в старых версиях БД
                    alarm.setAiTaskDescription("");
                    alarm.setAiTaskVerificationType("");
                    alarm.setAiTaskSetupHistory("");
                    alarm.setAiTaskExecutionPrompt("");
                }
                
                try {
                    alarm.setRecheckDurationMinutes(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_RECHECK_DURATION_MINUTES)));
                } catch (Exception e) {
                    alarm.setRecheckDurationMinutes(0);
                }

                // Чтение полей Gemini Voice миссии (с безопасными значениями по умолчанию)
                try {
                    String geminiVoiceMode = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_GEMINI_VOICE_MODE));
                    alarm.setGeminiVoiceMode(geminiVoiceMode != null ? geminiVoiceMode : "");

                    alarm.setGeminiVoiceDurationMinutes(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_GEMINI_VOICE_DURATION)));

                    String geminiVoiceSystemPrompt = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_GEMINI_VOICE_SYSTEM_PROMPT));
                    alarm.setGeminiVoiceSystemPrompt(geminiVoiceSystemPrompt != null ? geminiVoiceSystemPrompt : "");

                    String geminiVoiceTaskConfig = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_GEMINI_VOICE_TASK_CONFIG));
                    alarm.setGeminiVoiceTaskConfig(geminiVoiceTaskConfig != null ? geminiVoiceTaskConfig : "");

                    String geminiVoiceSetupHistory = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_GEMINI_VOICE_SETUP_HISTORY));
                    alarm.setGeminiVoiceSetupHistory(geminiVoiceSetupHistory != null ? geminiVoiceSetupHistory : "");
                } catch (Exception e) {
                    // Колонки могут отсутствовать в старых версиях БД
                    alarm.setGeminiVoiceMode("");
                    alarm.setGeminiVoiceDurationMinutes(15);
                    alarm.setGeminiVoiceSystemPrompt("");
                    alarm.setGeminiVoiceTaskConfig("");
                    alarm.setGeminiVoiceSetupHistory("");
                }

                alarms.add(alarm);
            } while (cursor.moveToNext());
            cursor.close();
        }

        db.close();
        return alarms;
    }

    public Alarm getAlarmById(long id) {
        Log.d("AlarmDatabase", "=== LOADING ALARM FROM DATABASE ===");
        Log.d("AlarmDatabase", "Loading alarm with ID: " + id);
        
        SQLiteDatabase db = getReadableDatabase();
        Alarm alarm = null;

        String[] columns = {
                COLUMN_ID,
                COLUMN_NAME,
                COLUMN_HOUR,
                COLUMN_MINUTE,
                COLUMN_DAYS,
                COLUMN_ENABLED,
                COLUMN_CHALLENGE_TEXT,
                COLUMN_MISSION_TYPE,
                COLUMN_PHOTO_DESCRIPTION,
                COLUMN_CHAT_HISTORY,
                COLUMN_VOICE_PHRASES,
                COLUMN_REPEAT_COUNT,
                COLUMN_USE_CUSTOM_PHRASES,
                COLUMN_AI_TASK_DESCRIPTION,
                COLUMN_AI_TASK_VERIFICATION_TYPE,
                COLUMN_AI_TASK_SETUP_HISTORY,
                COLUMN_AI_TASK_EXECUTION_PROMPT,
                COLUMN_RECHECK_DURATION_MINUTES,
                COLUMN_GEMINI_VOICE_MODE,
                COLUMN_GEMINI_VOICE_DURATION,
                COLUMN_GEMINI_VOICE_SYSTEM_PROMPT,
                COLUMN_GEMINI_VOICE_TASK_CONFIG,
                COLUMN_GEMINI_VOICE_SETUP_HISTORY
        };

        String selection = COLUMN_ID + " = ?";
        String[] selectionArgs = {String.valueOf(id)};

        Cursor cursor = db.query(TABLE_ALARMS, columns, selection, selectionArgs, null, null, null);

        if (cursor != null && cursor.moveToFirst()) {
            alarm = new Alarm();
            alarm.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID)));
            alarm.setName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NAME)));
            alarm.setHour(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_HOUR)));
            alarm.setMinute(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_MINUTE)));
            alarm.setDaysOfWeek(stringToBooleanArray(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DAYS))));
            alarm.setEnabled(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ENABLED)) == 1);
            alarm.setChallengeText(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CHALLENGE_TEXT)));
            
            // Обработка новых полей с безопасными значениями по умолчанию
            String missionTypeStr = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_MISSION_TYPE));
            if (missionTypeStr == null || missionTypeStr.isEmpty()) {
                alarm.setMissionType(Alarm.MissionType.GPT);
            } else {
                try {
                    alarm.setMissionType(Alarm.MissionType.valueOf(missionTypeStr));
                } catch (IllegalArgumentException e) {
                    // Для старых записей с удалёнными типами миссий (GPT_CHAT, VOICE_GPT)
                    alarm.setMissionType(Alarm.MissionType.GPT);
                }
            }
            
            String photoDescription = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PHOTO_DESCRIPTION));
            alarm.setPhotoDescription(photoDescription != null ? photoDescription : "");
            
            String chatHistory = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CHAT_HISTORY));
            alarm.setChatHistory(chatHistory != null ? chatHistory : "");
            
            // ✅ ЗАГРУЗКА ПОЛЕЙ ГОЛОСОВОЙ МИССИИ (РАНЕЕ ОТСУТСТВОВАЛА!)
            String voicePhrases = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_VOICE_PHRASES));
            alarm.setVoicePhrases(voicePhrases != null ? voicePhrases : "");
            
            int repeatCount = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_REPEAT_COUNT));
            alarm.setRepeatCount(repeatCount > 0 ? repeatCount : 3); // default to 3
            
            boolean useCustomPhrases = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_USE_CUSTOM_PHRASES)) == 1;
            alarm.setUseCustomPhrases(useCustomPhrases);
            
            // Чтение полей AI задания (с безопасными значениями по умолчанию)
            try {
                String aiTaskDescription = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_AI_TASK_DESCRIPTION));
                alarm.setAiTaskDescription(aiTaskDescription != null ? aiTaskDescription : "");
                
                String aiTaskVerificationType = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_AI_TASK_VERIFICATION_TYPE));
                alarm.setAiTaskVerificationType(aiTaskVerificationType != null ? aiTaskVerificationType : "");
                
                String aiTaskSetupHistory = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_AI_TASK_SETUP_HISTORY));
                alarm.setAiTaskSetupHistory(aiTaskSetupHistory != null ? aiTaskSetupHistory : "");
                
                String aiTaskExecutionPrompt = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_AI_TASK_EXECUTION_PROMPT));
                alarm.setAiTaskExecutionPrompt(aiTaskExecutionPrompt != null ? aiTaskExecutionPrompt : "");
            } catch (Exception e) {
                // Колонки могут отсутствовать в старых версиях БД
                Log.w("AlarmDatabase", "AI Task columns not found, using defaults: " + e.getMessage());
                alarm.setAiTaskDescription("");
                alarm.setAiTaskVerificationType("");
                alarm.setAiTaskSetupHistory("");
                alarm.setAiTaskExecutionPrompt("");
            }
            
            try {
                alarm.setRecheckDurationMinutes(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_RECHECK_DURATION_MINUTES)));
            } catch (Exception e) {
                alarm.setRecheckDurationMinutes(0);
            }

            // Чтение полей Gemini Voice миссии (с безопасными значениями по умолчанию)
            try {
                String geminiVoiceMode = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_GEMINI_VOICE_MODE));
                alarm.setGeminiVoiceMode(geminiVoiceMode != null ? geminiVoiceMode : "");

                alarm.setGeminiVoiceDurationMinutes(cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_GEMINI_VOICE_DURATION)));

                String geminiVoiceSystemPrompt = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_GEMINI_VOICE_SYSTEM_PROMPT));
                alarm.setGeminiVoiceSystemPrompt(geminiVoiceSystemPrompt != null ? geminiVoiceSystemPrompt : "");

                String geminiVoiceTaskConfig = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_GEMINI_VOICE_TASK_CONFIG));
                alarm.setGeminiVoiceTaskConfig(geminiVoiceTaskConfig != null ? geminiVoiceTaskConfig : "");

                String geminiVoiceSetupHistory = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_GEMINI_VOICE_SETUP_HISTORY));
                alarm.setGeminiVoiceSetupHistory(geminiVoiceSetupHistory != null ? geminiVoiceSetupHistory : "");
            } catch (Exception e) {
                // Колонки могут отсутствовать в старых версиях БД
                Log.w("AlarmDatabase", "Gemini Voice columns not found, using defaults: " + e.getMessage());
                alarm.setGeminiVoiceMode("");
                alarm.setGeminiVoiceDurationMinutes(15);
                alarm.setGeminiVoiceSystemPrompt("");
                alarm.setGeminiVoiceTaskConfig("");
                alarm.setGeminiVoiceSetupHistory("");
            }

            Log.d("AlarmDatabase", "=== ALARM LOADED SUCCESSFULLY ===");
            Log.d("AlarmDatabase", "- ID: " + alarm.getId());
            Log.d("AlarmDatabase", "- Name: '" + alarm.getName() + "'");
            Log.d("AlarmDatabase", "- Mission type: " + alarm.getMissionType());
            Log.d("AlarmDatabase", "- Chat history length: " + (alarm.getChatHistory() != null ? alarm.getChatHistory().length() : 0));
            Log.d("AlarmDatabase", "- Voice phrases: '" + alarm.getVoicePhrases() + "'");
            Log.d("AlarmDatabase", "- Voice phrases length: " + (alarm.getVoicePhrases() != null ? alarm.getVoicePhrases().length() : "null"));
            Log.d("AlarmDatabase", "- Repeat count: " + alarm.getRepeatCount());
            Log.d("AlarmDatabase", "- Use custom phrases: " + alarm.isUseCustomPhrases());
        } else {
            Log.w("AlarmDatabase", "No alarm found with ID: " + id);
        }

        if (cursor != null) {
            cursor.close();
        }
        db.close();
        
        return alarm;
    }

    public void deleteAlarm(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_ALARMS, COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
        db.close();
    }

    public void updateAlarmEnabled(long id, boolean enabled) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_ENABLED, enabled ? 1 : 0);
        
        db.update(TABLE_ALARMS, values, COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
        db.close();
    }

    private String booleanArrayToString(boolean[] array) {
        StringBuilder sb = new StringBuilder();
        for (boolean b : array) {
            sb.append(b ? "1" : "0");
        }
        return sb.toString();
    }

    private boolean[] stringToBooleanArray(String s) {
        boolean[] result = new boolean[7];
        for (int i = 0; i < Math.min(s.length(), 7); i++) {
            result[i] = s.charAt(i) == '1';
        }
        return result;
    }
} 