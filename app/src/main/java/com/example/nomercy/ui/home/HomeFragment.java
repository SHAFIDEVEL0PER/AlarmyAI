package com.example.nomercy.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.ImageButton;
import android.widget.Switch;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nomercy.AlarmPreviewActivity;
import com.example.nomercy.R;
import com.example.nomercy.databinding.FragmentHomeBinding;
import com.example.nomercy.model.Alarm;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;
    private HomeViewModel homeViewModel;
    private AlarmAdapter alarmAdapter;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        homeViewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        binding = FragmentHomeBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        // Set up the RecyclerView
        RecyclerView recyclerView = binding.alarmsRecyclerView;
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        
        alarmAdapter = new AlarmAdapter(new ArrayList<>());
        recyclerView.setAdapter(alarmAdapter);
        
        // Set up the empty view
        TextView emptyView = binding.emptyAlarmsTextView;
        
        // Observe alarms list
        homeViewModel.getAlarms().observe(getViewLifecycleOwner(), alarms -> {
            alarmAdapter.updateAlarms(alarms);
            
            // Show empty view if no alarms
            if (alarms.isEmpty()) {
                recyclerView.setVisibility(View.GONE);
                emptyView.setVisibility(View.VISIBLE);
            } else {
                recyclerView.setVisibility(View.VISIBLE);
                emptyView.setVisibility(View.GONE);
            }
        });
        
        // Set up FAB to add new alarm
        FloatingActionButton fab = binding.addAlarmFab;
        fab.setOnClickListener(v -> {
            // Navigate to dashboard (new alarm) fragment
            Navigation.findNavController(v).navigate(R.id.navigation_dashboard);
        });
        
        return root;
    }

    @Override
    public void onResume() {
        super.onResume();
        // Refresh alarms when fragment is resumed
        homeViewModel.loadAlarms();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
    
    // Adapter for the alarms RecyclerView
    private class AlarmAdapter extends RecyclerView.Adapter<AlarmAdapter.AlarmViewHolder> {
        
        private List<Alarm> alarms;
        
        public AlarmAdapter(List<Alarm> alarms) {
            this.alarms = alarms;
        }
        
        public void updateAlarms(List<Alarm> newAlarms) {
            this.alarms = newAlarms;
            notifyDataSetChanged();
        }
        
        @NonNull
        @Override
        public AlarmViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_alarm, parent, false);
            return new AlarmViewHolder(view);
        }
        
        @Override
        public void onBindViewHolder(@NonNull AlarmViewHolder holder, int position) {
            Alarm alarm = alarms.get(position);
            
            holder.timeTextView.setText(alarm.getTimeString());
            holder.nameTextView.setText(alarm.getName());
            holder.daysTextView.setText(alarm.getDaysString());
            holder.enabledSwitch.setChecked(alarm.isEnabled());
            
            // Set up switch listener
            holder.enabledSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    int adapterPosition = holder.getAdapterPosition();
                    if (adapterPosition != RecyclerView.NO_POSITION) {
                        Alarm alarm = alarms.get(adapterPosition);
                        homeViewModel.toggleAlarmEnabled(alarm, isChecked);
                    }
                }
            });
            
            // Set up preview button
            holder.previewButton.setOnClickListener(v -> {
                int adapterPosition = holder.getAdapterPosition();
                if (adapterPosition != RecyclerView.NO_POSITION) {
                    Alarm previewAlarm = alarms.get(adapterPosition);
                    // Navigate to preview activity
                    Intent previewIntent = new Intent(getContext(), AlarmPreviewActivity.class);
                    previewIntent.putExtra("ALARM_ID", previewAlarm.getId());
                    previewIntent.putExtra("ALARM_NAME", previewAlarm.getName());
                    previewIntent.putExtra("CHALLENGE_TEXT", previewAlarm.getChallengeText());
                    previewIntent.putExtra("MISSION_TYPE", previewAlarm.getMissionType().name());
                    previewIntent.putExtra("PHOTO_DESCRIPTION", previewAlarm.getPhotoDescription());
                    previewIntent.putExtra("CHAT_HISTORY", previewAlarm.getChatHistory());
                    startActivity(previewIntent);
                }
            });
            
            // Set up delete button
            holder.deleteButton.setOnClickListener(v -> {
                int adapterPosition = holder.getAdapterPosition();
                if (adapterPosition != RecyclerView.NO_POSITION) {
                    homeViewModel.deleteAlarm(alarms.get(adapterPosition));
                }
            });
            
            // Set up item click to edit
            holder.itemView.setOnClickListener(v -> {
                // Navigate to dashboard fragment with alarm ID
                Bundle args = new Bundle();
                args.putLong("ALARM_ID", alarm.getId());
                Navigation.findNavController(v).navigate(R.id.navigation_dashboard, args);
            });
        }
        
        @Override
        public int getItemCount() {
            return alarms.size();
        }
        
        class AlarmViewHolder extends RecyclerView.ViewHolder {
            TextView timeTextView;
            TextView nameTextView;
            TextView daysTextView;
            Switch enabledSwitch;
            ImageButton previewButton;
            ImageButton deleteButton;
            
            public AlarmViewHolder(@NonNull View itemView) {
                super(itemView);
                timeTextView = itemView.findViewById(R.id.alarmTimeTextView);
                nameTextView = itemView.findViewById(R.id.alarmNameTextView);
                daysTextView = itemView.findViewById(R.id.alarmDaysTextView);
                enabledSwitch = itemView.findViewById(R.id.alarmSwitch);
                previewButton = itemView.findViewById(R.id.previewAlarmButton);
                deleteButton = itemView.findViewById(R.id.deleteAlarmButton);
            }
        }
    }
}