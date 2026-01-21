package com.example.nomercy;

import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.nomercy.service.BackendApiService;

/**
 * Activity for configuring backend server settings.
 * Allows user to set server URL and optional API key for authentication.
 */
public class ServerSettingsActivity extends AppCompatActivity {

    private EditText serverUrlEditText;
    private EditText apiKeyEditText;
    private TextView statusTextView;
    private Button saveButton;
    private Button testButton;
    private BackendApiService backendApiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_server_settings);

        // Enable back button in action bar
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Server Settings");
        }

        // Initialize service
        backendApiService = new BackendApiService(this);

        // Initialize views
        serverUrlEditText = findViewById(R.id.serverUrlEditText);
        apiKeyEditText = findViewById(R.id.apiKeyEditText);
        statusTextView = findViewById(R.id.statusTextView);
        saveButton = findViewById(R.id.saveButton);
        testButton = findViewById(R.id.testButton);

        // Load current settings
        loadSettings();

        // Setup button listeners
        saveButton.setOnClickListener(v -> saveSettings());
        testButton.setOnClickListener(v -> testConnection());
    }

    private void loadSettings() {
        String currentUrl = backendApiService.getServerUrl();
        String currentApiKey = backendApiService.getApiKey();

        serverUrlEditText.setText(currentUrl);
        if (currentApiKey != null) {
            apiKeyEditText.setText(currentApiKey);
        }

        updateStatus("Settings loaded");
    }

    private void saveSettings() {
        String serverUrl = serverUrlEditText.getText().toString().trim();
        String apiKey = apiKeyEditText.getText().toString().trim();

        if (serverUrl.isEmpty()) {
            Toast.makeText(this, "Server URL cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        // Validate URL format
        if (!serverUrl.startsWith("http://") && !serverUrl.startsWith("https://")) {
            Toast.makeText(this, "URL must start with http:// or https://", Toast.LENGTH_SHORT).show();
            return;
        }

        // Save settings
        backendApiService.setServerUrl(serverUrl);
        backendApiService.setApiKey(apiKey.isEmpty() ? null : apiKey);

        Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show();
        updateStatus("Settings saved successfully");
    }

    private void testConnection() {
        updateStatus("Testing connection...");
        testButton.setEnabled(false);

        backendApiService.checkServerHealth(isHealthy -> {
            runOnUiThread(() -> {
                testButton.setEnabled(true);
                if (isHealthy) {
                    updateStatus("Connection successful! Server is online.");
                    Toast.makeText(ServerSettingsActivity.this, "Server is online!", Toast.LENGTH_SHORT).show();
                } else {
                    updateStatus("Connection failed. Check URL and server status.");
                    Toast.makeText(ServerSettingsActivity.this, "Cannot connect to server", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void updateStatus(String status) {
        if (statusTextView != null) {
            statusTextView.setText(status);
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
