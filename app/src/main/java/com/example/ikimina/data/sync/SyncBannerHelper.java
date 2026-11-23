package com.example.ikimina.data.sync;

import android.content.Intent;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ikimina.R;
import com.example.ikimina.ui.common.SyncStatusActivity;
import com.google.android.material.button.MaterialButton;

public class SyncBannerHelper {

    public static void bind(AppCompatActivity activity, View bannerRoot) {
        if (bannerRoot == null) return;

        TextView tvMessage = bannerRoot.findViewById(R.id.tvSyncMessage);
        MaterialButton btnSync = bannerRoot.findViewById(R.id.btnSyncNow);
        ProgressBar pbSyncing = bannerRoot.findViewById(R.id.pbSyncing);

        SyncManager syncManager = SyncManager.getInstance(activity);

        bannerRoot.setOnClickListener(v -> {
            activity.startActivity(new Intent(activity, SyncStatusActivity.class));
        });

        syncManager.getPendingCountLiveData().observe(activity, count -> {
            if (count == null || count == 0) {
                bannerRoot.setVisibility(View.GONE);
            } else {
                bannerRoot.setVisibility(View.VISIBLE);
                if (tvMessage != null) {
                    tvMessage.setText(activity.getString(R.string.sync_offline_pending_format, count));
                }
            }
        });

        if (btnSync != null) {
            btnSync.setOnClickListener(v -> {
                if (!syncManager.isOnline()) {
                    Toast.makeText(activity, activity.getString(R.string.sync_offline_toast), Toast.LENGTH_LONG).show();
                    return;
                }

                btnSync.setEnabled(false);
                if (pbSyncing != null) pbSyncing.setVisibility(View.VISIBLE);

                syncManager.syncAllPending(new SyncManager.SyncCallback() {
                    @Override
                    public void onSyncProgress(int syncedCount, int totalCount, String currentMessage) {
                        activity.runOnUiThread(() -> {
                            if (tvMessage != null) {
                                tvMessage.setText(activity.getString(R.string.sync_progress_format, syncedCount, totalCount));
                            }
                        });
                    }

                    @Override
                    public void onSyncComplete(int totalSynced) {
                        activity.runOnUiThread(() -> {
                            btnSync.setEnabled(true);
                            if (pbSyncing != null) pbSyncing.setVisibility(View.GONE);
                            if (totalSynced > 0) {
                                Toast.makeText(activity, activity.getString(R.string.sync_success_format, totalSynced), Toast.LENGTH_LONG).show();
                            }
                        });
                    }

                    @Override
                    public void onSyncError(String error) {
                        activity.runOnUiThread(() -> {
                            btnSync.setEnabled(true);
                            if (pbSyncing != null) pbSyncing.setVisibility(View.GONE);
                            Toast.makeText(activity, error, Toast.LENGTH_SHORT).show();
                        });
                    }
                });
            });
        }
    }
}
