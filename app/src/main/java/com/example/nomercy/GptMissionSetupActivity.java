package com.example.nomercy;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.example.nomercy.service.OpenAIService;
import com.example.nomercy.util.LanguageHelper;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class GptMissionSetupActivity extends AppCompatActivity {

    private static final int CAMERA_PERMISSION_REQUEST_CODE = 100;

    // Статическая переменная для хранения последней истории чата
    // (используется для передачи больших данных без Intent)
    private static String lastChatHistory = "";
    
    // Статическая переменная для хранения существующей истории чата при редактировании
    private static String existingChatHistory = "";
    
    public static String getLastChatHistory() {
        return lastChatHistory;
    }
    
    public static void clearLastChatHistory() {
        lastChatHistory = "";
    }
    
    public static void setExistingChatHistory(String chatHistory) {
        existingChatHistory = chatHistory;
    }
    
    public static void clearExistingChatHistory() {
        existingChatHistory = "";
    }

    private TextView connectionStatusTextView;
    private LinearLayout chatContainer;
    private Button cancelButton;
    private Button saveButton;
    private ImageButton backButton;
    private ImageButton cameraButton;
    
    private Uri photoUri;
    private String missionDescription = "";
    private boolean missionConfigured = false;
    
    private ActivityResultLauncher<Intent> cameraLauncher;
    private ActivityResultLauncher<String> permissionLauncher;
    private OpenAIService openAIService;
    
    // Keys for saving/restoring state (process-death safe)
    private static final String STATE_PHOTO_URI = "state_photo_uri";
    private static final String STATE_MISSION_DESCRIPTION = "state_mission_description";
    private static final String STATE_MISSION_CONFIGURED = "state_mission_configured";
    private static final String STATE_CHAT_HISTORY = "state_chat_history";
    private static final String STATE_CHAT_INITIALIZED = "state_chat_initialized";
    
    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LanguageHelper.setLocale(newBase));
    }
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gpt_mission_setup);
        
        initViews();
        setupListeners();
        setupCameraLauncher();
        
        // Инициализация OpenAI сервиса
        openAIService = new OpenAIService(this);
        
        boolean restoredInitialized = false;
        if (savedInstanceState != null) {
            // Восстанавливаем фото и состояние миссии
            String photoUriStr = savedInstanceState.getString(STATE_PHOTO_URI, null);
            if (photoUriStr != null) {
                try { photoUri = Uri.parse(photoUriStr); } catch (Exception ignored) {}
            }
            missionDescription = savedInstanceState.getString(STATE_MISSION_DESCRIPTION, "");
            missionConfigured = savedInstanceState.getBoolean(STATE_MISSION_CONFIGURED, false);
            if (missionConfigured) {
                saveButton.setEnabled(true);
            }
            String restoredHistory = savedInstanceState.getString(STATE_CHAT_HISTORY, "");
            if (restoredHistory != null && !restoredHistory.isEmpty()) {
                openAIService.loadChatHistory(restoredHistory);
                restoredInitialized = true;
                connectionStatusTextView.setText("Session restored");
                // отрисовываем историю в UI
                loadChatHistory();
            }
        }
        
        // Загрузить существующие данные если редактируем
        if (!restoredInitialized) {
            loadExistingData();
        }
        
        // Инициализировать чат с GPT, если ранее не инициализировали в восстановлении
        if (!restoredInitialized) {
            initializeGptChat();
        }
    }
    
    private void initViews() {
        connectionStatusTextView = findViewById(R.id.connectionStatusTextView);
        chatContainer = findViewById(R.id.chatContainer);
        cancelButton = findViewById(R.id.cancelButton);
        saveButton = findViewById(R.id.saveButton);
        backButton = findViewById(R.id.backButton);
        cameraButton = findViewById(R.id.cameraButton);
    }
    
    private void setupListeners() {
        backButton.setOnClickListener(v -> finish());
        
        cameraButton.setOnClickListener(v -> takePhoto());
        
        cancelButton.setOnClickListener(v -> finish());
        
        saveButton.setOnClickListener(v -> saveAndFinish());
    }
    
    private void setupCameraLauncher() {
        cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK) {
                    // Фото сделано успешно, показываем диалог для описания
                    showDescriptionDialog();
                }
            }
        );
        
        permissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            isGranted -> {
                if (isGranted) {
                    // Разрешение получено, запускаем камеру
                    launchCamera();
                } else {
                    // Разрешение отклонено
                    Toast.makeText(this, "Camera permission is required to take photos", Toast.LENGTH_LONG).show();
                }
            }
        );
    }
    
    private void loadExistingData() {
        // Загрузить данные из Intent если редактируем существующую миссию
        String existingDescription = getIntent().getStringExtra("PHOTO_DESCRIPTION");
        
        if (existingDescription != null) {
            missionDescription = existingDescription;
            missionConfigured = true;
            saveButton.setEnabled(true);
        }
        
        // КРИТИЧНО: Загружаем существующую историю чата из статической переменной если она есть
        if (existingChatHistory != null && !existingChatHistory.isEmpty()) {
            openAIService.loadChatHistory(existingChatHistory);
            clearExistingChatHistory(); // Очищаем после использования
            android.util.Log.d("GptMissionSetup", "Loaded existing chat history for editing");
        } else {
            // Для нового будильника инициализируем чистый чат
            openAIService.initializeNewChat();
            android.util.Log.d("GptMissionSetup", "Initialized new chat for new alarm");
        }
    }
    
    private void initializeGptChat() {
        connectionStatusTextView.setText("Connecting to GPT...");

        
        if (!OpenAIService.isApiKeyConfigured()) {
            connectionStatusTextView.setText("Error: API key not configured");
            addChatMessage("Error: OpenAI API key not configured", true, true);
            return;
        }
        
        openAIService.initializeChat(new OpenAIService.OpenAICallback() {
            @Override
            public void onSuccess(String response) {
                runOnUiThread(() -> {
                    connectionStatusTextView.setText("Connected to GPT");
                    addChatMessage(response, true, false);

                    
                    // Загружаем историю чата если есть
                    loadChatHistory();
                });
            }
            
            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    connectionStatusTextView.setText("Connection failed");
                    addChatMessage("Connection error: " + error, true, true);
                });
            }
        });
    }
    
    private void loadChatHistory() {
        List<OpenAIService.ChatMessage> history = openAIService.getChatHistory();
        
        // Пропускаем системное сообщение и первый ответ GPT (уже добавлен)
        for (int i = 2; i < history.size(); i++) {
            OpenAIService.ChatMessage message = history.get(i);
            
            if ("user".equals(message.role)) {
                if (message.imageBase64 != null) {
                    addChatMessage("📷 Photo: " + message.content, false, false);
                } else {
                    addChatMessage(message.content, false, false);
                }
            } else if ("assistant".equals(message.role)) {
                boolean isError = message.content.toLowerCase().contains("error");
                addChatMessage(message.content, true, isError);
                
                // Проверяем, была ли миссия настроена
                if (message.content.toUpperCase().contains("ПАРАМЕТРЫ УСТАНОВЛЕНЫ")) {
                    missionConfigured = true;
                    saveButton.setEnabled(true);
                }
            }
        }
    }
    
    private void takePhoto() {
        // Проверяем разрешение на камеру
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) 
                == PackageManager.PERMISSION_GRANTED) {
            // Разрешение есть, запускаем камеру
            launchCamera();
        } else {
            // Запрашиваем разрешение
            permissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }
    
    private void launchCamera() {
        try {
            // Создать временный файл для фото
            File photoFile = File.createTempFile("mission_photo", ".jpg", getCacheDir());
            photoUri = FileProvider.getUriForFile(this, 
                getPackageName() + ".fileprovider", photoFile);
            
            Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri);
            // Важно: явно выдаем права на запись/чтение для камеры
            takePictureIntent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (android.os.Build.VERSION.SDK_INT <= android.os.Build.VERSION_CODES.LOLLIPOP_MR1) {
                // Дополнительно для старых камер
                android.content.ClipData clip = android.content.ClipData.newRawUri("photo", photoUri);
                takePictureIntent.setClipData(clip);
            }
            cameraLauncher.launch(takePictureIntent);
            
        } catch (IOException e) {
            Toast.makeText(this, "Error creating photo file", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void showDescriptionDialog() {
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle("Describe Key Detail");
        builder.setMessage("Describe the key detail in this photo that should be checked during alarm:");
        
        final EditText input = new EditText(this);
        input.setHint("e.g. 'clean dishes in the sink', 'made bed', etc.");
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        builder.setView(input);
        
        builder.setPositiveButton("Send to GPT", (dialog, which) -> {
            String description = input.getText().toString().trim();
            if (!description.isEmpty()) {
                missionDescription = description;
                sendPhotoToGpt(description);
            } else {
                Toast.makeText(this, "Please enter a description", Toast.LENGTH_SHORT).show();
            }
        });
        
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        
        builder.show();
    }
    
    private void sendPhotoToGpt(String description) {
        
        if (photoUri == null) {
            Toast.makeText(this, "No photo to send", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Добавляем сообщение пользователя в чат
        addChatMessage("📷 Photo: " + description, false, false);
        
        openAIService.setupMission(photoUri, description, new OpenAIService.OpenAICallback() {
            @Override
            public void onSuccess(String response) {
                runOnUiThread(() -> {
                    // Добавляем ответ GPT в чат
                    boolean isError = response.toLowerCase().contains("error");
                    addChatMessage(response, true, isError);
                    
                    // Проверяем, установлены ли параметры
                    if (response.toUpperCase().contains("ПАРАМЕТРЫ УСТАНОВЛЕНЫ")) {
                        missionConfigured = true;
                        missionDescription = description;
                        saveButton.setEnabled(true);
                        connectionStatusTextView.setText("Mission configured ✓");
                        connectionStatusTextView.setTextColor(getColor(android.R.color.holo_green_dark));
                        
                        // Показываем уведомление об успешной настройке
                        Toast.makeText(GptMissionSetupActivity.this, 
                            "Mission parameters set successfully!", Toast.LENGTH_LONG).show();
                    }
                });
            }
            
            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    
                    addChatMessage("Error: " + error, true, true);
                });
            }
        });
    }
    
    private void addChatMessage(String message, boolean isGpt, boolean isError) {
        View messageView = getLayoutInflater().inflate(R.layout.chat_message_item, chatContainer, false);
        TextView messageTextView = messageView.findViewById(R.id.messageTextView);
        TextView timestampTextView = messageView.findViewById(R.id.timestampTextView);
        
        messageTextView.setText(message);
        
        // Устанавливаем цвета для разных типов сообщений
        if (isError) {
            messageTextView.setBackgroundColor(0xFFFF5722); // Красный для ошибок
        } else if (isGpt) {
            messageTextView.setBackgroundColor(0xFF2196F3); // Синий для GPT
        } else {
            messageTextView.setBackgroundColor(0xFF4CAF50); // Зелёный для пользователя
        }
        
        // Добавляем временную метку
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
        timestampTextView.setText(sdf.format(new Date()));
        
        chatContainer.addView(messageView);
        
        // Прокручиваем вниз
        chatContainer.post(() -> {
            View parent = (View) chatContainer.getParent();
            if (parent instanceof android.widget.ScrollView) {
                ((android.widget.ScrollView) parent).fullScroll(View.FOCUS_DOWN);
            }
        });
    }
    
    private void saveAndFinish() {
        if (!missionConfigured) {
            Toast.makeText(this, "Please set up the mission first by adding a photo", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Сохраняем историю чата в статическую переменную
        lastChatHistory = openAIService.serializeChatHistory();
        
        Intent resultIntent = new Intent();
        resultIntent.putExtra("PHOTO_DESCRIPTION", missionDescription);
        resultIntent.putExtra("MISSION_CONFIGURED", true); // Флаг что миссия настроена
        setResult(RESULT_OK, resultIntent);
        finish();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (photoUri != null) {
            outState.putString(STATE_PHOTO_URI, photoUri.toString());
        }
        outState.putString(STATE_MISSION_DESCRIPTION, missionDescription);
        outState.putBoolean(STATE_MISSION_CONFIGURED, missionConfigured);
        if (openAIService != null) {
            outState.putString(STATE_CHAT_HISTORY, openAIService.serializeChatHistory());
            outState.putBoolean(STATE_CHAT_INITIALIZED, true);
        }
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (openAIService != null) {
            openAIService.shutdown();
        }
    }
} 