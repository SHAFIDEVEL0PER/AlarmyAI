package com.example.nomercy.service;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;
import android.util.Base64;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Сервис для работы с оригинальным Google AI Studio Gemini API.
 * Использует бесплатный API ключ из Google AI Studio.
 * Модель: gemini-2.5-flash
 * RPM: 15 запросов/минуту (бесплатный tier)
 * RPD: 1500 запросов/день
 * Видео: inline до 20MB, обработка ~20-60 секунд
 * Timeout: 120 секунд
 */
public class GeminiDirectService {
    private static final String TAG = "GeminiDirectService";

    private static final String BASE_URL = "https://generativelanguage.googleapis.com/v1beta";
    private static final String MODEL = "gemini-2.5-flash";
    private static final String API_KEY = "AIzaSyAYx1OTBSMRGeerOcJSRYmsWVHmMn2zNd4";

    private final Context appContext;
    private final ExecutorService executor;

    public interface VerificationCallback {
        void onResult(boolean verified, @Nullable String rawResponse);
        void onError(@NonNull String error);
    }

    public GeminiDirectService(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
        this.executor = Executors.newSingleThreadExecutor();
    }

    /**
     * Загружает видео, кодирует в base64 и отправляет на проверку через Google AI Studio API
     */
    public void verifyVideoPoseEyesOpen(@NonNull Uri videoUri, @NonNull VerificationCallback callback) {
        executor.execute(() -> {
            try {
                // Читаем весь файл
                byte[] videoBytes = readAllBytes(videoUri);
                if (videoBytes == null || videoBytes.length == 0) {
                    callback.onError("Video is empty");
                    return;
                }

                Log.d(TAG, "Video size: " + (videoBytes.length / 1024) + " KB (" + String.format("%.2f", videoBytes.length / (1024.0 * 1024.0)) + " MB)");

                // Проверка размера (Google AI inline limit: 20MB)
                if (videoBytes.length > 20 * 1024 * 1024) {
                    callback.onError("Video too large (max 20MB for inline). Please record shorter or lower quality video.");
                    return;
                }

                // Кодируем в base64
                String base64Video = Base64.encodeToString(videoBytes, Base64.NO_WRAP);
                String mime = guessMimeType(videoUri);

                // Формируем JSON запрос для Google AI Studio API
                JSONObject body = new JSONObject();
                
                // Системная инструкция - убрана для простоты
                
                JSONArray contents = new JSONArray();
                JSONObject content = new JSONObject();
                
                JSONArray parts = new JSONArray();
                
                // Видео часть ПЕРВОЙ
                JSONObject videoPart = new JSONObject();
                JSONObject inlineData = new JSONObject();
                inlineData.put("mime_type", mime);
                inlineData.put("data", base64Video);
                videoPart.put("inline_data", inlineData);
                parts.put(videoPart);
                
                // Текстовый промпт - ещё проще
                JSONObject textPart = new JSONObject();
                textPart.put("text", "Is this person awake? (eyes open, sitting/standing, face visible). Reply with only YES or NO.");
                parts.put(textPart);
                
                content.put("parts", parts);
                contents.put(content);
                
                body.put("contents", contents);
                
                // Настройки генерации - убраны лишние параметры
                JSONObject generationConfig = new JSONObject();
                generationConfig.put("temperature", 0);
                generationConfig.put("maxOutputTokens", 1000); // Большой лимит для thinking mode
                generationConfig.put("candidateCount", 1);
                body.put("generationConfig", generationConfig);
                
                // Safety settings - разрешаем всё (это просто видео лица для будильника)
                JSONArray safetySettings = new JSONArray();
                String[] categories = {"HARM_CATEGORY_HARASSMENT", "HARM_CATEGORY_HATE_SPEECH", 
                                      "HARM_CATEGORY_SEXUALLY_EXPLICIT", "HARM_CATEGORY_DANGEROUS_CONTENT"};
                for (String category : categories) {
                    JSONObject setting = new JSONObject();
                    setting.put("category", category);
                    setting.put("threshold", "BLOCK_NONE");
                    safetySettings.put(setting);
                }
                body.put("safetySettings", safetySettings);

                // Отправляем запрос
                String endpoint = BASE_URL + "/models/" + MODEL + ":generateContent?key=" + API_KEY;
                Log.d(TAG, "=== GEMINI DIRECT REQUEST ===");
                Log.d(TAG, "Endpoint: " + BASE_URL + "/models/" + MODEL + ":generateContent");
                Log.d(TAG, "Video mime: " + mime);
                Log.d(TAG, "Video size: " + String.format("%.2f MB", videoBytes.length / (1024.0 * 1024.0)));
                Log.d(TAG, "Base64 size: " + base64Video.length() + " chars");
                Log.d(TAG, "Request body size: " + body.toString().length() + " chars");
                
                long startTime = System.currentTimeMillis();
                String response = postJson(endpoint, body.toString());
                long duration = System.currentTimeMillis() - startTime;
                Log.d(TAG, "API response received in " + (duration / 1000.0) + " seconds");
                
                VerificationResult result = parseResponse(response);
                if (result.verified) {
                    callback.onResult(true, response);
                } else if (result.errorMessage != null) {
                    callback.onError(result.errorMessage);
                } else {
                    callback.onResult(false, response);
                }

            } catch (Exception e) {
                Log.e(TAG, "Verification error", e);
                callback.onError(e.getMessage() != null ? e.getMessage() : "Unknown error");
            }
        });
    }

