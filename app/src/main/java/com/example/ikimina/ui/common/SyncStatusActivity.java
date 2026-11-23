package com.example.ikimina.ui.common;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.ikimina.R;
import com.example.ikimina.data.api.ApiClient;
import com.example.ikimina.data.local.IkiminaDatabase;
import com.example.ikimina.data.local.entity.LocalPendingSync;
import com.example.ikimina.data.local.entity.SyncMetadata;
import com.example.ikimina.data.sync.SyncManager;
import com.example.ikimina.databinding.ActivitySyncStatusBinding;
import com.example.ikimina.ui.adapter.PendingSyncAdapter;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class SyncStatusActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivitySyncStatusBinding binding;
    private SyncManager syncManager;
    private PendingSyncAdapter adapter;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySyncStatusBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        syncManager = SyncManager.getInstance(this);

        binding.toolbarSync.setNavigationOnClickListener(v -> finish());

        adapter = new PendingSyncAdapter(this);
        binding.rvPendingOperations.setLayoutManager(new LinearLayoutManager(this));
        binding.rvPendingOperations.setAdapter(adapter);

        binding.tvActiveServerUrl.setText("Server: " + ApiClient.getActiveBaseUrl());

        setupListeners();
        observeSyncData();
    }

    private void setupListeners() {
        binding.btnSyncNow.setOnClickListener(v -> triggerManualSync());

        binding.btnViewConflicts.setOnClickListener(v -> {
            startActivity(new Intent(this, SyncConflictsActivity.class));
        });
    }

    private void observeSyncData() {
        // Observe live pending operations
        IkiminaDatabase.getInstance(this).pendingSyncDao().getAllPendingLiveData().observe(this, list -> {
            updatePendingList(list);
        });

        // Observe sync metadata
        IkiminaDatabase.getInstance(this).syncDao().getMetadataLive().observe(this, meta -> {
            if (meta != null) {
                binding.tvLastSyncTime.setText("Last Synchronized: " + dateFormat.format(new Date(meta.getLastSyncTimestamp())));
            }
        });

        updateNetworkCard();
    }

    private void updateNetworkCard() {
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            boolean isLive = syncManager.verifyServerReachability();
            runOnUiThread(() -> {
                if (isLive) {
                    binding.ivNetworkStatusIcon.setColorFilter(Color.parseColor("#2E7D32"));
                    binding.tvNetworkStatusTitle.setText("Online — Connected to MySQL");
                    binding.tvNetworkStatusTitle.setTextColor(Color.parseColor("#1B5E20"));
                    binding.tvActiveServerUrl.setText("Server: " + ApiClient.getActiveBaseUrl());
                } else {
                    binding.ivNetworkStatusIcon.setColorFilter(Color.parseColor("#F57C00"));
                    binding.tvNetworkStatusTitle.setText("Offline — SQLite Local Cache");
                    binding.tvNetworkStatusTitle.setTextColor(Color.parseColor("#E65100"));
                }
            });
        });
    }

    private void updatePendingList(List<LocalPendingSync> list) {
        int count = (list != null) ? list.size() : 0;
        binding.tvPendingBadge.setText(count + " Pending");

        if (count > 0) {
            binding.tvEmptyPending.setVisibility(View.GONE);
            binding.rvPendingOperations.setVisibility(View.VISIBLE);
            adapter.setItems(list);
        } else {
            binding.tvEmptyPending.setVisibility(View.VISIBLE);
            binding.rvPendingOperations.setVisibility(View.GONE);
            adapter.setItems(null);
        }
    }

    private void triggerManualSync() {
        binding.pbSyncProgress.setVisibility(View.VISIBLE);
        binding.btnSyncNow.setEnabled(false);
        Toast.makeText(this, "Initiating high-detection synchronization...", Toast.LENGTH_SHORT).show();

        syncManager.syncAllPending(new SyncManager.SyncCallback() {
            @Override
            public void onSyncProgress(int syncedCount, int totalCount, String currentMessage) {
                runOnUiThread(() -> {
                    Toast.makeText(SyncStatusActivity.this, "Synced " + syncedCount + "/" + totalCount + ": " + currentMessage, Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onSyncComplete(int totalSynced) {
                runOnUiThread(() -> {
                    binding.pbSyncProgress.setVisibility(View.GONE);
                    binding.btnSyncNow.setEnabled(true);
                    updateNetworkCard();
                    Toast.makeText(SyncStatusActivity.this, "Sync complete! " + totalSynced + " items successfully synced to MySQL.", Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onSyncError(String error) {
                runOnUiThread(() -> {
                    binding.pbSyncProgress.setVisibility(View.GONE);
                    binding.btnSyncNow.setEnabled(true);
                    updateNetworkCard();
                    Toast.makeText(SyncStatusActivity.this, "Sync Notice: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateNetworkCard();
    }
}
