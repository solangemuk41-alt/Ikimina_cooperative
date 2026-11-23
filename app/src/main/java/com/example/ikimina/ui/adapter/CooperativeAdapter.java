package com.example.ikimina.ui.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ikimina.R;
import com.example.ikimina.data.local.entity.LocalCooperative;

import java.util.ArrayList;
import java.util.List;

public class CooperativeAdapter extends RecyclerView.Adapter<CooperativeAdapter.ViewHolder> {

    public interface OnCooperativeClickListener {
        void onCooperativeClick(LocalCooperative cooperative);
    }

    private final Context context;
    private final List<LocalCooperative> items = new ArrayList<>();
    private final OnCooperativeClickListener listener;

    public CooperativeAdapter(Context context, OnCooperativeClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setItems(List<LocalCooperative> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_cooperative, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        LocalCooperative coop = items.get(position);
        holder.tvName.setText(coop.getName());
        holder.tvLocation.setText(coop.getProvince() + " • " + coop.getDistrict() + " / " + coop.getSector());
        holder.tvCode.setText(coop.getCode());
        holder.tvPhone.setText(coop.getPhone());
        holder.tvStatus.setText(coop.getStatus());

        if ("ACTIVE".equalsIgnoreCase(coop.getStatus())) {
            holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_success);
            holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.status_success));
        } else if ("PENDING_REVIEW".equalsIgnoreCase(coop.getStatus()) || "PENDING".equalsIgnoreCase(coop.getStatus())) {
            holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_pending);
            holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.status_pending));
        } else {
            holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_rejected);
            holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.status_rejected));
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCooperativeClick(coop);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvName;
        final TextView tvStatus;
        final TextView tvLocation;
        final TextView tvCode;
        final TextView tvPhone;

        ViewHolder(View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvCoopName);
            tvStatus = itemView.findViewById(R.id.tvCoopStatus);
            tvLocation = itemView.findViewById(R.id.tvCoopLocation);
            tvCode = itemView.findViewById(R.id.tvCoopCode);
            tvPhone = itemView.findViewById(R.id.tvCoopPhone);
        }
    }
}