package com.example.nomercy;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.provider.MediaStore;
import android.media.MediaMetadataRetriever;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.view.MotionEvent;
import android.widget.ScrollView;
import android.widget.ProgressBar;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.content.ContextCompat;
import android.content.pm.PackageManager;
import androidx.annotation.NonNull;
import android.view.inputmethod.EditorInfo;
// Transcoder imports for video compression
import com.otaliastudios.transcoder.Transcoder;
import com.otaliastudios.transcoder.TranscoderListener;
import com.otaliastudios.transcoder.strategy.DefaultAudioStrategy;
import com.otaliastudios.transcoder.strategy.DefaultVideoStrategy;
import com.otaliastudios.transcoder.strategy.RemoveTrackStrategy;

import java.util.List;

import com.example.nomercy.data.AlarmDatabase;
import com.example.nomercy.util.AppSettings;
import com.example.nomercy.util.LanguageHelper;
import com.example.nomercy.model.Alarm;
import com.example.nomercy.service.AlarmService;
import com.example.nomercy.service.OpenAIService;
import com.example.nomercy.service.VoiceService;
import com.example.nomercy.service.GeminiDirectService;
import com.example.nomercy.service.GeminiVoiceService;
import com.example.nomercy.service.BackendApiService;
import android.app.AlertDialog;
import android.content.SharedPreferences;
// PreferenceManager import removed - using getSharedPreferences directly
import com.example.nomercy.util.MathProblemGenerator;
import android.util.Pair;
import com.example.nomercy.util.AlarmManagerHelper;
import com.example.nomercy.ui.MathProblemDialogFragment;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import android.view.Window;
import android.view.WindowManager;
import android.os.Build;
import androidx.activity.OnBackPressedCallback;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

import android.provider.Settings;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.nomercy.R;
import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.BroadcastReceiver;
import android.content.IntentFilter;
import android.os.UserManager;

public class AlarmActivity extends AppCompatActivity implements MathProblemDialogFragment.MathProblemListener {
    private static final int SNOOZE_MINUTES = 5;
    // Минимальная длительность видео в миллисекундах (20 секунд)
    // Видео должно быть записано до конца (достигнут лимит камеры)
    private static final long MIN_VIDEO_DURATION_MS = 20000;
    private static final int REQUEST_CAMERA_PERMISSION = 100;
    
    private long alarmId;
    private String alarmName;
    private String challengeText;
    private Alarm.MissionType missionType;
    private String photoDescription;
    
    // Text Mission Views
    private TextView titleTextView;
    private TextView timeTextView;
    private TextView challengeTextView;
    private EditText challengeInputEditText;
    private Button dismissButton;
    private Button snoozeButton;
    
    // GPT Mission Views
    private TextView gptTitleTextView;
    private TextView gptTimeTextView;
    private TextView photoDescriptionTextView;
    private LinearLayout chatContainer;
    private ScrollView chatScrollView;

    // Voice GPT Mission Views  
    private TextView voiceTitleTextView;
    private TextView voiceTimeTextView;
    private TextView voiceStatusTextView;
    private Button voiceStartButton;
    private Button takePictureButton;
    private TextView statusTextView;
    private Button gptDismissButton;
    private Button gptSnoozeButton;
    
    // Missing variables
    private Alarm alarm;
    
    private Handler handler;
    private Runnable checkInputRunnable;
    
    // GPT Mission fields
    private OpenAIService openAIService;
    private VoiceService voiceService;
    private ActivityResultLauncher<Intent> cameraLauncher;
    private ActivityResultLauncher<String[]> filePickerLauncher;
    private Uri photoUri;
    private Uri pendingAttachmentUri;

    private boolean isRecording = false;

    // VIDEO GEMINI mission fields
    private ActivityResultLauncher<Intent> videoCaptureLauncher;
    private GeminiDirectService geminiDirectService;
    private BackendApiService backendApiService;

    // GEMINI VOICE mission fields
    private GeminiVoiceService geminiVoiceService;
    private TextView geminiVoiceStatusTextView;
    private TextView geminiVoiceSpeakingStatusTextView;
    private LinearLayout geminiVoiceTranscriptContainer;
    private ScrollView geminiVoiceTranscriptScrollView;
    private ProgressBar geminiVoiceMissionProgressBar;
    private TextView geminiVoiceElapsedTimeTextView;
    private TextView geminiVoiceRemainingTimeTextView;
    private Button geminiVoicePushToTalkButton;
    private TextView geminiVoicePushToTalkHintTextView;
    private Handler geminiVoiceProgressHandler;
    private boolean geminiVoiceMissionActive = false;
    private boolean geminiVoiceUserSpeaking = false;
    private TextView alarmTimeTextView;
    private EditText messageInput;
    private Button sendButton;
    private Button voiceInputButton;
    private View attachmentButton;
    private Uri originalVideoUri;
    private int compressionPass = 0; // 0:not tried, 1: tried 600kbps, 2: tried 400kbps

    // Direct Boot support fields
    private boolean isDirectBootMode = false; // Устройство ещё не разблокировано
    private BroadcastReceiver userUnlockReceiver; // Слушатель разблокировки устройства

    // Поля для повторных проверок
    private static final int RECHECK_INTERVAL_MILLIS = 5 * 60 * 1000; // 5 минут
    private static final int INTERACTION_TIMEOUT_MILLIS = 1 * 60 * 1000; // 1 минута
    private static final int PENALTY_MILLIS = 5 * 60 * 1000; // 5 минут штрафа за пропуск
    private Handler recheckHandler = new Handler(Looper.getMainLooper());
    private Handler timeoutHandler = new Handler(Looper.getMainLooper());
    private long missionStartTime = 0;
    private int totalMissionDurationMillis = 0;
    private boolean isRechecking = false;
    private int missedChecks = 0; // Счетчик пропущенных проверок
    private int currentRecheckInterval = RECHECK_INTERVAL_MILLIS; // Текущий интервал с учетом штрафов
    private boolean isVideoBeingProcessed = false; // Флаг обработки видео

