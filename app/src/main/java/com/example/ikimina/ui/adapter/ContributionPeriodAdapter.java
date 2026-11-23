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
import com.google.android.material.button.MaterialButton;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ContributionPeriodAdapter extends RecyclerView.Adapter<ContributionPeriodAdapter.PeriodViewHolder> {

    public interface OnPeriodActionCallback {
        void onOpenPeriod(long periodId, String periodName);
        void onClosePeriod(long periodId, String periodName);
        void onViewProgress(long periodId, String periodName, String status, String dates);
        void onEditPeriod(JsonObject period);
        void onToggleLoans(long periodId, String periodName, boolean currentlyEnabled);
    }

    private final Context context;
    private final List<JsonObject> periodList = new ArrayList<>();
    private final OnPeriodActionCallback callback;

    public ContributionPeriodAdapter(Context context, OnPeriodActionCallback callback) {
        this.context = context;
        this.callback = callback;
    }

    public void setPeriods(List<JsonObject> periods) {
        this.periodList.clear();
        if (periods != null) {
            this.periodList.addAll(periods);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PeriodViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_contribution_period, parent, false);
        return new PeriodViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull PeriodViewHolder holder, int position) {
        JsonObject item = periodList.get(position);

        long id = item.has("id") ? item.get("id").getAsLong() : 0;
        String name = item.has("name") ? item.get("name").getAsString() : "Period";
        String desc = item.has("description") ? item.get("description").getAsString() : "Standard monthly share window";
        String start = item.has("start_datetime") ? item.get("start_datetime").getAsString() : "";
        String end = item.has("end_datetime") ? item.get("end_datetime").getAsString() : "";
        String status = item.has("status") ? item.get("status").getAsString().toUpperCase() : "SCHEDULED";

        int totalMembers = item.has("total_active_members") ? item.get("total_active_members").getAsInt() : 0;
        int contributed = item.has("contributed_members_count") ? item.get("contributed_members_count").getAsInt() : 0;
        int missed = item.has("non_contributors_count") ? item.get("non_contributors_count").getAsInt() : 0;
        int shares = item.has("total_shares_collected") ? item.get("total_shares_collected").getAsInt() : 0;
        double amount = item.has("total_amount_collected") ? item.get("total_amount_collected").getAsDouble() : 0.0;

        holder.tvPeriodTitle.setText(name);
        holder.tvPeriodDescription.setText(desc);
        holder.tvDateRange.setText(start + " — " + end);

        double sharePrice = item.has("share_price") && !item.get("share_price").isJsonNull()
                ? item.get("share_price").getAsDouble() : 10000.0;
        double penaltyAmount = item.has("penalty_amount") && !item.get("penalty_amount").isJsonNull()
                ? item.get("penalty_amount").getAsDouble() : 1000.0;
        int minShares = item.has("min_shares") && !item.get("min_shares").isJsonNull()
                ? item.get("min_shares").getAsInt() : 1;

        if (holder.tvPeriodPolicy != null) {
            holder.tvPeriodPolicy.setText(String.format(Locale.US, "1 Share = %,.0f RWF • Min: %d • Penalty = %,.0f RWF", sharePrice, minShares, penaltyAmount));
        }

        boolean enableLoans = item.has("enable_loans") && !item.get("enable_loans").isJsonNull()
                && item.get("enable_loans").getAsInt() == 1;

        if (holder.tvLoanPolicyBadge != null) {
            if (enableLoans) {
                holder.tvLoanPolicyBadge.setText(R.string.lbl_loans_allowed_badge);
                holder.tvLoanPolicyBadge.setBackgroundResource(R.drawable.bg_badge_success);
                holder.tvLoanPolicyBadge.setTextColor(ContextCompat.getColor(context, R.color.status_success));
            } else {
                holder.tvLoanPolicyBadge.setText(R.string.lbl_loans_disabled_badge);
                holder.tvLoanPolicyBadge.setBackgroundResource(R.drawable.bg_badge_pending);
                holder.tvLoanPolicyBadge.setTextColor(ContextCompat.getColor(context, R.color.danger_red));
            }
        }

        if (holder.btnToggleLoans != null) {
            holder.btnToggleLoans.setText(enableLoans ? R.string.lbl_disable_loans_action : R.string.lbl_enable_loans_action);
            holder.btnToggleLoans.setOnClickListener(v -> {
                if (callback != null) callback.onToggleLoans(id, name, enableLoans);
            });
        }

        if (holder.btnEditPeriod != null) {
            holder.btnEditPeriod.setOnClickListener(v -> {
                if (callback != null) callback.onEditPeriod(item);
            });
        }

        holder.tvProgressMembers.setText(contributed + " / " + totalMembers + " Contributed" + (missed > 0 ? " (" + missed + " missed)" : ""));
        holder.tvTotalCollected.setText(String.format(Locale.US, "%,.0f RWF (%d shares)", amount, shares));

        holder.tvStatusBadge.setText(status);
        int pendingCount = item.has("pending_contributions_count") ? item.get("pending_contributions_count").getAsInt() : 0;
        if (pendingCount > 0) {
            holder.tvPendingBadge.setVisibility(View.VISIBLE);
            holder.tvPendingBadge.setText("⌛ " + pendingCount + " Pending");
        } else {
            holder.tvPendingBadge.setVisibility(View.GONE);
        }
        if ("OPEN".equals(status)) {
            holder.tvStatusBadge.setBackgroundColor(ContextCompat.getColor(context, R.color.primary_green));
            holder.btnTogglePeriod.setText(R.string.lbl_close_period);
            holder.btnTogglePeriod.setBackgroundColor(ContextCompat.getColor(context, R.color.danger_red));
            holder.btnTogglePeriod.setOnClickListener(v -> {
                if (callback != null) callback.onClosePeriod(id, name);
            });
        } else {
            holder.tvStatusBadge.setBackgroundColor(ContextCompat.getColor(context, R.color.text_secondary));
            holder.btnTogglePeriod.setText(R.string.lbl_open_period);
            holder.btnTogglePeriod.setBackgroundColor(ContextCompat.getColor(context, R.color.primary_dark_green));
            holder.btnTogglePeriod.setOnClickListener(v -> {
                if (callback != null) callback.onOpenPeriod(id, name);
            });
        }

        holder.btnViewProgress.setOnClickListener(v -> {
            if (callback != null) callback.onViewProgress(id, name, status, start + " — " + end);
        });
        holder.itemView.setOnClickListener(v -> {
            if (callback != null) callback.onViewProgress(id, name, status, start + " — " + end);
        });
    }

    @Override
    public int getItemCount() {
        return periodList.size();
    }

    static class PeriodViewHolder extends RecyclerView.ViewHolder {
        TextView tvPeriodTitle, tvPeriodDescription, tvDateRange, tvPeriodPolicy, tvLoanPolicyBadge, tvStatusBadge, tvProgressMembers, tvTotalCollected, tvPendingBadge;
        MaterialButton btnViewProgress, btnTogglePeriod, btnEditPeriod, btnToggleLoans;

        public PeriodViewHolder(@NonNull View itemView) {
            super(itemView);
            tvPeriodTitle = itemView.findViewById(R.id.tvPeriodTitle);
            tvPeriodDescription = itemView.findViewById(R.id.tvPeriodDescription);
            tvDateRange = itemView.findViewById(R.id.tvDateRange);
            tvPeriodPolicy = itemView.findViewById(R.id.tvPeriodPolicy);
            tvLoanPolicyBadge = itemView.findViewById(R.id.tvLoanPolicyBadge);
            tvStatusBadge = itemView.findViewById(R.id.tvStatusBadge);
            tvPendingBadge = itemView.findViewById(R.id.tvPendingBadge);
            tvProgressMembers = itemView.findViewById(R.id.tvProgressMembers);
            tvTotalCollected = itemView.findViewById(R.id.tvTotalCollected);
            btnViewProgress = itemView.findViewById(R.id.btnViewProgress);
            btnTogglePeriod = itemView.findViewById(R.id.btnTogglePeriod);
            btnEditPeriod = itemView.findViewById(R.id.btnEditPeriod);
            btnToggleLoans = itemView.findViewById(R.id.btnToggleLoans);
        }
    }
}
