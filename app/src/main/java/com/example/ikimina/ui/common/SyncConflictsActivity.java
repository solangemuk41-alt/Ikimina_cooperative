package com.example.ikimina.ui.common;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ikimina.data.local.IkiminaDatabase;
import com.example.ikimina.databinding.ActivitySyncConflictsBinding;

public class SyncConflictsActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivitySyncConflictsBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySyncConflictsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbarConflicts.setNavigationOnClickListener(v -> finish());

        IkiminaDatabase.getInstance(this).syncDao().getPendingConflictCountLive().observe(this, count -> {
            boolean hasConflicts = (count != null && count > 0);
            binding.tvEmptyConflicts.setVisibility(hasConflicts ? View.GONE : View.VISIBLE);
            binding.rvConflicts.setVisibility(hasConflicts ? View.VISIBLE : View.GONE);
        });
    }
}
