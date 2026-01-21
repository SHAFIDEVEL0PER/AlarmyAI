package com.example.nomercy.service;

import android.content.ContentResolver;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import android.os.Build;
import android.os.UserManager;

import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Service for communicating with NoMercy Backend API.
 * Replaces direct Gemini API calls with server-side processing.
 *
 * Server handles:
 * - API key storage (secure)
 * - Video verification via Gemini
 * - Rate limiting
 * - Logging and monitoring
 *
 * Note: This service supports Direct Boot mode by using Device Encrypted Storage
 * when credential-encrypted storage is not available (before user unlock).
 * Settings are stored in Device Encrypted Storage to be available at all times.
 */
public class BackendApiService {
    private static final String TAG = "BackendApiService";

    // SharedPreferences keys
    private static final String PREFS_NAME = "nomercy_backend_prefs";
    private static final String DEVICE_PREFS_NAME = "nomercy_backend_device_prefs";
    private static final String KEY_SERVER_URL = "backend_server_url";
    private static final String KEY_API_KEY = "backend_api_key";

    // Default server URL - NoMercy backend server (HTTPS с SSL-сертификатом)
    private static final String DEFAULT_SERVER_URL = "https://ai.no11mercy.ru";

    // Timeouts
    private static final int CONNECT_TIMEOUT_MS = 30000;  // 30 seconds
    private static final int READ_TIMEOUT_MS = 180000;    // 180 seconds (video processing takes time)

    private final Context appContext;
    private final ExecutorService executor;
    private SharedPreferences devicePrefs; // Device Encrypted Storage - always available

    /**
     * Callback interface for video verification results.
     */
    public interface VerificationCallback {
        /**
         * Called when verification completes.
         * @param verified true if person is verified as awake
         * @param rawResponse raw response text from server
         */
        void onResult(boolean verified, @Nullable String rawResponse);

        /**
         * Called when an error occurs.
         * @param error error message
         */
        void onError(@NonNull String error);

        /**
         * Called to report upload/processing progress.
         * @param status status message to display
         */
        default void onProgress(@NonNull String status) {}
    }

