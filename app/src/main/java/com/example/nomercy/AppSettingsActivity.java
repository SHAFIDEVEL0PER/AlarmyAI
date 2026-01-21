package com.example.nomercy;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

import com.example.nomercy.service.PowerMenuBlockService;
import com.example.nomercy.util.AppSettings;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.List;

/**
 * Activity для управления глобальными настройками приложения:
 * - Защита от перезагрузки (boot protection)
 * - Блокировка меню выключения (power menu block)
 */
public class AppSettingsActivity extends AppCompatActivity {
    private static final String TAG = "AppSettingsActivity";

    private SwitchMaterial bootProtectionSwitch;
    private SwitchMaterial powerMenuBlockSwitch;
    private LinearLayout accessibilityWarning;
    private Button openAccessibilitySettingsButton;

    private AppSettings appSettings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_app_settings);

        appSettings = AppSettings.getInstance(this);

        initViews();
        setupListeners();
        loadSettings();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Обновляем состояние при возврате из настроек
        updateAccessibilityWarningVisibility();
    }

    private void initViews() {
        ImageButton backButton = findViewById(R.id.backButton);
        bootProtectionSwitch = findViewById(R.id.bootProtectionSwitch);
        powerMenuBlockSwitch = findViewById(R.id.powerMenuBlockSwitch);
        accessibilityWarning = findViewById(R.id.accessibilityWarning);
        openAccessibilitySettingsButton = findViewById(R.id.openAccessibilitySettingsButton);

        backButton.setOnClickListener(v -> finish());
    }

    private void setupListeners() {
        bootProtectionSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            appSettings.setBootProtectionEnabled(isChecked);
            Log.d(TAG, "Boot protection enabled: " + isChecked);
        });

        powerMenuBlockSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked && !isAccessibilityServiceEnabled()) {
                // Показываем предупреждение и откатываем переключатель
                powerMenuBlockSwitch.setChecked(false);
                accessibilityWarning.setVisibility(View.VISIBLE);
                return;
            }

            appSettings.setPowerMenuBlockEnabled(isChecked);
            Log.d(TAG, "Power menu block enabled: " + isChecked);
            updateAccessibilityWarningVisibility();
        });

        openAccessibilitySettingsButton.setOnClickListener(v -> {
            openAccessibilitySettings();
        });
    }

    private void loadSettings() {
        bootProtectionSwitch.setChecked(appSettings.isBootProtectionEnabled());
        powerMenuBlockSwitch.setChecked(appSettings.isPowerMenuBlockEnabled());
        updateAccessibilityWarningVisibility();
    }

    private void updateAccessibilityWarningVisibility() {
        boolean serviceEnabled = isAccessibilityServiceEnabled();

        if (powerMenuBlockSwitch.isChecked() && !serviceEnabled) {
            // Если настройка включена, но сервис выключен - показываем предупреждение
            accessibilityWarning.setVisibility(View.VISIBLE);
            // Автоматически отключаем настройку
            powerMenuBlockSwitch.setChecked(false);
            appSettings.setPowerMenuBlockEnabled(false);
        } else if (!serviceEnabled && appSettings.isPowerMenuBlockEnabled()) {
            // Сервис был выключен извне
            accessibilityWarning.setVisibility(View.VISIBLE);
            powerMenuBlockSwitch.setChecked(false);
            appSettings.setPowerMenuBlockEnabled(false);
        } else {
            accessibilityWarning.setVisibility(View.GONE);
        }
    }

    /**
     * Проверяет, включен ли наш AccessibilityService
     */
    private boolean isAccessibilityServiceEnabled() {
        AccessibilityManager am = (AccessibilityManager) getSystemService(Context.ACCESSIBILITY_SERVICE);
        if (am == null) return false;

        List<AccessibilityServiceInfo> enabledServices =
                am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_GENERIC);

        for (AccessibilityServiceInfo service : enabledServices) {
            String serviceId = service.getId();
            if (serviceId != null && serviceId.contains(getPackageName()) &&
                    serviceId.contains("PowerMenuBlockService")) {
                return true;
            }
        }

        return false;
    }

    /**
     * Открывает системные настройки специальных возможностей
     */
    private void openAccessibilitySettings() {
        Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
        startActivity(intent);
    }
}
