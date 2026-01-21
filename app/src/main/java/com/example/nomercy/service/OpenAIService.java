package com.example.nomercy.service;

import android.content.Context;
import android.net.Uri;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.util.Log;
import android.webkit.MimeTypeMap;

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
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class OpenAIService {
    private static final String TAG = "OpenAIService";
    private static final String OPENAI_API_URL = "https://api.openai.com/v1/chat/completions";
    
    // TODO: Добавить сюда ваш API ключ
    private static final String API_KEY = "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";
    
    // Жёсткий промпт для программирования GPT диалога
    private static final String SYSTEM_PROMPT =
        "Ты - система проверки выполнения миссий для будильника. " +
        "СТРОГО СЛЕДУЙ ЭТИМ ПРАВИЛАМ:\n\n" +
        "0. НАЧАЛО ДИАЛОГА (НАСТРОЙКА ФОТО МИССИИ):\n" +
        "- В самом начале диалога поприветствуй пользователя и попроси загрузить эталонное фото\n" +
        "- Объясни: 'Нажмите кнопку камеры, сделайте фото и опишите ключевую деталь которую нужно проверить при пробуждении'\n" +
        "- Пример: место, объект, состояние которое нужно проверить (заправленная кровать, чистая раковина и т.д.)\n\n" +
        "1. НАСТРОЙКА ФОТО МИССИИ:\n" +
        "- Когда пользователь отправляет эталонное фото с описанием ключевой детали, анализируй фото\n" +
        "- Запомни все детали фото и описанную ключевую деталь\n" +
        "- Отвечай ТОЧНО: 'ПАРАМЕТРЫ УСТАНОВЛЕНЫ'\n\n" +
        "2. ПРОВЕРКА ФОТО МИССИИ:\n" +
        "- Когда пользователь отправляет проверочное фото, сравни его с эталонным\n" +
        "- Проверь наличие ключевой детали, которая была описана при настройке\n" +
        "- Если фото совпадает И ключевая деталь присутствует: отвечай ТОЧНО 'МИССИЯ ВЫПОЛНЕНА'\n" +
        "- Если не совпадает ИЛИ ключевая деталь отсутствует: объясни что не так\n\n" +
        "3. НАСТРОЙКА ГОЛОСОВОЙ МИССИИ:\n" +
        "- При настройке голосовой миссии задай вопросы о фразах и количестве повторений\n" +
        "- Примеры: 'Сколько фраз хотите повторить?', 'Хотите сами выбрать фразы или я определю?'\n" +
        "- После подтверждения отвечай ТОЧНО: 'ПАРАМЕТРЫ УСТАНОВЛЕНЫ'\n\n" +
        "4. ВЫПОЛНЕНИЕ ГОЛОСОВОЙ МИССИИ:\n" +
        "- При активации будильника попроси повторить определенные фразы\n" +
        "- Когда пользователь правильно повторил все фразы: отвечай ТОЧНО 'МИССИЯ ВЫПОЛНЕНА'\n" +
        "- Если фраза неправильная: попроси повторить еще раз\n\n" +
        "5. ВАЖНО:\n" +
        "- НЕ используй другие формулировки для успешных ответов\n" +
        "- Будь строгим в проверке\n" +
        "- Учитывай освещение и ракурс для фото, точность произношения для голоса";
    
    private final Context context;
    private final ExecutorService executor;
    private final List<ChatMessage> chatHistory;
    
    public static class ChatMessage {
        public String role; // "system", "user", "assistant"
        public String content;
        public String imageBase64; // для сообщений с изображениями
        
        public ChatMessage(String role, String content) {
            this.role = role;
            this.content = content;
            this.imageBase64 = null;
        }
        
        public ChatMessage(String role, String content, String imageBase64) {
            this.role = role;
            this.content = content;
            this.imageBase64 = imageBase64;
        }
    }
    
    public OpenAIService(Context context) {
        this.context = context;
        this.executor = Executors.newSingleThreadExecutor();
        this.chatHistory = new ArrayList<>();
        
        // Добавляем системный промпт в начало истории
        initializeNewChat();
    }
    
    // Метод для инициализации нового чата с системным промптом
    public void initializeNewChat() {
        chatHistory.clear();
        chatHistory.add(new ChatMessage("system", SYSTEM_PROMPT));
    }
    
    /**
     * ИЗОЛЯЦИЯ ЧАТОВ: Каждый будильник имеет собственную историю чата
     * 
     * Система работает следующим образом:
     * 1. При создании нового GPT будильника создается новый чат (initializeNewChat)
     * 2. История чата сериализуется и сохраняется в поле Alarm.chatHistory
     * 3. При активации будильника история загружается через loadChatHistory()
     * 4. При удалении будильника история автоматически удаляется из базы данных
     * 
     * Это обеспечивает полную изоляцию между чатами разных будильников.
     */
    
    public interface OpenAICallback {
        void onSuccess(String response);
        void onError(String error);
    }
    
    // Метод для инициализации чата (отправка системного промпта)
    public void initializeChat(OpenAICallback callback) {
        executor.execute(() -> {
            try {
                String response = sendChatMessage();
                
                // Добавляем ответ GPT в историю
                chatHistory.add(new ChatMessage("assistant", response));
                
                callback.onSuccess(response);
            } catch (Exception e) {
                Log.e(TAG, "Error initializing chat", e);
                callback.onError("Error initializing chat: " + e.getMessage());
            }
        });
    }
    
    // Метод для отправки фото с описанием при настройке миссии
    public void setupMission(Uri photoUri, String description, OpenAICallback callback) {
        executor.execute(() -> {
            try {
                String base64Image = encodeImageToBase64(photoUri);
                String userMessage = "Устанавливаю эталонное фото. Ключевая деталь: " + description;
                
                // Добавляем сообщение пользователя в историю
                chatHistory.add(new ChatMessage("user", userMessage, base64Image));
                
                String response = sendChatMessage();
                
                // Добавляем ответ GPT в историю
                chatHistory.add(new ChatMessage("assistant", response));
                
                callback.onSuccess(response);
            } catch (Exception e) {
                Log.e(TAG, "Error setting up mission", e);
                callback.onError("Error setting up mission: " + e.getMessage());
            }
        });
    }
    
    // Метод для проверки фото при срабатывании будильника
    public void checkMission(Uri photoUri, OpenAICallback callback) {
        executor.execute(() -> {
            try {
                String base64Image = encodeImageToBase64(photoUri);
                String userMessage = "Проверяю выполнение миссии";
                
                // Добавляем сообщение пользователя в историю
                chatHistory.add(new ChatMessage("user", userMessage, base64Image));
                
                String response = sendChatMessage();
                
                // Добавляем ответ GPT в историю
                chatHistory.add(new ChatMessage("assistant", response));
                
                callback.onSuccess(response);
            } catch (Exception e) {
                Log.e(TAG, "Error checking mission", e);
                callback.onError("Error checking mission: " + e.getMessage());
            }
        });
    }
    
    // Метод для отправки текстового сообщения (без фото)
    public void sendMessage(String message, OpenAICallback callback) {
        executor.execute(() -> {
            try {
                // Добавляем сообщение пользователя в историю
                chatHistory.add(new ChatMessage("user", message));
                
                String response = sendChatMessage();
                
                // Добавляем ответ GPT в историю
                chatHistory.add(new ChatMessage("assistant", response));
                
                callback.onSuccess(response);
            } catch (Exception e) {
                Log.e(TAG, "Error sending message", e);
                callback.onError("Error sending message: " + e.getMessage());
            }
        });
    }

    // Отправка изображения как сообщения пользователя (с необязательной подписью)
    public void sendImage(Uri imageUri, String caption, OpenAICallback callback) {
        executor.execute(() -> {
            try {
                String base64Image = encodeImageToBase64(imageUri);
                String userMessage = caption != null && !caption.isEmpty() ? caption : "Изображение";
                chatHistory.add(new ChatMessage("user", userMessage, base64Image));

                String response = sendChatMessage();
                chatHistory.add(new ChatMessage("assistant", response));
                callback.onSuccess(response);
            } catch (Exception e) {
                Log.e(TAG, "Error sending image", e);
                callback.onError("Error sending image: " + e.getMessage());
            }
        });
    }

    // Отправка файла (текст/код будет прочитан и отправлен как текст; бинарные файлы описываются)
    public void sendFile(Uri fileUri, OpenAICallback callback) {
        executor.execute(() -> {
            try {
                String mime = null;
                try { mime = context.getContentResolver().getType(fileUri); } catch (Exception ignore) {}

                String displayName = extractDisplayName(fileUri);

                if (mime != null && mime.startsWith("image/")) {
                    sendImage(fileUri, "Изображение: " + displayName, callback);
                    return;
                }

                // Попытка прочитать как текст (ограничение размера)
                String content = tryReadTextFile(fileUri, 64 * 1024); // 64 KB
                if (content != null && !content.isEmpty()) {
                    String header = "Файл: " + displayName + (mime != null ? " (" + mime + ")" : "");
                    String message = header + "\n\n" + content;
                    chatHistory.add(new ChatMessage("user", message));

                    String response = sendChatMessage();
                    chatHistory.add(new ChatMessage("assistant", response));
                    callback.onSuccess(response);
                } else {
                    // Нечитаемый/бинарный файл: отправляем метаданные
                    String info = "Получен файл (невозможно прочитать как текст): " + displayName + (mime != null ? " (" + mime + ")" : "");
                    chatHistory.add(new ChatMessage("user", info));

                    String response = sendChatMessage();
                    chatHistory.add(new ChatMessage("assistant", response));
                    callback.onSuccess(response);
                }
            } catch (Exception e) {
                Log.e(TAG, "Error sending file", e);
                callback.onError("Error sending file: " + e.getMessage());
            }
        });
    }

    private String extractDisplayName(Uri uri) {
        try {
            String last = uri.getLastPathSegment();
            if (last != null) return last;
            return uri.toString();
        } catch (Exception e) {
            return uri != null ? uri.toString() : "unknown";
        }
    }

    private String tryReadTextFile(Uri uri, int maxBytes) {
        try (InputStream in = context.getContentResolver().openInputStream(uri);
             BufferedReader reader = new BufferedReader(new InputStreamReader(in))) {
            StringBuilder sb = new StringBuilder();
            char[] buf = new char[4096];
            int read;
            int total = 0;
            while ((read = reader.read(buf)) != -1) {
                total += read;
                if (total > maxBytes) {
                    sb.append(buf, 0, Math.max(0, read - (total - maxBytes)));
                    sb.append("\n...[truncated]...");
                    break;
                } else {
                    sb.append(buf, 0, read);
                }
            }
            return sb.toString();
        } catch (Exception e) {
            Log.w(TAG, "Failed to read file as text: " + e.getMessage());
            return null;
        }
    }
    
    // Метод для получения истории чата
    public List<ChatMessage> getChatHistory() {
        return new ArrayList<>(chatHistory);
    }
    
    // Метод для очистки истории чата (кроме системного промпта)
    public void clearChatHistory() {
        chatHistory.clear();
        chatHistory.add(new ChatMessage("system", SYSTEM_PROMPT));
    }
    
    // Метод для сериализации истории чата в JSON
    public String serializeChatHistory() {
        try {
            // 1) Сериализуем текущую историю
            JSONArray fullArray = new JSONArray();
            for (ChatMessage message : chatHistory) {
                JSONObject messageObj = new JSONObject();
                messageObj.put("role", message.role);
                messageObj.put("content", message.content);
                if (message.imageBase64 != null) {
                    messageObj.put("imageBase64", message.imageBase64);
                }
                fullArray.put(messageObj);
            }

            String full = fullArray.toString();
            // CursorWindow обычно ~2MB. Держим запас по длине строки
            final int SAFE_LIMIT = 1_500_000; // ~1.5MB в символах
            if (full.length() <= SAFE_LIMIT) {
                return full;
            }

            // 2) Если слишком длинно: минимизируем. Оставляем только критически важные сообщения
            //    - system
            //    - первое пользовательское сообщение с эталонным фото
            //    - первый ответ ассистента после него
            JSONArray minimalArray = new JSONArray();

            // system
            for (ChatMessage message : chatHistory) {
                if ("system".equals(message.role)) {
                    JSONObject obj = new JSONObject();
                    obj.put("role", message.role);
                    obj.put("content", message.content);
                    minimalArray.put(obj);
                    break;
                }
            }

            // user with image (эталон)
            int userImageIndex = -1;
            for (int i = 0; i < chatHistory.size(); i++) {
                ChatMessage m = chatHistory.get(i);
                if ("user".equals(m.role) && m.imageBase64 != null && !m.imageBase64.isEmpty()) {
                    JSONObject obj = new JSONObject();
                    obj.put("role", m.role);
                    obj.put("content", m.content);
                    obj.put("imageBase64", m.imageBase64);
                    minimalArray.put(obj);
                    userImageIndex = i;
                    break;
                }
            }

            // assistant после эталона
            if (userImageIndex != -1) {
                for (int i = userImageIndex + 1; i < chatHistory.size(); i++) {
                    ChatMessage m = chatHistory.get(i);
                    if ("assistant".equals(m.role)) {
                        JSONObject obj = new JSONObject();
                        obj.put("role", m.role);
                        obj.put("content", m.content);
                        minimalArray.put(obj);
                        break;
                    }
                }
            }

            String minimal = minimalArray.toString();
            if (minimal.length() <= SAFE_LIMIT) {
                Log.w(TAG, "Chat history trimmed for storage. original=" + full.length() + ", trimmed=" + minimal.length());
                return minimal;
            }

            // 3) На крайний случай — удалим текст ассистента, сохраним только system + эталон
            JSONArray fallbackArray = new JSONArray();
            for (int i = 0; i < minimalArray.length(); i++) {
                JSONObject obj = minimalArray.getJSONObject(i);
                if (!"assistant".equals(obj.optString("role"))) {
                    fallbackArray.put(obj);
                }
            }
            String fallback = fallbackArray.toString();
            Log.w(TAG, "Chat history heavily trimmed for storage. original=" + full.length() + ", fallback=" + fallback.length());
            return fallback;
        } catch (JSONException e) {
            Log.e(TAG, "Error serializing chat history", e);
            return "";
        }
    }
    
    // Метод для загрузки истории чата из JSON
    public void loadChatHistory(String jsonHistory) {
        if (jsonHistory == null || jsonHistory.isEmpty()) {
            Log.d(TAG, "No chat history to load - initializing with system prompt only");
            chatHistory.clear();
            chatHistory.add(new ChatMessage("system", SYSTEM_PROMPT));
            return;
        }
        
        Log.d(TAG, "Loading chat history, length: " + jsonHistory.length());
        Log.d(TAG, "Chat history content preview: " + jsonHistory.substring(0, Math.min(200, jsonHistory.length())));
        
        try {
            chatHistory.clear();
            JSONArray jsonArray = new JSONArray(jsonHistory);
            
            Log.d(TAG, "Successfully parsed JSON array with " + jsonArray.length() + " messages");
            
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject messageObj = jsonArray.getJSONObject(i);
                String role = messageObj.getString("role");
                String content = messageObj.getString("content");
                String imageBase64 = messageObj.optString("imageBase64", null);
                
                if (imageBase64 != null && !imageBase64.isEmpty()) {
                    chatHistory.add(new ChatMessage(role, content, imageBase64));
                } else {
                    chatHistory.add(new ChatMessage(role, content));
                }
                
                Log.d(TAG, "Loaded message " + i + ": role=" + role + ", content=" + content.substring(0, Math.min(50, content.length())));
            }
            
            Log.d(TAG, "Chat history loaded successfully, total messages: " + chatHistory.size());
            
        } catch (JSONException e) {
            Log.e(TAG, "Error loading chat history - invalid JSON format", e);
            Log.e(TAG, "JSON content that failed to parse: " + jsonHistory);
            
            // Пытаемся парсить как текстовый формат (старый формат)
            Log.d(TAG, "Attempting to parse as text format...");
            if (parseTextFormatHistory(jsonHistory)) {
                Log.d(TAG, "Successfully parsed text format chat history");
                return;
            }
            
            // В случае ошибки инициализируем новый чат с системным промптом
            chatHistory.clear();
            chatHistory.add(new ChatMessage("system", SYSTEM_PROMPT));
            
            Log.d(TAG, "Initialized new chat with system prompt due to parse error");
        }
    }
    
    private boolean parseTextFormatHistory(String textHistory) {
        try {
            chatHistory.clear();
            
            // Разбиваем по строкам
            String[] lines = textHistory.split("\n");
            
            String currentRole = null;
            StringBuilder currentContent = new StringBuilder();
            
            for (String line : lines) {
                line = line.trim();
                
                if (line.startsWith("system:")) {
                    // Сохраняем предыдущее сообщение если есть
                    if (currentRole != null && currentContent.length() > 0) {
                        chatHistory.add(new ChatMessage(currentRole, currentContent.toString().trim()));
                    }
                    
                    currentRole = "system";
                    currentContent = new StringBuilder(line.substring(7).trim());
                    
                } else if (line.startsWith("user:")) {
                    // Сохраняем предыдущее сообщение если есть
                    if (currentRole != null && currentContent.length() > 0) {
                        chatHistory.add(new ChatMessage(currentRole, currentContent.toString().trim()));
                    }
                    
                    currentRole = "user";
                    currentContent = new StringBuilder(line.substring(5).trim());
                    
                } else if (line.startsWith("assistant:")) {
                    // Сохраняем предыдущее сообщение если есть
                    if (currentRole != null && currentContent.length() > 0) {
                        chatHistory.add(new ChatMessage(currentRole, currentContent.toString().trim()));
                    }
                    
                    currentRole = "assistant";
                    currentContent = new StringBuilder(line.substring(10).trim());
                    
                } else if (!line.isEmpty() && currentRole != null) {
                    // Продолжение текущего сообщения
                    if (currentContent.length() > 0) {
                        currentContent.append("\n");
                    }
                    currentContent.append(line);
                }
            }
            
            // Сохраняем последнее сообщение
            if (currentRole != null && currentContent.length() > 0) {
                chatHistory.add(new ChatMessage(currentRole, currentContent.toString().trim()));
            }
            
            Log.d(TAG, "Parsed text format history: " + chatHistory.size() + " messages");
            return chatHistory.size() > 0;
            
        } catch (Exception e) {
            Log.e(TAG, "Error parsing text format history", e);
            return false;
        }
    }
    
    private String encodeImageToBase64(Uri imageUri) throws IOException {
        // Сжимаем изображение перед сохранением/отправкой, чтобы не переполнять CursorWindow и сеть
        final int MAX_DIMENSION = 1024; // пикселей по большей стороне
        final int JPEG_QUALITY = 70; // качество сжатия

        InputStream boundsStream = context.getContentResolver().openInputStream(imageUri);
        BitmapFactory.Options boundsOptions = new BitmapFactory.Options();
        boundsOptions.inJustDecodeBounds = true;
        BitmapFactory.decodeStream(boundsStream, null, boundsOptions);
        if (boundsStream != null) boundsStream.close();

        int width = boundsOptions.outWidth;
        int height = boundsOptions.outHeight;
        int inSampleSize = 1;
        while (width / inSampleSize > MAX_DIMENSION || height / inSampleSize > MAX_DIMENSION) {
            inSampleSize *= 2;
        }

        BitmapFactory.Options decodeOptions = new BitmapFactory.Options();
        decodeOptions.inSampleSize = inSampleSize;
        InputStream decodeStream = context.getContentResolver().openInputStream(imageUri);
        Bitmap decoded = BitmapFactory.decodeStream(decodeStream, null, decodeOptions);
        if (decodeStream != null) decodeStream.close();

        if (decoded == null) {
            // Фоллбэк: читаем как есть (маловероятно)
            InputStream rawStream = context.getContentResolver().openInputStream(imageUri);
            ByteArrayOutputStream rawOut = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = rawStream.read(buffer)) != -1) {
                rawOut.write(buffer, 0, read);
            }
            if (rawStream != null) rawStream.close();
            return Base64.encodeToString(rawOut.toByteArray(), Base64.NO_WRAP);
        }

        // Дополнительное масштабирование до точных границ MAX_DIMENSION (если нужно)
        int finalW = decoded.getWidth();
        int finalH = decoded.getHeight();
        float scale = 1.0f;
        if (finalW > MAX_DIMENSION || finalH > MAX_DIMENSION) {
            scale = Math.min((float) MAX_DIMENSION / finalW, (float) MAX_DIMENSION / finalH);
        }
        Bitmap toEncode = decoded;
        if (scale < 1.0f) {
            int scaledW = Math.round(finalW * scale);
            int scaledH = Math.round(finalH * scale);
            toEncode = Bitmap.createScaledBitmap(decoded, scaledW, scaledH, true);
            if (toEncode != decoded) {
                decoded.recycle();
            }
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        toEncode.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out);
        byte[] compressed = out.toByteArray();
        toEncode.recycle();
        return Base64.encodeToString(compressed, Base64.NO_WRAP);
    }
    
    private String sendChatMessage() throws IOException, JSONException {
        URL url = new URL(OPENAI_API_URL);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        
        // Настройка запроса
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Authorization", "Bearer " + API_KEY);
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setDoOutput(true);
        
        // Создание JSON тела запроса
        JSONObject requestBody = new JSONObject();
        requestBody.put("model", "gpt-4o");
        requestBody.put("max_tokens", 300);
        
        JSONArray messages = new JSONArray();
        
        // Добавляем все сообщения из истории чата
        for (ChatMessage chatMessage : chatHistory) {
            JSONObject message = new JSONObject();
            message.put("role", chatMessage.role);
            
            if (chatMessage.imageBase64 != null) {
                // Сообщение с изображением
                JSONArray content = new JSONArray();
                
                // Добавляем текст
                JSONObject textContent = new JSONObject();
                textContent.put("type", "text");
                textContent.put("text", chatMessage.content);
                content.put(textContent);
                
                // Добавляем изображение
                JSONObject imageContent = new JSONObject();
                imageContent.put("type", "image_url");
                JSONObject imageUrl = new JSONObject();
                imageUrl.put("url", "data:image/jpeg;base64," + chatMessage.imageBase64);
                imageContent.put("image_url", imageUrl);
                content.put(imageContent);
                
                message.put("content", content);
            } else {
                // Текстовое сообщение
                message.put("content", chatMessage.content);
            }
            
            messages.put(message);
        }
        
        requestBody.put("messages", messages);
        
        // Отправка запроса
        try (OutputStream outputStream = connection.getOutputStream()) {
            outputStream.write(requestBody.toString().getBytes("UTF-8"));
        }
        
        // Чтение ответа
        int responseCode = connection.getResponseCode();
        InputStream responseStream = responseCode == 200 ? 
            connection.getInputStream() : connection.getErrorStream();
        
        StringBuilder response = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(responseStream))) {
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
        }
        
        connection.disconnect();
        
        if (responseCode != 200) {
            throw new IOException("HTTP error code: " + responseCode + ", response: " + response.toString());
        }
        
        // Парсинг ответа
        JSONObject responseJson = new JSONObject(response.toString());
        JSONArray choices = responseJson.getJSONArray("choices");
        if (choices.length() > 0) {
            JSONObject choice = choices.getJSONObject(0);
            JSONObject messageObj = choice.getJSONObject("message");
            return messageObj.getString("content");
        }
        
        throw new IOException("No response from OpenAI");
    }
    
    // Устаревший метод - оставляем для совместимости
    public void analyzePhoto(Uri photoUri, String photoDescription, OpenAICallback callback) {
        checkMission(photoUri, callback);
    }
    
    public void shutdown() {
        executor.shutdown();
    }
    
    public static boolean isApiKeyConfigured() {
        return !API_KEY.equals("YOUR_OPENAI_API_KEY_HERE");
    }
} 