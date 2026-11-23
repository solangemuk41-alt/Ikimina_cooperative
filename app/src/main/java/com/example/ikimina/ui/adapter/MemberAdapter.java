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

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MemberAdapter extends RecyclerView.Adapter<MemberAdapter.ViewHolder> {

    public interface OnMemberClickListener {
        void onMemberClick(JsonObject member);
    }

    private final Context context;
    private final List<JsonObject> items = new ArrayList<>();
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);
    private final OnMemberClickListener listener;

    public MemberAdapter(Context context) {
        this(context, null);
    }

    public MemberAdapter(Context context, OnMemberClickListener listener) {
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
        View view = LayoutInflater.from(context).inflate(R.layout.item_member, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        JsonObject obj = items.get(position);

        String fullName = obj.has("full_name") ? obj.get("full_name").getAsString() : "Member";
        String memberNumber = obj.has("member_number") && !obj.get("member_number").isJsonNull()
                ? obj.get("member_number").getAsString() : "MEM-REF";
        String phone = obj.has("phone") ? obj.get("phone").getAsString() : "";
        String status = obj.has("status") ? obj.get("status").getAsString() : "ACTIVE";

        double savings = obj.has("confirmed_balance") && !obj.get("confirmed_balance").isJsonNull()
                ? obj.get("confirmed_balance").getAsDouble() : 0.0;
        int shares = obj.has("shares_count") && !obj.get("shares_count").isJsonNull()
                ? obj.get("shares_count").getAsInt() : 0;

        holder.tvName.setText(fullName);
        holder.tvDetails.setText(memberNumber + " • " + phone);
        holder.tvSavings.setText(context.getString(R.string.title_savings) + ": " + currencyFormat.format(savings) + " RWF");
        holder.tvShares.setText(context.getString(R.string.title_shares) + ": " + shares);
        holder.tvStatus.setText("ACTIVE".equalsIgnoreCase(status) ? context.getString(R.string.status_active) : context.getString(R.string.status_inactive));

        String photo = obj.has("profile_photo") && !obj.get("profile_photo").isJsonNull()
                ? obj.get("profile_photo").getAsString() : null;
        if (holder.ivMemberAvatar != null) {
            ImageLoaderHelper.loadImage(photo, holder.ivMemberAvatar, R.drawable.ic_member_avatar);
        }

        if ("ACTIVE".equalsIgnoreCase(status)) {
            holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_success);
            holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.status_success));
        } else {
            holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_rejected);
            holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.status_rejected));
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onMemberClick(obj);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivMemberAvatar;
        final TextView tvName;
        final TextView tvStatus;
        final TextView tvDetails;
        final TextView tvSavings;
        final TextView tvShares;

        ViewHolder(View itemView) {
            super(itemView);
            ivMemberAvatar = itemView.findViewById(R.id.ivMemberAvatar);
            tvName = itemView.findViewById(R.id.tvMemberName);
            tvStatus = itemView.findViewById(R.id.tvMemberStatus);
            tvDetails = itemView.findViewById(R.id.tvMemberDetails);
            tvSavings = itemView.findViewById(R.id.tvMemberSavings);
            tvShares = itemView.findViewById(R.id.tvMemberShares);
        }
    }
}