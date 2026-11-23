package com.example.ikimina.ui.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ikimina.R;
import com.example.ikimina.util.ImageLoaderHelper;
import com.google.android.material.button.MaterialButton;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

public class PresidentAdapter extends RecyclerView.Adapter<PresidentAdapter.PresidentViewHolder> {

    public interface OnPresidentActionListener {
        void onPresidentClick(JsonObject president);
        void onAssignReplaceClick(JsonObject president);
        void onResetPasswordClick(JsonObject president);
    }

    private final Context context;
    private final List<JsonObject> presidents = new ArrayList<>();
    private final OnPresidentActionListener listener;

    public PresidentAdapter(Context context, OnPresidentActionListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setItems(List<JsonObject> items) {
        presidents.clear();
        if (items != null) {
            presidents.addAll(items);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PresidentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_admin_president, parent, false);
        return new PresidentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PresidentViewHolder holder, int position) {
        JsonObject item = presidents.get(position);

        String name = item.has("full_name") && !item.get("full_name").isJsonNull() ? item.get("full_name").getAsString() : "President";
        String email = item.has("email") && !item.get("email").isJsonNull() ? item.get("email").getAsString() : "No email";
        String phone = item.has("phone") && !item.get("phone").isJsonNull() ? item.get("phone").getAsString() : "-";
        String nid = item.has("national_id") && !item.get("national_id").isJsonNull() ? item.get("national_id").getAsString() : "-";
        String status = item.has("status") && !item.get("status").isJsonNull() ? item.get("status").getAsString() : "ACTIVE";
        String coopName = item.has("cooperative_name") && !item.get("cooperative_name").isJsonNull() ? item.get("cooperative_name").getAsString() : null;

        holder.tvPresidentName.setText(name);
        holder.tvPresidentEmail.setText(email);
        holder.tvPresidentPhone.setText(context.getString(R.string.lbl_phone_prefix, phone));
        holder.tvPresidentNid.setText(context.getString(R.string.lbl_nid_prefix, nid));

        String photo = item.has("profile_photo") && !item.get("profile_photo").isJsonNull()
                ? item.get("profile_photo").getAsString() : null;
        if (holder.ivPresidentAvatar != null) {
            holder.ivPresidentAvatar.setVisibility(View.VISIBLE);
            ImageLoaderHelper.loadImage(photo, holder.ivPresidentAvatar, R.drawable.ic_member_avatar);
        }
        if (holder.tvPresidentInitials != null) {
            holder.tvPresidentInitials.setVisibility(View.GONE);
        }

        // Status Badge
        holder.tvPresidentStatus.setText(status.toUpperCase());
        if ("ACTIVE".equalsIgnoreCase(status)) {
            holder.tvPresidentStatus.setBackgroundResource(R.drawable.bg_badge_success);
            holder.tvPresidentStatus.setTextColor(ContextCompat.getColor(context, R.color.status_success));
        } else {
            holder.tvPresidentStatus.setBackgroundResource(R.drawable.bg_badge_rejected);
            holder.tvPresidentStatus.setTextColor(ContextCompat.getColor(context, R.color.status_rejected));
        }

        // Cooperative
        if (coopName != null && !coopName.trim().isEmpty()) {
            holder.tvCooperativeAssignment.setText(context.getString(R.string.lbl_assigned_prefix, coopName));
            holder.tvCooperativeAssignment.setTextColor(ContextCompat.getColor(context, R.color.primary_dark_green));
            holder.btnAssignReplace.setText(R.string.btn_reassign);
        } else {
            holder.tvCooperativeAssignment.setText(R.string.lbl_unassigned_pending);
            holder.tvCooperativeAssignment.setTextColor(ContextCompat.getColor(context, R.color.accent_gold_dark));
            holder.btnAssignReplace.setText(R.string.btn_assign_coop);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onPresidentClick(item);
        });

        holder.btnAssignReplace.setOnClickListener(v -> {
            if (listener != null) listener.onAssignReplaceClick(item);
        });

        holder.btnResetPassword.setOnClickListener(v -> {
            if (listener != null) listener.onResetPasswordClick(item);
        });
    }

    @Override
    public int getItemCount() {
        return presidents.size();
    }

    static class PresidentViewHolder extends RecyclerView.ViewHolder {
        ImageView ivPresidentAvatar;
        TextView tvPresidentInitials, tvPresidentName, tvPresidentEmail, tvPresidentStatus;
        TextView tvCooperativeAssignment, tvPresidentPhone, tvPresidentNid;
        MaterialButton btnResetPassword, btnAssignReplace;

        public PresidentViewHolder(@NonNull View itemView) {
            super(itemView);
            ivPresidentAvatar = itemView.findViewById(R.id.ivPresidentAvatar);
            tvPresidentInitials = itemView.findViewById(R.id.tvPresidentInitials);
            tvPresidentName = itemView.findViewById(R.id.tvPresidentName);
            tvPresidentEmail = itemView.findViewById(R.id.tvPresidentEmail);
            tvPresidentStatus = itemView.findViewById(R.id.tvPresidentStatus);
            tvCooperativeAssignment = itemView.findViewById(R.id.tvCooperativeAssignment);
            tvPresidentPhone = itemView.findViewById(R.id.tvPresidentPhone);
            tvPresidentNid = itemView.findViewById(R.id.tvPresidentNid);
            btnResetPassword = itemView.findViewById(R.id.btnResetPassword);
            btnAssignReplace = itemView.findViewById(R.id.btnAssignReplace);
        }
    }
}