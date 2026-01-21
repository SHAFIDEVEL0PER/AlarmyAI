package com.example.nomercy.service;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaRecorder;
import android.util.Base64;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import okio.ByteString;

/**
 * Сервис для голосового взаимодействия с Gemini Live API через backend сервер.
 * Использует WebSocket для real-time аудио стриминга.
 */
public class GeminiVoiceService {
    private static final String TAG = "GeminiVoiceService";

    // URL сервера по умолчанию (тот же что и в BackendApiService)
    private static final String DEFAULT_SERVER_URL = "https://ai.no11mercy.ru";

    // Настройки аудио (Gemini использует 24000 Hz для выходного аудио)
    private static final int SAMPLE_RATE = 16000;  // Для записи микрофона
    private static final int GEMINI_SAMPLE_RATE = 24000;  // Для воспроизведения от Gemini
    private static final int CHANNEL_CONFIG_IN = AudioFormat.CHANNEL_IN_MONO;
    private static final int CHANNEL_CONFIG_OUT = AudioFormat.CHANNEL_OUT_MONO;
    private static final int AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT;
    private static final int BUFFER_SIZE = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG_IN, AUDIO_FORMAT);

    // Таймауты
    private static final int SILENCE_TIMEOUT_MS = 30000; // 30 секунд тишины = громкий сигнал
    private static final int SESSION_TIMEOUT_MINUTES = 30; // Максимальная длительность сессии

    private final Context context;
    private final ExecutorService executor;
    private final OkHttpClient httpClient;

    // WebSocket
    private WebSocket webSocket;
    private boolean isSessionActive = false;

    // Аудио
    private AudioRecord audioRecord;
    private AudioTrack audioTrack;
    private final Object audioTrackLock = new Object();  // Отдельная блокировка для AudioTrack
    private final java.util.concurrent.BlockingQueue<byte[]> audioQueue = new java.util.concurrent.LinkedBlockingQueue<>();
    private Thread audioPlaybackThread;
    private boolean isRecording = false;
    private boolean isPlaying = false;

    // Таймеры
    private long lastUserSpeechTime = 0;
    private long sessionStartTime = 0;
    private int sessionDurationMinutes = 15;

    // Callback
    private GeminiVoiceCallback callback;

    /**
     * Конфигурация голосовой сессии
     */
    public static class VoiceSessionConfig {
        public final String mode;           // "conversation", "task", "phrases", "translation", "custom"
        public final int durationMinutes;   // 5, 10, 15, 30
        public final String systemPrompt;   // Системный промпт
        public final String taskConfig;     // JSON конфигурация задачи
        public final String language;       // "ru"

        public VoiceSessionConfig(String mode, int durationMinutes, String systemPrompt,
                                  String taskConfig, String language) {
            this.mode = mode;
            this.durationMinutes = durationMinutes;
            this.systemPrompt = systemPrompt;
            this.taskConfig = taskConfig;
            this.language = language;
        }

        public JSONObject toJson() throws JSONException {
            JSONObject json = new JSONObject();
            json.put("mode", mode);
            json.put("duration_minutes", durationMinutes);
            json.put("system_prompt", systemPrompt);
            json.put("task_config", taskConfig);
            json.put("language", language);
            json.put("voice_name", "Charon"); // Мужской твёрдый голос
            return json;
        }
    }

    /**
     * Callback интерфейс для событий голосовой сессии
     */
    public interface GeminiVoiceCallback {
        void onSessionStarted();
        void onGeminiSpeaking(String text);
        void onGeminiAudioReceived(byte[] audioData);
        void onUserSpeechRecognized(String text);
        void onMissionComplete();
        void onError(String error);
        void onSilenceTimeout();  // Пользователь молчит слишком долго
        void onSessionEnded(String reason);
    }

    public GeminiVoiceService(@NonNull Context context) {
        this.context = context.getApplicationContext();
        this.executor = Executors.newFixedThreadPool(3);
        this.httpClient = new OkHttpClient.Builder()
                .readTimeout(SESSION_TIMEOUT_MINUTES, TimeUnit.MINUTES)
                .writeTimeout(30, TimeUnit.SECONDS)
                .pingInterval(30, TimeUnit.SECONDS)
                .build();
    }

    /**
     * Получить URL backend сервера из настроек
     */
    private String getServerUrl() {
        // Используем те же настройки что и BackendApiService
        SharedPreferences prefs = context.getSharedPreferences("nomercy_backend_prefs", Context.MODE_PRIVATE);
        String serverUrl = prefs.getString("backend_server_url", DEFAULT_SERVER_URL);

        if (serverUrl == null || serverUrl.trim().isEmpty()) {
            serverUrl = DEFAULT_SERVER_URL;
        }

        Log.d(TAG, "Server URL from prefs: " + serverUrl);

        // Преобразуем HTTP в WS
        String wsUrl;
        if (serverUrl.startsWith("https://")) {
            wsUrl = serverUrl.replace("https://", "wss://") + "/ws/gemini-voice";
        } else if (serverUrl.startsWith("http://")) {
            wsUrl = serverUrl.replace("http://", "ws://") + "/ws/gemini-voice";
        } else {
            wsUrl = "ws://" + serverUrl + "/ws/gemini-voice";
        }

        Log.d(TAG, "WebSocket URL: " + wsUrl);
        return wsUrl;
    }

    /**
     * Получить API ключ из настроек (опционально)
     */
    @Nullable
    private String getApiKey() {
        // Используем те же настройки что и BackendApiService
        SharedPreferences prefs = context.getSharedPreferences("nomercy_backend_prefs", Context.MODE_PRIVATE);
        return prefs.getString("backend_api_key", null);
    }

    /**
     * Начать голосовую сессию с Gemini
     */
    public void startSession(@NonNull VoiceSessionConfig config, @NonNull GeminiVoiceCallback callback) {
        this.callback = callback;
        this.sessionDurationMinutes = config.durationMinutes;

        String wsUrl = getServerUrl();
        Log.d(TAG, "Starting voice session with URL: " + wsUrl);

        executor.execute(() -> {
            try {
                Request.Builder requestBuilder = new Request.Builder().url(wsUrl);

                // Добавляем API ключ если есть
                String apiKey = getApiKey();
                if (apiKey != null && !apiKey.isEmpty()) {
                    requestBuilder.addHeader("X-API-Key", apiKey);
                }

                Request request = requestBuilder.build();

                webSocket = httpClient.newWebSocket(request, new WebSocketListener() {
                    @Override
                    public void onOpen(@NonNull WebSocket webSocket, @NonNull Response response) {
                        Log.d(TAG, "WebSocket connected");
                        isSessionActive = true;
                        sessionStartTime = System.currentTimeMillis();
                        lastUserSpeechTime = System.currentTimeMillis();

                        // Отправляем конфигурацию сессии
                        try {
                            JSONObject message = new JSONObject();
                            message.put("type", "config");
                            message.put("config", config.toJson());
                            webSocket.send(message.toString());
                            Log.d(TAG, "Session config sent: " + message.toString());
                        } catch (JSONException e) {
                            Log.e(TAG, "Error creating config JSON", e);
                            callback.onError("Ошибка конфигурации: " + e.getMessage());
                        }

                        // Запускаем мониторинг тишины
                        startSilenceMonitor();
                    }

                    @Override
                    public void onMessage(@NonNull WebSocket webSocket, @NonNull String text) {
                        Log.d(TAG, "Received text message: " + text);
                        Log.d(TAG, "Session active: " + isSessionActive + ", Message time: " + System.currentTimeMillis());
                        handleTextMessage(text);
                    }

                    @Override
                    public void onMessage(@NonNull WebSocket webSocket, @NonNull ByteString bytes) {
                        Log.d(TAG, "Received binary message: " + bytes.size() + " bytes");
                        // Аудио данные от Gemini
                        byte[] audioData = bytes.toByteArray();
                        playAudio(audioData);
                        callback.onGeminiAudioReceived(audioData);
                    }

                    @Override
                    public void onClosing(@NonNull WebSocket webSocket, int code, @NonNull String reason) {
                        Log.d(TAG, "WebSocket closing: " + code + " - " + reason);
                        isSessionActive = false;
                        callback.onSessionEnded(reason);
                    }

                    @Override
                    public void onClosed(@NonNull WebSocket webSocket, int code, @NonNull String reason) {
                        Log.d(TAG, "WebSocket closed: " + code + " - " + reason);
                        isSessionActive = false;
                    }

                    @Override
                    public void onFailure(@NonNull WebSocket webSocket, @NonNull Throwable t, @Nullable Response response) {
                        Log.e(TAG, "WebSocket error", t);
                        isSessionActive = false;
                        callback.onError("Ошибка подключения: " + t.getMessage());
                    }
                });

            } catch (Exception e) {
                Log.e(TAG, "Error starting session", e);
                callback.onError("Ошибка запуска сессии: " + e.getMessage());
            }
        });
    }

    /**
     * Обработка текстового сообщения от сервера
     */
    private void handleTextMessage(String text) {
        try {
            JSONObject json = new JSONObject(text);
            String type = json.optString("type", "");

            switch (type) {
                case "ready":
                    Log.d(TAG, "Session ready (recording will start manually via push-to-talk)");
                    callback.onSessionStarted();
                    // НЕ запускаем запись автоматически - теперь используется push-to-talk
                    break;

                case "transcript":
                    // Транскрипция от Gemini или пользователя
                    String role = json.optString("role", "");
                    String transcriptText = json.optString("text", "");

                    if ("model".equals(role) || "assistant".equals(role)) {
                        callback.onGeminiSpeaking(transcriptText);
                    } else if ("user".equals(role)) {
                        lastUserSpeechTime = System.currentTimeMillis();
                        callback.onUserSpeechRecognized(transcriptText);
                    }
                    break;

                case "audio":
                    // Аудио данные от Gemini (base64)
                    String audioBase64 = json.optString("data", "");
                    if (!audioBase64.isEmpty()) {
                        byte[] audioData = Base64.decode(audioBase64, Base64.DEFAULT);
                        playAudio(audioData);
                        callback.onGeminiAudioReceived(audioData);
                    }
                    break;

                case "error":
                    String error = json.optString("error", "Неизвестная ошибка");
                    Log.e(TAG, "Server error: " + error);
                    callback.onError(error);
                    break;

                case "end":
                    Log.d(TAG, "Session ended by server");
                    callback.onSessionEnded("Server ended session");
                    endSession();
                    break;

                default:
                    Log.w(TAG, "Unknown message type: " + type);
            }

        } catch (JSONException e) {
            Log.e(TAG, "Error parsing message", e);
        }
    }

    /**
     * Начать запись аудио с микрофона
     */
    public void startRecording() {
        if (isRecording) {
            Log.w(TAG, "Already recording");
            return;
        }

        executor.execute(() -> {
            try {
                audioRecord = new AudioRecord(
                        MediaRecorder.AudioSource.MIC,
                        SAMPLE_RATE,
                        CHANNEL_CONFIG_IN,
                        AUDIO_FORMAT,
                        BUFFER_SIZE * 2
                );

                if (audioRecord.getState() != AudioRecord.STATE_INITIALIZED) {
                    Log.e(TAG, "AudioRecord initialization failed");
                    callback.onError("Ошибка инициализации микрофона");
                    return;
                }

                audioRecord.startRecording();
                isRecording = true;
                Log.d(TAG, "Recording started");

                byte[] buffer = new byte[BUFFER_SIZE];

                while (isRecording && isSessionActive) {
                    int bytesRead = audioRecord.read(buffer, 0, buffer.length);
                    if (bytesRead > 0 && webSocket != null) {
                        // Отправляем аудио данные на сервер в формате JSON
                        try {
                            byte[] audioChunk = new byte[bytesRead];
                            System.arraycopy(buffer, 0, audioChunk, 0, bytesRead);
                            String audioBase64 = Base64.encodeToString(audioChunk, Base64.NO_WRAP);

                            JSONObject message = new JSONObject();
                            message.put("type", "audio");
                            message.put("data", audioBase64);
                            webSocket.send(message.toString());
                        } catch (JSONException e) {
                            Log.e(TAG, "Error encoding audio", e);
                        }
                    }
                }

                Log.d(TAG, "Recording stopped");

            } catch (Exception e) {
                Log.e(TAG, "Recording error", e);
                callback.onError("Ошибка записи: " + e.getMessage());
            } finally {
                if (audioRecord != null) {
                    try {
                        if (audioRecord.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) {
                            audioRecord.stop();
                        }
                        audioRecord.release();
                    } catch (Exception e) {
                        Log.e(TAG, "Error releasing AudioRecord", e);
                    }
                    audioRecord = null;
                }
            }
        });
    }

    /**
     * Остановить запись аудио
     */
    public void stopRecording() {
        Log.d(TAG, "Stopping audio recording");
        isRecording = false;
    }

    /**
     * Воспроизвести аудио от Gemini (добавить в очередь)
     */
    private void playAudio(byte[] audioData) {
        if (audioData == null || audioData.length == 0) {
            Log.w(TAG, "Empty audio data received");
            return;
        }

        // Запускаем поток воспроизведения если ещё не запущен
        if (audioPlaybackThread == null || !audioPlaybackThread.isAlive()) {
            startAudioPlaybackThread();
        }

        // Просто добавляем данные в очередь - без блокировки!
        try {
            audioQueue.offer(audioData);  // Non-blocking add
        } catch (Exception e) {
            Log.e(TAG, "Error adding audio to queue", e);
        }
    }

    /**
     * Запустить выделенный поток для воспроизведения аудио
     */
    private void startAudioPlaybackThread() {
        synchronized (audioTrackLock) {
            if (audioPlaybackThread != null && audioPlaybackThread.isAlive()) {
                return;  // Уже запущен
            }

            audioPlaybackThread = new Thread(() -> {
                try {
                    // Инициализируем AudioTrack один раз
                    int minBufferSize = AudioTrack.getMinBufferSize(
                            GEMINI_SAMPLE_RATE,
                            CHANNEL_CONFIG_OUT,
                            AUDIO_FORMAT
                    );

                    int bufferSize = minBufferSize * 8;

                    audioTrack = new AudioTrack(
                            AudioManager.STREAM_ALARM,
                            GEMINI_SAMPLE_RATE,
                            CHANNEL_CONFIG_OUT,
                            AUDIO_FORMAT,
                            bufferSize,
                            AudioTrack.MODE_STREAM
                    );

                    if (audioTrack.getState() != AudioTrack.STATE_INITIALIZED) {
                        Log.e(TAG, "AudioTrack initialization failed");
                        return;
                    }

                    audioTrack.play();
                    Log.d(TAG, "AudioTrack playback thread started (sample rate: " + GEMINI_SAMPLE_RATE + " Hz, buffer: " + bufferSize + " bytes)");

                    // Основной цикл воспроизведения
                    while (isSessionActive || !audioQueue.isEmpty()) {
                        try {
                            // Берём данные из очереди (блокируется если пусто)
                            byte[] audioData = audioQueue.poll(100, java.util.concurrent.TimeUnit.MILLISECONDS);

                            if (audioData != null) {
                                int bytesWritten = audioTrack.write(audioData, 0, audioData.length);

                                if (bytesWritten < 0) {
                                    Log.e(TAG, "Error writing audio data: " + bytesWritten);
                                } else {
                                    Log.d(TAG, "Written " + bytesWritten + "/" + audioData.length + " bytes to AudioTrack");
                                }
                            }
                        } catch (InterruptedException e) {
                            Log.d(TAG, "Audio playback thread interrupted");
                            break;
                        }
                    }

                } catch (Exception e) {
                    Log.e(TAG, "Error in audio playback thread", e);
                } finally {
                    // Очищаем ресурсы
                    synchronized (audioTrackLock) {
                        if (audioTrack != null) {
                            try {
                                audioTrack.stop();
                                audioTrack.release();
                                Log.d(TAG, "AudioTrack released in playback thread");
                            } catch (Exception e) {
                                Log.e(TAG, "Error releasing AudioTrack", e);
                            }
                            audioTrack = null;
                        }
                    }
                }
            }, "AudioPlaybackThread");

            audioPlaybackThread.start();
        }
    }

    /**
     * Мониторинг тишины пользователя
     */
    private void startSilenceMonitor() {
        executor.execute(() -> {
            while (isSessionActive) {
                try {
                    Thread.sleep(1000);

                    long silenceDuration = System.currentTimeMillis() - lastUserSpeechTime;

                    if (silenceDuration > SILENCE_TIMEOUT_MS) {
                        Log.w(TAG, "Silence timeout reached: " + silenceDuration + "ms");
                        callback.onSilenceTimeout();
                        lastUserSpeechTime = System.currentTimeMillis(); // Сбрасываем таймер
                    }

                    // Проверяем общую длительность сессии
                    long sessionDuration = System.currentTimeMillis() - sessionStartTime;
                    if (sessionDuration > sessionDurationMinutes * 60 * 1000L) {
                        Log.d(TAG, "Session duration limit reached");
                        endSession();
                        break;
                    }

                } catch (InterruptedException e) {
                    break;
                }
            }
        });
    }

    /**
     * Обновить время последней речи пользователя (сбросить таймер тишины)
     */
    public void resetSilenceTimer() {
        lastUserSpeechTime = System.currentTimeMillis();
    }

    /**
     * Отправить текстовое сообщение (для отладки)
     */
    public void sendTextMessage(String text) {
        if (webSocket != null && isSessionActive) {
            try {
                JSONObject message = new JSONObject();
                message.put("action", "user_text");
                message.put("text", text);
                webSocket.send(message.toString());
            } catch (JSONException e) {
                Log.e(TAG, "Error sending text message", e);
            }
        }
    }

    /**
     * Завершить сессию
     */
    public void endSession() {
        Log.d(TAG, "Ending voice session");
        isSessionActive = false;
        isRecording = false;

        if (webSocket != null) {
            try {
                JSONObject endMessage = new JSONObject();
                endMessage.put("type", "end");
                webSocket.send(endMessage.toString());
            } catch (JSONException e) {
                Log.e(TAG, "Error sending end message", e);
            }
            webSocket.close(1000, "Session ended");
            webSocket = null;
        }

        if (audioRecord != null) {
            try {
                audioRecord.stop();
                audioRecord.release();
            } catch (Exception e) {
                Log.e(TAG, "Error releasing AudioRecord", e);
            }
            audioRecord = null;
        }

        // Останавливаем поток воспроизведения
        if (audioPlaybackThread != null && audioPlaybackThread.isAlive()) {
            try {
                audioPlaybackThread.interrupt();
                audioPlaybackThread.join(2000);  // Ждём до 2 секунд
                Log.d(TAG, "Audio playback thread stopped");
            } catch (InterruptedException e) {
                Log.e(TAG, "Error stopping audio playback thread", e);
            }
        }

        // Очищаем очередь
        audioQueue.clear();
        Log.d(TAG, "Audio queue cleared");
    }

    /**
     * Проверить активна ли сессия
     */
    public boolean isSessionActive() {
        return isSessionActive;
    }

    /**
     * Получить оставшееся время сессии в секундах
     */
    public int getRemainingTimeSeconds() {
        if (!isSessionActive || sessionStartTime == 0) {
            return 0;
        }
        long elapsed = System.currentTimeMillis() - sessionStartTime;
        long totalMs = sessionDurationMinutes * 60 * 1000L;
        long remaining = totalMs - elapsed;
        return Math.max(0, (int) (remaining / 1000));
    }

    /**
     * Освободить ресурсы
     */
    public void shutdown() {
        endSession();
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
        }
    }
}
