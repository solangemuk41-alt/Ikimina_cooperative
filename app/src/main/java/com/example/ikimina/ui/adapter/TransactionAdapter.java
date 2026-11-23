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
import com.example.ikimina.data.local.entity.LocalTransaction;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {

    public interface OnTransactionClickListener {
        void onTransactionClick(LocalTransaction transaction);
    }

    private final Context context;
    private final List<LocalTransaction> items = new ArrayList<>();
    private final OnTransactionClickListener listener;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    public TransactionAdapter(Context context, OnTransactionClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setItems(List<LocalTransaction> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_transaction, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        LocalTransaction txn = items.get(position);

        String type = txn.getType() != null ? txn.getType().toUpperCase(Locale.US) : "";
        String desc = txn.getDescription();
        if (desc == null || desc.trim().isEmpty() || "null".equalsIgnoreCase(desc)) {
            if ("CONTRIBUTION".equals(type)) {
                desc = context.getString(R.string.title_savings);
            } else if ("WITHDRAWAL".equals(type)) {
                desc = context.getString(R.string.title_withdrawals);
            } else if ("LOAN_DISBURSEMENT".equals(type)) {
                desc = context.getString(R.string.history_disbursements);
            } else if ("LOAN_REPAYMENT".equals(type)) {
                desc = context.getString(R.string.history_repayments);
            } else {
                desc = type;
            }
        }
        holder.tvTitle.setText(desc);
        holder.tvMeta.setText(txn.getCreatedAt() + " • " + context.getString(R.string.lbl_ref) + ": " + txn.getTransactionReference());

        if ("CONTRIBUTION".equals(type) || "LOAN_DISBURSEMENT".equals(type) || "DIVIDEND".equals(type)) {
            holder.tvAmount.setText("+" + currencyFormat.format(txn.getAmount()) + " RWF");
            holder.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.status_success));
            holder.ivIcon.setImageResource(R.drawable.ic_check_green);
        } else {
            holder.tvAmount.setText("-" + currencyFormat.format(txn.getAmount()) + " RWF");
            holder.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.text_charcoal_dark));
            holder.ivIcon.setImageResource(R.drawable.ic_loan);
        }

        String status = txn.getStatus() != null ? txn.getStatus().toUpperCase(Locale.US) : "";
        if ("COMPLETED".equals(status)) {
            holder.tvStatusBadge.setText(context.getString(R.string.status_completed));
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.status_success));
        } else if ("REJECTED".equals(status) || "FAILED".equals(status)) {
            holder.tvStatusBadge.setText(context.getString(R.string.status_rejected));
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_pending);
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.status_rejected));
        } else {
            holder.tvStatusBadge.setText(context.getString(R.string.status_pending_review));
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_pending);
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.status_pending));
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onTransactionClick(txn);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivIcon;
        final TextView tvTitle;
        final TextView tvMeta;
        final TextView tvAmount;
        final TextView tvStatusBadge;

        ViewHolder(View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.ivTxnIcon);
            tvTitle = itemView.findViewById(R.id.tvTxnTitle);
            tvMeta = itemView.findViewById(R.id.tvTxnMeta);
            tvAmount = itemView.findViewById(R.id.tvTxnAmount);
            tvStatusBadge = itemView.findViewById(R.id.tvTxnStatusBadge);
        }
    }
}