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
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

public class UserAdapter extends RecyclerView.Adapter<UserAdapter.ViewHolder> {

    public interface OnUserClickListener {
        void onUserClick(JsonObject user);
    }

    private final Context context;
    private final List<JsonObject> items = new ArrayList<>();
    private final OnUserClickListener listener;

    public UserAdapter(Context context, OnUserClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setItems(List<JsonObject> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_admin_user, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        JsonObject obj = items.get(position);

        String fullName = obj.has("full_name") ? obj.get("full_name").getAsString() : "User";
        String email = obj.has("email") ? obj.get("email").getAsString() : "";
        String phone = obj.has("phone") ? obj.get("phone").getAsString() : "";
        String role = obj.has("role") && !obj.get("role").isJsonNull() ? obj.get("role").getAsString().trim()
                : (obj.has("role_name") && !obj.get("role_name").isJsonNull() ? obj.get("role_name").getAsString().trim() : "MEMBER");
        String status = obj.has("status") && !obj.get("status").isJsonNull() ? obj.get("status").getAsString().trim() : "ACTIVE";
        String coopName = obj.has("cooperative_name") && !obj.get("cooperative_name").isJsonNull()
                ? obj.get("cooperative_name").getAsString() : "Platform Administrator";

        holder.tvUserName.setText(fullName);
        holder.tvUserDetails.setText(phone + (email.isEmpty() ? "" : " • " + email));
        holder.tvUserCoop.setText(coopName);
        holder.tvUserRoleBadge.setText(role.toUpperCase());
        holder.tvUserStatus.setText(status.toUpperCase());

        String photo = obj.has("profile_photo") && !obj.get("profile_photo").isJsonNull()
                ? obj.get("profile_photo").getAsString() : null;
        if (holder.ivUserAvatar != null) {
            ImageLoaderHelper.loadImage(photo, holder.ivUserAvatar, R.drawable.ic_member_avatar);
        }

        // Status badge colors
        if ("ACTIVE".equalsIgnoreCase(status)) {
            holder.tvUserStatus.setBackgroundResource(R.drawable.bg_badge_success);
            holder.tvUserStatus.setTextColor(ContextCompat.getColor(context, R.color.status_success));
        } else {
            holder.tvUserStatus.setBackgroundResource(R.drawable.bg_badge_rejected);
            holder.tvUserStatus.setTextColor(ContextCompat.getColor(context, R.color.status_rejected));
        }

        // Role badge colors & backgrounds
        if ("ADMIN".equalsIgnoreCase(role)) {
            holder.tvUserRoleBadge.setBackgroundResource(R.drawable.bg_badge_primary);
            holder.tvUserRoleBadge.setTextColor(ContextCompat.getColor(context, R.color.primary_gold));
        } else if ("PRESIDENT".equalsIgnoreCase(role)) {
            holder.tvUserRoleBadge.setBackgroundResource(R.drawable.bg_badge_pending);
            holder.tvUserRoleBadge.setTextColor(ContextCompat.getColor(context, R.color.primary_gold));
        } else {
            holder.tvUserRoleBadge.setBackgroundResource(R.drawable.bg_badge_processing);
            holder.tvUserRoleBadge.setTextColor(ContextCompat.getColor(context, R.color.status_processing));
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onUserClick(obj);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivUserAvatar;
        final TextView tvUserName;
        final TextView tvUserDetails;
        final TextView tvUserCoop;
        final TextView tvUserRoleBadge;
        final TextView tvUserStatus;

        ViewHolder(View itemView) {
            super(itemView);
            ivUserAvatar = itemView.findViewById(R.id.ivUserAvatar);
            tvUserName = itemView.findViewById(R.id.tvUserName);
            tvUserDetails = itemView.findViewById(R.id.tvUserDetails);
            tvUserCoop = itemView.findViewById(R.id.tvUserCoop);
            tvUserRoleBadge = itemView.findViewById(R.id.tvUserRoleBadge);
            tvUserStatus = itemView.findViewById(R.id.tvUserStatus);
        }
    }
}
