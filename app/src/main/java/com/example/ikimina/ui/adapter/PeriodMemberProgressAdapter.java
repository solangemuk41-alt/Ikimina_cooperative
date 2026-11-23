package com.example.ikimina.ui.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ikimina.R;
import com.example.ikimina.data.model.PeriodMemberProgressItem;
import com.example.ikimina.databinding.ItemPeriodMemberProgressBinding;
import com.example.ikimina.util.ImageLoaderHelper;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PeriodMemberProgressAdapter extends RecyclerView.Adapter<PeriodMemberProgressAdapter.ViewHolder> {

    public static final int FILTER_ALL = 0;
    public static final int FILTER_CONTRIBUTED = 1;
    public static final int FILTER_NOT_CONTRIBUTED = 2;
    public static final int FILTER_PENDING = 3;
    public static final int FILTER_PENALTIES_TO_PAY = 4;
    public static final int FILTER_PENALTIES_PAID = 5;

    public interface OnMemberProgressActionListener {
        void onCallMember(PeriodMemberProgressItem item);
        void onRemindMember(PeriodMemberProgressItem item);
        void onRecordPayment(PeriodMemberProgressItem item);
        void onMemberClick(PeriodMemberProgressItem item);
        void onApproveContribution(PeriodMemberProgressItem item);
        void onRejectContribution(PeriodMemberProgressItem item);
    }

    private final Context context;
    private final OnMemberProgressActionListener listener;
    private final List<PeriodMemberProgressItem> allItems = new ArrayList<>();
    private final List<PeriodMemberProgressItem> displayedItems = new ArrayList<>();
    private final DecimalFormat currencyFormat = new DecimalFormat("#,##0");

    private double sharePrice = 10000.0;
    private boolean periodIsOpen = true;
    private int currentFilterMode = FILTER_ALL;
    private String currentSearchQuery = "";

    public PeriodMemberProgressAdapter(Context context, OnMemberProgressActionListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setItems(List<PeriodMemberProgressItem> items, double sharePrice, boolean periodIsOpen) {
        this.allItems.clear();
        if (items != null) {
            this.allItems.addAll(items);
        }
        this.sharePrice = sharePrice > 0 ? sharePrice : 10000.0;
        this.periodIsOpen = periodIsOpen;
        applyFilter();
    }

    public void filter(String query, int filterMode) {
        this.currentSearchQuery = query != null ? query.trim().toLowerCase(Locale.ROOT) : "";
        this.currentFilterMode = filterMode;
        applyFilter();
    }

    private void applyFilter() {
        displayedItems.clear();
        for (PeriodMemberProgressItem item : allItems) {
            // 1. Status Filter
            if (currentFilterMode == FILTER_CONTRIBUTED && (!item.isContributed() || item.isPending())) {
                continue;
            }
            if (currentFilterMode == FILTER_NOT_CONTRIBUTED && (item.isContributed() || item.isPending())) {
                continue;
            }
            if (currentFilterMode == FILTER_PENDING && !item.isPending()) {
                continue;
            }
            if (currentFilterMode == FILTER_PENALTIES_TO_PAY) {
                boolean hasUnpaid = "UNPAID".equalsIgnoreCase(item.getPenaltyStatus()) ||
                        (item.getPenaltyAmount() > 0 && !"PAID".equalsIgnoreCase(item.getPenaltyStatus()) && !"WAIVED".equalsIgnoreCase(item.getPenaltyStatus()) && !"NONE".equalsIgnoreCase(item.getPenaltyStatus()));
                if (!hasUnpaid) {
                    continue;
                }
            }
            if (currentFilterMode == FILTER_PENALTIES_PAID) {
                boolean hasPaid = "PAID".equalsIgnoreCase(item.getPenaltyStatus());
                if (!hasPaid) {
                    continue;
                }
            }

            // 2. Search Query Filter
            if (!currentSearchQuery.isEmpty()) {
                String name = item.getFullName().toLowerCase(Locale.ROOT);
                String memNo = item.getMemberNumber().toLowerCase(Locale.ROOT);
                String phone = item.getPhone().toLowerCase(Locale.ROOT);

                if (!name.contains(currentSearchQuery) &&
                        !memNo.contains(currentSearchQuery) &&
                        !phone.contains(currentSearchQuery)) {
                    continue;
                }
            }

            displayedItems.add(item);
        }
        notifyDataSetChanged();
    }

    public int getDisplayedCount() {
        return displayedItems.size();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemPeriodMemberProgressBinding binding = ItemPeriodMemberProgressBinding.inflate(
                LayoutInflater.from(context), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PeriodMemberProgressItem item = displayedItems.get(position);

        holder.binding.tvMemberName.setText(item.getFullName());

        String idAndPhone = item.getMemberNumber();
        if (!item.getPhone().isEmpty()) {
            idAndPhone = idAndPhone.isEmpty() ? item.getPhone() : idAndPhone + " • " + item.getPhone();
        }
        holder.binding.tvMemberIdAndPhone.setText(idAndPhone);

        // Circular Profile Image via ImageLoaderHelper
        ImageLoaderHelper.loadImage(item.getProfilePhoto(), holder.binding.ivMemberAvatar, R.drawable.ic_member_avatar);

        if (item.isPending()) {
            // Pending Approval State
            holder.binding.tvStatusBadge.setText(R.string.status_pending_badge);
            holder.binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_pending);
            holder.binding.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.status_pending));

            holder.binding.layoutContributedDetails.setVisibility(View.VISIBLE);
            holder.binding.layoutNotContributedDetails.setVisibility(View.GONE);

            String sharesAndAmount = context.getString(R.string.lbl_shares_collected_format,
                    item.getSharesCount(), currencyFormat.format(item.getAmount()));
            holder.binding.tvSharesAndAmount.setText(sharesAndAmount);

            String methodAndDate = item.getPaymentMethod();
            if (!item.getPaymentDate().isEmpty()) {
                methodAndDate = methodAndDate.isEmpty() ? item.getPaymentDate() : methodAndDate + " • " + item.getPaymentDate();
            }
            if (!item.getContributionReference().isEmpty()) {
                methodAndDate = "[" + item.getContributionReference() + "] " + methodAndDate;
            }
            holder.binding.tvPaymentMethodAndDate.setText(methodAndDate);

            holder.binding.tvLateBadge.setVisibility(item.isLate() ? View.VISIBLE : View.GONE);

            // Action buttons for Pending
            holder.binding.btnApproveContribution.setVisibility(View.VISIBLE);
            holder.binding.btnRejectContribution.setVisibility(View.VISIBLE);
            holder.binding.btnRecordPayment.setVisibility(View.GONE);
            holder.binding.btnRemindMember.setVisibility(View.GONE);
        } else if (item.isContributed()) {
            // Contributed State
            holder.binding.tvStatusBadge.setText(R.string.status_contributed_badge);
            holder.binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
            holder.binding.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.status_success));

            holder.binding.layoutContributedDetails.setVisibility(View.VISIBLE);
            holder.binding.layoutNotContributedDetails.setVisibility(View.GONE);

            String sharesAndAmount = context.getString(R.string.lbl_shares_collected_format,
                    item.getSharesCount(), currencyFormat.format(item.getAmount()));
            holder.binding.tvSharesAndAmount.setText(sharesAndAmount);

            String methodAndDate = item.getPaymentMethod();
            if (!item.getPaymentDate().isEmpty()) {
                methodAndDate = methodAndDate.isEmpty() ? item.getPaymentDate() : methodAndDate + " • " + item.getPaymentDate();
            }
            holder.binding.tvPaymentMethodAndDate.setText(methodAndDate);

            holder.binding.tvLateBadge.setVisibility(item.isLate() ? View.VISIBLE : View.GONE);

            // Hide action buttons for already confirmed members
            holder.binding.btnApproveContribution.setVisibility(View.GONE);
            holder.binding.btnRejectContribution.setVisibility(View.GONE);
            holder.binding.btnRecordPayment.setVisibility(View.GONE);
            holder.binding.btnRemindMember.setVisibility(View.GONE);
        } else {
            // Not Contributed State
            holder.binding.tvStatusBadge.setText(R.string.status_not_contributed_badge);
            holder.binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_rejected);
            holder.binding.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.danger_red));

            holder.binding.layoutContributedDetails.setVisibility(View.GONE);
            holder.binding.layoutNotContributedDetails.setVisibility(View.VISIBLE);

            String expectedStr = context.getString(R.string.lbl_expected_contribution_format,
                    currencyFormat.format(sharePrice), 1);
            holder.binding.tvExpectedAmount.setText(expectedStr);

            if (item.getPenaltyAmount() > 0) {
                holder.binding.tvPenaltyStatus.setText(context.getString(R.string.lbl_penalty_unpaid_warning,
                        currencyFormat.format(item.getPenaltyAmount())));
                holder.binding.tvPenaltyStatus.setTextColor(ContextCompat.getColor(context, R.color.danger_red));
            } else {
                holder.binding.tvPenaltyStatus.setText(R.string.lbl_penalty_none);
                holder.binding.tvPenaltyStatus.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
            }

            // President can record manual payment or remind if not yet paid
            holder.binding.btnApproveContribution.setVisibility(View.GONE);
            holder.binding.btnRejectContribution.setVisibility(View.GONE);
            holder.binding.btnRemindMember.setVisibility(View.VISIBLE);
            holder.binding.btnRecordPayment.setVisibility(periodIsOpen ? View.VISIBLE : View.GONE);
        }

        // Penalty Badge Block (shows for unpaid or paid penalties)
        String pStatus = item.getPenaltyStatus();
        boolean hasUnpaidPenalty = "UNPAID".equalsIgnoreCase(pStatus) ||
                (item.getPenaltyAmount() > 0 && !"PAID".equalsIgnoreCase(pStatus) && !"WAIVED".equalsIgnoreCase(pStatus) && !"NONE".equalsIgnoreCase(pStatus));
        boolean hasPaidPenalty = "PAID".equalsIgnoreCase(pStatus);

        if (hasUnpaidPenalty) {
            holder.binding.layoutPenaltyBlock.setVisibility(View.VISIBLE);
            holder.binding.layoutPenaltyBlock.setBackgroundResource(R.drawable.bg_badge_rejected);
            holder.binding.ivPenaltyIcon.setImageResource(R.drawable.ic_alert_triangle);
            holder.binding.ivPenaltyIcon.setColorFilter(ContextCompat.getColor(context, R.color.danger_red));

            String title = context.getString(R.string.lbl_penalties_to_pay_title,
                    currencyFormat.format(item.getPenaltyAmount() > 0 ? item.getPenaltyAmount() : 1000.0));
            holder.binding.tvPenaltyBadgeTitle.setText(title);
            holder.binding.tvPenaltyBadgeTitle.setTextColor(ContextCompat.getColor(context, R.color.danger_red));

            String reason = item.getPenaltyReason();
            if (reason == null || reason.trim().isEmpty()) {
                reason = context.getString(R.string.lbl_penalty_reason_default);
            }
            holder.binding.tvPenaltyBadgeSubtitle.setText(reason);

            holder.binding.tvPenaltyBadgeStatus.setText(context.getString(R.string.lbl_status_unpaid));
            holder.binding.tvPenaltyBadgeStatus.setTextColor(ContextCompat.getColor(context, R.color.danger_red));
            holder.binding.tvPenaltyBadgeStatus.setBackgroundResource(R.drawable.bg_badge_rejected);
        } else if (hasPaidPenalty) {
            holder.binding.layoutPenaltyBlock.setVisibility(View.VISIBLE);
            holder.binding.layoutPenaltyBlock.setBackgroundResource(R.drawable.bg_badge_success);
            holder.binding.ivPenaltyIcon.setImageResource(R.drawable.ic_check_green);
            holder.binding.ivPenaltyIcon.setColorFilter(ContextCompat.getColor(context, R.color.status_success));

            String title = context.getString(R.string.lbl_penalties_paid_title,
                    currencyFormat.format(item.getPenaltyAmount()));
            holder.binding.tvPenaltyBadgeTitle.setText(title);
            holder.binding.tvPenaltyBadgeTitle.setTextColor(ContextCompat.getColor(context, R.color.status_success));

            StringBuilder sb = new StringBuilder(context.getString(R.string.lbl_penalty_settled_prefix));
            if (item.getPenaltyPaymentReference() != null && !item.getPenaltyPaymentReference().trim().isEmpty()) {
                sb.append(" • Ref: ").append(item.getPenaltyPaymentReference());
            }
            if (item.getPenaltyPaidAt() != null && !item.getPenaltyPaidAt().trim().isEmpty()) {
                sb.append(" • ").append(item.getPenaltyPaidAt());
            }
            holder.binding.tvPenaltyBadgeSubtitle.setText(sb.toString());

            holder.binding.tvPenaltyBadgeStatus.setText(context.getString(R.string.lbl_status_paid));
            holder.binding.tvPenaltyBadgeStatus.setTextColor(ContextCompat.getColor(context, R.color.status_success));
            holder.binding.tvPenaltyBadgeStatus.setBackgroundResource(R.drawable.bg_badge_success);
        } else {
            holder.binding.layoutPenaltyBlock.setVisibility(View.GONE);
        }

        // Action Handlers
        holder.binding.btnApproveContribution.setOnClickListener(v -> {
            if (listener != null) listener.onApproveContribution(item);
        });

        holder.binding.btnRejectContribution.setOnClickListener(v -> {
            if (listener != null) listener.onRejectContribution(item);
        });

        // Action Handlers
        holder.binding.btnCallMember.setOnClickListener(v -> {
            if (listener != null) listener.onCallMember(item);
        });

        holder.binding.btnRemindMember.setOnClickListener(v -> {
            if (listener != null) listener.onRemindMember(item);
        });

        holder.binding.btnRecordPayment.setOnClickListener(v -> {
            if (listener != null) listener.onRecordPayment(item);
        });

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onMemberClick(item);
        });
    }

    @Override
    public int getItemCount() {
        return displayedItems.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemPeriodMemberProgressBinding binding;

        ViewHolder(ItemPeriodMemberProgressBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
