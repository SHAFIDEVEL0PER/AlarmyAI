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
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.example.nomercy.util.LanguageHelper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Activity для настройки миссии Gemini Voice.
 * Пользователь выбирает режим и настраивает параметры через чат с Gemini.
 */
public class GeminiVoiceMissionSetupActivity extends AppCompatActivity {
    private static final String TAG = "GeminiVoiceSetup";

    // Backend server URL (настраивается в ServerSettingsActivity)
    private String serverUrl;
    private String apiKey;

    // UI элементы
    private TextView titleTextView;
    private TextView connectionStatusTextView;
    private CardView modeSelectionCard;
    private Spinner modeSpinner;
    private Spinner durationSpinner;
    private boolean isSpinnerInitialized = false;
    private ScrollView chatScrollView;
    private LinearLayout chatContainer;
    private EditText messageEditText;
    private Button sendButton;
    private Button saveButton;
    private Button cancelButton;

    // Сервисы
    private ExecutorService executorService;
    private Handler mainHandler;

    // История чата
    private List<ChatMessage> chatHistory;

    // Данные миссии
    private boolean missionConfigured = false;
    private String selectedMode = "";
    private int selectedDurationMinutes = 15;
    private String systemPrompt = "";
    private String taskConfig = "";
    private String setupHistory = "";

    // Режимы миссии
    private static final String MODE_CONVERSATION = "conversation";
    private static final String MODE_TASK = "task";
    private static final String MODE_PHRASES = "phrases";
    private static final String MODE_TRANSLATION = "translation";
    private static final String MODE_CUSTOM = "custom";

    // Режимы миссии для Spinner
    private final String[] modeOptions = {
            "Беседа на тему",
            "Задание от Gemini (загадки, уравнения, тесты)",
            "Повторение фраз",
            "Перевод слов",
            "Своё задание"
    };
    private final String[] modeValues = {
            MODE_CONVERSATION,
            MODE_TASK,
            MODE_PHRASES,
            MODE_TRANSLATION,
            MODE_CUSTOM
    };

    // Длительности
    private final String[] durationOptions = {"5 минут", "10 минут", "15 минут", "30 минут"};
    private final int[] durationValues = {5, 10, 15, 30};

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LanguageHelper.setLocale(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gemini_voice_mission_setup);

