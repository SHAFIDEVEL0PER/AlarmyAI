package com.example.nomercy;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.nomercy.service.VoiceService;
import com.example.nomercy.service.OpenAIService;
import com.example.nomercy.util.LanguageHelper;

public class AITaskMissionSetupActivity extends AppCompatActivity {
    private static final String TAG = "AITaskMissionSetup";
    
    // UI элементы
    private TextView titleTextView;
    private TextView connectionStatusTextView;
    private ScrollView chatScrollView;
    private LinearLayout chatContainer;
    private EditText messageEditText;
    private Button sendButton;
    private Button saveButton;
    private Button cancelButton;
    
    // Сервисы
    private OpenAIService openAIService;
    private Handler mainHandler;
    
    // Данные миссии
    private boolean missionConfigured = false;
    private String chatHistory = "";
    private String taskDescription = "";
    private String verificationType = "";
    private String executionPrompt = "";
    
    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LanguageHelper.setLocale(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_task_mission_setup);
        
        initializeViews();
        setupServices();
        setupClickListeners();
        
        // Начинаем настройку AI задания
        initializeAITaskMission();
    }
    
    private void initializeViews() {
        titleTextView = findViewById(R.id.titleTextView);
        connectionStatusTextView = findViewById(R.id.connectionStatusTextView);
        chatScrollView = findViewById(R.id.chatScrollView);
        chatContainer = findViewById(R.id.chatContainer);
        messageEditText = findViewById(R.id.messageEditText);
        sendButton = findViewById(R.id.sendButton);
        saveButton = findViewById(R.id.saveButton);
        cancelButton = findViewById(R.id.cancelButton);
        
        titleTextView.setText("AI Задание");
        connectionStatusTextView.setText("Подключение к GPT...");
        
        // Изначально кнопка сохранения отключена
        saveButton.setEnabled(false);
    }
    
    private void setupServices() {
        openAIService = new OpenAIService(this);
        mainHandler = new Handler(Looper.getMainLooper());
        
        Log.d(TAG, "Services initialized");
    }
    
    private void setupClickListeners() {
        sendButton.setOnClickListener(v -> sendMessage());
        
        saveButton.setOnClickListener(v -> {
            if (missionConfigured) {
                saveMission();
            } else {
                Toast.makeText(this, "Сначала завершите настройку задания", Toast.LENGTH_SHORT).show();
            }
        });
        
        cancelButton.setOnClickListener(v -> {
            setResult(RESULT_CANCELED);
            finish();
        });
        
        // Отправка сообщения по Enter
        messageEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                sendButton.setEnabled(s.toString().trim().length() > 0);
            }
        });
        
        messageEditText.setOnEditorActionListener((v, actionId, event) -> {
            sendMessage();
            return true;
        });
    }
    
    private void initializeAITaskMission() {
        connectionStatusTextView.setText("Подключено к GPT ✓");
        connectionStatusTextView.setTextColor(getColor(android.R.color.holo_green_light));
        
        // Инициализируем новый чат
        openAIService.initializeNewChat();
        
        // Добавляем приветственное сообщение
        addChatMessage("🤖 Настройка AI задания", true);
        addChatMessage("Опишите задачу, которую хотите выполнить при срабатывании будильника", true);
        
        // Отправляем системный промпт
        openAIService.sendMessage(VoiceService.getAiTaskSetupPrompt(), 
            new OpenAIService.OpenAICallback() {
                @Override
                public void onSuccess(String response) {
                    Log.d(TAG, "Setup prompt sent successfully");
                }

                @Override
                public void onError(String error) {
                    Log.e(TAG, "Error sending setup prompt: " + error);
                    mainHandler.post(() -> {
                        connectionStatusTextView.setText("Ошибка подключения ❌");
                        connectionStatusTextView.setTextColor(getColor(android.R.color.holo_red_light));
                    });
                }
            });
    }
    
    private void sendMessage() {
        String message = messageEditText.getText().toString().trim();
        if (message.isEmpty()) return;
        
        // Добавляем сообщение пользователя в UI
        addChatMessage(message, false);
        messageEditText.setText("");
        
        // Отправляем сообщение через OpenAI
        openAIService.sendMessage(message, new OpenAIService.OpenAICallback() {
            @Override
            public void onSuccess(String response) {
                Log.d(TAG, "Received response: " + response);
                mainHandler.post(() -> {
                    addChatMessage(response, true);
                    
                    // Проверяем, завершена ли настройка
                    if (response.toLowerCase().contains("параметры установлены")) {
                        parseTaskSettings(response);
                        missionConfigured = true;
                        saveButton.setEnabled(true);
                        
                        Toast.makeText(AITaskMissionSetupActivity.this, 
                            "Настройка завершена! Можете сохранить задание.", 
                            Toast.LENGTH_LONG).show();
                    }
                });
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Error: " + error);
                mainHandler.post(() -> {
                    addChatMessage("❌ Ошибка: " + error, true);
                });
            }
        });
    }
    
    private void parseTaskSettings(String response) {
        try {
            // Новый промпт не выводит структурированный блок
            // Сохраняем последний ответ GPT как описание задачи
            taskDescription = response.length() > 200 ? 
                response.substring(0, 200) + "..." : response;
            verificationType = "Согласно настройкам в чате";
            executionPrompt = "";
            
            Log.d(TAG, "Task configured - Description: " + taskDescription + 
                  ", Verification: " + verificationType);
                  
        } catch (Exception e) {
            Log.e(TAG, "Error parsing task settings: " + e.getMessage());
            // Fallback значения
            taskDescription = "AI задание настроено";
            verificationType = "Согласно чату";
            executionPrompt = "";
        }
    }
    
    private void addChatMessage(String message, boolean isBot) {
        TextView messageView = new TextView(this);
        messageView.setText(message);
        messageView.setPadding(16, 8, 16, 8);
        messageView.setTextSize(14);
        
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 
            LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(8, 4, 8, 4);
        
        if (isBot) {
            messageView.setBackgroundColor(0xFF2196F3); // Blue for bot
            messageView.setTextColor(0xFFFFFFFF);
        } else {
            messageView.setBackgroundColor(0xFF9E9E9E); // Gray for user
            messageView.setTextColor(0xFFFFFFFF);
        }
        
        messageView.setLayoutParams(params);
        chatContainer.addView(messageView);
        
        // Прокручиваем вниз
        chatScrollView.post(() -> chatScrollView.fullScroll(View.FOCUS_DOWN));
    }
    
    private void saveMission() {
        if (!missionConfigured) {
            Toast.makeText(this, "Настройка задания не завершена", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Получаем историю чата
        chatHistory = openAIService.serializeChatHistory();
        
        Intent resultIntent = new Intent();
        resultIntent.putExtra("chatHistory", chatHistory);
        resultIntent.putExtra("taskDescription", taskDescription);
        resultIntent.putExtra("verificationType", verificationType);
        resultIntent.putExtra("executionPrompt", ""); // Больше не нужен отдельный промпт
        resultIntent.putExtra("missionConfigured", true);
        
        setResult(RESULT_OK, resultIntent);
        finish();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (openAIService != null) {
            // Очищаем ресурсы если нужно
        }
    }
}