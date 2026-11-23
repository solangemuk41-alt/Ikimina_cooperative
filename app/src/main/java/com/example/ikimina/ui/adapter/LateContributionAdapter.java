package com.example.ikimina.ui.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ikimina.R;
import com.google.android.material.button.MaterialButton;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class LateContributionAdapter extends RecyclerView.Adapter<LateContributionAdapter.LateViewHolder> {

    public interface OnLateRequestActionCallback {
        void onApprove(long requestId, String memberName);
        void onReject(long requestId, String memberName);
    }

    private final Context context;
    private final List<JsonObject> requestList = new ArrayList<>();
    private final OnLateRequestActionCallback callback;

    public LateContributionAdapter(Context context, OnLateRequestActionCallback callback) {
        this.context = context;
        this.callback = callback;
    }

    public void setRequests(List<JsonObject> requests) {
        this.requestList.clear();
        if (requests != null) {
            this.requestList.addAll(requests);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LateViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_late_contribution_request, parent, false);
        return new LateViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull LateViewHolder holder, int position) {
        JsonObject item = requestList.get(position);

        long id = item.has("id") ? item.get("id").getAsLong() : 0;
        String name = item.has("full_name") ? item.get("full_name").getAsString() : "Member";
        String periodName = item.has("period_name") ? item.get("period_name").getAsString() : "Contribution Period";
        String reason = item.has("reason") ? item.get("reason").getAsString() : "No reason provided";
        String status = item.has("status") ? item.get("status").getAsString().toUpperCase() : "PENDING";

        int shares = item.has("shares_count") ? item.get("shares_count").getAsInt() : 1;
        double amount = item.has("amount") ? item.get("amount").getAsDouble() : 10000.0;
        double penalty = item.has("penalty_amount") ? item.get("penalty_amount").getAsDouble() : 1000.0;
        double total = item.has("total_due") ? item.get("total_due").getAsDouble() : (amount + penalty);

        holder.tvMemberName.setText(name);
        holder.tvPeriodTitle.setText(periodName);
        holder.tvMemberReason.setText(context.getString(R.string.lbl_reason_prefix, reason));
        holder.tvBreakdown.setText(context.getString(R.string.lbl_shares_count_penalty_format, shares, String.format(Locale.US, "%,.0f", amount), String.format(Locale.US, "%,.0f", penalty)));
        holder.tvTotalDue.setText(String.format(Locale.US, "%,.0f RWF", total));

        holder.tvLateStatusBadge.setText(status);
        if ("PENDING".equals(status)) {
            holder.tvLateStatusBadge.setBackgroundColor(ContextCompat.getColor(context, R.color.primary_gold));
            holder.layoutActions.setVisibility(View.VISIBLE);
            holder.btnApprove.setOnClickListener(v -> {
                if (callback != null) callback.onApprove(id, name);
            });
            holder.btnReject.setOnClickListener(v -> {
                if (callback != null) callback.onReject(id, name);
            });
        } else if ("APPROVED".equals(status)) {
            holder.tvLateStatusBadge.setBackgroundColor(ContextCompat.getColor(context, R.color.primary_green));
            holder.layoutActions.setVisibility(View.GONE);
        } else if ("PAID".equals(status)) {
            holder.tvLateStatusBadge.setBackgroundColor(ContextCompat.getColor(context, R.color.primary_dark_green));
            holder.layoutActions.setVisibility(View.GONE);
        } else {
            holder.tvLateStatusBadge.setBackgroundColor(ContextCompat.getColor(context, R.color.danger_red));
            holder.layoutActions.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return requestList.size();
    }

    static class LateViewHolder extends RecyclerView.ViewHolder {
        TextView tvMemberName, tvPeriodTitle, tvMemberReason, tvBreakdown, tvTotalDue, tvLateStatusBadge;
        LinearLayout layoutActions;
        MaterialButton btnApprove, btnReject;

        public LateViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMemberName = itemView.findViewById(R.id.tvMemberName);
            tvPeriodTitle = itemView.findViewById(R.id.tvPeriodTitle);
            tvMemberReason = itemView.findViewById(R.id.tvMemberReason);
            tvBreakdown = itemView.findViewById(R.id.tvBreakdown);
            tvTotalDue = itemView.findViewById(R.id.tvTotalDue);
            tvLateStatusBadge = itemView.findViewById(R.id.tvLateStatusBadge);
            layoutActions = itemView.findViewById(R.id.layoutActions);
            btnApprove = itemView.findViewById(R.id.btnApprove);
            btnReject = itemView.findViewById(R.id.btnReject);
        }
    }
}
