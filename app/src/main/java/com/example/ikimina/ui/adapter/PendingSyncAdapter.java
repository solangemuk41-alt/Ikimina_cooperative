package com.example.ikimina.ui.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ikimina.data.local.entity.LocalPendingSync;
import com.example.ikimina.databinding.ItemPendingSyncBinding;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class PendingSyncAdapter extends RecyclerView.Adapter<PendingSyncAdapter.SyncViewHolder> {

    private final Context context;
    private final List<LocalPendingSync> items = new ArrayList<>();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault());

    public PendingSyncAdapter(Context context) {
        this.context = context;
    }

    public void setItems(List<LocalPendingSync> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public SyncViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemPendingSyncBinding binding = ItemPendingSyncBinding.inflate(LayoutInflater.from(context), parent, false);
        return new SyncViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull SyncViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class SyncViewHolder extends RecyclerView.ViewHolder {
        private final ItemPendingSyncBinding binding;

        public SyncViewHolder(ItemPendingSyncBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(LocalPendingSync item) {
            binding.tvActionTypeBadge.setText(item.getActionType() != null ? item.getActionType() : "ACTION");
            binding.tvSyncDescription.setText(item.getDescription() != null ? item.getDescription() : "Offline Transaction");

            String key = item.getIdempotencyKey();
            if (key != null && !key.isEmpty()) {
                binding.tvIdempotencyKey.setText("Idempotency: " + key);
                binding.tvIdempotencyKey.setVisibility(android.view.View.VISIBLE);
            } else {
                binding.tvIdempotencyKey.setVisibility(android.view.View.GONE);
            }

            binding.tvSyncTime.setText(dateFormat.format(new Date(item.getTimestamp())));

            String status = item.getStatus() != null ? item.getStatus() : "PENDING";
            binding.tvSyncStatusBadge.setText(status);

            if ("FAILED".equalsIgnoreCase(status)) {
                binding.tvSyncStatusBadge.setTextColor(Color.RED);
            } else if ("SYNCING".equalsIgnoreCase(status)) {
                binding.tvSyncStatusBadge.setTextColor(Color.parseColor("#E8C44F"));
            } else {
                binding.tvSyncStatusBadge.setTextColor(Color.parseColor("#1B5E20"));
            }

            int retries = item.getRetryCount();
            long lastAttempt = item.getLastAttemptTimestamp();
            String attemptStr = (lastAttempt > 0) ? dateFormat.format(new Date(lastAttempt)) : "None";
            binding.tvRetryInfo.setText("Retries: " + retries + " • Last Attempt: " + attemptStr);
        }
    }
}
