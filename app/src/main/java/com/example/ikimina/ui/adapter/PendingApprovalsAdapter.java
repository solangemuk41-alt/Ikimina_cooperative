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
import com.example.ikimina.data.model.PendingApprovalItem;
import com.google.android.material.button.MaterialButton;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PendingApprovalsAdapter extends RecyclerView.Adapter<PendingApprovalsAdapter.ViewHolder> {

    public interface OnApprovalActionListener {
        void onApprove(PendingApprovalItem item);
        void onReject(PendingApprovalItem item);
    }

    private final Context context;
    private final List<PendingApprovalItem> items = new ArrayList<>();
    private final OnApprovalActionListener listener;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    public PendingApprovalsAdapter(Context context, OnApprovalActionListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setItems(List<PendingApprovalItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_pending_approval, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PendingApprovalItem item = items.get(position);

        String type = item.getType();
        if (PendingApprovalItem.TYPE_CONTRIBUTION.equalsIgnoreCase(type)) {
            holder.tvTypeBadge.setText(context.getString(R.string.lbl_type_contribution));
            holder.tvTypeBadge.setBackgroundResource(R.drawable.bg_badge_success);
            holder.tvTypeBadge.setTextColor(ContextCompat.getColor(context, R.color.status_success));
            holder.tvSavingsNotice.setVisibility(View.VISIBLE);
            holder.tvSavingsNotice.setText(context.getString(R.string.title_savings) + ": " + currencyFormat.format(item.getSavingsBalance()) + " RWF");
            holder.tvDetails.setText(item.getReasonOrPurpose());
        } else if (PendingApprovalItem.TYPE_LOAN_REPAYMENT.equalsIgnoreCase(type)) {
            holder.tvTypeBadge.setText(context.getString(R.string.lbl_type_loan_repayment));
            holder.tvTypeBadge.setBackgroundResource(R.drawable.bg_badge_processing);
            holder.tvTypeBadge.setTextColor(ContextCompat.getColor(context, R.color.primary_dark_green));
            holder.tvSavingsNotice.setVisibility(View.VISIBLE);
            holder.tvSavingsNotice.setText(context.getString(R.string.title_savings) + ": " + currencyFormat.format(item.getSavingsBalance()) + " RWF");
            holder.tvDetails.setText(item.getReasonOrPurpose());
        } else if (PendingApprovalItem.TYPE_LOAN.equalsIgnoreCase(type)) {
            holder.tvTypeBadge.setText(context.getString(R.string.loans_tab_applications));
            holder.tvTypeBadge.setBackgroundResource(R.drawable.bg_badge_processing);
            holder.tvTypeBadge.setTextColor(ContextCompat.getColor(context, R.color.status_processing));
            holder.tvSavingsNotice.setVisibility(View.VISIBLE);
            holder.tvSavingsNotice.setText(context.getString(R.string.title_savings) + ": " + currencyFormat.format(item.getSavingsBalance()) + " RWF");
            holder.tvDetails.setText(context.getString(R.string.lbl_loan_terms_format, item.getReasonOrPurpose(), item.getTermMonths(), "9"));
        } else {
            holder.tvTypeBadge.setText(context.getString(R.string.title_withdrawals));
            holder.tvTypeBadge.setBackgroundResource(R.drawable.bg_badge_withdrawal);
            holder.tvTypeBadge.setTextColor(ContextCompat.getColor(context, R.color.primary_green));
            holder.tvSavingsNotice.setVisibility(View.GONE);
            holder.tvDetails.setText(item.getReasonOrPurpose() + (item.isEmergency() ? " • " + context.getString(R.string.badge_emergency) : ""));
        }

        // Status badge
        if (item.isRejected()) {
            holder.tvStatusBadge.setText(context.getString(R.string.status_rejected));
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_rejected);
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.status_error));
        } else if (item.isApproved()) {
            holder.tvStatusBadge.setText(context.getString(R.string.status_approved));
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.status_success));
        } else {
            holder.tvStatusBadge.setText(context.getString(R.string.status_pending));
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_pending);
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.status_warning));
        }

        holder.tvRef.setText(context.getString(R.string.lbl_ref) + ": " + item.getReference());
        holder.tvAmount.setText(currencyFormat.format(item.getAmount()) + " RWF");
        holder.tvMemberName.setText(item.getMemberName() + " • " + item.getMemberNumber());

        // Decision Info Box & Actions Visibility
        if (item.isPending()) {
            holder.layoutActions.setVisibility(View.VISIBLE);
            holder.layoutDecisionInfo.setVisibility(View.GONE);
        } else {
            holder.layoutActions.setVisibility(View.GONE);
            holder.layoutDecisionInfo.setVisibility(View.VISIBLE);

            if (item.isRejected()) {
                holder.layoutDecisionInfo.setBackgroundResource(R.drawable.bg_badge_rejected);
                holder.tvDecisionStatusTitle.setText("❌ " + context.getString(R.string.status_rejected).toUpperCase(Locale.US));
                holder.tvDecisionStatusTitle.setTextColor(ContextCompat.getColor(context, R.color.status_error));
                String reason = item.getDecisionComment();
                if (reason == null || reason.trim().isEmpty()) {
                    reason = context.getString(R.string.msg_default_rejection_reason);
                }
                holder.tvDecisionComment.setText(context.getString(R.string.lbl_reason_prefix, reason));
                holder.tvDecisionComment.setTextColor(ContextCompat.getColor(context, R.color.main_text_charcoal));
            } else {
                holder.layoutDecisionInfo.setBackgroundResource(R.drawable.bg_badge_success);
                holder.tvDecisionStatusTitle.setText("✓ " + context.getString(R.string.status_approved).toUpperCase(Locale.US));
                holder.tvDecisionStatusTitle.setTextColor(ContextCompat.getColor(context, R.color.status_success));
                String comment = item.getDecisionComment();
                if (comment == null || comment.trim().isEmpty()) {
                    comment = context.getString(R.string.msg_default_approval_reason);
                }
                holder.tvDecisionComment.setText(comment);
                holder.tvDecisionComment.setTextColor(ContextCompat.getColor(context, R.color.main_text_charcoal));
            }

            if (item.getDecisionDate() != null && !item.getDecisionDate().trim().isEmpty()) {
                holder.tvDecisionDate.setVisibility(View.VISIBLE);
                holder.tvDecisionDate.setText(context.getString(R.string.lbl_date_prefix, item.getDecisionDate()));
            } else {
                holder.tvDecisionDate.setVisibility(View.GONE);
            }
        }

        holder.btnApprove.setOnClickListener(v -> {
            if (listener != null) {
                listener.onApprove(item);
            }
        });

        holder.btnReject.setOnClickListener(v -> {
            if (listener != null) {
                listener.onReject(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvTypeBadge;
        final TextView tvStatusBadge;
        final TextView tvRef;
        final TextView tvAmount;
        final TextView tvMemberName;
        final TextView tvDetails;
        final TextView tvSavingsNotice;
        final LinearLayout layoutDecisionInfo;
        final TextView tvDecisionStatusTitle;
        final TextView tvDecisionComment;
        final TextView tvDecisionDate;
        final LinearLayout layoutActions;
        final MaterialButton btnApprove;
        final MaterialButton btnReject;

        ViewHolder(View itemView) {
            super(itemView);
            tvTypeBadge = itemView.findViewById(R.id.tvApprovalTypeBadge);
            tvStatusBadge = itemView.findViewById(R.id.tvApprovalStatusBadge);
            tvRef = itemView.findViewById(R.id.tvApprovalRef);
            tvAmount = itemView.findViewById(R.id.tvApprovalAmount);
            tvMemberName = itemView.findViewById(R.id.tvApprovalMemberName);
            tvDetails = itemView.findViewById(R.id.tvApprovalDetails);
            tvSavingsNotice = itemView.findViewById(R.id.tvApprovalSavingsNotice);
            layoutDecisionInfo = itemView.findViewById(R.id.layoutDecisionInfo);
            tvDecisionStatusTitle = itemView.findViewById(R.id.tvDecisionStatusTitle);
            tvDecisionComment = itemView.findViewById(R.id.tvDecisionComment);
            tvDecisionDate = itemView.findViewById(R.id.tvDecisionDate);
            layoutActions = itemView.findViewById(R.id.layoutApprovalActions);
            btnApprove = itemView.findViewById(R.id.btnApprove);
            btnReject = itemView.findViewById(R.id.btnReject);
        }
    }
}
