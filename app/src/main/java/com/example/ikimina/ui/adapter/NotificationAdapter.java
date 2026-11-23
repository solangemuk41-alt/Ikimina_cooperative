package com.example.ikimina.ui.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ikimina.R;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.ViewHolder> {

    public interface OnNotificationClickListener {
        void onNotificationClick(JsonObject notification);
    }

    private final Context context;
    private final List<JsonObject> items = new ArrayList<>();
    private final OnNotificationClickListener listener;

    public NotificationAdapter(Context context, OnNotificationClickListener listener) {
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
        View view = LayoutInflater.from(context).inflate(R.layout.item_notification, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        JsonObject item = items.get(position);
        String title = item.has("title") ? item.get("title").getAsString() : "Notification";
        String message = item.has("message") ? item.get("message").getAsString() : "";
        String type = item.has("type") ? item.get("type").getAsString() : "SYSTEM";
        String date = item.has("created_at") ? item.get("created_at").getAsString() : "";
        int isRead = item.has("is_read") ? item.get("is_read").getAsInt() : 0;

        holder.tvTitle.setText(title);
        holder.tvMessage.setText(message);
        holder.tvType.setText(type);
        holder.tvDate.setText(date);
        holder.viewUnreadDot.setVisibility(isRead == 0 ? View.VISIBLE : View.GONE);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onNotificationClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        View viewUnreadDot;
        TextView tvType;
        TextView tvDate;
        TextView tvTitle;
        TextView tvMessage;

        ViewHolder(View itemView) {
            super(itemView);
            viewUnreadDot = itemView.findViewById(R.id.viewUnreadDot);
            tvType = itemView.findViewById(R.id.tvNotificationType);
            tvDate = itemView.findViewById(R.id.tvNotificationDate);
            tvTitle = itemView.findViewById(R.id.tvNotificationTitle);
            tvMessage = itemView.findViewById(R.id.tvNotificationMessage);
        }
    }
}