        initializeViews();
        setupServices();
        setupModeSpinner();
        setupDurationSpinner();
        setupClickListeners();
    }

    private void initializeViews() {
        titleTextView = findViewById(R.id.titleTextView);
        connectionStatusTextView = findViewById(R.id.connectionStatusTextView);
        modeSelectionCard = findViewById(R.id.modeSelectionCard);
        modeSpinner = findViewById(R.id.modeSpinner);
        durationSpinner = findViewById(R.id.durationSpinner);
        chatScrollView = findViewById(R.id.chatScrollView);
        chatContainer = findViewById(R.id.chatContainer);
        messageEditText = findViewById(R.id.messageEditText);
        sendButton = findViewById(R.id.sendButton);
        saveButton = findViewById(R.id.saveButton);
        cancelButton = findViewById(R.id.cancelButton);

        titleTextView.setText("Голосовой Gemini");
        connectionStatusTextView.setText("Выберите режим и опишите свои предпочтения в чате");

        saveButton.setEnabled(false);
    }

    private void setupServices() {
        executorService = Executors.newSingleThreadExecutor();
        mainHandler = new Handler(Looper.getMainLooper());
        chatHistory = new ArrayList<>();

        // Загружаем настройки сервера
        android.content.SharedPreferences prefs = getSharedPreferences("ServerSettings", MODE_PRIVATE);
        serverUrl = prefs.getString("serverUrl", "https://ai.no11mercy.ru");
        apiKey = prefs.getString("apiKey", "");

        Log.d(TAG, "Services initialized. Server: " + serverUrl);
    }

    private void setupModeSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, modeOptions);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        modeSpinner.setAdapter(adapter);
        modeSpinner.setSelection(0); // По умолчанию "Беседа на тему"

        modeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedMode = modeValues[position];
                String modeName = modeOptions[position];
                Log.d(TAG, "Mode selected: " + selectedMode);

                // НЕ запускаем конфигурацию при первой инициализации Spinner
                if (isSpinnerInitialized) {
                    startModeConfiguration(modeName.toLowerCase());
                } else {
                    isSpinnerInitialized = true;
                    Log.d(TAG, "Spinner initialized, skipping auto-start");
                    // Обновляем статус после выбора режима
                    connectionStatusTextView.setText("Режим выбран. Нажмите → чтобы настроить или сохраните с настройками по умолчанию");
                    saveButton.setEnabled(true);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Ничего не делаем
            }
        });
    }

    private void setupDurationSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, durationOptions);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        durationSpinner.setAdapter(adapter);
        durationSpinner.setSelection(2); // По умолчанию 15 минут

        durationSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedDurationMinutes = durationValues[position];
                Log.d(TAG, "Duration selected: " + selectedDurationMinutes + " minutes");
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedDurationMinutes = 15;
            }
        });
    }

    private void setupClickListeners() {
        sendButton.setOnClickListener(v -> sendMessage());

        saveButton.setOnClickListener(v -> {
            if (missionConfigured) {
                saveMission();
            } else {
                Toast.makeText(this, "Сначала завершите настройку", Toast.LENGTH_SHORT).show();
            }
        });

        cancelButton.setOnClickListener(v -> {
            setResult(RESULT_CANCELED);
            finish();
        });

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

    /**
     * Начать конфигурацию выбранного режима
     */
    private void startModeConfiguration(String modeDescription) {
        Log.d(TAG, "Starting configuration for mode: " + selectedMode);

        connectionStatusTextView.setText("Подключение к Gemini...");
        connectionStatusTextView.setTextColor(getColor(android.R.color.holo_orange_light));

        // Очищаем чат
        chatContainer.removeAllViews();
        chatHistory.clear();

        // Формируем системный промпт для настройки
        String setupPrompt = getSetupPromptForMode(selectedMode);

        // Отправляем системный промпт
        sendGeminiMessage(setupPrompt, new GeminiCallback() {
            @Override
            public void onSuccess(String response) {
                mainHandler.post(() -> {
                    connectionStatusTextView.setText("Настройка режима: " + modeDescription);
                    connectionStatusTextView.setTextColor(getColor(android.R.color.holo_green_light));
                    addChatMessage(response, true);
                });
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Error sending setup prompt: " + error);
                mainHandler.post(() -> {
                    connectionStatusTextView.setText("Ошибка подключения к Gemini");
                    connectionStatusTextView.setTextColor(getColor(android.R.color.holo_red_light));
                    addChatMessage("Ошибка: " + error, true);
                });
            }
        });
    }

    /**
     * Получить системный промпт для режима
     */
    private String getSetupPromptForMode(String mode) {
        String basePrompt = "Ты - помощник для настройки голосового AI-будильника. " +
                "Твоя задача - помочь пользователю настроить параметры голосовой миссии. " +
                "Задавай уточняющие вопросы и собирай информацию. " +
                "Когда настройка завершена, напиши 'НАСТРОЙКИ СОХРАНЕНЫ' и кратко опиши что будет делать агент.\n\n";

        switch (mode) {
            case MODE_CONVERSATION:
                return basePrompt + "Пользователь выбрал режим 'Беседа на тему'. " +
                        "Спроси на какую тему пользователь хочет вести беседу с голосовым ассистентом утром. " +
                        "Можно предложить варианты: новости, погода, планы на день, мотивация, обучение.";

            case MODE_TASK:
                return basePrompt + "Пользователь выбрал режим 'Задание от Gemini'. " +
                        "Спроси какой тип заданий предпочитает:\n" +
                        "1. Загадки\n" +
                        "2. Математика (легкая/средняя/сложная)\n" +
                        "3. Викторина (история/наука/общие знания)\n" +
                        "4. Логические задачи\n" +
                        "Также спроси сколько заданий нужно решить для отключения будильника (3-10).";

            case MODE_PHRASES:
                return basePrompt + "Пользователь выбрал режим 'Повторение фраз'. " +
                        "Спроси какие фразы нужно повторять:\n" +
                        "1. Мотивационные аффирмации\n" +
                        "2. Фразы на английском языке\n" +
                        "3. Пользовательские фразы\n" +
                        "Также спроси сколько раз нужно повторить каждую фразу.";

            case MODE_TRANSLATION:
                return basePrompt + "Пользователь выбрал режим 'Перевод слов'. " +
                        "Спроси:\n" +
                        "1. Направление перевода (английский → русский или русский → английский)\n" +
                        "2. Уровень сложности слов (базовый/средний/продвинутый)\n" +
                        "3. Тематику слов (общие/бизнес/путешествия/IT)\n" +
                        "4. Сколько слов нужно перевести для отключения будильника (5-20)";

            case MODE_CUSTOM:
                return basePrompt + "Пользователь выбрал режим 'Своё задание'. " +
                        "Попроси подробно описать что должен делать голосовой ассистент. " +
                        "Задавай столько уточняющих вопросов, сколько нужно для полного понимания задачи. " +
                        "Убедись что понял: условия завершения миссии, что должен говорить ассистент, " +
                        "как проверять ответы пользователя.";

            default:
                return basePrompt + "Помоги настроить голосовую миссию.";
        }
    }

    private void sendMessage() {
        String message = messageEditText.getText().toString().trim();
        if (message.isEmpty()) return;

        addChatMessage(message, false);
        messageEditText.setText("");

        sendGeminiMessage(message, new GeminiCallback() {
            @Override
            public void onSuccess(String response) {
                Log.d(TAG, "Received response: " + response);
                mainHandler.post(() -> {
                    addChatMessage(response, true);

                    // Проверяем завершена ли настройка
                    if (response.toUpperCase().contains("НАСТРОЙКИ СОХРАНЕНЫ")) {
                        parseAndSaveConfiguration(response);
                        missionConfigured = true;
                        saveButton.setEnabled(true);

                        Toast.makeText(GeminiVoiceMissionSetupActivity.this,
                                "Настройка завершена! Можете сохранить миссию.",
                                Toast.LENGTH_LONG).show();
                    }
                });
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "Error: " + error);
                mainHandler.post(() -> {
                    addChatMessage("Ошибка: " + error, true);
                });
            }
        });
    }

    /**
     * Парсинг и сохранение конфигурации из ответа GPT
     */
    private void parseAndSaveConfiguration(String response) {
        // Генерируем системный промпт для Gemini на основе настройки
        systemPrompt = generateGeminiSystemPrompt(selectedMode, response);

        // Сохраняем конфигурацию как JSON
        try {
            JSONObject config = new JSONObject();
            config.put("mode", selectedMode);
            config.put("duration_minutes", selectedDurationMinutes);
            config.put("setup_response", response);
            taskConfig = config.toString();
        } catch (JSONException e) {
            Log.e(TAG, "Error creating config JSON", e);
            taskConfig = "";
        }

        Log.d(TAG, "Configuration saved. Mode: " + selectedMode + ", Duration: " + selectedDurationMinutes);
    }

    /**
     * Генерация системного промпта для Gemini на основе выбранного режима
     */
    private String generateGeminiSystemPrompt(String mode, String setupResponse) {
        String basePrompt = "Ты - голосовой ассистент для пробуждения. " +
                "Говори на русском языке. Будь дружелюбным но настойчивым. " +
                "Твоя задача - помочь пользователю проснуться. ";

        switch (mode) {
            case MODE_CONVERSATION:
                return basePrompt + "Веди беседу с пользователем на выбранную тему. " +
                        "Задавай интересные вопросы, поддерживай разговор. " +
                        "Длительность беседы: " + selectedDurationMinutes + " минут. " +
                        "Когда время истечёт, скажи 'Отлично поговорили! Миссия выполнена.' " +
                        "Контекст настройки: " + setupResponse;

            case MODE_TASK:
                return basePrompt + "Давай пользователю задания и проверяй ответы. " +
                        "После каждого правильного ответа хвали и переходи к следующему. " +
                        "При неправильном ответе объясни и дай ещё попытку. " +
                        "Когда все задания выполнены, скажи 'МИССИЯ ВЫПОЛНЕНА'. " +
                        "Контекст настройки: " + setupResponse;

            case MODE_PHRASES:
                return basePrompt + "Произноси фразы для повторения пользователем. " +
                        "Слушай ответ и проверяй правильность. " +
                        "Хвали за правильное произношение, исправляй ошибки. " +
                        "Когда все фразы повторены, скажи 'МИССИЯ ВЫПОЛНЕНА'. " +
                        "Контекст настройки: " + setupResponse;

            case MODE_TRANSLATION:
                return basePrompt + "Называй слова для перевода. " +
                        "Проверяй правильность перевода. " +
                        "При ошибке называй правильный перевод и проси повторить. " +
                        "Когда все слова переведены, скажи 'МИССИЯ ВЫПОЛНЕНА'. " +
                        "Контекст настройки: " + setupResponse;

            case MODE_CUSTOM:
                return basePrompt + "Выполняй задание согласно настройкам пользователя. " +
                        "Когда задание выполнено, скажи 'МИССИЯ ВЫПОЛНЕНА'. " +
                        "Инструкции от пользователя: " + setupResponse;

            default:
                return basePrompt + "Помоги пользователю проснуться. " + setupResponse;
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
            Toast.makeText(this, "Настройка не завершена", Toast.LENGTH_SHORT).show();
            return;
        }

        // Сериализуем историю чата
        setupHistory = serializeChatHistory();

        Intent resultIntent = new Intent();
        resultIntent.putExtra("geminiVoiceMode", selectedMode);
        resultIntent.putExtra("geminiVoiceDurationMinutes", selectedDurationMinutes);
        resultIntent.putExtra("geminiVoiceSystemPrompt", systemPrompt);
        resultIntent.putExtra("geminiVoiceTaskConfig", taskConfig);
        resultIntent.putExtra("geminiVoiceSetupHistory", setupHistory);
        resultIntent.putExtra("missionConfigured", true);

        setResult(RESULT_OK, resultIntent);
        finish();
    }

    /**
     * Сериализация истории чата в JSON
     */
    private String serializeChatHistory() {
        try {
            JSONArray historyArray = new JSONArray();
            for (ChatMessage msg : chatHistory) {
                JSONObject msgObj = new JSONObject();
                msgObj.put("role", msg.role);
                msgObj.put("text", msg.text);
                historyArray.put(msgObj);
            }
            return historyArray.toString();
        } catch (JSONException e) {
            Log.e(TAG, "Error serializing chat history", e);
            return "[]";
        }
    }

    /**
     * Отправка сообщения через Backend сервер
     */
    private void sendGeminiMessage(String userMessage, GeminiCallback callback) {
        executorService.execute(() -> {
            try {
                // Добавляем сообщение в историю
                chatHistory.add(new ChatMessage("user", userMessage));

                // Создаём запрос для backend
                JSONObject requestBody = buildBackendRequest();

                Log.d(TAG, "Sending request to backend: " + serverUrl);

                // Отправляем HTTP запрос к backend
                URL url = new URL(serverUrl + "/api/v1/gemini-chat");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");

                // Добавляем API key если есть
                if (apiKey != null && !apiKey.isEmpty()) {
                    conn.setRequestProperty("X-API-Key", apiKey);
                }

                conn.setDoOutput(true);
                conn.setConnectTimeout(30000);
                conn.setReadTimeout(30000);

                // Отправляем тело запроса
                try (OutputStream os = conn.getOutputStream()) {
                    byte[] input = requestBody.toString().getBytes(StandardCharsets.UTF_8);
                    os.write(input, 0, input.length);
                }

                // Читаем ответ
                int responseCode = conn.getResponseCode();
                Log.d(TAG, "Backend response code: " + responseCode);

                if (responseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader br = new BufferedReader(
                            new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        response.append(line);
                    }
                    br.close();

                    String responseText = parseBackendResponse(response.toString());

                    // Добавляем ответ в историю
                    chatHistory.add(new ChatMessage("model", responseText));

                    callback.onSuccess(responseText);
                } else {
                    BufferedReader br = new BufferedReader(
                            new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8));
                    StringBuilder errorResponse = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        errorResponse.append(line);
                    }
                    br.close();

                    Log.e(TAG, "Backend error: " + errorResponse.toString());
                    callback.onError("HTTP " + responseCode + ": " + errorResponse.toString());
                }

                conn.disconnect();

            } catch (Exception e) {
                Log.e(TAG, "Error calling backend", e);
                callback.onError("Ошибка связи с сервером: " + e.getMessage());
            }
        });
    }

    /**
     * Построение запроса к Backend серверу
     */
    private JSONObject buildBackendRequest() throws JSONException {
        JSONObject request = new JSONObject();

        // Создаём массив history
        JSONArray history = new JSONArray();

        for (ChatMessage msg : chatHistory) {
            JSONObject msgObj = new JSONObject();
            msgObj.put("role", msg.role);
            msgObj.put("text", msg.text);
            history.put(msgObj);
        }

        request.put("history", history);

        return request;
    }

    /**
     * Парсинг ответа от Backend сервера
     */
    private String parseBackendResponse(String jsonResponse) throws JSONException {
        JSONObject response = new JSONObject(jsonResponse);
        return response.optString("response", "Ошибка парсинга ответа");
    }

    /**
     * Callback интерфейс для Gemini API
     */
    private interface GeminiCallback {
        void onSuccess(String response);
        void onError(String error);
    }

    /**
     * Класс для хранения сообщений чата
     */
    private static class ChatMessage {
        String role; // "user" или "model"
        String text;

        ChatMessage(String role, String text) {
            this.role = role;
            this.text = text;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
        }
    }
}