    // Поля для таймера отсчёта до следующей проверки
    private Handler countdownHandler = new Handler(Looper.getMainLooper());
    private long nextRecheckTime = 0; // Время следующей проверки в миллисекундах
    private Runnable countdownRunnable;
    private boolean isLeavingActivityForAction = false; // Флаг для разрешения запуска других активностей
    private boolean isSoundStopped = false; // Флаг для отслеживания состояния звука
    private boolean isRelaunching = false; // Флаг для предотвращения множественных перезапусков
    private long lastRelaunchTime = 0; // Время последнего перезапуска
    private Handler activityCheckHandler = new Handler(Looper.getMainLooper());
    private Runnable activityCheckRunnable = new Runnable() {
        @Override
        public void run() {
            // Проверяем, что активность все еще активна и миссия не завершена
            if (!isFinishing() && alarm != null && alarm.isEnabled() && !isLeavingActivityForAction) {
                ActivityManager am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
                List<ActivityManager.RunningTaskInfo> taskInfo = am.getRunningTasks(1);
                
                if (!taskInfo.isEmpty()) {
                    ComponentName topActivity = taskInfo.get(0).topActivity;
                    if (!topActivity.getClassName().equals(AlarmActivity.class.getName())) {
                        // Проверяем, не происходит ли уже перезапуск
                        long currentTime = System.currentTimeMillis();
                        if (!isRelaunching && (currentTime - lastRelaunchTime) > 1000) {
                            // Если AlarmActivity не на переднем плане - возвращаем её
                            Intent intent = new Intent(AlarmActivity.this, AlarmActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | 
                                           Intent.FLAG_ACTIVITY_REORDER_TO_FRONT |
                                           Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
                            intent.putExtra("ALARM_ID", alarmId);
                            startActivity(intent);
                            lastRelaunchTime = currentTime;
                            Log.d("AlarmActivity", "Periodic check: bringing alarm back to front");
                        }
                    }
                }
            }
            
            // Планируем следующую проверку через 3 секунды (увеличили интервал)
            // Проверяем даже если сейчас идёт действие пользователя, чтобы возобновить проверку когда действие закончится
            if (!isFinishing() && alarm != null && alarm.isEnabled()) {
                activityCheckHandler.postDelayed(this, 3000);
            }
        }
    };

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LanguageHelper.setLocale(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Keep screen on while alarm is active and show over lock screen
        // Add more aggressive flags to prevent task switching
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD |
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON |
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        
        // Disable system UI
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY |
                View.SYSTEM_UI_FLAG_FULLSCREEN |
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION |
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        }
        
        // Get alarm data from intent or saved state
        Intent intent = getIntent();
        if (savedInstanceState != null) {
            // Восстанавливаем состояние после пересоздания активности
            alarmId = savedInstanceState.getLong("ALARM_ID", -1);
            alarmName = savedInstanceState.getString("ALARM_NAME");
            challengeText = savedInstanceState.getString("CHALLENGE_TEXT");
            isVideoBeingProcessed = savedInstanceState.getBoolean("IS_VIDEO_PROCESSING", false);
            isSoundStopped = savedInstanceState.getBoolean("IS_SOUND_STOPPED", false);
            String videoUriString = savedInstanceState.getString("ORIGINAL_VIDEO_URI");
            if (videoUriString != null) {
                originalVideoUri = Uri.parse(videoUriString);
            }
        } else {
        alarmId = intent.getLongExtra("ALARM_ID", -1);
        alarmName = intent.getStringExtra("ALARM_NAME");
        challengeText = intent.getStringExtra("CHALLENGE_TEXT");
        }
        
        if (alarmId == -1) {
            Toast.makeText(this, "Invalid alarm", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Проверяем, это boot protection сценарий (устройство могло быть перезагружено)
        boolean isFromBootProtection = intent.getBooleanExtra("FROM_BOOT_PROTECTION", false);

        // ВАЖНО: Проверяем Direct Boot режим СРАЗУ, до попытки загрузки из БД
        boolean isDeviceUnlocked = isUserUnlocked();
        Log.d("AlarmActivity", "Device unlocked: " + isDeviceUnlocked + ", FROM_BOOT_PROTECTION: " + isFromBootProtection);

        // Get alarm details to determine mission type
        // При boot protection ИЛИ когда устройство не разблокировано - сначала пробуем из Device Encrypted storage
        if (isFromBootProtection || !isDeviceUnlocked) {
            Log.d("AlarmActivity", "=== BOOT PROTECTION / DIRECT BOOT MODE ===");
            AppSettings appSettings = AppSettings.getInstance(this);
            alarm = appSettings.getActiveAlarmFromShutdown();
            if (alarm != null) {
                Log.d("AlarmActivity", "Loaded alarm from Device Encrypted storage: ID=" + alarm.getId());
            } else {
                Log.w("AlarmActivity", "Failed to load alarm from Device Encrypted storage");
            }
        }

        // Если alarm не загружен из Device Encrypted storage - пробуем из БД
        // Но ТОЛЬКО если устройство разблокировано!
        if (alarm == null && isDeviceUnlocked) {
            try {
                alarm = AlarmDatabase.getInstance(this).getAlarmById(alarmId);
                if (alarm != null) {
                    Log.d("AlarmActivity", "Loaded alarm from database: ID=" + alarm.getId());
                }
            } catch (Exception e) {
                Log.e("AlarmActivity", "Failed to load alarm from database: " + e.getMessage());
            }
        } else if (alarm == null && !isDeviceUnlocked) {
            Log.w("AlarmActivity", "Device not unlocked - cannot access database. Alarm will be loaded after unlock.");
        }

        if (alarm != null) {
            missionType = alarm.getMissionType();
            photoDescription = alarm.getPhotoDescription();

            Log.d("AlarmActivity", "=== ALARM MISSION TYPE DEBUG ===");
            Log.d("AlarmActivity", "Loaded alarm ID: " + alarmId);
            Log.d("AlarmActivity", "Mission type: " + missionType);
            Log.d("AlarmActivity", "Mission type enum: " + (missionType != null ? missionType.name() : "null"));
        } else {
            missionType = Alarm.MissionType.GPT;
            photoDescription = "";
            Log.d("AlarmActivity", "Alarm not found! Using default GPT");
        }

        // Check if we're in Direct Boot mode (device not unlocked yet)
        isDirectBootMode = !isUserUnlocked();
        Log.d("AlarmActivity", "Direct Boot mode: " + isDirectBootMode);

        // Register receiver for user unlock notification (to update UI when device is unlocked)
        if (isDirectBootMode) {
            Log.d("AlarmActivity", "Registering user unlock receiver...");
            userUnlockReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    Log.d("AlarmActivity", "User unlock broadcast received!");
                    runOnUiThread(() -> onUserUnlocked());
                }
            };
            IntentFilter filter = new IntentFilter("com.example.nomercy.USER_UNLOCKED");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(userUnlockReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(userUnlockReceiver, filter);
            }
        }

        // Set appropriate layout based on mission type
        if (missionType == Alarm.MissionType.GPT) {
            setContentView(R.layout.activity_alarm_gpt);
            setupGptMission();
        } else if (missionType == Alarm.MissionType.AI_TASK) {
            // For AI_TASK mission, use the GPT layout for chat interface
            setContentView(R.layout.activity_alarm_gpt);
            setupAiTaskMission();
        } else if (missionType == Alarm.MissionType.VIDEO_GEMINI_DIRECT) {
            // Новая миссия с оригинальным Google AI Studio API
            setContentView(R.layout.activity_alarm_gemini_direct);
            setupVideoGeminiDirectMission();

            if (alarm.getRecheckDurationMinutes() > 0) {
                missionStartTime = System.currentTimeMillis();
                totalMissionDurationMillis = alarm.getRecheckDurationMinutes() * 60 * 1000;
                Log.d("AlarmActivity", "Recheck mission started. Total duration: " + alarm.getRecheckDurationMinutes() + " minutes.");
            }
        } else if (missionType == Alarm.MissionType.GEMINI_VOICE) {
            // Голосовая миссия с Gemini Live API
            setContentView(R.layout.activity_alarm_gemini_voice);
            setupGeminiVoiceMission();
        } else {
            // Default text mission
            setContentView(R.layout.activity_alarm);
            setupTextMission();
        }
        
        // Prevent back button from closing the activity
        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!isVideoBeingProcessed && alarm != null && alarm.isEnabled()) {
                    Log.d("AlarmActivity", "Back button pressed - BLOCKING");
                // Do nothing - prevent alarm from being dismissed by back button
                } else if (isVideoBeingProcessed) {
                    Log.d("AlarmActivity", "Video processing - temporarily allowing back");
                    setEnabled(false); // Disable this callback
                    AlarmActivity.super.onBackPressed(); // Call the default back action
                    setEnabled(true); // Re-enable this callback
                } else {
                    // Alarm dismissed, allow back
                    setEnabled(false);
                    AlarmActivity.super.onBackPressed();
                }
            }
        });

        // Check if the overlay permission is granted
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            // Request permission
            Intent overlayIntent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
            startActivityForResult(overlayIntent, 1);
        }
    }
    

    
    private void setupTextMission() {
        // Initialize views
        titleTextView = findViewById(R.id.alarmTitleTextView);
        timeTextView = findViewById(R.id.alarmTimeTextView);
        challengeTextView = findViewById(R.id.challengeTextView);
        challengeInputEditText = findViewById(R.id.challengeInputEditText);
        dismissButton = findViewById(R.id.dismissButton);
        snoozeButton = findViewById(R.id.snoozeButton);
        
        // Set alarm details
        Alarm alarm = AlarmDatabase.getInstance(this).getAlarmById(alarmId);
        if (alarm != null) {
            titleTextView.setText(alarm.getName());
            timeTextView.setText(alarm.getTimeString());
            
            // If challenge text is empty, show a default message
            if (challengeText == null || challengeText.isEmpty()) {
                challengeText = "DISMISS";
            }
            
            challengeTextView.setText(getString(R.string.enter_challenge_text) + ": \"" + challengeText + "\"");
        } else {
            titleTextView.setText(R.string.alarm_ringing);
            
            if (challengeText == null || challengeText.isEmpty()) {
                challengeText = "DISMISS";
            }
            
            challengeTextView.setText(getString(R.string.enter_challenge_text) + ": \"" + challengeText + "\"");
        }
        
        // Handle dismiss button
        dismissButton.setOnClickListener(v -> {
            checkChallengeText();
        });
        
        // Handle snooze button with math problems check
        setupSnoozeButtonWithMath(snoozeButton);
        
        // Add text changed listener for auto-checking
        handler = new Handler(Looper.getMainLooper());
        checkInputRunnable = this::checkChallengeText;
        
        challengeInputEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                // Remove any pending runnable
                handler.removeCallbacks(checkInputRunnable);
                
                // If the text exactly matches, check immediately
                if (s.toString().equals(challengeText)) {
                    checkChallengeText();
                }
            }
        });
        
        // Handle enter key on keyboard
        challengeInputEditText.setOnKeyListener((v, keyCode, event) -> {
            if (keyCode == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN) {
                checkChallengeText();
                return true;
            }
            return false;
        });
        
        // Request focus to the input field
        challengeInputEditText.requestFocus();
    }
    
    private void setupGptMission() {
        // Initialize views
        gptTitleTextView = findViewById(R.id.alarmTitleTextView);
        gptTimeTextView = findViewById(R.id.alarmTimeTextView);
        photoDescriptionTextView = findViewById(R.id.photoDescriptionTextView);
        chatContainer = findViewById(R.id.chatContainer);
        takePictureButton = findViewById(R.id.takePictureButton);
        statusTextView = findViewById(R.id.statusTextView);
        gptDismissButton = findViewById(R.id.dismissButton);
        gptSnoozeButton = findViewById(R.id.snoozeButton);
        
        // Set alarm details
        Alarm alarm = AlarmDatabase.getInstance(this).getAlarmById(alarmId);
        if (alarm != null) {
            gptTitleTextView.setText(alarm.getName());
            gptTimeTextView.setText(alarm.getTimeString());
            photoDescriptionTextView.setText("Mission: " + alarm.getPhotoDescription());
            
            // Initialize OpenAI service with existing chat history
            openAIService = new OpenAIService(this);
            
            // КРИТИЧНО: Загрузка истории чата из будильника
            String chatHistory = alarm.getChatHistory();
            Log.d("AlarmActivity", "Loading chat history from alarm, length: " + 
                  (chatHistory != null ? chatHistory.length() : 0));
            
            if (chatHistory != null && !chatHistory.isEmpty()) {
                openAIService.loadChatHistory(chatHistory);
                loadExistingChatHistory();
                Log.d("AlarmActivity", "Chat history loaded successfully for alarm ID: " + alarmId);
            } else {
                // Если истории нет, инициализируем новый чат (не должно происходить для настроенных будильников)
                openAIService.initializeNewChat();
                Log.w("AlarmActivity", "No chat history found for GPT alarm ID: " + alarmId + ", initialized new chat");
                addChatMessage("⚠️ Warning: No previous chat history found", true);
            }
        } else {
            gptTitleTextView.setText(R.string.alarm_ringing);
            photoDescriptionTextView.setText("Mission: " + photoDescription);
            openAIService = new OpenAIService(this);
            Log.e("AlarmActivity", "Alarm not found in database!");
        }
        
        // Setup camera launcher
        cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                // Сбрасываем флаг после возврата из камеры
                isLeavingActivityForAction = false;
                notifyServiceUserLeavingForCamera(false);
                Log.d("AlarmActivity", "Camera result received: resultCode=" + result.getResultCode() + ", photoUri=" + photoUri);

                if (result.getResultCode() == Activity.RESULT_OK) {
                    // Photo taken successfully
                    Log.d("AlarmActivity", "Camera photo saved successfully, starting analysis");
                    addChatMessage("📷 Photo sent for verification", false);
                    statusTextView.setText("Analyzing photo...");
                    analyzePhoto();
                } else {
                    Log.w("AlarmActivity", "Camera cancelled or failed, resultCode=" + result.getResultCode());
                    addChatMessage("📷 Photo capture cancelled", true);
                }
            }
        );

        // Setup file picker (documents/images)
        filePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(),
            uri -> {
                // Сбрасываем флаг после возврата из file picker
                isLeavingActivityForAction = false;
                notifyServiceUserLeavingForCamera(false);
                Log.d("AlarmActivity", "File picker result received, uri=" + uri);

                if (uri != null) {
                    try {
                        getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (Exception ignore) {}
                    pendingAttachmentUri = uri;
                    addChatMessage("📎 File attached: " + uri.getLastPathSegment(), false);
                    // Автоотправка файла в GPT
                    sendAttachmentToGPT();
                }
            }
        );
        
        // Handle take picture button
        takePictureButton.setOnClickListener(v -> takePicture());
        
        // Attach button in message input
        Button attachButton = findViewById(R.id.attachButton);
        if (attachButton != null) {
            attachButton.setOnClickListener(v -> openFilePicker());
        }

        // Camera-to-chat button (quick send photo into chat)
        Button cameraChatButton = findViewById(R.id.cameraChatButton);
        if (cameraChatButton != null) {
            cameraChatButton.setOnClickListener(v -> takePicture());
        }
        
        // Handle snooze button with math problems check
        setupSnoozeButtonWithMath(gptSnoozeButton);
        
        // Handle dismiss button (initially disabled)
        gptDismissButton.setOnClickListener(v -> dismissAlarm());
        
        // Set initial status
        statusTextView.setText("Take a photo to complete the mission");
    }

    private void setupVideoGeminiDirectMission() {
        // Используем новый layout для Gemini Direct миссии
        titleTextView = findViewById(R.id.alarmTitleTextView);
        alarmTimeTextView = findViewById(R.id.alarmTimeTextView);
        statusTextView = findViewById(R.id.statusTextView);
        snoozeButton = findViewById(R.id.snoozeButton);
        dismissButton = findViewById(R.id.dismissButton);

        chatContainer = findViewById(R.id.chatContainer);
        chatScrollView = findViewById(R.id.chatScrollView);
        messageInput = findViewById(R.id.messageEditText);
        sendButton = findViewById(R.id.sendButton);
        voiceInputButton = findViewById(R.id.voiceInputButton);
        attachmentButton = findViewById(R.id.attachButton);

        TextView recordButtonHint = findViewById(R.id.recordButtonHint);

        // Initialize UI с текущим временем
        if (alarmTimeTextView != null) {
            alarmTimeTextView.setText(SimpleDateFormat.getTimeInstance(SimpleDateFormat.SHORT).format(new Date()));
        }
        
        if (snoozeButton != null) {
            snoozeButton.setEnabled(true);
            setupSnoozeButtonWithMath(snoozeButton);
        }
        if (dismissButton != null) {
            dismissButton.setEnabled(false);
        }
        
        // Initialize services
        geminiDirectService = new GeminiDirectService(this);
        backendApiService = new BackendApiService(this);
        voiceService = new VoiceService(this);
        
        // Setup handlers
        setupChatHandlers();
        setupVideoDirectLauncher();
        
        // Override attachment button for video capture
        if (attachmentButton != null) {
            attachmentButton.setOnClickListener(v -> {
                Log.d("AlarmActivity", "Attachment button clicked. Cancelling interaction timeout.");
                cancelInteractionTimeout(); // Пользователь начал действовать

                // Проверяем разрешение камеры перед запуском
                if (checkCameraPermission()) {
                    launchVideoCapture();
                }
                // Если разрешения нет - оно будет запрошено и камера запустится в onRequestPermissionsResult
            });
        }
        
        // Проверяем наличие сохраненной истории чата
        String savedChatHistory = (alarm != null) ? alarm.getChatHistory() : null;
        boolean hasHistory = (savedChatHistory != null && !savedChatHistory.isEmpty());
        
        if (!hasHistory) {
            // Показываем только информацию о повторных проверках, если они есть
            // Основные инструкции отображаются в карточке миссии
            if (totalMissionDurationMillis > 0) {
                int totalMinutes = totalMissionDurationMillis / 1000 / 60;
                int intervalMinutes = currentRecheckInterval / 1000 / 60;
                addChatMessage("ℹ️ Миссия с повторными проверками: " + totalMinutes + " минут. Интервал: " + intervalMinutes + " минут.", true);
            }
        } else if (savedChatHistory.startsWith("VIDEO_PROCESSING:")) {
            // Восстанавливаем состояние: видео на проверке
            String videoUriString = savedChatHistory.substring("VIDEO_PROCESSING:".length());
            Log.d("AlarmActivity", "Restoring video processing state, URI: " + videoUriString);
            
            addChatMessage("🔄 Восстановление сеанса...", true);
            addChatMessage("🎥 Продолжаем проверку отправленного видео...", true);
            
            // Продолжаем проверку видео (уже обработанного)
            try {
                Uri restoredVideoUri = Uri.parse(videoUriString);
                originalVideoUri = restoredVideoUri;
                isVideoBeingProcessed = true;
                sendVideoToGeminiDirectInternal(restoredVideoUri);
            } catch (Exception e) {
                Log.e("AlarmActivity", "Failed to restore video processing", e);
                addChatMessage("❌ Ошибка восстановления проверки. Запишите видео заново.", true);
                isVideoBeingProcessed = false;
            }
        } else {
            // Какая-то другая история - показываем что она есть
            Log.d("AlarmActivity", "Restoring Gemini Direct chat history, length: " + savedChatHistory.length());
            addChatMessage("🔄 Сеанс восстановлен", true);
        }
        
        // Для первой проверки не запускаем таймаут - пользователь должен сам начать
        isRechecking = false;
        
        Log.d("AlarmActivity", "VIDEO_GEMINI_DIRECT mission setup complete");
    }

    /**
     * Настройка голосовой миссии Gemini Voice
     */
    private void setupGeminiVoiceMission() {
        Log.d("AlarmActivity", "Setting up GEMINI_VOICE mission");

        // Инициализация UI элементов
        TextView timeTextView = findViewById(R.id.timeTextView);
        geminiVoiceStatusTextView = findViewById(R.id.statusTextView);
        geminiVoiceSpeakingStatusTextView = findViewById(R.id.speakingStatusTextView);
        geminiVoiceTranscriptContainer = findViewById(R.id.transcriptContainer);
        geminiVoiceTranscriptScrollView = findViewById(R.id.transcriptScrollView);
        geminiVoiceMissionProgressBar = findViewById(R.id.missionProgressBar);
        geminiVoiceElapsedTimeTextView = findViewById(R.id.elapsedTimeTextView);
        geminiVoiceRemainingTimeTextView = findViewById(R.id.remainingTimeTextView);
        geminiVoicePushToTalkButton = findViewById(R.id.pushToTalkButton);
        geminiVoicePushToTalkHintTextView = findViewById(R.id.pushToTalkHintTextView);
        Button snoozeBtn = findViewById(R.id.snoozeButton);

        // Устанавливаем время
        if (timeTextView != null && alarm != null) {
            timeTextView.setText(alarm.getTimeString());
        }

        // Настраиваем snooze кнопку
        if (snoozeBtn != null) {
            setupSnoozeButtonWithMath(snoozeBtn);
        }

        // Настраиваем push-to-talk кнопку (зажал-говоришь, отпустил-отправилось)
        if (geminiVoicePushToTalkButton != null) {
            geminiVoicePushToTalkButton.setOnTouchListener((v, event) -> {
                switch (event.getAction()) {
                    case android.view.MotionEvent.ACTION_DOWN:
                        // Начали зажимать - начинаем запись
                        startUserSpeaking();
                        return true;
                    case android.view.MotionEvent.ACTION_UP:
                    case android.view.MotionEvent.ACTION_CANCEL:
                        // Отпустили - останавливаем запись
                        stopUserSpeaking();
                        return true;
                }
                return false;
            });
        }

        // Инициализация сервиса
        geminiVoiceService = new GeminiVoiceService(this);
        geminiVoiceProgressHandler = new Handler(Looper.getMainLooper());

        // Создаем конфигурацию сессии
        GeminiVoiceService.VoiceSessionConfig config = new GeminiVoiceService.VoiceSessionConfig(
                alarm.getGeminiVoiceMode(),
                alarm.getGeminiVoiceDurationMinutes(),
                alarm.getGeminiVoiceSystemPrompt(),
                alarm.getGeminiVoiceTaskConfig(),
                "ru"
        );

        // Обновляем статус
        updateGeminiVoiceStatus("Подключение к Gemini...");

        // Запускаем сессию
        geminiVoiceService.startSession(config, new GeminiVoiceService.GeminiVoiceCallback() {
            @Override
            public void onSessionStarted() {
                runOnUiThread(() -> {
                    geminiVoiceMissionActive = true;
                    updateGeminiVoiceStatus("Gemini подключен");
                    addGeminiVoiceTranscript("Сессия начата", true);
                    startGeminiVoiceProgressUpdater();
                });
            }

            @Override
            public void onGeminiSpeaking(String text) {
                runOnUiThread(() -> {
                    if (geminiVoiceSpeakingStatusTextView != null) {
                        geminiVoiceSpeakingStatusTextView.setText("Gemini говорит...");
                    }
                    addGeminiVoiceTranscript("Gemini: " + text, true);
                });
            }

            @Override
            public void onGeminiAudioReceived(byte[] audioData) {
                // Аудио воспроизводится автоматически в сервисе
            }

            @Override
            public void onUserSpeechRecognized(String text) {
                runOnUiThread(() -> {
                    addGeminiVoiceTranscript("Вы: " + text, false);
                });
            }

            @Override
            public void onMissionComplete() {
                runOnUiThread(() -> {
                    geminiVoiceMissionActive = false;
                    updateGeminiVoiceStatus("Миссия выполнена!");
                    addGeminiVoiceTranscript("Миссия успешно завершена!", true);

                    // Останавливаем будильник
                    stopAlarmServiceAndFinish();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    updateGeminiVoiceStatus("Ошибка: " + error);
                    addGeminiVoiceTranscript("Ошибка: " + error, true);
                });
            }

            @Override
            public void onSilenceTimeout() {
                // Больше не используется - теперь используем push-to-talk
            }

            @Override
            public void onSessionEnded(String reason) {
                runOnUiThread(() -> {
                    geminiVoiceMissionActive = false;
                    updateGeminiVoiceStatus("Сессия завершена: " + reason);
                });
            }
        });

        Log.d("AlarmActivity", "GEMINI_VOICE mission setup complete");
    }

    private void updateGeminiVoiceStatus(String status) {
        if (geminiVoiceStatusTextView != null) {
            geminiVoiceStatusTextView.setText(status);
        }
    }

    private void addGeminiVoiceTranscript(String text, boolean isGemini) {
        if (geminiVoiceTranscriptContainer == null) return;

        TextView textView = new TextView(this);
        textView.setText(text);
        textView.setPadding(8, 4, 8, 4);
        textView.setTextSize(14);
        textView.setTextColor(isGemini ? 0xFF00BCD4 : 0xFFFFFFFF);

        geminiVoiceTranscriptContainer.addView(textView);

        // Прокручиваем вниз
        if (geminiVoiceTranscriptScrollView != null) {
            geminiVoiceTranscriptScrollView.post(() ->
                    geminiVoiceTranscriptScrollView.fullScroll(View.FOCUS_DOWN));
        }
    }

    private void startGeminiVoiceProgressUpdater() {
        if (geminiVoiceProgressHandler == null) return;

        geminiVoiceProgressHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!geminiVoiceMissionActive || geminiVoiceService == null) return;

                int remainingSeconds = geminiVoiceService.getRemainingTimeSeconds();
                int totalSeconds = alarm.getGeminiVoiceDurationMinutes() * 60;
                int elapsedSeconds = totalSeconds - remainingSeconds;

                // Обновляем прогресс бар
                if (geminiVoiceMissionProgressBar != null) {
                    int progress = (int) ((elapsedSeconds * 100.0) / totalSeconds);
                    geminiVoiceMissionProgressBar.setProgress(progress);
                }

                // Обновляем время
                if (geminiVoiceElapsedTimeTextView != null) {
                    geminiVoiceElapsedTimeTextView.setText(formatTime(elapsedSeconds));
                }
                if (geminiVoiceRemainingTimeTextView != null) {
                    geminiVoiceRemainingTimeTextView.setText(formatTime(remainingSeconds));
                }

                // Повторяем каждую секунду
                geminiVoiceProgressHandler.postDelayed(this, 1000);
            }
        }, 1000);
    }

    private String formatTime(int totalSeconds) {
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    /**
     * Начать запись речи пользователя (кнопка зажата)
     */
    private void startUserSpeaking() {
        if (!geminiVoiceMissionActive || geminiVoiceUserSpeaking) {
            return;
        }

        geminiVoiceUserSpeaking = true;
        Log.d("AlarmActivity", "User started speaking");

        // Визуальная обратная связь
        if (geminiVoiceSpeakingStatusTextView != null) {
            geminiVoiceSpeakingStatusTextView.setText("Слушаю вас...");
        }
        if (geminiVoicePushToTalkButton != null) {
            geminiVoicePushToTalkButton.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFFFF5722) // Красный цвет
            );
        }
        if (geminiVoicePushToTalkHintTextView != null) {
            geminiVoicePushToTalkHintTextView.setText("Говорите...");
        }

        // Начинаем запись аудио
        if (geminiVoiceService != null) {
            geminiVoiceService.startRecording();
            geminiVoiceService.resetSilenceTimer();
        }
    }

    /**
     * Остановить запись речи пользователя (кнопка отпущена)
     */
    private void stopUserSpeaking() {
        if (!geminiVoiceUserSpeaking) {
            return;
        }

        geminiVoiceUserSpeaking = false;
        Log.d("AlarmActivity", "User stopped speaking");

        // Останавливаем запись аудио
        if (geminiVoiceService != null) {
            geminiVoiceService.stopRecording();
        }

        // Визуальная обратная связь
        if (geminiVoiceSpeakingStatusTextView != null) {
            geminiVoiceSpeakingStatusTextView.setText("Gemini думает...");
        }
        if (geminiVoicePushToTalkButton != null) {
            geminiVoicePushToTalkButton.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFF00BCD4) // Голубой цвет
            );
        }
        if (geminiVoicePushToTalkHintTextView != null) {
            geminiVoicePushToTalkHintTextView.setText("Зажмите для ответа");
        }
    }

    private void startAlarmSound() {
        Intent intent = new Intent(this, AlarmService.class);
        intent.setAction(AlarmService.ACTION_START_SOUND);
        startService(intent);
    }

    private void stopAlarmSoundOnly() {
        Intent intent = new Intent(this, AlarmService.class);
        intent.setAction(AlarmService.ACTION_STOP_SOUND);
        startService(intent);
    }

    private void stopAlarmServiceAndFinish() {
        // Останавливаем сервис
        Intent intent = new Intent(this, AlarmService.class);
        stopService(intent);

        // Закрываем активность
        finish();
    }

    private void setupVideoDirectLauncher() {
        // Используем тот же videoCaptureLauncher, но отправляем на другой API
        videoCaptureLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    // Сбрасываем флаг и уведомляем сервис после возврата из камеры
                    isLeavingActivityForAction = false;
                    notifyServiceUserLeavingForCamera(false);

                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        Uri videoUri = result.getData().getData();
                        if (videoUri != null) {
                            // Проверяем длительность видео - должно достигнуть лимита записи
                            long durationMs = getVideoDuration(videoUri);
                            Log.d("AlarmActivity", "Video duration: " + durationMs + " ms");

                            if (durationMs > 0 && durationMs < MIN_VIDEO_DURATION_MS) {
                                // Видео слишком короткое - пользователь остановил раньше лимита
                                int durationSeconds = (int) (durationMs / 1000);
                                int minSeconds = (int) (MIN_VIDEO_DURATION_MS / 1000);
                                addChatMessage("⚠️ Видео слишком короткое (" + durationSeconds + " сек).", true);
                                addChatMessage("❗ Записывайте видео до конца, пока запись не остановится автоматически (минимум " + minSeconds + " сек).", true);
                                if (statusTextView != null) {
                                    statusTextView.setText("Запишите видео до конца");
                                    statusTextView.setVisibility(View.VISIBLE);
                                }
                                return; // Не обрабатываем короткое видео
                            }

                            addChatMessage("[Видео прикреплено]", false);
                            if (statusTextView != null) {
                                statusTextView.setText("Обработка видео (удаление аудио)...");
                            }
                            addChatMessage("🔇 Удаление аудио из видео для экономии трафика...", true);
                            // Удаляем аудио и отправляем видео
                            removeAudioAndSendVideo(videoUri);
                        } else {
                            addChatMessage("Ошибка: не удалось получить видео", true);
                        }
                    } else {
                        // Пользователь отменил запись или вышел из камеры
                        addChatMessage("⚠️ Запись видео отменена. Запишите видео до конца.", true);
                        if (statusTextView != null) {
                            statusTextView.setText("Нажмите для записи видео");
                            statusTextView.setVisibility(View.VISIBLE);
                        }
                    }
                }
        );
    }

    /**
     * Удаляет аудио трек из видео для экономии размера и токенов, затем отправляет на проверку
     */
    private void removeAudioAndSendVideo(Uri videoUri) {
        isVideoBeingProcessed = true;
        cancelInteractionTimeout();

        try {
            // Создаём временный файл для видео без аудио
            File outputFile = new File(getCacheDir(), "video_no_audio_" + System.currentTimeMillis() + ".mp4");

            Transcoder.into(outputFile.getAbsolutePath())
                    .addDataSource(this, videoUri)
                    .setAudioTrackStrategy(new RemoveTrackStrategy()) // Удаляем аудио трек
                    .setVideoTrackStrategy(DefaultVideoStrategy.atMost(720).build()) // Ограничиваем разрешение 720p
                    .setListener(new TranscoderListener() {
                        @Override
                        public void onTranscodeProgress(double progress) {
                            runOnUiThread(() -> {
                                if (statusTextView != null) {
                                    int percent = (int) (progress * 100);
                                    statusTextView.setText("Обработка видео: " + percent + "%");
                                    statusTextView.setVisibility(View.VISIBLE);
                                }
                            });
                        }

                        @Override
                        public void onTranscodeCompleted(int successCode) {
                            runOnUiThread(() -> {
                                Log.d("AlarmActivity", "Audio removed from video. Size: " + outputFile.length() / 1024 + " KB");
                                if (statusTextView != null) {
                                    statusTextView.setText("Отправляю видео на проверку...");
                                    statusTextView.setVisibility(View.VISIBLE);
                                }
                                addChatMessage("⏳ Gemini анализирует видео... Пожалуйста подождите.", true);

                                // Отправляем обработанное видео
                                Uri processedVideoUri = Uri.fromFile(outputFile);
                                originalVideoUri = processedVideoUri;
                                sendVideoToGeminiDirectInternal(processedVideoUri);
                            });
                        }

                        @Override
                        public void onTranscodeCanceled() {
                            runOnUiThread(() -> {
                                isVideoBeingProcessed = false;
                                addChatMessage("❌ Обработка видео отменена", true);
                                if (isRechecking) {
                                    startInteractionTimeout();
                                }
                            });
                        }

                        @Override
                        public void onTranscodeFailed(@NonNull Throwable exception) {
                            runOnUiThread(() -> {
                                Log.e("AlarmActivity", "Failed to remove audio from video", exception);
                                addChatMessage("⚠️ Не удалось удалить аудио. Отправляю оригинал...", true);
                                if (statusTextView != null) {
                                    statusTextView.setText("Отправляю видео на проверку...");
                                    statusTextView.setVisibility(View.VISIBLE);
                                }
                                addChatMessage("⏳ Gemini анализирует видео... Пожалуйста подождите.", true);
                                // Отправляем оригинальное видео если обработка не удалась
                                originalVideoUri = videoUri;
                                sendVideoToGeminiDirectInternal(videoUri);
                            });
                        }
                    })
                    .transcode();

        } catch (Exception e) {
            Log.e("AlarmActivity", "Error setting up video transcoder", e);
            addChatMessage("⚠️ Ошибка обработки. Отправляю оригинал...", true);
            if (statusTextView != null) {
                statusTextView.setText("Отправляю видео на проверку...");
            }
            addChatMessage("⏳ Gemini анализирует видео... Пожалуйста подождите.", true);
            originalVideoUri = videoUri;
            sendVideoToGeminiDirectInternal(videoUri);
        }
    }

    /**
     * Получает длительность видео в миллисекундах.
     * @param videoUri URI видео файла
     * @return длительность в миллисекундах, или -1 если не удалось определить
     */
    private long getVideoDuration(Uri videoUri) {
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(this, videoUri);
            String durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            if (durationStr != null) {
                return Long.parseLong(durationStr);
            }
        } catch (Exception e) {
            Log.e("AlarmActivity", "Error getting video duration", e);
        } finally {
            try {
                retriever.release();
            } catch (Exception e) {
                Log.e("AlarmActivity", "Error releasing MediaMetadataRetriever", e);
            }
        }
        return -1;
    }

    /**
     * Внутренний метод для отправки видео на проверку.
     * Вызывается после удаления аудио из видео.
     */
    private void sendVideoToGeminiDirectInternal(Uri videoUri) {
        // Флаг уже установлен в removeAudioAndSendVideo()
        // isVideoBeingProcessed = true;
        cancelInteractionTimeout(); // Отменяем таймаут пока видео обрабатывается

        // Сохраняем состояние "видео на проверке" в базу данных
        if (alarm != null) {
            alarm.setChatHistory("VIDEO_PROCESSING:" + videoUri.toString());
            AlarmDatabase.getInstance(this).saveAlarm(alarm);
            Log.d("AlarmActivity", "Video processing state saved to DB");
        }

        // Use Backend API Service for server-side Gemini processing
        backendApiService.verifyVideoOnServer(videoUri, new BackendApiService.VerificationCallback() {
            @Override
            public void onResult(boolean verified, String rawResponse) {
                runOnUiThread(() -> {
                    isVideoBeingProcessed = false; // Видео обработано

                    // Очищаем состояние обработки из базы данных
                    if (alarm != null) {
                        alarm.setChatHistory("");
                        AlarmDatabase.getInstance(AlarmActivity.this).saveAlarm(alarm);
                        Log.d("AlarmActivity", "Video processing state cleared from DB");
                    }

                    if (verified) {
                        handleSuccessfulVerification();
                    } else {
                        // Не должен сюда попасть, т.к. onError вызывается при NO
                        addChatMessage("❌ Проверка не пройдена. Попробуйте ещё раз.", true);
                        if (statusTextView != null) {
                            statusTextView.setText("Попробуйте ещё раз");
                        }
                        // Перезапускаем таймаут после неудачной проверки
                        if (isRechecking) {
                            startInteractionTimeout();
                        }
                    }
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    isVideoBeingProcessed = false; // Видео обработано

                    // Очищаем состояние обработки из базы данных
                    if (alarm != null) {
                        alarm.setChatHistory("");
                        AlarmDatabase.getInstance(AlarmActivity.this).saveAlarm(alarm);
                        Log.d("AlarmActivity", "Video processing state cleared from DB after error");
                    }

                    Log.e("AlarmActivity", "Backend API error/rejection: " + error);
                    
                    // Показываем ошибку и заново запускаем таймер ожидания, если это повторная проверка
                    if (isRechecking) {
                        startInteractionTimeout();
                    }
                    
                    // Если это ответ от Gemini с причиной отказа
                    if (error.startsWith("Gemini: NO")) {
                        addChatMessage("❌ " + error, true);
                        if (statusTextView != null) {
                            statusTextView.setText("Попробуйте ещё раз");
                        }
                    } else if (error.toLowerCase().contains("too large") || error.toLowerCase().contains("20mb")) {
                        addChatMessage("❌ Ошибка: " + error, true);
                        addChatMessage("💡 Подсказка: Видео превышает лимит 20MB. Система автоматически записывает с максимальным качеством.", true);
                        if (statusTextView != null) {
                            statusTextView.setText("Ошибка. Видео слишком большое");
                        }
                    } else if (error.toLowerCase().contains("max_tokens")) {
                        addChatMessage("❌ " + error, true);
                        addChatMessage("💡 Подсказка: Модель не смогла обработать видео. Попробуйте еще раз.", true);
                        if (statusTextView != null) {
                            statusTextView.setText("Ошибка обработки. Попробуйте снова");
                        }
                    } else {
                        addChatMessage("❌ Ошибка: " + error, true);
                        if (statusTextView != null) {
                            statusTextView.setText("Ошибка. Попробуйте ещё раз");
                        }
                    }
                });
            }

            @Override
            public void onProgress(String status) {
                runOnUiThread(() -> {
                    if (statusTextView != null) {
                        statusTextView.setText(status);
                    }
                    Log.d("AlarmActivity", "Upload progress: " + status);
                });
            }
        });
    }
    
    private void setupChatHandlers() {
        // Настройка обработчиков для чата
        if (messageInput != null && sendButton != null) {
            sendButton.setOnClickListener(v -> {
                String message = messageInput.getText().toString().trim();
                if (!message.isEmpty()) {
                    addChatMessage(message, false);
                    messageInput.setText("");
                    // Для VIDEO_GEMINI_DIRECT миссии текстовые сообщения не обрабатываются
                    if (missionType == Alarm.MissionType.VIDEO_GEMINI_DIRECT) {
                        addChatMessage("Пожалуйста, используйте кнопку записи видео", true);
                    }
                }
            });

            messageInput.setOnEditorActionListener((v, actionId, event) -> {
                if (actionId == EditorInfo.IME_ACTION_SEND) {
                    sendButton.performClick();
                    return true;
                }
                return false;
            });
        }

        // Скрываем кнопку голосового ввода для VIDEO_GEMINI_DIRECT
        if (voiceInputButton != null && missionType == Alarm.MissionType.VIDEO_GEMINI_DIRECT) {
            voiceInputButton.setVisibility(View.GONE);
        }
    }


    private void setupAiTaskMission() {
        // Initialize views (same as GPT mission but for AI task)
        gptTitleTextView = findViewById(R.id.alarmTitleTextView);
        gptTimeTextView = findViewById(R.id.alarmTimeTextView);
        photoDescriptionTextView = findViewById(R.id.photoDescriptionTextView);
        chatContainer = findViewById(R.id.chatContainer);
        takePictureButton = findViewById(R.id.takePictureButton);
        statusTextView = findViewById(R.id.statusTextView);
        gptDismissButton = findViewById(R.id.dismissButton);
        gptSnoozeButton = findViewById(R.id.snoozeButton);
        
        // Hide photo button for AI task mission
        takePictureButton.setVisibility(View.GONE);
        
        // Show message input layout for AI task mission
        LinearLayout messageInputLayout = findViewById(R.id.messageInputLayout);
        EditText messageEditText = findViewById(R.id.messageEditText);
        Button sendButton = findViewById(R.id.sendButton);
        Button voiceInputButton = findViewById(R.id.voiceInputButton);
        
        messageInputLayout.setVisibility(View.VISIBLE);
        
        // Set alarm details
        Alarm alarm = AlarmDatabase.getInstance(this).getAlarmById(alarmId);
        if (alarm != null) {
            gptTitleTextView.setText(alarm.getName());
            gptTimeTextView.setText(alarm.getTimeString());
            photoDescriptionTextView.setText("AI Задание: " + alarm.getAiTaskDescription());
            
            // Initialize OpenAI service with AI task execution prompt
            openAIService = new OpenAIService(this);
            
            // Load AI task execution prompt instead of setup history
            String executionPrompt = alarm.getAiTaskExecutionPrompt();
            if (executionPrompt != null && !executionPrompt.isEmpty()) {
                Log.d("AlarmActivity", "Loading AI task execution prompt, length: " + executionPrompt.length());
                openAIService.initializeNewChat();
                // The execution prompt will be used when sending messages
            } else {
                Log.w("AlarmActivity", "No AI task execution prompt found!");
                openAIService.initializeNewChat();
            }
        } else {
            gptTitleTextView.setText("AI Task Mission");
            gptTimeTextView.setText("");
            photoDescriptionTextView.setText("AI Task");
            openAIService = new OpenAIService(this);
            Log.e("AlarmActivity", "Alarm not found in database!");
        }
        
        // Handle send button for text messages
        sendButton.setOnClickListener(v -> {
            String messageText = messageEditText.getText().toString().trim();
            if (!messageText.isEmpty()) {
                addChatMessage("You: " + messageText, false);
                sendAiTaskMessageToGPT(messageText);
                messageEditText.setText("");
            }
        });
        
        // Handle voice input button (same as other missions)
        voiceInputButton.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    startRecording();
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    stopRecording();
                    return true;
            }
            return false;
        });
        
        // Handle enter key in message input
        messageEditText.setOnKeyListener((v, keyCode, event) -> {
            if (keyCode == android.view.KeyEvent.KEYCODE_ENTER && event.getAction() == android.view.KeyEvent.ACTION_DOWN) {
                sendButton.performClick();
                return true;
            }
            return false;
        });
        
        // Handle snooze button with math problems check
        setupSnoozeButtonWithMath(gptSnoozeButton);
        
        // Handle dismiss button (initially disabled)
        gptDismissButton.setOnClickListener(v -> dismissAlarm());
        
        // Set initial status
        statusTextView.setText("Выполните задание и предоставьте отчёт для завершения миссии");
        
        // Start AI task mission
        addChatMessage("🤖 AI Задание активно", true);
        addChatMessage("Задача: " + (alarm != null ? alarm.getAiTaskDescription() : "Не указана"), true);
        addChatMessage("Тип отчёта: " + (alarm != null ? alarm.getAiTaskVerificationType() : "Не указан"), true);
        
        // Автоматически отправляем код активации проверки
        Handler handler = new Handler(Looper.getMainLooper());
        handler.postDelayed(() -> {
            Log.d("AlarmActivity", "Sending activation code 1123 to start mission check");
            sendAiTaskMessageToGPT("1123");
        }, 1000);
    }
    
    private void sendAiTaskMessageToGPT(String message) {
        Alarm alarm = AlarmDatabase.getInstance(this).getAlarmById(alarmId);
        if (alarm == null) {
            Log.e("AlarmActivity", "Cannot send AI task message: alarm not found");
            return;
        }
        
        // Загружаем историю чата из настройки - там уже есть основной промпт
        String setupHistory = alarm.getAiTaskSetupHistory();
        if (setupHistory != null && !setupHistory.isEmpty()) {
            openAIService.loadChatHistory(setupHistory);
            Log.d("AlarmActivity", "Loaded AI task setup history, length: " + setupHistory.length());
        }
        
        Log.d("AlarmActivity", "Sending AI task message to GPT: " + message);
        
        openAIService.sendMessage(message, new OpenAIService.OpenAICallback() {
                @Override
                public void onSuccess(String response) {
                    Log.d("AlarmActivity", "Received AI task GPT response: " + response);
                    runOnUiThread(() -> {
                        addChatMessage("GPT: " + response, true);
                        
                        // Check if mission is completed
                        if (response.toUpperCase().contains("МИССИЯ ВЫПОЛНЕНА") || 
                            response.toLowerCase().contains("миссия выполнена")) {
                            Log.d("AlarmActivity", "AI task mission completed!");
                            gptDismissButton.setEnabled(true);
                            statusTextView.setText("✅ Задание выполнено! Можете отключить будильник.");
                            
                            // Show success message
                            Handler handler = new Handler(Looper.getMainLooper());
                            handler.postDelayed(() -> {
                                addChatMessage("🎉 ЗАДАНИЕ ВЫПОЛНЕНО!", true);
                                addChatMessage("Будильник можно отключить", true);
                            }, 1000);
                        }
                    });
                }

                @Override
                public void onError(String error) {
                    Log.e("AlarmActivity", "AI task GPT error: " + error);
                    runOnUiThread(() -> {
                        addChatMessage("❌ Ошибка GPT: " + error, true);
                    });
                }
            });
    }
    
    private void loadExistingChatHistory() {
        List<OpenAIService.ChatMessage> history = openAIService.getChatHistory();
        
        // Отображаем только последние сообщения (пропускаем системное сообщение)
        for (int i = 1; i < history.size(); i++) {
            OpenAIService.ChatMessage message = history.get(i);
            
            if ("user".equals(message.role)) {
                if (message.imageBase64 != null) {
                    addChatMessage("📷 Setup Photo: " + message.content, false);
                } else {
                    addChatMessage(message.content, false);
                }
            } else if ("assistant".equals(message.role)) {
                boolean isError = message.content.toLowerCase().contains("error");
                addChatMessage(message.content, true);
            }
        }
        
        // Добавляем разделитель и текущую миссию
        addChatMessage("--- MISSION ACTIVE ---", true);
        addChatMessage("Take a photo to verify mission completion", true);
    }
    

    
    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        if (!isLeavingActivityForAction) {
            Log.d("AlarmActivity", "User tried to leave - BLOCKING");
            // Ничего не делаем - singleInstance + excludeFromRecents должны блокировать
        } else {
            Log.d("AlarmActivity", "User leaving for an action (e.g., camera). Allowing.");
        }
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        if (!isLeavingActivityForAction && !isFinishing() && alarm != null && alarm.isEnabled()) {
            // Проверяем, не происходит ли уже перезапуск
            long currentTime = System.currentTimeMillis();
            if (isRelaunching || (currentTime - lastRelaunchTime) < 500) {
                Log.d("AlarmActivity", "Already relaunching, skipping...");
                return;
            }
            
            isRelaunching = true;
            lastRelaunchTime = currentTime;
            
            // Задержка в 300мс чтобы дать системе стабилизироваться
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                if (!isFinishing() && !isLeavingActivityForAction && alarm != null && alarm.isEnabled()) {
                    // Сначала обновляем уведомление сервиса с full-screen intent
                    Intent updateIntent = new Intent(this, AlarmService.class);
                    updateIntent.setAction(AlarmService.ACTION_UPDATE_NOTIFICATION);
                    updateIntent.putExtra("ALARM_ID", alarmId);
                    updateIntent.putExtra("ALARM_NAME", alarmName);
                    startService(updateIntent);
                    
                    // Затем возвращаем активность
                        Intent intent = new Intent(this, AlarmActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | 
                                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT |
                                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS |
                                    Intent.FLAG_ACTIVITY_SINGLE_TOP);
                        intent.putExtra("ALARM_ID", alarmId);
                        intent.putExtra("ALARM_NAME", alarmName);
                    intent.putExtra("IS_SOUND_STOPPED", isSoundStopped);
                    intent.putExtra("MISSION_TYPE", alarm.getMissionType().name());
                        startActivity(intent);
                    Log.d("AlarmActivity", "Activity paused - bringing back to front with delay");
                }
                isRelaunching = false;
            }, 300);
        }
    }
    
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        // Log.d("AlarmActivity", "onNewIntent called - activity relaunched");
        
        // Обновляем данные будильника из нового интента
        long newAlarmId = intent.getLongExtra("ALARM_ID", -1);
        if (newAlarmId != -1 && newAlarmId != alarmId) {
            // Если это другой будильник, обновляем данные
            alarmId = newAlarmId;
            alarmName = intent.getStringExtra("ALARM_NAME");
            challengeText = intent.getStringExtra("CHALLENGE_TEXT");
            
            // Перезагружаем будильник из базы
            alarm = AlarmDatabase.getInstance(this).getAlarmById(alarmId);
            if (alarm != null) {
                missionType = alarm.getMissionType();
            }
        }
        
        // Восстанавливаем состояние звука
        boolean intentSoundStopped = intent.getBooleanExtra("IS_SOUND_STOPPED", false);
        if (intentSoundStopped && !isSoundStopped) {
            isSoundStopped = true;
            Log.d("AlarmActivity", "Restoring sound stopped state from intent");
        }
        
        setIntent(intent);
    }
    
    @Override
    protected void onStop() {
        super.onStop();
                // Сохраняем текущее состояние чата в базу данных перед остановкой
        if (!isFinishing() && alarm != null && openAIService != null) {
            String chatHistory = openAIService.serializeChatHistory();
                                                                                                                                                                    if (chatHistory != null && !chatHistory.isEmpty()) {
                // Обновляем историю чата в базе данных
                AlarmDatabase db = AlarmDatabase.getInstance(this);
                alarm.setChatHistory(chatHistory);
                db.saveAlarm(alarm);
                Log.d("AlarmActivity", "Chat history saved to DB on stop, length: " + chatHistory.length());
            }
        }
    }
    
    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        
        // Сохраняем состояние активности
        outState.putLong("ALARM_ID", alarmId);
        outState.putString("ALARM_NAME", alarmName);
        outState.putString("CHALLENGE_TEXT", challengeText);
        outState.putBoolean("IS_SOUND_STOPPED", isSoundStopped);
        
        // Сохраняем состояние миссии
        if (isVideoBeingProcessed) {
            outState.putBoolean("IS_VIDEO_PROCESSING", isVideoBeingProcessed);
            if (originalVideoUri != null) {
                outState.putString("ORIGINAL_VIDEO_URI", originalVideoUri.toString());
            }
        }
        
        // Сохраняем историю чата если есть
        if (openAIService != null) {
            String chatHistory = openAIService.serializeChatHistory();
            if (chatHistory != null && !chatHistory.isEmpty()) {
                outState.putString("CHAT_HISTORY", chatHistory);
            }
        }
        
        Log.d("AlarmActivity", "State saved: alarmId=" + alarmId + ", videoProcessing=" + isVideoBeingProcessed);
    }
    
    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        
        // Восстанавливаем состояние миссии
        String savedChatHistory = savedInstanceState.getString("CHAT_HISTORY");
        if (savedChatHistory != null && openAIService != null) {
            openAIService.loadChatHistory(savedChatHistory);
            loadExistingChatHistory();
            Log.d("AlarmActivity", "Chat history restored from saved state");
        }
        
        // Если видео обрабатывалось, показываем соответствующее состояние
        if (isVideoBeingProcessed && originalVideoUri != null) {
            addChatMessage("🎥 Видео отправлено на проверку. Ожидайте результат...", true);
        }
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (handler != null) {
            handler.removeCallbacks(checkInputRunnable);
        }
        if (openAIService != null) {
            openAIService.shutdown();
        }
        if (voiceService != null) {
            voiceService.shutdown();
        }

        // Unregister user unlock receiver
        if (userUnlockReceiver != null) {
            try {
                unregisterReceiver(userUnlockReceiver);
                userUnlockReceiver = null;
                Log.d("AlarmActivity", "User unlock receiver unregistered");
            } catch (Exception e) {
                Log.w("AlarmActivity", "Error unregistering user unlock receiver: " + e.getMessage());
            }
        }

        // НЕ останавливаем AlarmService! Он должен продолжать работать
        // пока миссия не будет выполнена
        Log.d("AlarmActivity", "onDestroy called but AlarmService continues running");
        // Очищаем хендлеры, чтобы избежать утечек памяти и фоновой работы
        recheckHandler.removeCallbacksAndMessages(null);
        cancelInteractionTimeout();
        stopCountdownTimer();
        activityCheckHandler.removeCallbacks(activityCheckRunnable);
    }
    
    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        
        if (!hasFocus && !isLeavingActivityForAction && alarm != null && alarm.isEnabled()) {
            // Проверяем, не слишком ли часто пытаемся вернуть фокус
            long currentTime = System.currentTimeMillis();
            if (isRelaunching || (currentTime - lastRelaunchTime) < 1000) {
                Log.d("AlarmActivity", "Focus lost but already handling, skipping...");
                return;
            }
            
            Log.d("AlarmActivity", "Lost focus - restoring UI");
            
            // Восстанавливаем полноэкранный режим
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY |
                    View.SYSTEM_UI_FLAG_FULLSCREEN |
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION |
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        }
    }
    
    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        // Перехватываем все тач события когда будильник активен
        if (!isLeavingActivityForAction && alarm != null && alarm.isEnabled()) {
            // Проверяем, не пытается ли пользователь смахнуть от краёв экрана
            float x = ev.getX();
            float y = ev.getY();
            int width = getWindow().getDecorView().getWidth();
            int height = getWindow().getDecorView().getHeight();
            
            // Детектируем жесты от краёв (типичные жесты для показа системного UI)
            boolean isEdgeSwipe = (x < 50 || x > width - 50 || y < 50 || y > height - 50);
            
            if (isEdgeSwipe && ev.getAction() == MotionEvent.ACTION_DOWN) {
                Log.d("AlarmActivity", "Edge swipe detected - blocking!");
                
                // Немедленно скрываем системный UI
                getWindow().getDecorView().setSystemUiVisibility(
                        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY |
                        View.SYSTEM_UI_FLAG_FULLSCREEN |
                        View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
                        View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION |
                        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
                
                // Возвращаем фокус активности
                getWindow().getDecorView().requestFocus();
            }
        }
        
        return super.dispatchTouchEvent(ev);
    }
    
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        // Блокируем системные кнопки когда будильник активен
        if (!isLeavingActivityForAction && alarm != null && alarm.isEnabled()) {
            switch (keyCode) {
                case KeyEvent.KEYCODE_HOME:
                case KeyEvent.KEYCODE_APP_SWITCH:
                case KeyEvent.KEYCODE_MENU:
                case KeyEvent.KEYCODE_SEARCH:
                case KeyEvent.KEYCODE_SETTINGS:
                    Log.d("AlarmActivity", "System key blocked: " + keyCode);
                    return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }
    
    @Override
    public void onAttachedToWindow() {
        super.onAttachedToWindow();
        
        // Отключаем системные кнопки при подключении к окну
        if (alarm != null && alarm.isEnabled()) {
            this.getWindow().addFlags(WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);
        }
    }
    
    private void checkChallengeText() {
        String userInput = challengeInputEditText.getText().toString().trim();
        
        if (userInput.equals(challengeText)) {
            // Correct text entered, dismiss the alarm
            dismissAlarm();
        } else {
            // Wrong text, show error
            Toast.makeText(this, R.string.incorrect_text, Toast.LENGTH_SHORT).show();
            
            // Shake animation or visual feedback could be added here
            challengeInputEditText.setText("");
        }
    }
    
    private void dismissAlarm() {
        // Останавливаем периодическую проверку
        activityCheckHandler.removeCallbacks(activityCheckRunnable);
        
        // КРИТИЧНО: Логируем КТО вызывает dismissAlarm для отладки
        Log.d("AlarmActivity", "=== DISMISSING ALARM ===");
        Log.d("AlarmActivity", "Called dismissAlarm() from:");
        StackTraceElement[] stackTrace = Thread.currentThread().getStackTrace();
        for (int i = 0; i < Math.min(10, stackTrace.length); i++) {
            Log.d("AlarmActivity", "  " + i + ": " + stackTrace[i].toString());
        }
        
        // КРИТИЧНО: Отключить будильник в базе данных чтобы предотвратить повторное срабатывание
        Alarm alarm = AlarmDatabase.getInstance(this).getAlarmById(alarmId);
        if (alarm != null) {
            alarm.setEnabled(false);
            AlarmDatabase.getInstance(this).saveAlarm(alarm);
            
            // Отменить все запланированные будильники с этим ID
            AlarmManagerHelper.cancelAlarm(this, alarm);
            Log.d("AlarmActivity", "Alarm disabled and cancelled: " + alarmId);
        }
        
        // Уведомляем сервис что будильник отключен нормально (для защиты от перезагрузки)
        Intent dismissIntent = new Intent(this, AlarmService.class);
        dismissIntent.setAction(AlarmService.ACTION_ALARM_DISMISSED);
        startService(dismissIntent);

        // Stop the alarm service
        Intent serviceIntent = new Intent(this, AlarmService.class);
        stopService(serviceIntent);

        // Finish the activity
        finish();
    }
    
    private void snoozeAlarm() {
        // Get the alarm from database
        Alarm alarm = AlarmDatabase.getInstance(this).getAlarmById(alarmId);
        
        if (alarm != null) {
            // Create a new temporary alarm for snooze
            Alarm snoozeAlarm = new Alarm();
            snoozeAlarm.setId(System.currentTimeMillis()); // New ID
            snoozeAlarm.setName(alarm.getName() + " (Snoozed)");
            
            // Get current time + snooze minutes
            java.util.Calendar calendar = java.util.Calendar.getInstance();
            calendar.add(java.util.Calendar.MINUTE, SNOOZE_MINUTES);
            snoozeAlarm.setHour(calendar.get(java.util.Calendar.HOUR_OF_DAY));
            snoozeAlarm.setMinute(calendar.get(java.util.Calendar.MINUTE));
            
            // No repeat
            snoozeAlarm.setDaysOfWeek(new boolean[7]);
            snoozeAlarm.setEnabled(true);
            snoozeAlarm.setChallengeText(alarm.getChallengeText());
            
            // Save and schedule
            AlarmDatabase.getInstance(this).saveAlarm(snoozeAlarm);
            AlarmManagerHelper.scheduleAlarm(this, snoozeAlarm);
            
            Toast.makeText(this, "Alarm snoozed for " + SNOOZE_MINUTES + " minutes", Toast.LENGTH_SHORT).show();
        }
        
        // Stop the current alarm service
        Intent serviceIntent = new Intent(this, AlarmService.class);
        stopService(serviceIntent);
        
        // Finish the activity
        finish();
    }
    
    // GPT Mission Methods
    private void takePicture() {
        try {
            // Устанавливаем флаг перед запуском камеры чтобы AlarmActivity не блокировала
            isLeavingActivityForAction = true;
            Log.d("AlarmActivity", "Taking picture - setting isLeavingActivityForAction=true");

            // Уведомляем AlarmService что пользователь использует камеру
            notifyServiceUserLeavingForCamera(true);

            // Create a temporary file for the photo
            File photoFile = File.createTempFile("alarm_photo", ".jpg", getCacheDir());
            photoUri = FileProvider.getUriForFile(this,
                getPackageName() + ".fileprovider", photoFile);

            Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri);
            // Важно: явно выдаем права на запись/чтение для камеры
            takePictureIntent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            cameraLauncher.launch(takePictureIntent);

        } catch (IOException e) {
            // Сбрасываем флаг в случае ошибки
            isLeavingActivityForAction = false;
            notifyServiceUserLeavingForCamera(false);
            Toast.makeText(this, "Error creating photo file", Toast.LENGTH_SHORT).show();
            addChatMessage("Error: Could not create photo file", true);
        }
    }

    private void openFilePicker() {
        try {
            // Устанавливаем флаг перед открытием file picker
            isLeavingActivityForAction = true;
            notifyServiceUserLeavingForCamera(true);
            Log.d("AlarmActivity", "Opening file picker - setting isLeavingActivityForAction=true");

            String[] mimeTypes = new String[] { "image/*", "text/*", "application/pdf", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/zip", "application/json" };
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, false);
            filePickerLauncher.launch(new String[] {"*/*"});
        } catch (Exception e) {
            // Сбрасываем флаг в случае ошибки
            isLeavingActivityForAction = false;
            notifyServiceUserLeavingForCamera(false);
            Log.e("AlarmActivity", "Failed to open file picker", e);
            Toast.makeText(this, "Cannot open file picker", Toast.LENGTH_SHORT).show();
        }
    }

    private void sendAttachmentToGPT() {
        if (pendingAttachmentUri == null) return;
        if (openAIService == null) {
            addChatMessage("Error: OpenAI service not initialized", true);
            return;
        }
        if (!OpenAIService.isApiKeyConfigured()) {
            addChatMessage("Error: OpenAI API key not configured", true);
            if (statusTextView != null) statusTextView.setText("API key not configured");
            return;
        }

        Uri uri = pendingAttachmentUri;
        pendingAttachmentUri = null;
        statusTextView.setText("Uploading attachment...");

        // Решаем по mime: изображения через sendImage, остальные через sendFile
        try {
            String mime = getContentResolver().getType(uri);
            if (mime != null && mime.startsWith("image/")) {
                openAIService.sendImage(uri, "Проверка изображения", new OpenAIService.OpenAICallback() {
                    @Override public void onSuccess(String response) {
                        runOnUiThread(() -> { addChatMessage("GPT: " + response, true); statusTextView.setText("");
                            if (response.toUpperCase().contains("МИССИЯ ВЫПОЛНЕНА") || response.toUpperCase().contains("MISSION COMPLETED")) {
                                gptDismissButton.setEnabled(true);
                            }
                        });
                    }
                    @Override public void onError(String error) {
                        runOnUiThread(() -> { addChatMessage("❌ Ошибка: " + error, true); statusTextView.setText(""); });
                    }
                });
            } else {
                openAIService.sendFile(uri, new OpenAIService.OpenAICallback() {
                    @Override public void onSuccess(String response) {
                        runOnUiThread(() -> { addChatMessage("GPT: " + response, true); statusTextView.setText("");
                            if (response.toUpperCase().contains("МИССИЯ ВЫПОЛНЕНА") || response.toUpperCase().contains("MISSION COMPLETED")) {
                                gptDismissButton.setEnabled(true);
                            }
                        });
                    }
                    @Override public void onError(String error) {
                        runOnUiThread(() -> { addChatMessage("❌ Ошибка: " + error, true); statusTextView.setText(""); });
                    }
                });
            }
        } catch (Exception e) {
            Log.e("AlarmActivity", "Attachment send failed", e);
            addChatMessage("❌ Ошибка отправки вложения: " + e.getMessage(), true);
        }
    }



    private void analyzePhoto() {
        if (openAIService == null) {
            addChatMessage("Error: OpenAI service not initialized", true);
            return;
        }

        if (!OpenAIService.isApiKeyConfigured()) {
            addChatMessage("Error: OpenAI API key not configured", true);
            if (statusTextView != null) {
            statusTextView.setText("API key not configured");
            }
            return;
        }

        // Безопасное обращение к кнопкам - проверяем что они инициализированы
        if (voiceStartButton != null) {
        voiceStartButton.setEnabled(false);
        voiceStartButton.setText("Checking with GPT...");
        }
        
        if (takePictureButton != null) {
            takePictureButton.setEnabled(false);
        }

        if (statusTextView != null) {
            statusTextView.setText("GPT analyzing photo...");
        }

        openAIService.checkMission(photoUri, new OpenAIService.OpenAICallback() {
            @Override
            public void onSuccess(String response) {
                runOnUiThread(() -> {
                    // Безопасное восстановление состояния кнопок
                    if (voiceStartButton != null) {
                    voiceStartButton.setEnabled(true);
                    voiceStartButton.setText("Start Voice Mission");
                    }
                    
                    if (takePictureButton != null) {
                        takePictureButton.setEnabled(true);
                    }
                    
                    addChatMessage("GPT: " + response, true);
                    
                    // Проверка завершения миссии
                    if (response.toUpperCase().contains("МИССИЯ ВЫПОЛНЕНА")) {
                        Log.d("AlarmActivity", "✅ GPT Photo Mission completed!");
                        
                        if (statusTextView != null) {
                            statusTextView.setText("🎉 Миссия выполнена! Нажмите кнопку для отключения будильника.");
                        }
                        
                        if (gptDismissButton != null) {
                        gptDismissButton.setEnabled(true);
                        }
                        
                        if (takePictureButton != null) {
                        takePictureButton.setEnabled(false);
                        }
                        
                    } else {
                        Log.d("AlarmActivity", "❌ GPT Photo Mission not completed - try again");
                        
                        if (statusTextView != null) {
                            statusTextView.setText("❌ Попробуйте еще раз - GPT не подтвердил выполнение миссии");
                        }
                    }
                });
            }
            
            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    // Безопасное восстановление состояния кнопок
                    if (voiceStartButton != null) {
                    voiceStartButton.setEnabled(true);
                    voiceStartButton.setText("Start Voice Mission");
                    }
                    
                    if (takePictureButton != null) {
                        takePictureButton.setEnabled(true);
                    }
                    
                    addChatMessage("Error: " + error, true);
                    
                    if (statusTextView != null) {
                        statusTextView.setText("Ошибка анализа фото. Попробуйте еще раз.");
                    }
                });
            }
        });
    }
    
    private void addChatMessage(String message, boolean isGpt) {
        View messageView = getLayoutInflater().inflate(R.layout.chat_message_item, chatContainer, false);
        TextView messageTextView = messageView.findViewById(R.id.messageTextView);
        TextView timestampTextView = messageView.findViewById(R.id.timestampTextView);
        
        messageTextView.setText(message);
        
        // Set different colors and styles for different message types
        if (message.contains("МИССИЯ ВЫПОЛНЕНА")) {
            messageTextView.setBackgroundColor(0xFF4CAF50); // Green for success
            messageTextView.setTextColor(0xFFFFFFFF);
        } else if (message.contains("Error") || message.contains("❌")) {
            messageTextView.setBackgroundColor(0xFFFF5722); // Red for errors
            messageTextView.setTextColor(0xFFFFFFFF);
        } else if (message.contains("---") || message.contains("🎉")) {
            messageTextView.setBackgroundColor(0xFFFF9800); // Orange for system messages
            messageTextView.setTextColor(0xFFFFFFFF);
        } else if (isGpt) {
            messageTextView.setBackgroundColor(0xFF2196F3); // Blue for GPT
            messageTextView.setTextColor(0xFFFFFFFF);
        } else {
            messageTextView.setBackgroundColor(0xFF9E9E9E); // Gray for user
            messageTextView.setTextColor(0xFFFFFFFF);
        }
        
        // Add timestamp
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
        timestampTextView.setText(sdf.format(new Date()));
        
        chatContainer.addView(messageView);

        // Показываем chatScrollView при добавлении первого сообщения (для Gemini Direct layout)
        if (chatScrollView != null && chatScrollView.getVisibility() == View.GONE) {
            chatScrollView.setVisibility(View.VISIBLE);
        }

        // Scroll to bottom
        chatContainer.post(() -> {
            View parent = (View) chatContainer.getParent();
            if (parent instanceof android.widget.ScrollView) {
                ((android.widget.ScrollView) parent).fullScroll(View.FOCUS_DOWN);
            }
        });
    }



    
    // Missing methods
    private String getFormattedTime() {
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
        return sdf.format(new Date());
    }
    
    private void stopAlarmSound() {
        try {
            Intent serviceIntent = new Intent(this, AlarmService.class);
            stopService(serviceIntent);
            Log.d("AlarmActivity", "Alarm sound stopped");
        } catch (Exception e) {
            Log.e("AlarmActivity", "Error stopping alarm sound", e);
        }
    }
    
    private void sendMessageToGPT(String userMessage) {
        statusTextView.setText("GPT is thinking...");
        
        openAIService.sendMessage(userMessage, new OpenAIService.OpenAICallback() {
            @Override
            public void onSuccess(String response) {
                runOnUiThread(() -> {
                    addChatMessage("GPT: " + response, true);
                    statusTextView.setText("Type your response or use voice input");
                    
                    // Активируем кнопку dismiss при подтверждении "МИССИЯ ВЫПОЛНЕНА"
                    if (response.toUpperCase().contains("МИССИЯ ВЫПОЛНЕНА") || 
                        response.toUpperCase().contains("MISSION COMPLETED")) {
                        Log.d("AlarmActivity", "✅ Mission completed! Enabling dismiss button");
                        statusTextView.setText("🎉 Миссия выполнена! Нажмите кнопку для отключения будильника.");
                        gptDismissButton.setEnabled(true);
                    }
                });
            }
            
            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    addChatMessage("Error: " + error, true);
                    statusTextView.setText("Error communicating with GPT. Try again.");
                });
            }
        });
    }

    private boolean checkPermissions() {
        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, 1);
            return false;
        }
        return true;
    }

    /**
     * Проверяет разрешение камеры и запрашивает если нужно.
     * @return true если разрешение есть, false если нужно запросить
     */
    private boolean checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.CAMERA}, REQUEST_CAMERA_PERMISSION);
            return false;
        }
        return true;
    }

    /**
     * Запускает камеру для записи видео.
     */
    private void launchVideoCapture() {
        isLeavingActivityForAction = true; // Устанавливаем флаг перед запуском камеры

        // Уведомляем AlarmService что пользователь использует камеру
        notifyServiceUserLeavingForCamera(true);

        Intent intent = new Intent(MediaStore.ACTION_VIDEO_CAPTURE);
        intent.putExtra(MediaStore.EXTRA_DURATION_LIMIT, 30); // 30 секунд максимум
        intent.putExtra(MediaStore.EXTRA_VIDEO_QUALITY, 0); // Low quality для уменьшения размера
        intent.putExtra(MediaStore.EXTRA_SIZE_LIMIT, 10L * 1024L * 1024L); // 10MB limit
        intent.putExtra("android.intent.extras.CAMERA_FACING", 1);
        intent.putExtra("android.intent.extra.USE_FRONT_CAMERA", true);
        try {
            videoCaptureLauncher.launch(intent);
        } catch (Exception e) {
            isLeavingActivityForAction = false;
            notifyServiceUserLeavingForCamera(false);
            addChatMessage("Ошибка запуска камеры: " + e.getMessage(), true);
        }
    }
                    
    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == 1) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Log.d("AlarmActivity", "Microphone permission granted");
                Toast.makeText(this, "Microphone permission granted", Toast.LENGTH_SHORT).show();
            } else {
                Log.w("AlarmActivity", "Microphone permission denied");
                Toast.makeText(this, "Microphone permission required for voice input", Toast.LENGTH_LONG).show();
            }
        } else if (requestCode == REQUEST_CAMERA_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Log.d("AlarmActivity", "Camera permission granted");
                // Автоматически запускаем камеру после получения разрешения
                launchVideoCapture();
            } else {
                Log.w("AlarmActivity", "Camera permission denied");
                addChatMessage("❌ Разрешение камеры отклонено. Предоставьте разрешение для записи видео.", true);
            }
        }
    }

    private void sendUserMessageToGPT(String message) {
        if (openAIService == null) {
            addChatMessage("Error: OpenAI service not initialized", true);
            return;
        }

        if (!OpenAIService.isApiKeyConfigured()) {
            addChatMessage("Error: OpenAI API key not configured", true);
            statusTextView.setText("API key not configured");
            return;
        }

        statusTextView.setText("GPT is thinking...");
        openAIService.sendMessage(message, new OpenAIService.OpenAICallback() {
            @Override
            public void onSuccess(String response) {
                runOnUiThread(() -> {
                    // КРИТИЧНО: Логируем ответ GPT для отладки
                    Log.d("AlarmActivity", "=== GPT RESPONSE RECEIVED ===");
                    Log.d("AlarmActivity", "Response length: " + response.length());
                    Log.d("AlarmActivity", "Response content: " + response);
                    Log.d("AlarmActivity", "Contains 'МИССИЯ ВЫПОЛНЕНА': " + response.toUpperCase().contains("МИССИЯ ВЫПОЛНЕНА"));
                    Log.d("AlarmActivity", "Contains 'MISSION COMPLETED': " + response.toUpperCase().contains("MISSION COMPLETED"));
                    
                    addChatMessage("GPT: " + response, true);
                    statusTextView.setText("Type your response or use voice input");
                    
                    // ИСПРАВЛЕНО: Умная проверка завершения миссии
                    // Проверяем что "МИССИЯ ВЫПОЛНЕНА" в контексте завершения, а не в инструкциях
                    boolean isMissionCompleted = response.toUpperCase().contains("МИССИЯ ВЫПОЛНЕНА") || 
                                                response.toUpperCase().contains("MISSION COMPLETED");
                    
                    // Дополнительная проверка: убеждаемся что это НЕ первый ответ с инструкциями
                    int totalMessages = chatContainer.getChildCount();
                    boolean isFirstResponse = totalMessages <= 2; // system + первый GPT ответ
                    
                    Log.d("AlarmActivity", "Mission completion check:");
                    Log.d("AlarmActivity", "- Contains completion phrase: " + isMissionCompleted);
                    Log.d("AlarmActivity", "- Is first response: " + isFirstResponse); 
                    Log.d("AlarmActivity", "- Total messages: " + totalMessages);
                    
                    // Включаем кнопку dismiss только если это НЕ первый ответ и содержит фразу завершения
                    if (isMissionCompleted && !isFirstResponse) {
                        Log.d("AlarmActivity", "✅ Mission genuinely completed!");
                        statusTextView.setText("🎉 Миссия выполнена! Нажмите кнопку для отключения будильника.");
                        gptDismissButton.setEnabled(true);
                    } else if (isMissionCompleted && isFirstResponse) {
                        Log.d("AlarmActivity", "⚠️ Ignoring completion phrase in first response (likely instructions)");
                    }
                });
            }
            
            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    addChatMessage("Error: " + error, true);
                    statusTextView.setText("Error communicating with GPT. Try again.");
                });
            }
        });
    }
    
    private void startRecording() {
        if (!checkPermissions()) {
            return;
        }
        
        if (isRecording) {
            return;
        }
        
        isRecording = true;
        
        // Инициализируем VoiceService если еще не инициализирован
        if (voiceService == null) {
            voiceService = new VoiceService(this);
        }
        
        // Визуальная обратная связь
        statusTextView.setText("🎤 Recording... Release to send");
        statusTextView.setTextColor(getResources().getColor(android.R.color.holo_red_light));
        
        // Начинаем запись с callback
        voiceService.startListening(new VoiceService.VoiceCallback() {
                        @Override
                        public void onSpeechRecognized(String text) {
                            runOnUiThread(() -> {
                    Log.d("AlarmActivity", "Speech recognized: " + text);
                    statusTextView.setText("Speech recognized: " + text);
                    statusTextView.setTextColor(getResources().getColor(android.R.color.white));
                    
                    // Отправляем распознанный текст в GPT
                    if (!text.trim().isEmpty()) {
                        addChatMessage("You: " + text, false);
                        sendUserMessageToGPT(text);
                    }
                    
                    isRecording = false;
                            });
                        }
                        
                        @Override
            public void onVoiceGenerated(byte[] audioData) {
                // Не используется в этом контексте
                        }
                        
                        @Override
                        public void onError(String error) {
                            runOnUiThread(() -> {
                    Log.e("AlarmActivity", "Speech recognition error: " + error);
                    statusTextView.setText("Voice recognition failed. Try again.");
                    statusTextView.setTextColor(getResources().getColor(android.R.color.holo_red_light));
                    Toast.makeText(AlarmActivity.this, "Voice recognition failed: " + error, Toast.LENGTH_SHORT).show();
                    
                    isRecording = false;
                });
            }
            
            @Override
            public void onMissionComplete() {
                // Не используется в этом контексте
            }
            
            @Override
            public void onStreamingResponseComplete() {
                // Окончание streaming ответа
                runOnUiThread(() -> {
                    statusTextView.setText("Response complete");
                });
            }
        });
        
        Log.d("AlarmActivity", "Voice recording started");
    }
    
    private void stopRecording() {
        if (!isRecording) {
            return;
        }
        
        // Визуальная обратная связь
        statusTextView.setText("Processing speech...");
        statusTextView.setTextColor(getResources().getColor(android.R.color.holo_orange_light));
        
        // Останавливаем запись - распознавание произойдет автоматически
        voiceService.stopListening();
        
        Log.d("AlarmActivity", "Voice recording stopped");
    }

    private void handleSuccessfulVerification() {
        Log.d("AlarmActivity", "Verification successful. Stopping sound.");
        isSoundStopped = true; // Сохраняем состояние
        stopAlarmSoundAndVibration();

        // ВАЖНО: Очищаем boot protection state чтобы BOOT_COMPLETED не запустил звук снова
        // Это предотвращает ситуацию когда верификация прошла, но BOOT_COMPLETED приходит позже
        // и запускает звук повторно
        AppSettings.getInstance(this).clearActiveAlarmState();
        Log.d("AlarmActivity", "Cleared boot protection state after successful verification");

        addChatMessage("✅ Проверка пройдена! Звук отключен.", true);
        
        // Сбрасываем счетчик пропущенных проверок после успешной проверки
        if (missedChecks > 0) {
            Log.d("AlarmActivity", "Resetting missed checks counter from " + missedChecks + " to 0");
            missedChecks = 0;
            currentRecheckInterval = RECHECK_INTERVAL_MILLIS;
        }

        if (totalMissionDurationMillis > 0) { // Если это миссия с повторными проверками
            long elapsedTime = System.currentTimeMillis() - missionStartTime;
            if (elapsedTime < totalMissionDurationMillis) {
                long remainingTime = totalMissionDurationMillis - elapsedTime;
                int nextCheckMinutes = currentRecheckInterval / 1000 / 60;
                Log.d("AlarmActivity", "Mission continues. Remaining time: " + remainingTime / 1000 + "s. Scheduling next check in " + nextCheckMinutes + " minutes.");
                addChatMessage("Следующая проверка через " + nextCheckMinutes + " минут. Не спите!", true);
                scheduleNextRecheck();
            } else {
                Log.d("AlarmActivity", "Total mission duration has elapsed. Dismissing alarm.");
                addChatMessage("🎉 Миссия полностью выполнена! Поздравляем с пробуждением!", true);
                new Handler(Looper.getMainLooper()).postDelayed(this::dismissAlarm, 2000);
            }
        } else { // Обычная миссия без повторов
            Log.d("AlarmActivity", "Standard mission successful. Dismissing alarm.");
            addChatMessage("✅ Миссия выполнена! Вы проснулись. Будильник будет выключен.", true);
            if (statusTextView != null) {
                statusTextView.setText("Миссия выполнена успешно!");
                statusTextView.setVisibility(View.VISIBLE);
            }
            if (dismissButton != null) {
                dismissButton.setEnabled(true);
            }
            new Handler(Looper.getMainLooper()).postDelayed(this::dismissAlarm, 2000);
        }
    }
    
    private void scheduleNextRecheck() {
        isRechecking = true;
        nextRecheckTime = System.currentTimeMillis() + currentRecheckInterval;

        // Запускаем таймер отсчёта
        startCountdownTimer();

        recheckHandler.postDelayed(() -> {
            // Останавливаем таймер отсчёта
            stopCountdownTimer();

            Log.d("AlarmActivity", "Recheck timer fired. Prompting for new video. Interval: " + currentRecheckInterval / 1000 / 60 + " minutes");

            // Восстанавливаем boot protection state перед запуском звука
            // Это нужно для случая если пользователь перезагрузит телефон во время recheck
            String missionTypeStr = missionType != null ? missionType.name() : "";
            AppSettings.getInstance(AlarmActivity.this).saveActiveAlarmState(alarmId, alarmName, missionTypeStr);
            Log.d("AlarmActivity", "Restored boot protection state for recheck");

            addChatMessage("🔔 Время для повторной проверки! Пожалуйста, запишите новое видео.", true);
            if (missedChecks > 0) {
                addChatMessage("⚠️ Пропущено проверок: " + missedChecks + ". Следующая проверка через " + currentRecheckInterval / 1000 / 60 + " минут.", true);
            }
            notifyForRecheck();
            startInteractionTimeout();
        }, currentRecheckInterval);
    }

    /**
     * Запускает таймер отсчёта до следующей проверки
     */
    private void startCountdownTimer() {
        countdownRunnable = new Runnable() {
            @Override
            public void run() {
                long remainingMillis = nextRecheckTime - System.currentTimeMillis();

                if (remainingMillis > 0) {
                    int remainingSeconds = (int) (remainingMillis / 1000);
                    int minutes = remainingSeconds / 60;
                    int seconds = remainingSeconds % 60;

                    String countdownText = String.format("⏱ До проверки: %02d:%02d", minutes, seconds);
                    if (statusTextView != null) {
                        statusTextView.setText(countdownText);
                        statusTextView.setVisibility(View.VISIBLE);
                    }

                    // Обновляем каждую секунду
                    countdownHandler.postDelayed(this, 1000);
                } else {
                    if (statusTextView != null) {
                        statusTextView.setText("🔔 Время проверки!");
                        statusTextView.setVisibility(View.VISIBLE);
                    }
                }
            }
        };

        // Запускаем сразу
        countdownHandler.post(countdownRunnable);
    }

    /**
     * Останавливает таймер отсчёта
     */
    private void stopCountdownTimer() {
        if (countdownHandler != null) {
            countdownHandler.removeCallbacksAndMessages(null);
        }
        countdownRunnable = null;
    }
    
    private void startInteractionTimeout() {
        Log.d("AlarmActivity", "Starting 1-minute interaction timeout.");
        cancelInteractionTimeout(); // Отменяем предыдущий, если он был
        timeoutHandler.postDelayed(() -> {
            // Проверяем, не обрабатывается ли видео в данный момент
            if (!isVideoBeingProcessed) {
                Log.w("AlarmActivity", "Interaction timeout! User did not provide a video in time. Restarting alarm sound.");
                addChatMessage("⏰ Время вышло! Будильник снова активирован.", true);

                // ВАЖНО: Сохраняем boot protection state перед запуском звука
                // Это нужно для защиты от перезагрузки когда звук играет после пропуска проверки
                String missionTypeStr = missionType != null ? missionType.name() : "";
                AppSettings.getInstance(AlarmActivity.this).saveActiveAlarmState(alarmId, alarmName, missionTypeStr);
                Log.d("AlarmActivity", "Saved boot protection state before restarting alarm sound");

                startAlarmSoundAndVibration();
                
                // Увеличиваем счетчик пропущенных проверок
                missedChecks++;
                currentRecheckInterval = RECHECK_INTERVAL_MILLIS + (missedChecks * PENALTY_MILLIS);
                int newIntervalMinutes = currentRecheckInterval / 1000 / 60;
                Log.d("AlarmActivity", "Missed checks: " + missedChecks + ", new interval: " + newIntervalMinutes + " minutes");
                
                // Обновляем UI с информацией о штрафах
                if (statusTextView != null) {
                    statusTextView.setText("Пропущено проверок: " + missedChecks + " (штраф: +" + (missedChecks * 5) + " мин)");
                    statusTextView.setVisibility(View.VISIBLE);
                }
                addChatMessage("⚠️ Проверка пропущена! Штраф: +5 минут. Следующая проверка через " + newIntervalMinutes + " минут.", true);
            } else {
                Log.d("AlarmActivity", "Timeout reached but video is being processed. Not playing sound.");
                // Перезапускаем таймаут для ожидания результата обработки
                startInteractionTimeout();
            }
        }, INTERACTION_TIMEOUT_MILLIS);
    }

    private void cancelInteractionTimeout() {
        timeoutHandler.removeCallbacksAndMessages(null);
    }
    
    private void stopAlarmSoundAndVibration() {
        Intent intent = new Intent(this, AlarmService.class);
        intent.setAction(AlarmService.ACTION_STOP_SOUND);
        startService(intent);
    }

    private void startAlarmSoundAndVibration() {
        Intent intent = new Intent(this, AlarmService.class);
        intent.setAction(AlarmService.ACTION_START_SOUND);
        startService(intent);
    }

    private void notifyForRecheck() {
        Intent intent = new Intent(this, AlarmService.class);
        intent.setAction(AlarmService.ACTION_NOTIFY_RECHECK);
        startService(intent);
    }
    
    private void setupSnoozeButtonWithMath(Button snoozeButton) {
        // Альтернативное отключение всегда включено
        snoozeButton.setText("Решить задачу");
        snoozeButton.setOnClickListener(v -> showMathProblemDialog());
    }
    
    private void showMathProblemDialog() {
        // Останавливаем звук будильника при показе диалога
        stopAlarmSoundAndVibration();
        
        SharedPreferences prefs = getSharedPreferences("nomercy_prefs", MODE_PRIVATE);
        String problemType = prefs.getString("problem_type", "MATH_EXPRESSION");
        
        // Генерируем первую задачу
        Pair<String, Integer> problem;
        if ("MATH_EXPRESSION".equals(problemType)) {
            String difficultyStr = prefs.getString("math_difficulty", "VERY_EASY");
            MathProblemGenerator.MathDifficulty difficulty = MathProblemGenerator.MathDifficulty.valueOf(difficultyStr);
            problem = MathProblemGenerator.generateMathExpression(difficulty);
        } else {
            // Генерируем уравнение
            String difficultyStr = prefs.getString("equation_difficulty", "SIMPLE");
            MathProblemGenerator.EquationDifficulty difficulty = MathProblemGenerator.EquationDifficulty.valueOf(difficultyStr);
            Pair<String, Pair<Integer, Integer>> equation = MathProblemGenerator.generateEquation(difficulty);
            // Используем x как ответ, добавляем подсказку
            problem = new Pair<>(equation.first + "\nx = ?", equation.second.first);
        }

        int totalProblems = prefs.getInt("problem_count", 3);

        MathProblemDialogFragment dialogFragment = MathProblemDialogFragment.newInstance(
                problem.first,
                problem.second,
                1,
                totalProblems
        );
        dialogFragment.show(getSupportFragmentManager(), "MathProblemDialog");
    }

    @Override
    public void onProblemsSolved() {
        dismissAlarm();
        Toast.makeText(this, "Все задачи решены! Будильник отключен.", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onDialogDismissed() {
        // Не включаем звук если проверка миссии уже была пройдена
        if (!isSoundStopped) {
            startAlarmSoundAndVibration();
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // Сбрасываем флаги при возвращении в активность
        isLeavingActivityForAction = false;
        isRelaunching = false;

        // Уведомляем сервис что пользователь вернулся (на случай если callback не сработал)
        notifyServiceUserLeavingForCamera(false);

        // Запускаем периодическую проверку, если будильник не отключен
        if (alarm != null && alarm.isEnabled()) {
            activityCheckHandler.removeCallbacks(activityCheckRunnable);
            activityCheckHandler.postDelayed(activityCheckRunnable, 2000);
            // Log.d("AlarmActivity", "Started periodic activity check");
        }
    }

    /**
     * Уведомляет AlarmService о том, что пользователь уходит/возвращается из камеры.
     * Это предотвращает перезапуск активности сервисом пока открыта камера.
     *
     * @param isLeaving true - пользователь открывает камеру, false - вернулся
     */
    private void notifyServiceUserLeavingForCamera(boolean isLeaving) {
        try {
            Intent serviceIntent = new Intent(this, AlarmService.class);
            serviceIntent.setAction(isLeaving
                    ? AlarmService.ACTION_USER_LEAVING_FOR_CAMERA
                    : AlarmService.ACTION_USER_RETURNED_FROM_CAMERA);
            startService(serviceIntent);
            Log.d("AlarmActivity", "Notified service: user " + (isLeaving ? "leaving for" : "returned from") + " camera");
        } catch (Exception e) {
            Log.e("AlarmActivity", "Failed to notify service about camera state", e);
        }
    }

    /**
     * Check if the user has unlocked the device (credential storage is available).
     * @return true if device is unlocked, false if in Direct Boot mode
     */
    private boolean isUserUnlocked() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            UserManager um = (UserManager) getSystemService(Context.USER_SERVICE);
            return um != null && um.isUserUnlocked();
        }
        return true; // Pre-N devices don't have Direct Boot
    }

    /**
     * Called when the device is unlocked after being in Direct Boot mode.
     * Reinitializes services and updates UI.
     */
    private void onUserUnlocked() {
        Log.d("AlarmActivity", "=== DEVICE UNLOCKED - Reinitializing... ===");
        isDirectBootMode = false;

        // Unregister the receiver since we no longer need it
        if (userUnlockReceiver != null) {
            try {
                unregisterReceiver(userUnlockReceiver);
                userUnlockReceiver = null;
            } catch (Exception e) {
                Log.w("AlarmActivity", "Error unregistering receiver: " + e.getMessage());
            }
        }

        // Try to load full alarm from database if we only had partial data
        if (alarm != null && alarmId > 0) {
            try {
                Alarm fullAlarm = AlarmDatabase.getInstance(this).getAlarmById(alarmId);
                if (fullAlarm != null) {
                    alarm = fullAlarm;
                    Log.d("AlarmActivity", "Loaded full alarm data from database");
                }
            } catch (Exception e) {
                Log.w("AlarmActivity", "Could not load alarm from database: " + e.getMessage());
            }
        }

        // Migrate BackendApiService settings from credential storage if needed
        if (backendApiService != null) {
            Log.d("AlarmActivity", "BackendApiService already initialized, triggering migration check");
            // The migration will happen automatically when we access prefs
        }

        // For VIDEO_GEMINI_DIRECT mission - camera should now be fully available
        if (missionType == Alarm.MissionType.VIDEO_GEMINI_DIRECT) {
            // Update status text to show that device is now unlocked
            TextView statusText = findViewById(R.id.statusTextView);
            if (statusText != null) {
                statusText.setText("Устройство разблокировано. Нажмите кнопку записи для продолжения миссии.");
            }
            Log.d("AlarmActivity", "VIDEO_GEMINI_DIRECT: Device unlocked, camera ready");
        }

        Log.d("AlarmActivity", "=== Device unlock handling complete ===");
    }
} 