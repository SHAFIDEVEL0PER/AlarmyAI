# Android Development Templates для NoMercy

## Activity Template
```java
package com.example.nomercy;

import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nomercy.databinding.Activity[Name]Binding;

public class [Name]Activity extends AppCompatActivity {
    
    private Activity[Name]Binding binding;
    
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = Activity[Name]Binding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        initViews();
        observeData();
    }
    
    private void initViews() {
        // TODO: Initialize views
    }
    
    private void observeData() {
        // TODO: Observe LiveData/ViewModel
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
```

## Fragment Template
```java
package com.example.nomercy.ui.[package];

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.nomercy.databinding.Fragment[Name]Binding;

public class [Name]Fragment extends Fragment {
    
    private Fragment[Name]Binding binding;
    private [Name]ViewModel viewModel;
    
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = Fragment[Name]Binding.inflate(inflater, container, false);
        return binding.getRoot();
    }
    
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        viewModel = new ViewModelProvider(this).get([Name]ViewModel.class);
        
        initViews();
        observeData();
    }
    
    private void initViews() {
        // TODO: Initialize views
    }
    
    private void observeData() {
        // TODO: Observe ViewModel data
        viewModel.getData().observe(getViewLifecycleOwner(), data -> {
            // Handle data changes
        });
    }
    
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
```

## ViewModel Template
```java
package com.example.nomercy.ui.[package];

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class [Name]ViewModel extends ViewModel {
    
    private final MutableLiveData<String> data = new MutableLiveData<>();
    
    public [Name]ViewModel() {
        // Initialize data
    }
    
    public LiveData<String> getData() {
        return data;
    }
    
    public void updateData(String newData) {
        data.setValue(newData);
    }
    
    @Override
    protected void onCleared() {
        super.onCleared();
        // Clean up resources
    }
}
```

## Service Template
```java
package com.example.nomercy.service;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import androidx.annotation.Nullable;

public class [Name]Service extends Service {
    
    @Override
    public void onCreate() {
        super.onCreate();
        // Initialize service
    }
    
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Handle service start
        return START_STICKY; // or START_NOT_STICKY
    }
    
    @Override
    public void onDestroy() {
        super.onDestroy();
        // Clean up resources
    }
    
    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null; // Return null for started service
    }
}
```

## BroadcastReceiver Template
```java
package com.example.nomercy.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import androidx.annotation.NonNull;

public class [Name]Receiver extends BroadcastReceiver {
    
    @Override
    public void onReceive(@NonNull Context context, @NonNull Intent intent) {
        if (intent.getAction() != null) {
            switch (intent.getAction()) {
                case Intent.ACTION_BOOT_COMPLETED:
                    // Handle boot completed
                    break;
                default:
                    // Handle other actions
                    break;
            }
        }
    }
}
```

## Room Entity Template
```java
package com.example.nomercy.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.annotation.NonNull;

@Entity(tableName = "[table_name]")
public class [Name] {
    
    @PrimaryKey(autoGenerate = true)
    private long id;
    
    @NonNull
    private String name;
    
    // Constructors
    public [Name]() {}
    
    public [Name](@NonNull String name) {
        this.name = name;
    }
    
    // Getters and Setters
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    
    @NonNull
    public String getName() { return name; }
    public void setName(@NonNull String name) { this.name = name; }
}
```

## Dao Template
```java
package com.example.nomercy.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import androidx.lifecycle.LiveData;
import java.util.List;

import com.example.nomercy.model.[Name];

@Dao
public interface [Name]Dao {
    
    @Query("SELECT * FROM [table_name]")
    LiveData<List<[Name]>> getAll();
    
    @Query("SELECT * FROM [table_name] WHERE id = :id")
    LiveData<[Name]> getById(long id);
    
    @Insert
    long insert([Name] entity);
    
    @Update
    void update([Name] entity);
    
    @Delete
    void delete([Name] entity);
    
    @Query("DELETE FROM [table_name]")
    void deleteAll();
}
```

## AsyncTask для AI запросов (Background Thread)
```java
private void makeAIRequest(String prompt, AIResponseCallback callback) {
    new Thread(() -> {
        try {
            // Background thread - network call
            String response = openAIService.makeRequest(prompt);
            
            // Switch to UI thread for callback
            runOnUiThread(() -> callback.onSuccess(response));
            
        } catch (Exception e) {
            runOnUiThread(() -> callback.onError(e.getMessage()));
        }
    }).start();
}

interface AIResponseCallback {
    void onSuccess(String response);
    void onError(String error);
}
```

## Общие импорты для Android
```java
// Activity/Fragment
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

// ViewBinding
import com.example.nomercy.databinding.*;

// ViewModel & LiveData
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

// Room
import androidx.room.*;

// Navigation
import androidx.navigation.NavController;
import androidx.navigation.Navigation;

// UI
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.android.material.snackbar.Snackbar;

// System
import android.content.Intent;
import android.content.Context;
import android.os.Bundle;
import android.util.Log;
```
