package com.example.nomercy.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Build;
import android.util.Log;

import java.util.Locale;

/**
 * Хелпер для управления языком приложения.
 * Использует Device Encrypted Storage для совместимости с Direct Boot.
 */
public class LanguageHelper {

    private static final String TAG = "LanguageHelper";
    private static final String PREFS_NAME = "language_prefs_device";
    private static final String LANGUAGE_KEY = "selected_language";

    public static final String LANGUAGE_ENGLISH = "en";
    public static final String LANGUAGE_RUSSIAN = "ru";

    /**
     * Применить язык к контексту
     */
    public static Context setLocale(Context context, String language) {
        Locale locale = new Locale(language);
        Locale.setDefault(locale);

        Resources resources = context.getResources();
        Configuration config = resources.getConfiguration();
        config.setLocale(locale);

        return context.createConfigurationContext(config);
    }

    /**
     * Применить сохраненный язык к контексту
     */
    public static Context setLocale(Context context) {
        String language = getPersistedLanguage(context);
        return setLocale(context, language);
    }

    /**
     * Сохранить выбранный язык.
     * Использует Device Encrypted Storage для доступности при Direct Boot.
     */
    public static void persistLanguage(Context context, String language) {
        SharedPreferences prefs = getDeviceProtectedPrefs(context);
        prefs.edit().putString(LANGUAGE_KEY, language).commit();
        Log.d(TAG, "Language persisted: " + language);
    }

    /**
     * Получить сохраненный язык.
     * Использует Device Encrypted Storage для доступности при Direct Boot.
     */
    public static String getPersistedLanguage(Context context) {
        try {
            SharedPreferences prefs = getDeviceProtectedPrefs(context);
            return prefs.getString(LANGUAGE_KEY, LANGUAGE_ENGLISH);
        } catch (Exception e) {
            Log.w(TAG, "Failed to get persisted language, using default", e);
            return LANGUAGE_ENGLISH;
        }
    }

    /**
     * Получить Device Encrypted SharedPreferences.
     * Доступны даже до разблокировки устройства.
     */
    private static SharedPreferences getDeviceProtectedPrefs(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            Context deviceContext = context.createDeviceProtectedStorageContext();
            return deviceContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        } else {
            return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        }
    }

    /**
     * Получить текущий язык системы
     */
    public static String getCurrentLanguage(Context context) {
        return context.getResources().getConfiguration().locale.getLanguage();
    }

    /**
     * Проверить, поддерживается ли язык
     */
    public static boolean isSupportedLanguage(String language) {
        return LANGUAGE_ENGLISH.equals(language) || LANGUAGE_RUSSIAN.equals(language);
    }
} 