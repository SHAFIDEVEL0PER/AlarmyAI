package com.example.nomercy.ui.notifications;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import android.net.Uri;
import android.provider.Settings;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.SwitchCompat;
import androidx.fragment.app.Fragment;

import com.example.nomercy.AppSettingsActivity;
import com.example.nomercy.MainActivity;
import com.example.nomercy.R;
import com.example.nomercy.databinding.FragmentNotificationsBinding;
import com.example.nomercy.util.LanguageHelper;
import com.example.nomercy.util.MathProblemGenerator;
import com.example.nomercy.receiver.AdminReceiver;

public class NotificationsFragment extends Fragment {

    private FragmentNotificationsBinding binding;
    private SharedPreferences prefs;
    
    // Keys for SharedPreferences
    private static final String PREF_PROBLEM_TYPE = "problem_type";
    private static final String PREF_MATH_DIFFICULTY = "math_difficulty";
    private static final String PREF_EQUATION_DIFFICULTY = "equation_difficulty";
    private static final String PREF_PROBLEM_COUNT = "problem_count";

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {

        binding = FragmentNotificationsBinding.inflate(inflater, container, false);
        View root = binding.getRoot();
        
        prefs = requireContext().getSharedPreferences("nomercy_prefs", Context.MODE_PRIVATE);

        // Настройка выбора языка
        setupLanguageSelector();
        
        // Настройка математических задач
        setupMathProblemSettings();

        // Настройка разрешений
        setupPermissionsSettings();

        return root;
    }

