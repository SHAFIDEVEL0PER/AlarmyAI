package com.example.nomercy;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.KeyEvent;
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
import androidx.core.content.FileProvider;

import com.example.nomercy.model.Alarm;
import com.example.nomercy.service.OpenAIService;
import com.example.nomercy.util.LanguageHelper;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AlarmPreviewActivity extends AppCompatActivity {

    // Preview data
    private long alarmId;
    private String alarmName;
    private String challengeText;
    private Alarm.MissionType missionType;
    private String photoDescription;
    private String chatHistory;
    
    // UI elements
    private ImageButton backButton;
    private TextView testStatusTextView;
    private Button resetTestButton;
    private Button closePreviewButton;
    
    // Text Mission Views (legacy)
    private TextView titleTextView;
    private TextView timeTextView;
    private TextView challengeTextView;
    private EditText challengeInputEditText;
    private Button dismissButton;
    private Button snoozeButton;
    
    // GPT Mission Views
    private View gptMissionPreview;
    private TextView gptTitleTextView;
    private TextView gptTimeTextView;
    private TextView photoDescriptionTextView;
    private LinearLayout chatContainer;
    private Button takePictureButton;
    private TextView statusTextView;
    private Button gptDismissButton;
    private Button gptSnoozeButton;
    
    // GPT Mission functionality
    private OpenAIService openAIService;
    private ActivityResultLauncher<Intent> cameraLauncher;
    private Uri photoUri;
    private boolean testCompleted = false;
    
    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LanguageHelper.setLocale(newBase));
    }
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alarm_preview);
        
        // Get data from intent
        loadIntentData();
        
        // Initialize views
        initViews();
        
        // Setup listeners
        setupListeners();
        
        // Setup GPT preview for all mission types
        setupGptPreview();
    }
    
    private void loadIntentData() {
        Intent intent = getIntent();
        alarmId = intent.getLongExtra("ALARM_ID", -1);
        alarmName = intent.getStringExtra("ALARM_NAME");
        challengeText = intent.getStringExtra("CHALLENGE_TEXT");
        String missionTypeStr = intent.getStringExtra("MISSION_TYPE");
        if (missionTypeStr != null) {
            try {
                missionType = Alarm.MissionType.valueOf(missionTypeStr);
            } catch (IllegalArgumentException e) {
                // Для старых записей с удалёнными типами миссий (GPT_CHAT, VOICE_GPT)
                missionType = Alarm.MissionType.GPT;
            }
        } else {
            missionType = Alarm.MissionType.GPT;
        }
        photoDescription = intent.getStringExtra("PHOTO_DESCRIPTION");
        chatHistory = intent.getStringExtra("CHAT_HISTORY");
        
        if (alarmName == null) alarmName = "Preview Alarm";
        if (challengeText == null) challengeText = "DISMISS";
        if (photoDescription == null) photoDescription = "";
        if (chatHistory == null) chatHistory = "";
    }
    
    private void initViews() {
        backButton = findViewById(R.id.backButton);
        testStatusTextView = findViewById(R.id.testStatusTextView);
        resetTestButton = findViewById(R.id.resetTestButton);
        closePreviewButton = findViewById(R.id.closePreviewButton);
        
        // Get preview containers
        gptMissionPreview = findViewById(R.id.gptMissionPreview);
    }
    
    private void setupListeners() {
        backButton.setOnClickListener(v -> finish());
        closePreviewButton.setOnClickListener(v -> finish());
        resetTestButton.setOnClickListener(v -> resetTest());
    }
    
    private void setupGptPreview() {
        gptMissionPreview.setVisibility(View.VISIBLE);
        
        // Initialize GPT mission views
        gptTitleTextView = gptMissionPreview.findViewById(R.id.alarmTitleTextView);
        gptTimeTextView = gptMissionPreview.findViewById(R.id.alarmTimeTextView);
        photoDescriptionTextView = gptMissionPreview.findViewById(R.id.photoDescriptionTextView);
        chatContainer = gptMissionPreview.findViewById(R.id.chatContainer);
        takePictureButton = gptMissionPreview.findViewById(R.id.takePictureButton);
        statusTextView = gptMissionPreview.findViewById(R.id.statusTextView);
        gptDismissButton = gptMissionPreview.findViewById(R.id.dismissButton);
        gptSnoozeButton = gptMissionPreview.findViewById(R.id.snoozeButton);
        
        // Set alarm details
        gptTitleTextView.setText(alarmName);
        gptTimeTextView.setText("PREVIEW");
        photoDescriptionTextView.setText("Mission: " + photoDescription);
        
        // Initialize OpenAI service
        openAIService = new OpenAIService(this);
        
        // Load chat history if available
        if (!chatHistory.isEmpty()) {
            openAIService.loadChatHistory(chatHistory);
            loadExistingChatHistory();
            Log.d("AlarmPreview", "Loaded chat history for preview of alarm ID: " + alarmId);
        } else {
            // Если истории нет, показываем сообщение
            addChatMessage("No chat history available for this alarm", true);
            Log.w("AlarmPreview", "No chat history found for GPT alarm ID: " + alarmId);
        }
        
        // Setup camera launcher
        cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK) {
                    addChatMessage("📷 Photo sent for verification", false);
                    statusTextView.setText("Analyzing photo...");
                    analyzePhoto();
                }
            }
        );
        
        // Setup buttons
        takePictureButton.setOnClickListener(v -> takePhoto());
        
        gptDismissButton.setOnClickListener(v -> {
            if (testCompleted) {
                testStatusTextView.setText("🎉 Alarm dismissed! GPT mission test successful.");
                testStatusTextView.setBackgroundColor(0xFF2196F3);
            } else {
                testStatusTextView.setText("❌ Mission not completed yet. Take the required photo first.");
                testStatusTextView.setBackgroundColor(0xFFFF5722);
            }
        });
        
        gptSnoozeButton.setOnClickListener(v -> {
            testStatusTextView.setText("😴 Alarm snoozed! (This is just a preview)");
            testStatusTextView.setBackgroundColor(0xFFFF9800);
        });
        
        // Set initial status
        statusTextView.setText("Take a photo to test the mission");
        testStatusTextView.setText("📷 Test GPT photo verification above");
        
        // Initially disable dismiss button
        gptDismissButton.setEnabled(false);
    }
    
    private void loadExistingChatHistory() {
        List<OpenAIService.ChatMessage> history = openAIService.getChatHistory();
        
        // Display setup messages (skip system message)
        for (int i = 1; i < history.size(); i++) {
            OpenAIService.ChatMessage message = history.get(i);
            
            if ("user".equals(message.role)) {
                if (message.imageBase64 != null) {
                    addChatMessage("📷 Setup Photo: " + message.content, false);
                } else {
                    addChatMessage(message.content, false);
                }
            } else if ("assistant".equals(message.role)) {
                addChatMessage(message.content, true);
            }
        }
        
        // Add separator
        addChatMessage("--- PREVIEW TEST ---", true);
        addChatMessage("Take a photo to verify mission completion", true);
    }
    
    private void takePhoto() {
        try {
            File photoFile = File.createTempFile("preview_photo", ".jpg", getCacheDir());
            photoUri = FileProvider.getUriForFile(this, 
                getPackageName() + ".fileprovider", photoFile);
            
            Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri);
            cameraLauncher.launch(takePictureIntent);
            
        } catch (IOException e) {
            Toast.makeText(this, "Error creating photo file", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void analyzePhoto() {
        if (photoUri == null) {
            addChatMessage("Error: No photo to analyze", true);
            return;
        }
        
        if (!OpenAIService.isApiKeyConfigured()) {
            addChatMessage("Error: OpenAI API key not configured", true);
            statusTextView.setText("API key not configured");
            return;
        }
        
        takePictureButton.setEnabled(false);
        takePictureButton.setText("Checking with GPT...");
        
        openAIService.checkMission(photoUri, new OpenAIService.OpenAICallback() {
            @Override
            public void onSuccess(String response) {
                runOnUiThread(() -> {
                    takePictureButton.setEnabled(true);
                    takePictureButton.setText("Take Photo");
                    
                    addChatMessage("GPT: " + response, true);
                    
                    if (response.toUpperCase().contains("МИССИЯ ВЫПОЛНЕНА")) {
                        testCompleted = true;
                        statusTextView.setText("🎉 Mission completed!");
                        testStatusTextView.setText("✅ Test completed! GPT mission works correctly.");
                        testStatusTextView.setBackgroundColor(0xFF4CAF50);
                        gptDismissButton.setEnabled(true);
                    } else {
                        statusTextView.setText("❌ Mission not completed. Try again.");
                        testStatusTextView.setText("📷 Photo doesn't match requirements. Try again.");
                        testStatusTextView.setBackgroundColor(0xFFFF9800);
                    }
                });
            }
            
            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    takePictureButton.setEnabled(true);
                    takePictureButton.setText("Take Photo");
                    
                    addChatMessage("Error: " + error, true);
                    statusTextView.setText("Error analyzing photo. Try again.");
                    testStatusTextView.setText("❌ Error testing mission. Check connection.");
                    testStatusTextView.setBackgroundColor(0xFFFF5722);
                });
            }
        });
    }
    
    private void addChatMessage(String message, boolean isGpt) {
        View messageView = getLayoutInflater().inflate(R.layout.chat_message_item, chatContainer, false);
        TextView messageTextView = messageView.findViewById(R.id.messageTextView);
        TextView timestampTextView = messageView.findViewById(R.id.timestampTextView);
        
        messageTextView.setText(message);
        
        // Set colors similar to AlarmActivity
        if (message.contains("МИССИЯ ВЫПОЛНЕНА")) {
            messageTextView.setBackgroundColor(0xFF4CAF50);
            messageTextView.setTextColor(0xFFFFFFFF);
        } else if (message.contains("Error") || message.contains("❌")) {
            messageTextView.setBackgroundColor(0xFFFF5722);
            messageTextView.setTextColor(0xFFFFFFFF);
        } else if (message.contains("---") || message.contains("🎉")) {
            messageTextView.setBackgroundColor(0xFFFF9800);
            messageTextView.setTextColor(0xFFFFFFFF);
        } else if (isGpt) {
            messageTextView.setBackgroundColor(0xFF2196F3);
            messageTextView.setTextColor(0xFFFFFFFF);
        } else {
            messageTextView.setBackgroundColor(0xFF9E9E9E);
            messageTextView.setTextColor(0xFFFFFFFF);
        }
        
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
        timestampTextView.setText(sdf.format(new Date()));
        
        chatContainer.addView(messageView);
        
        // Scroll to bottom
        chatContainer.post(() -> {
            View parent = (View) chatContainer.getParent();
            if (parent instanceof android.widget.ScrollView) {
                ((android.widget.ScrollView) parent).fullScroll(View.FOCUS_DOWN);
            }
        });
    }
    
    private void resetTest() {
        testCompleted = false;

        // Reset GPT mission
        if (chatContainer != null) {
            chatContainer.removeAllViews();
            loadExistingChatHistory();
        }
        if (statusTextView != null) {
            statusTextView.setText("Take a photo to test the mission");
        }
        if (gptDismissButton != null) {
            gptDismissButton.setEnabled(false);
        }
        if (takePictureButton != null) {
            takePictureButton.setEnabled(true);
            takePictureButton.setText("Take Photo");
        }
        testStatusTextView.setText("📷 Test GPT photo verification above");
        
        testStatusTextView.setBackgroundColor(0xFF333333);
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (openAIService != null) {
            openAIService.shutdown();
        }
    }
} 