    private static class VerificationResult {
        boolean verified;
        String errorMessage;
        
        VerificationResult(boolean verified, String errorMessage) {
            this.verified = verified;
            this.errorMessage = errorMessage;
        }
    }

    private VerificationResult parseResponse(@Nullable String responseJson) {
        if (responseJson == null) {
            Log.e(TAG, "Response is null");
            return new VerificationResult(false, "Response is null");
        }
        try {
            Log.d(TAG, "Full API response: " + responseJson);
            JSONObject obj = new JSONObject(responseJson);
            JSONArray candidates = obj.optJSONArray("candidates");
            if (candidates != null && candidates.length() > 0) {
                JSONObject candidate = candidates.getJSONObject(0);
                
                // Проверяем finishReason
                String finishReason = candidate.optString("finishReason", "");
                Log.d(TAG, "Finish reason: " + finishReason);
                
                // Проверяем на блокировку по безопасности
                if (finishReason.equals("SAFETY")) {
                    Log.e(TAG, "Response blocked by SAFETY filters");
                    JSONArray safetyRatings = candidate.optJSONArray("safetyRatings");
                    if (safetyRatings != null) {
                        Log.d(TAG, "Safety ratings: " + safetyRatings.toString());
                    }
                    return new VerificationResult(false, "Видео заблокировано фильтрами безопасности");
                }
                
                if (finishReason.equals("MAX_TOKENS")) {
                    Log.e(TAG, "Response cut off due to MAX_TOKENS limit");
                    // Проверяем usage metadata для диагностики
                    JSONObject usageMetadata = obj.optJSONObject("usageMetadata");
                    if (usageMetadata != null) {
                        int thoughtsCount = usageMetadata.optInt("thoughtsTokenCount", 0);
                        Log.d(TAG, "Thoughts token count: " + thoughtsCount);
                    }
                    return new VerificationResult(false, "Ответ обрезан (MAX_TOKENS). Модель использовала слишком много токенов на обработку.");
                }
                
                JSONObject content = candidate.optJSONObject("content");
                if (content != null) {
                    JSONArray parts = content.optJSONArray("parts");
                    if (parts != null && parts.length() > 0) {
                        JSONObject part = parts.getJSONObject(0);
                        String text = part.optString("text", "").trim();
                        String upper = text.toUpperCase();
                        Log.d(TAG, "Gemini response text: '" + text + "'");
                        Log.d(TAG, "Parsed as: " + upper);
                        
                        // Парсинг с извлечением причины
                        if (upper.startsWith("YES")) {
                            return new VerificationResult(true, null);
                        }
                        if (upper.startsWith("NO")) {
                            // Извлекаем причину отказа из ответа
                            return new VerificationResult(false, "Gemini: " + text);
                        }
                        // Дополнительные проверки на случай, если ответ нечеткий
                        if (upper.contains("YES")) return new VerificationResult(true, null);
                        if (upper.contains("NO")) return new VerificationResult(false, "Gemini: " + text);
                        
                        return new VerificationResult(false, "Не удалось распознать YES/NO в ответе: " + text);
                    } else {
                        Log.e(TAG, "No 'parts' in response - MAX_TOKENS or empty response");
                        return new VerificationResult(false, "Пустой ответ от модели (MAX_TOKENS)");
                    }
                } else {
                    Log.e(TAG, "No 'content' in response");
                    return new VerificationResult(false, "Нет контента в ответе");
                }
            }
            Log.e(TAG, "Could not parse response structure");
        } catch (JSONException e) {
            Log.e(TAG, "Error parsing response", e);
        }
        return new VerificationResult(false, "Ошибка парсинга ответа");
    }

    private String postJson(String urlString, String jsonBody) throws IOException {
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setConnectTimeout(120000); // 120 секунд на подключение
        conn.setReadTimeout(120000); // 120 секунд на чтение ответа (видео обрабатывается долго)
        conn.setRequestProperty("Content-Type", "application/json");

        try (OutputStream os = conn.getOutputStream()) {
            os.write(jsonBody.getBytes());
        }

        int code = conn.getResponseCode();
        Log.d(TAG, "HTTP Response code: " + code);
        InputStream is = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
        String text = readStream(is);
        if (code < 200 || code >= 300) {
            Log.e(TAG, "HTTP error response: " + text);
            throw new IOException("HTTP " + code + ": " + text);
        }
        return text;
    }

    @Nullable
    private byte[] readAllBytes(@NonNull Uri uri) throws IOException {
        ContentResolver cr = appContext.getContentResolver();
        try (InputStream in = cr.openInputStream(uri);
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            if (in == null) return null;
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) != -1) {
                bos.write(buf, 0, r);
            }
            return bos.toByteArray();
        }
    }

    private String readStream(@Nullable InputStream is) throws IOException {
        if (is == null) return "";
        BufferedReader reader = new BufferedReader(new InputStreamReader(is));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }
        return sb.toString();
    }

    private String guessMimeType(@NonNull Uri uri) {
        String path = uri.toString().toLowerCase();
        if (path.endsWith(".mp4")) return "video/mp4";
        if (path.endsWith(".3gp") || path.endsWith(".3gpp")) return "video/3gpp";
        if (path.endsWith(".webm")) return "video/webm";
        return "video/mp4";
    }
}