    private ActivityResultLauncher<Intent> overlayPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                // После возвращения из настроек, обновляем состояние свитча
                if (binding != null) {
                    updateOverlaySwitchState();
                }
            }
    );

    private ActivityResultLauncher<Intent> deviceAdminLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                // После возвращения из настроек, обновляем состояние свитча
                if (binding != null) {
                    updateDeviceAdminSwitchState();
                }
            }
    );

    private void setupPermissionsSettings() {
        // --- Overlay Permission ---
        updateOverlaySwitchState();
        binding.overlayPermissionSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked && !Settings.canDrawOverlays(requireContext())) {
                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + requireActivity().getPackageName()));
                overlayPermissionLauncher.launch(intent);
            } else if (!isChecked && Settings.canDrawOverlays(requireContext())) {
                // Пользователь должен отозвать разрешение вручную
                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + requireActivity().getPackageName()));
                overlayPermissionLauncher.launch(intent);
                Toast.makeText(getContext(), "Отключите разрешение вручную в настройках", Toast.LENGTH_LONG).show();
            }
        });

        // --- Device Admin Permission ---
        updateDeviceAdminSwitchState();
        binding.deviceAdminSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            DevicePolicyManager dpm = (DevicePolicyManager) requireActivity().getSystemService(Context.DEVICE_POLICY_SERVICE);
            ComponentName compName = new ComponentName(requireContext(), AdminReceiver.class);
            boolean isAdminActive = dpm.isAdminActive(compName);

            if (isChecked && !isAdminActive) {
                Intent intent = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
                intent.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, compName);
                intent.putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                        "Это разрешение необходимо для защиты приложения от случайного удаления и для корректной работы будильника.");
                deviceAdminLauncher.launch(intent);
            } else if (!isChecked && isAdminActive) {
                dpm.removeActiveAdmin(compName);
                updateDeviceAdminSwitchState();
            }
        });

        // --- Protection Settings Button ---
        binding.protectionSettingsButton.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), AppSettingsActivity.class);
            startActivity(intent);
        });
    }

    private void updateOverlaySwitchState() {
        if (getContext() != null) {
            binding.overlayPermissionSwitch.setChecked(Settings.canDrawOverlays(requireContext()));
        }
    }

    private void updateDeviceAdminSwitchState() {
        if (getContext() != null) {
            DevicePolicyManager dpm = (DevicePolicyManager) requireActivity().getSystemService(Context.DEVICE_POLICY_SERVICE);
            ComponentName compName = new ComponentName(requireContext(), AdminReceiver.class);
            binding.deviceAdminSwitch.setChecked(dpm.isAdminActive(compName));
        }
    }

    private void setupLanguageSelector() {
        String currentLanguage = LanguageHelper.getPersistedLanguage(requireContext());
        
        if ("en".equals(currentLanguage)) {
            binding.englishRadioButton.setChecked(true);
        } else {
            binding.russianRadioButton.setChecked(true);
        }

        binding.languageRadioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            String newLanguage = (checkedId == R.id.englishRadioButton) ? "en" : "ru";
            
            if (!newLanguage.equals(currentLanguage)) {
                LanguageHelper.persistLanguage(requireContext(), newLanguage);
                
                Toast.makeText(getContext(), 
                    getString(R.string.language_changed), Toast.LENGTH_SHORT).show();
                
                // Перезапуск активности для применения изменений
                Intent intent = new Intent(getActivity(), MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                requireActivity().finish();
            }
        });
    }

    private void setupMathProblemSettings() {
        // Получаем элементы UI
        LinearLayout mathContainer = binding.mathSettingsContainer;
        RadioGroup problemTypeGroup = binding.problemTypeRadioGroup;
        SeekBar difficultySeekBar = binding.difficultySeekBar;
        TextView difficultyLabel = binding.difficultyLabel;
        TextView exampleText = binding.exampleProblemText;
        NumberPicker problemCountPicker = binding.problemCountPicker;
        
        // Настройка NumberPicker
        problemCountPicker.setMinValue(1);
        problemCountPicker.setMaxValue(50);
        problemCountPicker.setWrapSelectorWheel(true);
        
        // Загружаем сохранённые настройки
        String problemType = prefs.getString(PREF_PROBLEM_TYPE, "MATH_EXPRESSION");
        int problemCount = prefs.getInt(PREF_PROBLEM_COUNT, 3);
        
        problemCountPicker.setValue(problemCount);
        
        if ("MATH_EXPRESSION".equals(problemType)) {
            binding.mathExpressionRadio.setChecked(true);
            String difficultyStr = prefs.getString(PREF_MATH_DIFFICULTY, "VERY_EASY");
            int progress = getMathDifficultyProgress(difficultyStr);
            difficultySeekBar.setProgress(progress);
            updateMathExample(progress, exampleText);
            updateDifficultyLabel(progress, difficultyLabel, false);
        } else {
            binding.equationRadio.setChecked(true);
            String difficultyStr = prefs.getString(PREF_EQUATION_DIFFICULTY, "SIMPLE");
            int progress = getEquationDifficultyProgress(difficultyStr);
            difficultySeekBar.setProgress(progress);
            updateEquationExample(progress, exampleText);
            updateDifficultyLabel(progress, difficultyLabel, false);
        }
        
        // Обработчик типа задачи
        problemTypeGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.mathExpressionRadio) {
                prefs.edit().putString(PREF_PROBLEM_TYPE, "MATH_EXPRESSION").apply();
                String difficultyStr = prefs.getString(PREF_MATH_DIFFICULTY, "VERY_EASY");
                int progress = getMathDifficultyProgress(difficultyStr);
                difficultySeekBar.setProgress(progress);
                updateMathExample(progress, exampleText);
                updateDifficultyLabel(progress, difficultyLabel, false);
            } else {
                prefs.edit().putString(PREF_PROBLEM_TYPE, "EQUATION").apply();
                String difficultyStr = prefs.getString(PREF_EQUATION_DIFFICULTY, "SIMPLE");
                int progress = getEquationDifficultyProgress(difficultyStr);
                difficultySeekBar.setProgress(progress);
                updateEquationExample(progress, exampleText);
                updateDifficultyLabel(progress, difficultyLabel, false);
            }
        });
        
        // Обработчик сложности
        difficultySeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                boolean isMath = binding.mathExpressionRadio.isChecked();
                updateDifficultyLabel(progress, difficultyLabel, isMath);
                
                if (isMath) {
                    updateMathExample(progress, exampleText);
                    String difficulty = getMathDifficultyString(progress);
                    prefs.edit().putString(PREF_MATH_DIFFICULTY, difficulty).apply();
                } else {
                    updateEquationExample(progress, exampleText);
                    String difficulty = getEquationDifficultyString(progress);
                    prefs.edit().putString(PREF_EQUATION_DIFFICULTY, difficulty).apply();
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        
        // Обработчик количества задач
        problemCountPicker.setOnValueChangedListener((picker, oldVal, newVal) -> {
            prefs.edit().putInt(PREF_PROBLEM_COUNT, newVal).apply();
        });
        
        // Обработчик кнопки сохранения
        binding.saveMathSettingsButton.setOnClickListener(v -> {
            Toast.makeText(getContext(), "Настройки сохранены!", Toast.LENGTH_SHORT).show();
            // Можно добавить анимацию или другое визуальное подтверждение
        });
    }
    
    private void updateDifficultyLabel(int progress, TextView label, boolean isMath) {
        String[] mathLabels = {"Очень просто", "Сложно", "Очень тяжело", "Адский режим"};
        String[] equationLabels = {"Простые", "Средние", "Сложные", "Экстремальные"};
        
        if (isMath) {
            label.setText(mathLabels[Math.min(progress, mathLabels.length - 1)]);
        } else {
            label.setText(equationLabels[Math.min(progress, equationLabels.length - 1)]);
        }
    }
    
    private void updateMathExample(int progress, TextView exampleText) {
        String[] examples = {
            "3 + 4 =",
            "7 × 8 =",
            "(5 + 3) × 2 =",
            "√(144) + 15/3 ="
        };
        exampleText.setText(examples[Math.min(progress, examples.length - 1)]);
    }
    
    private void updateEquationExample(int progress, TextView exampleText) {
        String[] examples = {
            "2x + 3 = 11",
            "x + y = 10\n2x - y = 5",
            "x² + 2x = 15",
            "x² + y² = 25"
        };
        exampleText.setText(examples[Math.min(progress, examples.length - 1)]);
    }
    
    private int getMathDifficultyProgress(String difficulty) {
        switch (difficulty) {
            case "VERY_EASY": return 0;
            case "HARD": return 1;
            case "VERY_HARD": return 2;
            case "HELL_MODE": return 3;
            default: return 0;
        }
    }
    
    private int getEquationDifficultyProgress(String difficulty) {
        switch (difficulty) {
            case "SIMPLE": return 0;
            case "MODERATE": return 1;
            case "COMPLEX": return 2;
            case "EXTREME": return 3;
            default: return 0;
        }
    }
    
    private String getMathDifficultyString(int progress) {
        switch (progress) {
            case 0: return "VERY_EASY";
            case 1: return "HARD";
            case 2: return "VERY_HARD";
            case 3: return "HELL_MODE";
            default: return "VERY_EASY";
        }
    }
    
    private String getEquationDifficultyString(int progress) {
        switch (progress) {
            case 0: return "SIMPLE";
            case 1: return "MODERATE";
            case 2: return "COMPLEX";
            case 3: return "EXTREME";
            default: return "SIMPLE";
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}