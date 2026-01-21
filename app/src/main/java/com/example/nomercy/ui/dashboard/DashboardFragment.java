package com.example.nomercy.ui.dashboard;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;

import com.example.nomercy.AITaskMissionSetupActivity;
import com.example.nomercy.GeminiVoiceMissionSetupActivity;
import com.example.nomercy.GptMissionSetupActivity;
import com.example.nomercy.R;
import com.example.nomercy.databinding.FragmentDashboardBinding;
import com.example.nomercy.model.Alarm;
import com.google.android.material.textfield.TextInputEditText;
import android.content.Context;

public class DashboardFragment extends Fragment {

    private FragmentDashboardBinding binding;
    private DashboardViewModel dashboardViewModel;

    private TextInputEditText nameEditText;
    private TimePicker timePicker;
    private Button[] weekdayButtons;
    private CheckBox dailyCheckBox;
    private Button saveButton;

    // Mission type controls
    private RadioGroup missionTypeRadioGroup;
    private RadioButton gptMissionRadioButton;
    private RadioButton aiTaskMissionRadioButton;
    private RadioButton videoGeminiDirectMissionRadioButton;
    private RadioButton geminiVoiceMissionRadioButton;
    private LinearLayout gptMissionLayout;
    private LinearLayout aiTaskMissionLayout;
    private LinearLayout videoGeminiDirectMissionLayout;
    private LinearLayout geminiVoiceMissionLayout;
    private TextView photoDescriptionPreview;
    private TextView aiTaskMissionPreview;
    private TextView videoDirectMissionStatus;
    private TextView geminiVoiceMissionPreview;
    private RadioGroup recheckDurationRadioGroup;
    private Button setupGptMissionButton;
    private Button setupAiTaskMissionButton;

    // GPT Mission data
    private String photoDescription = "";
    private String chatHistory = "";
    private ActivityResultLauncher<Intent> gptMissionSetupLauncher;

    // AI Task mission data
    private String aiTaskDescription = "";
    private String aiTaskVerificationType = "";
    private String aiTaskSetupHistory = "";
    private String aiTaskExecutionPrompt = "";
    private boolean aiTaskMissionConfigured = false;
    private ActivityResultLauncher<Intent> aiTaskMissionSetupLauncher;

    // Gemini Voice mission data
    private String geminiVoiceMode = "";
    private int geminiVoiceDurationMinutes = 15;
    private String geminiVoiceSystemPrompt = "";
    private String geminiVoiceTaskConfig = "";
    private String geminiVoiceSetupHistory = "";
    private boolean geminiVoiceMissionConfigured = false;
    private ActivityResultLauncher<Intent> geminiVoiceMissionSetupLauncher;
    private Button setupGeminiVoiceMissionButton;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        dashboardViewModel = new ViewModelProvider(this).get(DashboardViewModel.class);

        binding = FragmentDashboardBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        // Скрываем BottomNavigationView при открытии настроек будильника
        if (getActivity() != null) {
            View bottomNav = getActivity().findViewById(R.id.nav_view);
            if (bottomNav != null) {
                bottomNav.setVisibility(View.GONE);
            }
        }

        // Initialize views
        nameEditText = binding.alarmNameEditText;
        timePicker = binding.alarmTimePicker;
        saveButton = binding.saveAlarmButton;

        // Initialize mission type controls
        missionTypeRadioGroup = binding.missionTypeRadioGroup;
        gptMissionRadioButton = binding.gptMissionRadioButton;
        aiTaskMissionRadioButton = binding.aiTaskMissionRadioButton;
        videoGeminiDirectMissionRadioButton = binding.videoGeminiDirectMissionRadioButton;
        geminiVoiceMissionRadioButton = binding.geminiVoiceMissionRadioButton;
        gptMissionLayout = binding.gptMissionLayout;
        aiTaskMissionLayout = binding.aiTaskMissionLayout;
        videoGeminiDirectMissionLayout = binding.videoGeminiDirectMissionLayout;
        geminiVoiceMissionLayout = binding.geminiVoiceMissionLayout;
        photoDescriptionPreview = binding.photoDescriptionPreview;
        aiTaskMissionPreview = binding.aiTaskMissionPreview;
        videoDirectMissionStatus = binding.videoDirectMissionStatus;
        geminiVoiceMissionPreview = binding.geminiVoiceMissionPreview;
        setupGeminiVoiceMissionButton = binding.setupGeminiVoiceMissionButton;
        recheckDurationRadioGroup = binding.recheckDurationRadioGroup;
        setupGptMissionButton = binding.setupGptMissionButton;
        setupAiTaskMissionButton = binding.setupAiTaskMissionButton;