    /**
     * Creates a new BackendApiService instance.
     * Uses Device Encrypted Storage to support Direct Boot mode.
     * @param context application context
     */
    public BackendApiService(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
        this.executor = Executors.newSingleThreadExecutor();

        // Use Device Encrypted Storage to work in Direct Boot mode (before user unlock)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            Context deviceContext = appContext.createDeviceProtectedStorageContext();
            this.devicePrefs = deviceContext.getSharedPreferences(DEVICE_PREFS_NAME, Context.MODE_PRIVATE);

            // Migrate settings from credential storage if available and not yet migrated
            migrateFromCredentialStorageIfNeeded();
        } else {
            // Pre-N devices don't have Direct Boot, use regular storage
            this.devicePrefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        }
    }

    /**
     * Migrate settings from credential-encrypted storage to device-encrypted storage.
     * This allows settings to persist after the migration and be available during Direct Boot.
     */
    private void migrateFromCredentialStorageIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            return;
        }

        // Check if already migrated
        if (devicePrefs.getBoolean("migrated_from_credential", false)) {
            return;
        }

        // Check if user is unlocked (credential storage available)
        UserManager um = (UserManager) appContext.getSystemService(Context.USER_SERVICE);
        if (um == null || !um.isUserUnlocked()) {
            return; // Can't migrate yet, will try later
        }

        try {
            SharedPreferences credentialPrefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            String serverUrl = credentialPrefs.getString(KEY_SERVER_URL, null);
            String apiKey = credentialPrefs.getString(KEY_API_KEY, null);

            SharedPreferences.Editor editor = devicePrefs.edit();
            if (serverUrl != null) {
                editor.putString(KEY_SERVER_URL, serverUrl);
            }
            if (apiKey != null) {
                editor.putString(KEY_API_KEY, apiKey);
            }
            editor.putBoolean("migrated_from_credential", true);
            editor.apply();

            Log.d(TAG, "Successfully migrated settings from credential to device storage");
        } catch (Exception e) {
            Log.w(TAG, "Could not migrate settings from credential storage: " + e.getMessage());
        }
    }

    /**
     * Get the configured server URL.
     * @return server base URL
     */
    public String getServerUrl() {
        return devicePrefs.getString(KEY_SERVER_URL, DEFAULT_SERVER_URL);
    }

    /**
     * Set the server URL.
     * Saves to Device Encrypted Storage for Direct Boot compatibility.
     * @param url server base URL (e.g., "https://api.example.com")
     */
    public void setServerUrl(@NonNull String url) {
        // Remove trailing slash if present
        if (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        devicePrefs.edit().putString(KEY_SERVER_URL, url).apply();
        Log.i(TAG, "Server URL set to: " + url);
    }

    /**
     * Get the configured API key (optional).
     * @return API key or null if not set
     */
    @Nullable
    public String getApiKey() {
        return devicePrefs.getString(KEY_API_KEY, null);
    }

    /**
     * Set the API key for authentication (optional).
     * Saves to Device Encrypted Storage for Direct Boot compatibility.
     * @param apiKey API key or null to disable authentication
     */
    public void setApiKey(@Nullable String apiKey) {
        if (apiKey == null || apiKey.isEmpty()) {
            devicePrefs.edit().remove(KEY_API_KEY).apply();
        } else {
            devicePrefs.edit().putString(KEY_API_KEY, apiKey).apply();
        }
    }

    /**
     * Verify video by sending it to the backend server.
     * The server will process the video using Gemini AI and return the result.
     *
     * @param videoUri URI of the video file to verify
     * @param callback callback for result/error handling
     */
    public void verifyVideoOnServer(@NonNull Uri videoUri, @NonNull VerificationCallback callback) {
        executor.execute(() -> {
            HttpURLConnection connection = null;
            try {
                // Read video bytes from URI
                byte[] videoBytes = readAllBytes(videoUri);
                if (videoBytes == null || videoBytes.length == 0) {
                    callback.onError("Video is empty");
                    return;
                }

                Log.d(TAG, "Video size: " + (videoBytes.length / 1024) + " KB");

                // Check video size (20MB limit)
                if (videoBytes.length > 20 * 1024 * 1024) {
                    callback.onError("Video too large (max 20MB). Please record shorter or lower quality video.");
                    return;
                }

                // Determine MIME type
                String mimeType = guessMimeType(videoUri);

                // Build the URL
                String serverUrl = getServerUrl();
                String endpoint = serverUrl + "/api/v1/verify-video";

                Log.d(TAG, "=== BACKEND API REQUEST ===");
                Log.d(TAG, "Endpoint: " + endpoint);
                Log.d(TAG, "Video MIME: " + mimeType);
                Log.d(TAG, "Video size: " + String.format("%.2f MB", videoBytes.length / (1024.0 * 1024.0)));

                // Create multipart/form-data request
                String boundary = "===" + UUID.randomUUID().toString() + "===";

                // Build multipart body parts
                String headerPart = "--" + boundary + "\r\n" +
                        "Content-Disposition: form-data; name=\"video\"; filename=\"video.mp4\"\r\n" +
                        "Content-Type: " + mimeType + "\r\n\r\n";
                String footerPart = "\r\n--" + boundary + "--\r\n";

                // Calculate total content length
                long contentLength = headerPart.getBytes().length + videoBytes.length + footerPart.getBytes().length;

                Log.d(TAG, ">>> Step 1: Creating URL object");
                URL url = new URL(endpoint);

                Log.d(TAG, ">>> Step 2: Opening connection");
                connection = (HttpURLConnection) url.openConnection();

                Log.d(TAG, ">>> Step 3: Configuring connection");
                connection.setRequestMethod("POST");
                connection.setDoOutput(true);
                connection.setDoInput(true);
                connection.setUseCaches(false);
                connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
                connection.setReadTimeout(READ_TIMEOUT_MS);
                connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
                connection.setRequestProperty("Accept", "application/json");
                connection.setRequestProperty("Connection", "Keep-Alive");

                Log.d(TAG, ">>> Step 4: Setting Content-Length (no streaming mode)");
                // Don't use streaming mode - let HttpURLConnection buffer and send
                // This is more reliable on mobile networks
                connection.setRequestProperty("Content-Length", String.valueOf(contentLength));

                // Add API key header if configured
                String apiKey = getApiKey();
                if (apiKey != null && !apiKey.isEmpty()) {
                    connection.setRequestProperty("X-API-Key", apiKey);
                    Log.d(TAG, ">>> API Key header added");
                }

                long startTime = System.currentTimeMillis();
                Log.d(TAG, ">>> Step 5: Starting upload, content length: " + contentLength + " bytes");

                // Notify: starting upload
                callback.onProgress("📤 Загрузка видео на сервер... 0%");

                Log.d(TAG, ">>> Step 6: Getting output stream...");
                // Write multipart data
                try (OutputStream outputStream = new BufferedOutputStream(connection.getOutputStream(), 8192)) {
                    Log.d(TAG, ">>> Step 7: Output stream obtained, writing header (" + headerPart.getBytes().length + " bytes)");
                    // Write header
                    outputStream.write(headerPart.getBytes());
                    Log.d(TAG, ">>> Step 8: Header written, starting video upload");

                    // Write video in chunks to avoid memory issues
                    int chunkSize = 8192;
                    int offset = 0;
                    int lastPercent = 0;
                    int lastLogPercent = 0;
                    long chunkStartTime = System.currentTimeMillis();

                    while (offset < videoBytes.length) {
                        int len = Math.min(chunkSize, videoBytes.length - offset);
                        outputStream.write(videoBytes, offset, len);
                        offset += len;

                        // Report progress every 10%
                        int percent = (int) ((offset * 100L) / videoBytes.length);
                        if (percent >= lastPercent + 10) {
                            lastPercent = percent;
                            long elapsed = System.currentTimeMillis() - chunkStartTime;
                            double speed = (offset / 1024.0) / (elapsed / 1000.0); // KB/s
                            callback.onProgress("📤 Загрузка видео... " + percent + "% (" + String.format("%.0f", speed) + " KB/s)");
                        }

                        // Log every 5% for debugging
                        if (percent >= lastLogPercent + 5) {
                            lastLogPercent = percent;
                            long elapsed = System.currentTimeMillis() - chunkStartTime;
                            Log.d(TAG, ">>> Upload progress: " + percent + "% (" + offset + "/" + videoBytes.length + " bytes, " + elapsed + "ms elapsed)");
                        }
                    }

                    Log.d(TAG, ">>> Step 9: Video data written, writing footer");
                    // Write footer
                    outputStream.write(footerPart.getBytes());

                    Log.d(TAG, ">>> Step 10: Flushing output stream");
                    outputStream.flush();

                    Log.d(TAG, ">>> Step 11: Output stream flushed successfully");
                }

                long uploadDuration = System.currentTimeMillis() - startTime;
                Log.d(TAG, ">>> Step 12: Upload complete in " + uploadDuration + "ms, waiting for response...");

                // Notify: upload complete, waiting for AI
                callback.onProgress("✅ Видео загружено! ⏳ Gemini анализирует...");

                // Get response
                int responseCode = connection.getResponseCode();
                long duration = System.currentTimeMillis() - startTime;
                Log.d(TAG, "Response code: " + responseCode + " (took " + (duration / 1000.0) + "s)");

                // Read response body
                InputStream inputStream;
                if (responseCode >= 200 && responseCode < 300) {
                    inputStream = connection.getInputStream();
                } else {
                    inputStream = connection.getErrorStream();
                }

                String responseBody = readStream(inputStream);
                Log.d(TAG, "Response body: " + responseBody);

                // Parse response
                if (responseCode >= 200 && responseCode < 300) {
                    parseSuccessResponse(responseBody, callback);
                } else {
                    parseErrorResponse(responseCode, responseBody, callback);
                }

            } catch (java.net.SocketTimeoutException e) {
                Log.e(TAG, "Request timeout", e);
                callback.onError("Server timeout - video processing took too long. Try recording a shorter video.");
            } catch (java.net.ConnectException e) {
                Log.e(TAG, "Connection failed", e);
                callback.onError("Cannot connect to server. Check your internet connection and server URL.");
            } catch (IOException e) {
                Log.e(TAG, "IO error", e);
                callback.onError("Network error: " + e.getMessage());
            } catch (Exception e) {
                Log.e(TAG, "Unexpected error", e);
                callback.onError("Error: " + e.getMessage());
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    /**
     * Parse successful response from server.
     */
    private void parseSuccessResponse(String responseBody, VerificationCallback callback) {
        try {
            JSONObject json = new JSONObject(responseBody);
            boolean verified = json.optBoolean("verified", false);
            String responseText = json.optString("response_text", "");
            String reason = json.optString("reason", null);

            Log.d(TAG, "Parsed response: verified=" + verified + ", text=" + responseText);

            if (verified) {
                callback.onResult(true, responseText);
            } else {
                // Not verified - return the reason as error
                String errorMessage = reason != null && !reason.isEmpty() ? reason : responseText;
                if (errorMessage.isEmpty()) {
                    errorMessage = "Verification failed";
                }
                callback.onError(errorMessage);
            }

        } catch (JSONException e) {
            Log.e(TAG, "Error parsing JSON response", e);
            callback.onError("Invalid server response");
        }
    }

    /**
     * Parse error response from server.
     */
    private void parseErrorResponse(int responseCode, String responseBody, VerificationCallback callback) {
        String errorMessage;

        try {
            JSONObject json = new JSONObject(responseBody);
            errorMessage = json.optString("error", json.optString("detail", "Unknown error"));
        } catch (JSONException e) {
            errorMessage = "HTTP " + responseCode + ": " + responseBody;
        }

        Log.e(TAG, "Server error: " + errorMessage);

        // User-friendly error messages
        switch (responseCode) {
            case 401:
                errorMessage = "Authentication failed. Check API key settings.";
                break;
            case 413:
                errorMessage = "Video too large. Please record a shorter video.";
                break;
            case 500:
                errorMessage = "Server error. Please try again later.";
                break;
            case 503:
                errorMessage = "Server is busy. Please try again in a moment.";
                break;
        }

        callback.onError(errorMessage);
    }

    /**
     * Read all bytes from a URI.
     */
    @Nullable
    private byte[] readAllBytes(@NonNull Uri uri) throws IOException {
        ContentResolver contentResolver = appContext.getContentResolver();
        try (InputStream inputStream = contentResolver.openInputStream(uri);
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            if (inputStream == null) {
                return null;
            }

            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }

            return outputStream.toByteArray();
        }
    }

    /**
     * Read string from input stream.
     */
    private String readStream(@Nullable InputStream inputStream) throws IOException {
        if (inputStream == null) {
            return "";
        }

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        }
    }

    /**
     * Guess MIME type from URI.
     */
    private String guessMimeType(@NonNull Uri uri) {
        String path = uri.toString().toLowerCase();
        if (path.endsWith(".mp4")) return "video/mp4";
        if (path.endsWith(".3gp") || path.endsWith(".3gpp")) return "video/3gpp";
        if (path.endsWith(".webm")) return "video/webm";
        if (path.endsWith(".mov")) return "video/quicktime";
        return "video/mp4"; // Default
    }

    /**
     * Check if server is reachable.
     * @param callback called with true if server responds to health check
     */
    public void checkServerHealth(@NonNull HealthCallback callback) {
        executor.execute(() -> {
            try {
                String serverUrl = getServerUrl();
                URL url = new URL(serverUrl + "/health");
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                int responseCode = connection.getResponseCode();
                connection.disconnect();

                callback.onResult(responseCode == 200);

            } catch (Exception e) {
                Log.e(TAG, "Health check failed", e);
                callback.onResult(false);
            }
        });
    }

    /**
     * Callback interface for health check.
     */
    public interface HealthCallback {
        void onResult(boolean isHealthy);
    }
}