        // Initialize weekday buttons
        weekdayButtons = new Button[7];
        weekdayButtons[0] = binding.mondayButton;
        weekdayButtons[1] = binding.tuesdayButton;
        weekdayButtons[2] = binding.wednesdayButton;
        weekdayButtons[3] = binding.thursdayButton;
        weekdayButtons[4] = binding.fridayButton;
        weekdayButtons[5] = binding.saturdayButton;
        weekdayButtons[6] = binding.sundayButton;

        // Initialize daily checkbox
        dailyCheckBox = binding.dailyCheckBox;

        // Setup day button click listeners
        setupDayButtonListeners();

        // Set 24-hour view for TimePicker
        timePicker.setIs24HourView(true);

        // Setup GPT mission setup launcher
        gptMissionSetupLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK) {
                    Intent data = result.getData();
                    if (data != null) {
                        photoDescription = data.getStringExtra("PHOTO_DESCRIPTION");
                        // Получаем историю чата из статической переменной (избегаем TransactionTooLargeException)
                        chatHistory = GptMissionSetupActivity.getLastChatHistory();
                        GptMissionSetupActivity.clearLastChatHistory(); // Очищаем после использования

                        // Убеждаемся что GPT миссия выбрана
                        gptMissionRadioButton.setChecked(true);
                        gptMissionLayout.setVisibility(View.VISIBLE);
                        aiTaskMissionLayout.setVisibility(View.GONE);
                        videoGeminiDirectMissionLayout.setVisibility(View.GONE);
                        geminiVoiceMissionLayout.setVisibility(View.GONE);

                        updatePhotoDescriptionPreview();

                        Toast.makeText(requireContext(), "GPT mission configured successfully!", Toast.LENGTH_SHORT).show();
                    }
                }
            }
        );

        // Setup AI Task mission setup launcher
        aiTaskMissionSetupLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                Log.d("DashboardFragment", "AITaskMissionSetupActivity result received");
                Log.d("DashboardFragment", "Result code: " + result.getResultCode());

                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    aiTaskSetupHistory = data.getStringExtra("chatHistory");
                    aiTaskDescription = data.getStringExtra("taskDescription");
                    aiTaskVerificationType = data.getStringExtra("verificationType");
                    aiTaskExecutionPrompt = data.getStringExtra("executionPrompt");
                    aiTaskMissionConfigured = data.getBooleanExtra("missionConfigured", false);

                    Log.d("DashboardFragment", "AI Task mission configured:");
                    Log.d("DashboardFragment", "Task description: " + aiTaskDescription);
                    Log.d("DashboardFragment", "Verification type: " + aiTaskVerificationType);

                    if (aiTaskMissionConfigured) {
                        // Убеждаемся что AI Task миссия выбрана
                        aiTaskMissionRadioButton.setChecked(true);
                        gptMissionLayout.setVisibility(View.GONE);
                        aiTaskMissionLayout.setVisibility(View.VISIBLE);
                        videoGeminiDirectMissionLayout.setVisibility(View.GONE);
                        geminiVoiceMissionLayout.setVisibility(View.GONE);

                        updateAiTaskMissionPreview();

                        Toast.makeText(requireContext(), "AI задание настроено успешно!", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Log.w("DashboardFragment", "AI Task mission setup cancelled or failed");
                }
            }
        );

        // Setup Gemini Voice mission launcher
        geminiVoiceMissionSetupLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                Log.d("DashboardFragment", "GeminiVoiceMissionSetupActivity result received");
                Log.d("DashboardFragment", "Result code: " + result.getResultCode());

                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    geminiVoiceMode = data.getStringExtra("geminiVoiceMode");
                    geminiVoiceDurationMinutes = data.getIntExtra("geminiVoiceDurationMinutes", 15);
                    geminiVoiceSystemPrompt = data.getStringExtra("geminiVoiceSystemPrompt");
                    geminiVoiceTaskConfig = data.getStringExtra("geminiVoiceTaskConfig");
                    geminiVoiceSetupHistory = data.getStringExtra("geminiVoiceSetupHistory");
                    geminiVoiceMissionConfigured = data.getBooleanExtra("missionConfigured", false);

                    Log.d("DashboardFragment", "Gemini Voice mission configured:");
                    Log.d("DashboardFragment", "Mode: " + geminiVoiceMode);
                    Log.d("DashboardFragment", "Duration: " + geminiVoiceDurationMinutes + " min");

                    if (geminiVoiceMissionConfigured) {
                        geminiVoiceMissionRadioButton.setChecked(true);
                        gptMissionLayout.setVisibility(View.GONE);
                        aiTaskMissionLayout.setVisibility(View.GONE);
                        videoGeminiDirectMissionLayout.setVisibility(View.GONE);
                        geminiVoiceMissionLayout.setVisibility(View.VISIBLE);

                        updateGeminiVoiceMissionPreview();

                        Toast.makeText(requireContext(), "Голосовая миссия настроена!", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Log.w("DashboardFragment", "Gemini Voice mission setup cancelled or failed");
                }
            }
        );

        // Setup mission type radio group listener
        missionTypeRadioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.gptMissionRadioButton) {
                gptMissionLayout.setVisibility(View.VISIBLE);
                aiTaskMissionLayout.setVisibility(View.GONE);
                videoGeminiDirectMissionLayout.setVisibility(View.GONE);
                geminiVoiceMissionLayout.setVisibility(View.GONE);
            } else if (checkedId == R.id.aiTaskMissionRadioButton) {
                gptMissionLayout.setVisibility(View.GONE);
                aiTaskMissionLayout.setVisibility(View.VISIBLE);
                videoGeminiDirectMissionLayout.setVisibility(View.GONE);
                geminiVoiceMissionLayout.setVisibility(View.GONE);
            } else if (checkedId == R.id.videoGeminiDirectMissionRadioButton) {
                gptMissionLayout.setVisibility(View.GONE);
                aiTaskMissionLayout.setVisibility(View.GONE);
                videoGeminiDirectMissionLayout.setVisibility(View.VISIBLE);
                geminiVoiceMissionLayout.setVisibility(View.GONE);
            } else if (checkedId == R.id.geminiVoiceMissionRadioButton) {
                gptMissionLayout.setVisibility(View.GONE);
                aiTaskMissionLayout.setVisibility(View.GONE);
                videoGeminiDirectMissionLayout.setVisibility(View.GONE);
                geminiVoiceMissionLayout.setVisibility(View.VISIBLE);
            }
        });

        setupGptMissionButton.setOnClickListener(v -> {
            // Если есть существующая история чата, устанавливаем её в статическую переменную
            if (chatHistory != null && !chatHistory.isEmpty()) {
                GptMissionSetupActivity.setExistingChatHistory(chatHistory);
            }

            Intent intent = new Intent(getContext(), GptMissionSetupActivity.class);
            intent.putExtra("PHOTO_DESCRIPTION", photoDescription);
            // CHAT_HISTORY не передаем через Intent (слишком большая!), используем статическую переменную
            gptMissionSetupLauncher.launch(intent);
        });

        setupAiTaskMissionButton.setOnClickListener(v -> {
            Intent intent = new Intent(getContext(), AITaskMissionSetupActivity.class);
            aiTaskMissionSetupLauncher.launch(intent);
        });

        setupGeminiVoiceMissionButton.setOnClickListener(v -> {
            Intent intent = new Intent(getContext(), GeminiVoiceMissionSetupActivity.class);
            geminiVoiceMissionSetupLauncher.launch(intent);
        });

        // Check if we're editing an existing alarm
        Bundle args = getArguments();
        long alarmId = args != null ? args.getLong("ALARM_ID", -1) : -1;
        dashboardViewModel.loadAlarm(alarmId);

        // Observe alarm data
        dashboardViewModel.getAlarm().observe(getViewLifecycleOwner(), alarm -> {
            if (alarm != null) {
                updateUI(alarm);
            }
        });

        // Set up save button
        saveButton.setOnClickListener(v -> saveAlarm());

        return root;
    }

    private void updateUI(Alarm alarm) {
        // Set alarm name
        nameEditText.setText(alarm.getName());

        // Set time
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            timePicker.setHour(alarm.getHour());
            timePicker.setMinute(alarm.getMinute());
        } else {
            timePicker.setCurrentHour(alarm.getHour());
            timePicker.setCurrentMinute(alarm.getMinute());
        }

        // Set weekday checkboxes
        boolean[] days = alarm.getDaysOfWeek();
        for (int i = 0; i < Math.min(weekdayButtons.length, days.length); i++) {
            setDayButtonSelected(i, days[i]);
        }
        updateDailyCheckbox();

        // Set mission type
        if (alarm.getMissionType() == Alarm.MissionType.GPT) {
            gptMissionRadioButton.setChecked(true);
            gptMissionLayout.setVisibility(View.VISIBLE);
            aiTaskMissionLayout.setVisibility(View.GONE);
            videoGeminiDirectMissionLayout.setVisibility(View.GONE);
            geminiVoiceMissionLayout.setVisibility(View.GONE);
            photoDescription = alarm.getPhotoDescription();
            chatHistory = alarm.getChatHistory();
            updatePhotoDescriptionPreview();
        } else if (alarm.getMissionType() == Alarm.MissionType.AI_TASK) {
            aiTaskMissionRadioButton.setChecked(true);
            gptMissionLayout.setVisibility(View.GONE);
            aiTaskMissionLayout.setVisibility(View.VISIBLE);
            videoGeminiDirectMissionLayout.setVisibility(View.GONE);
            geminiVoiceMissionLayout.setVisibility(View.GONE);

            // Загружаем данные AI задания
            aiTaskDescription = alarm.getAiTaskDescription() != null ? alarm.getAiTaskDescription() : "";
            aiTaskVerificationType = alarm.getAiTaskVerificationType() != null ? alarm.getAiTaskVerificationType() : "";
            aiTaskSetupHistory = alarm.getAiTaskSetupHistory() != null ? alarm.getAiTaskSetupHistory() : "";
            aiTaskExecutionPrompt = alarm.getAiTaskExecutionPrompt() != null ? alarm.getAiTaskExecutionPrompt() : "";
            aiTaskMissionConfigured = !aiTaskDescription.isEmpty();

            Log.d("DashboardFragment", "Loading AI_TASK mission data:");
            Log.d("DashboardFragment", "- aiTaskDescription: " + aiTaskDescription);
            Log.d("DashboardFragment", "- aiTaskVerificationType: " + aiTaskVerificationType);
            Log.d("DashboardFragment", "- aiTaskMissionConfigured: " + aiTaskMissionConfigured);

            updateAiTaskMissionPreview();
        } else if (alarm.getMissionType() == Alarm.MissionType.VIDEO_GEMINI_DIRECT) {
            videoGeminiDirectMissionRadioButton.setChecked(true);
            gptMissionLayout.setVisibility(View.GONE);
            aiTaskMissionLayout.setVisibility(View.GONE);
            videoGeminiDirectMissionLayout.setVisibility(View.VISIBLE);
            geminiVoiceMissionLayout.setVisibility(View.GONE);

            // VIDEO_GEMINI_DIRECT миссия всегда готова
            updateVideoDirectMissionPreview();

            // Устанавливаем длительность повторных проверок
            int duration = alarm.getRecheckDurationMinutes();
            if (duration == 15) {
                recheckDurationRadioGroup.check(R.id.recheck15min);
            } else if (duration == 30) {
                recheckDurationRadioGroup.check(R.id.recheck30min);
            } else if (duration == 60) {
                recheckDurationRadioGroup.check(R.id.recheck60min);
            } else {
                // По умолчанию 30 мин, если выбрана миссия, но нет времени
                recheckDurationRadioGroup.check(R.id.recheck30min);
            }
        } else if (alarm.getMissionType() == Alarm.MissionType.GEMINI_VOICE) {
            geminiVoiceMissionRadioButton.setChecked(true);
            gptMissionLayout.setVisibility(View.GONE);
            aiTaskMissionLayout.setVisibility(View.GONE);
            videoGeminiDirectMissionLayout.setVisibility(View.GONE);
            geminiVoiceMissionLayout.setVisibility(View.VISIBLE);

            // Загружаем данные Gemini Voice миссии
            geminiVoiceMode = alarm.getGeminiVoiceMode() != null ? alarm.getGeminiVoiceMode() : "";
            geminiVoiceDurationMinutes = alarm.getGeminiVoiceDurationMinutes();
            geminiVoiceSystemPrompt = alarm.getGeminiVoiceSystemPrompt() != null ? alarm.getGeminiVoiceSystemPrompt() : "";
            geminiVoiceTaskConfig = alarm.getGeminiVoiceTaskConfig() != null ? alarm.getGeminiVoiceTaskConfig() : "";
            geminiVoiceSetupHistory = alarm.getGeminiVoiceSetupHistory() != null ? alarm.getGeminiVoiceSetupHistory() : "";
            geminiVoiceMissionConfigured = !geminiVoiceMode.isEmpty();

            updateGeminiVoiceMissionPreview();
        } else {
            // Default to GPT mission
            gptMissionRadioButton.setChecked(true);
            gptMissionLayout.setVisibility(View.VISIBLE);
            aiTaskMissionLayout.setVisibility(View.GONE);
            videoGeminiDirectMissionLayout.setVisibility(View.GONE);
            geminiVoiceMissionLayout.setVisibility(View.GONE);

            photoDescription = alarm.getPhotoDescription() != null ? alarm.getPhotoDescription() : "";
            chatHistory = alarm.getChatHistory() != null ? alarm.getChatHistory() : "";

            updatePhotoDescriptionPreview();
        }
    }

    private void saveAlarm() {
        // Get alarm name
        String name = nameEditText.getText() != null ? nameEditText.getText().toString() : "";
        if (name.trim().isEmpty()) {
            name = "Alarm"; // Default name
        }

        // Get time
        int hour, minute;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            hour = timePicker.getHour();
            minute = timePicker.getMinute();
        } else {
            hour = timePicker.getCurrentHour();
            minute = timePicker.getCurrentMinute();
        }

        // Get weekdays
        boolean[] daysOfWeek = new boolean[7];
        for (int i = 0; i < weekdayButtons.length; i++) {
            daysOfWeek[i] = weekdayButtons[i].isSelected();
        }

        // Get mission type
        Log.d("DashboardFragment", "=== MISSION TYPE SELECTION DEBUG ===");
        Log.d("DashboardFragment", "gptMissionRadioButton.isChecked(): " + gptMissionRadioButton.isChecked());
        Log.d("DashboardFragment", "aiTaskMissionRadioButton.isChecked(): " + aiTaskMissionRadioButton.isChecked());

        Alarm.MissionType missionType = Alarm.MissionType.GPT;
        if (gptMissionRadioButton.isChecked()) {
            missionType = Alarm.MissionType.GPT;
        } else if (aiTaskMissionRadioButton.isChecked()) {
            missionType = Alarm.MissionType.AI_TASK;
        } else if (videoGeminiDirectMissionRadioButton.isChecked()) {
            missionType = Alarm.MissionType.VIDEO_GEMINI_DIRECT;
        } else if (geminiVoiceMissionRadioButton.isChecked()) {
            missionType = Alarm.MissionType.GEMINI_VOICE;
        }

        Log.d("DashboardFragment", "Selected mission type: " + missionType);

        // Validate and save based on mission type
        long result = -1;

        if (missionType == Alarm.MissionType.GPT) {
            // GPT photo mission
            if (photoDescription.trim().isEmpty()) {
                Toast.makeText(requireContext(), "Please setup GPT mission first", Toast.LENGTH_SHORT).show();
                return;
            }

            // Save GPT mission alarm
            result = dashboardViewModel.saveAlarm(name, hour, minute, daysOfWeek, "", missionType, photoDescription, chatHistory, "", 0, false);

        } else if (missionType == Alarm.MissionType.AI_TASK) {
            Log.d("DashboardFragment", "Saving AI_TASK mission");
            Log.d("DashboardFragment", "aiTaskDescription: " + aiTaskDescription);
            Log.d("DashboardFragment", "aiTaskVerificationType: " + aiTaskVerificationType);
            Log.d("DashboardFragment", "aiTaskMissionConfigured: " + aiTaskMissionConfigured);

            if (!aiTaskMissionConfigured || aiTaskDescription == null || aiTaskDescription.trim().isEmpty()) {
                Toast.makeText(requireContext(),
                    "Сначала настройте AI задание!\n" +
                    "Нажмите 'Настроить AI задание' и завершите диалог с GPT.",
                    Toast.LENGTH_LONG).show();
                return;
            }

            // Execution prompt больше не нужен - всё в основном промпте
            if (aiTaskExecutionPrompt == null) {
                aiTaskExecutionPrompt = "";
            }

            Log.d("DashboardFragment", "Calling dashboardViewModel.saveAlarm with AI_TASK type");

            // Save AI Task mission alarm
            result = dashboardViewModel.saveAiTaskAlarm(name, hour, minute, daysOfWeek, missionType,
                aiTaskDescription, aiTaskVerificationType, aiTaskSetupHistory, aiTaskExecutionPrompt);

            Log.d("DashboardFragment", "saveAlarm result: " + result);
        } else if (missionType == Alarm.MissionType.VIDEO_GEMINI_DIRECT) {
            Log.d("DashboardFragment", "Saving VIDEO_GEMINI_DIRECT mission");

            int selectedDurationId = recheckDurationRadioGroup.getCheckedRadioButtonId();

            // Проверка: выбрана ли длительность повторных проверок
            if (selectedDurationId == -1) {
                Toast.makeText(requireContext(), "Пожалуйста, выберите длительность повторных проверок", Toast.LENGTH_SHORT).show();
                return;
            }

            int duration = 0;
            if (selectedDurationId == R.id.recheck15min) {
                duration = 15;
            } else if (selectedDurationId == R.id.recheck30min) {
                duration = 30;
            } else if (selectedDurationId == R.id.recheck60min) {
                duration = 60;
            }

            // Получаем текущий будильник или создаём новый
            Alarm alarmToSave = dashboardViewModel.getAlarm().getValue();
            if (alarmToSave == null) {
                alarmToSave = new Alarm();
            }

            alarmToSave.setName(name);
            alarmToSave.setHour(hour);
            alarmToSave.setMinute(minute);
            alarmToSave.setDaysOfWeek(daysOfWeek);
            alarmToSave.setMissionType(missionType);
            alarmToSave.setRecheckDurationMinutes(duration);
            result = dashboardViewModel.saveCompleteAlarm(alarmToSave);

            Log.d("DashboardFragment", "saveAlarm result: " + result);
        } else if (missionType == Alarm.MissionType.GEMINI_VOICE) {
            Log.d("DashboardFragment", "Saving GEMINI_VOICE mission");

            if (!geminiVoiceMissionConfigured) {
                Toast.makeText(requireContext(), "Сначала настройте голосовую миссию", Toast.LENGTH_SHORT).show();
                return;
            }

            // Получаем текущий будильник или создаём новый
            Alarm alarmToSave = dashboardViewModel.getAlarm().getValue();
            if (alarmToSave == null) {
                alarmToSave = new Alarm();
            }

            alarmToSave.setName(name);
            alarmToSave.setHour(hour);
            alarmToSave.setMinute(minute);
            alarmToSave.setDaysOfWeek(daysOfWeek);
            alarmToSave.setMissionType(missionType);
            alarmToSave.setGeminiVoiceMode(geminiVoiceMode);
            alarmToSave.setGeminiVoiceDurationMinutes(geminiVoiceDurationMinutes);
            alarmToSave.setGeminiVoiceSystemPrompt(geminiVoiceSystemPrompt);
            alarmToSave.setGeminiVoiceTaskConfig(geminiVoiceTaskConfig);
            alarmToSave.setGeminiVoiceSetupHistory(geminiVoiceSetupHistory);

            result = dashboardViewModel.saveCompleteAlarm(alarmToSave);
            Log.d("DashboardFragment", "saveAlarm result: " + result);
        }

        if (result > 0) {
            Toast.makeText(requireContext(), "Alarm saved successfully", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(requireContext(), "Failed to save alarm", Toast.LENGTH_SHORT).show();
            return;
        }

        // Navigate back to alarms list
        Navigation.findNavController(requireView()).navigateUp();
    }

    private void updatePhotoDescriptionPreview() {
        if (photoDescription.trim().isEmpty()) {
            photoDescriptionPreview.setText(R.string.no_photo_description);
            photoDescriptionPreview.setTextColor(getResources().getColor(android.R.color.darker_gray));
        } else {
            photoDescriptionPreview.setText("✅ " + photoDescription);
            photoDescriptionPreview.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
        }
    }

    private void updateAiTaskMissionPreview() {
        if (aiTaskMissionConfigured && aiTaskDescription != null && !aiTaskDescription.isEmpty()) {
            String preview = "✅ Задача: " + aiTaskDescription + "\n" +
                           "Проверка: " + (aiTaskVerificationType != null ? aiTaskVerificationType : "не указана");
            aiTaskMissionPreview.setText(preview);
            aiTaskMissionPreview.setTextColor(getResources().getColor(android.R.color.holo_green_light));
        } else {
            aiTaskMissionPreview.setText("AI задание не настроено");
            aiTaskMissionPreview.setTextColor(getResources().getColor(android.R.color.holo_orange_light));
        }
    }

    private void updateVideoDirectMissionPreview() {
        // Миссия всегда готова к использованию
        if (videoDirectMissionStatus != null) {
            videoDirectMissionStatus.setText("✅ Миссия готова к использованию");
        }
    }

    private void updateGeminiVoiceMissionPreview() {
        if (geminiVoiceMissionConfigured && geminiVoiceMode != null && !geminiVoiceMode.isEmpty()) {
            String modeText;
            switch (geminiVoiceMode) {
                case "conversation": modeText = "Беседа"; break;
                case "task": modeText = "Задание"; break;
                case "phrases": modeText = "Повторение фраз"; break;
                case "translation": modeText = "Перевод слов"; break;
                case "custom": modeText = "Своё задание"; break;
                default: modeText = geminiVoiceMode;
            }
            String preview = "✅ Режим: " + modeText + "\nДлительность: " + geminiVoiceDurationMinutes + " мин";
            geminiVoiceMissionPreview.setText(preview);
            geminiVoiceMissionPreview.setTextColor(getResources().getColor(android.R.color.holo_green_light));
        } else {
            geminiVoiceMissionPreview.setText("Голосовая миссия не настроена");
            geminiVoiceMissionPreview.setTextColor(getResources().getColor(android.R.color.holo_orange_light));
        }
    }

    private void setupDayButtonListeners() {
        // Setup individual day button listeners
        for (int i = 0; i < weekdayButtons.length; i++) {
            final int dayIndex = i;
            weekdayButtons[i].setOnClickListener(v -> {
                boolean isSelected = !weekdayButtons[dayIndex].isSelected();
                setDayButtonSelected(dayIndex, isSelected);
                updateDailyCheckbox();
            });
        }

        // Setup daily checkbox listener
        dailyCheckBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                // Select all days
                for (int i = 0; i < weekdayButtons.length; i++) {
                    setDayButtonSelected(i, true);
                }
            } else {
                // Deselect all days
                for (int i = 0; i < weekdayButtons.length; i++) {
                    setDayButtonSelected(i, false);
                }
            }
        });
    }

    private void setDayButtonSelected(int dayIndex, boolean selected) {
        if (dayIndex >= 0 && dayIndex < weekdayButtons.length) {
            weekdayButtons[dayIndex].setSelected(selected);
        }
    }

    private void updateDailyCheckbox() {
        // Check if all days are selected
        boolean allSelected = true;
        boolean anySelected = false;

        for (Button button : weekdayButtons) {
            if (button.isSelected()) {
                anySelected = true;
            } else {
                allSelected = false;
            }
        }

        // Update daily checkbox without triggering listener
        dailyCheckBox.setOnCheckedChangeListener(null);
        dailyCheckBox.setChecked(allSelected);

        // Restore listener
        dailyCheckBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                // Select all days
                for (int i = 0; i < weekdayButtons.length; i++) {
                    setDayButtonSelected(i, true);
                }
            } else {
                // Deselect all days
                for (int i = 0; i < weekdayButtons.length; i++) {
                    setDayButtonSelected(i, false);
                }
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        // Восстанавливаем BottomNavigationView при выходе из настроек будильника
        if (getActivity() != null) {
            View bottomNav = getActivity().findViewById(R.id.nav_view);
            if (bottomNav != null) {
                bottomNav.setVisibility(View.VISIBLE);
            }
        }

        binding = null;
    }
}
