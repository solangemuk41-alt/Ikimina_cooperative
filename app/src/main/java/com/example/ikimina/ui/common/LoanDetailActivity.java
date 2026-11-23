package com.example.ikimina.ui.common;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.ikimina.R;
import com.example.ikimina.data.local.IkiminaDatabase;
import com.example.ikimina.data.local.entity.LocalLoan;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.ActivityLoanDetailBinding;

import java.text.NumberFormat;
import java.util.Locale;

public class LoanDetailActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivityLoanDetailBinding binding;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    private long loanId = 0L;
    private String loanReference = null;
    private String borrowerName = null;
    private double principalAmount = 0.0;
    private double outstandingBalance = -1.0;
    private String loanStatus = "ACTIVE";
    private String loanPurpose = "Cooperative Credit Facility";
    private int termMonths = 6;
    private double monthlyInstallment = 0.0;
    private double amountRepaid = 0.0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoanDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbarLoanDetail.setNavigationOnClickListener(v -> finish());

        loanId = getIntent().getLongExtra("loan_id", 0L);
        loanReference = getIntent().getStringExtra("loan_reference");
        borrowerName = getIntent().getStringExtra("borrower_name");
        principalAmount = getIntent().getDoubleExtra("principal", 0.0);
        outstandingBalance = getIntent().getDoubleExtra("outstanding", -1.0);
        loanStatus = getIntent().getStringExtra("status");
        loanPurpose = getIntent().getStringExtra("purpose");
        termMonths = getIntent().getIntExtra("term_months", 6);
        monthlyInstallment = getIntent().getDoubleExtra("monthly_installment", 0.0);
        amountRepaid = getIntent().getDoubleExtra("amount_repaid", 0.0);

        if (termMonths <= 0) termMonths = 6;

        SecureSessionManager sm = SecureSessionManager.getInstance(this);
        if (borrowerName == null || borrowerName.isEmpty()) {
            borrowerName = sm.getUserName();
        }

        // If no loan reference provided, automatically focus on the user's active loan from local/remote!
        if (loanReference == null || loanReference.isEmpty() || principalAmount <= 0) {
            fetchActiveLoanFromUser(sm.getUserId());
        } else {
            renderLoanDetails();
        }
    }

    private void fetchActiveLoanFromUser(long userId) {
        if (userId <= 0) {
            renderLoanDetails();
            return;
        }

        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            try {
                LocalLoan localL = IkiminaDatabase.getInstance(this).financialDao().getActiveLoanByUserId(userId);
                runOnUiThread(() -> {
                    if (localL != null) {
                        loanId = localL.getId();
                        loanReference = localL.getLoanReference();
                        principalAmount = localL.getPrincipalAmount();
                        outstandingBalance = localL.getOutstandingBalance();
                        loanStatus = localL.getStatus();
                        monthlyInstallment = localL.getMonthlyInstallment();
                        amountRepaid = localL.getAmountRepaid();
                        termMonths = localL.getTermMonths() > 0 ? localL.getTermMonths() : 6;
                    }
                    renderLoanDetails();
                });
            } catch (Exception e) {
                runOnUiThread(this::renderLoanDetails);
            }
        });
    }

    private void renderLoanDetails() {
        if (loanReference != null) binding.tvLoanRefTitle.setText(loanReference);
        if (borrowerName != null) binding.tvBorrower.setText("Borrower: " + borrowerName);
        if (loanPurpose != null) binding.tvPurpose.setText(getString(R.string.lbl_reason_prefix, loanPurpose));

        boolean isFinished = (outstandingBalance >= 0.0 && outstandingBalance <= 0.01)
                || "PAID".equalsIgnoreCase(loanStatus)
                || "COMPLETED".equalsIgnoreCase(loanStatus)
                || "CLOSED".equalsIgnoreCase(loanStatus)
                || "REPAID".equalsIgnoreCase(loanStatus)
                || "SETTLED".equalsIgnoreCase(loanStatus);

        double interest = principalAmount * 0.09 * (termMonths / 12.0);
        double totalDue = principalAmount + interest;

        if (principalAmount > 0 && amountRepaid >= (totalDue - 1.0)) {
            isFinished = true;
        }

        binding.tvPrincipal.setText(currencyFormat.format(principalAmount) + " RWF");
        binding.tvInterest.setText(currencyFormat.format(interest) + " RWF");

        if (isFinished) {
            outstandingBalance = 0.0;
            binding.tvOutstanding.setText("0 RWF");
            binding.tvOutstanding.setTextColor(ContextCompat.getColor(this, R.color.status_success));
            binding.tvLoanStatusBadge.setText(R.string.lbl_loan_settled_badge);
            binding.tvLoanStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
            binding.tvLoanStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.status_success));
        } else {
            double displayOut = outstandingBalance >= 0 ? outstandingBalance : Math.max(0.0, totalDue - amountRepaid);
            if (displayOut <= 0.01) {
                isFinished = true;
                outstandingBalance = 0.0;
                binding.tvOutstanding.setText("0 RWF");
                binding.tvOutstanding.setTextColor(ContextCompat.getColor(this, R.color.status_success));
                binding.tvLoanStatusBadge.setText(R.string.lbl_loan_settled_badge);
                binding.tvLoanStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
                binding.tvLoanStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.status_success));
            } else {
                binding.tvOutstanding.setText(currencyFormat.format(displayOut) + " RWF");
                binding.tvOutstanding.setTextColor(Color.parseColor("#E65100"));
                binding.tvLoanStatusBadge.setText(loanStatus != null ? loanStatus : "ACTIVE");
                binding.tvLoanStatusBadge.setBackgroundResource(R.drawable.bg_badge_pending);
                binding.tvLoanStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.status_warning));
            }
        }

        renderRepaymentSchedule(principalAmount, interest, isFinished);
    }

    private void renderRepaymentSchedule(double principal, double interest, boolean isFinished) {
        binding.layoutScheduleContainer.removeAllViews();

        if (principal <= 0 && isFinished) {
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText(R.string.lbl_no_active_loan_all_settled);
            tvEmpty.setPadding(0, dpToPx(24), 0, dpToPx(24));
            tvEmpty.setTextColor(Color.parseColor("#757575"));
            tvEmpty.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
            binding.layoutScheduleContainer.addView(tvEmpty);
            return;
        }

        double totalDue = principal + interest;
        double monthlyTotal = monthlyInstallment > 0 ? monthlyInstallment : (totalDue / (termMonths > 0 ? termMonths : 6));

        if (isFinished) {
            // 1. Prominent Loan Settled Banner Card (NO pending, NO upcoming)
            LinearLayout bannerCard = new LinearLayout(this);
            bannerCard.setOrientation(LinearLayout.VERTICAL);
            bannerCard.setBackgroundResource(R.drawable.bg_card_success_settled);
            bannerCard.setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dpToPx(16);
            bannerCard.setLayoutParams(lp);

            TextView tvTitle = new TextView(this);
            tvTitle.setText(R.string.lbl_loan_settled_title);
            tvTitle.setTextColor(ContextCompat.getColor(this, R.color.status_success));
            tvTitle.setTextSize(15);
            tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
            bannerCard.addView(tvTitle);

            TextView tvDesc = new TextView(this);
            tvDesc.setText(R.string.lbl_loan_settled_no_pending);
            tvDesc.setTextColor(Color.parseColor("#1B5E20"));
            tvDesc.setTextSize(12.5f);
            tvDesc.setPadding(0, dpToPx(4), 0, dpToPx(10));
            bannerCard.addView(tvDesc);

            // Divider inside banner
            View bDiv = new View(this);
            bDiv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(1)));
            bDiv.setBackgroundColor(Color.parseColor("#A5D6A7"));
            bannerCard.addView(bDiv);

            // Metrics Summary Row
            LinearLayout metricsRow = new LinearLayout(this);
            metricsRow.setOrientation(LinearLayout.HORIZONTAL);
            metricsRow.setPadding(0, dpToPx(10), 0, dpToPx(6));

            TextView mPaid = new TextView(this);
            mPaid.setText(getString(R.string.lbl_schedule_total_settled_fmt, currencyFormat.format(totalDue > 0 ? totalDue : amountRepaid)));
            mPaid.setTextColor(Color.parseColor("#1B5E20"));
            mPaid.setTextSize(12);
            mPaid.setTypeface(null, android.graphics.Typeface.BOLD);
            metricsRow.addView(mPaid);

            bannerCard.addView(metricsRow);

            LinearLayout statusSummaryRow = new LinearLayout(this);
            statusSummaryRow.setOrientation(LinearLayout.HORIZONTAL);

            TextView mPending = new TextView(this);
            mPending.setText("• " + getString(R.string.lbl_schedule_zero_pending));
            mPending.setTextColor(Color.parseColor("#2E7D32"));
            mPending.setTextSize(11);
            mPending.setPadding(0, 0, dpToPx(12), 0);
            statusSummaryRow.addView(mPending);

            TextView mUpcoming = new TextView(this);
            mUpcoming.setText("• " + getString(R.string.lbl_schedule_zero_upcoming));
            mUpcoming.setTextColor(Color.parseColor("#2E7D32"));
            mUpcoming.setTextSize(11);
            statusSummaryRow.addView(mUpcoming);

            bannerCard.addView(statusSummaryRow);

            TextView tvCongrats = new TextView(this);
            tvCongrats.setText(R.string.lbl_schedule_all_settled_congrats);
            tvCongrats.setTextColor(Color.parseColor("#2E7D32"));
            tvCongrats.setTextSize(11);
            tvCongrats.setPadding(0, dpToPx(6), 0, 0);
            tvCongrats.setTypeface(null, android.graphics.Typeface.ITALIC);
            bannerCard.addView(tvCongrats);

            binding.layoutScheduleContainer.addView(bannerCard);

            addTableHeader();

            for (int i = 1; i <= termMonths; i++) {
                addScheduleRow(i, getString(R.string.lbl_installment_settled_format, i), monthlyTotal, getString(R.string.lbl_installment_paid_status), monthlyTotal);
            }

            // Bottom completion confirmation notice
            TextView tvFoot = new TextView(this);
            tvFoot.setText("✓ " + getString(R.string.lbl_loan_all_installments_paid, termMonths));
            tvFoot.setTextColor(ContextCompat.getColor(this, R.color.status_success));
            tvFoot.setTextSize(12);
            tvFoot.setGravity(android.view.Gravity.CENTER);
            tvFoot.setTypeface(null, android.graphics.Typeface.BOLD);
            tvFoot.setPadding(0, dpToPx(14), 0, dpToPx(8));
            binding.layoutScheduleContainer.addView(tvFoot);
        } else {
            // Active loan: focus automatically on current due installment vs paid installments
            int paidInstallments = (int) Math.floor(amountRepaid / (monthlyTotal > 0 ? monthlyTotal : 1));
            paidInstallments = Math.min(paidInstallments, termMonths);

            LinearLayout progBanner = new LinearLayout(this);
            progBanner.setOrientation(LinearLayout.VERTICAL);
            progBanner.setPadding(0, 0, 0, dpToPx(10));

            TextView tvProg = new TextView(this);
            tvProg.setText("Repayment Progress: " + paidInstallments + " of " + termMonths + " installments paid • " + (termMonths - paidInstallments) + " remaining");
            tvProg.setTextColor(Color.parseColor("#082F25"));
            tvProg.setTextSize(12);
            tvProg.setTypeface(null, android.graphics.Typeface.BOLD);
            progBanner.addView(tvProg);

            binding.layoutScheduleContainer.addView(progBanner);

            addTableHeader();

            for (int i = 1; i <= termMonths; i++) {
                String st;
                String dueLabel;
                double paid;
                if (i <= paidInstallments) {
                    st = getString(R.string.lbl_installment_paid_status);
                    dueLabel = getString(R.string.lbl_installment_settled_format, i);
                    paid = monthlyTotal;
                } else if (i == paidInstallments + 1) {
                    st = "DUE";
                    dueLabel = getString(R.string.lbl_installment_due_format, i);
                    paid = Math.max(0, amountRepaid - (paidInstallments * monthlyTotal));
                } else {
                    st = "UPCOMING";
                    dueLabel = getString(R.string.lbl_installment_upcoming_format, i);
                    paid = 0.0;
                }
                addScheduleRow(i, dueLabel, monthlyTotal, st, paid);
            }
        }
    }

    private void addTableHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setPadding(dpToPx(4), dpToPx(8), dpToPx(4), dpToPx(8));
        header.setBackgroundColor(Color.parseColor("#F1F8E9"));
        header.setGravity(android.view.Gravity.CENTER_VERTICAL);

        TextView hNum = new TextView(this);
        hNum.setText("#");
        hNum.setTextSize(11);
        hNum.setTextColor(Color.parseColor("#37474F"));
        hNum.setTypeface(null, android.graphics.Typeface.BOLD);
        hNum.setWidth(dpToPx(36));

        TextView hDate = new TextView(this);
        hDate.setText(getString(R.string.lbl_channel_label).equalsIgnoreCase("Uburyo bwo Kwishyura") ? "Igihe cy'Ubwishyu" : "Period / Due");
        hDate.setTextSize(11);
        hDate.setTextColor(Color.parseColor("#37474F"));
        hDate.setTypeface(null, android.graphics.Typeface.BOLD);
        hDate.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.8f));

        TextView hAmt = new TextView(this);
        hAmt.setText(getString(R.string.lbl_amount_label));
        hAmt.setTextSize(11);
        hAmt.setTextColor(Color.parseColor("#37474F"));
        hAmt.setTypeface(null, android.graphics.Typeface.BOLD);
        hAmt.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.6f));

        TextView hSt = new TextView(this);
        hSt.setText("Status");
        hSt.setTextSize(11);
        hSt.setTextColor(Color.parseColor("#37474F"));
        hSt.setTypeface(null, android.graphics.Typeface.BOLD);
        hSt.setPadding(dpToPx(8), 0, dpToPx(8), 0);

        header.addView(hNum);
        header.addView(hDate);
        header.addView(hAmt);
        header.addView(hSt);

        binding.layoutScheduleContainer.addView(header);
    }

    private void addScheduleRow(int num, String dueDate, double amount, String status, double paid) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dpToPx(4), dpToPx(8), dpToPx(4), dpToPx(8));
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);

        TextView tvNum = new TextView(this);
        tvNum.setText("#" + num);
        tvNum.setTextSize(12);
        tvNum.setTextColor(Color.parseColor("#082F25"));
        tvNum.setTypeface(null, android.graphics.Typeface.BOLD);
        tvNum.setWidth(dpToPx(36));

        TextView tvDate = new TextView(this);
        tvDate.setText(dueDate);
        tvDate.setTextSize(12);
        tvDate.setTextColor(Color.parseColor("#424242"));
        LinearLayout.LayoutParams pDate = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.8f);
        tvDate.setLayoutParams(pDate);

        TextView tvAmt = new TextView(this);
        tvAmt.setText(currencyFormat.format(amount) + " RWF");
        tvAmt.setTextSize(12);
        tvAmt.setTextColor(Color.parseColor("#1B5E20"));
        tvAmt.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams pAmt = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.6f);
        tvAmt.setLayoutParams(pAmt);

        TextView tvSt = new TextView(this);
        tvSt.setTextSize(10.5f);
        tvSt.setTypeface(null, android.graphics.Typeface.BOLD);
        tvSt.setPadding(dpToPx(8), dpToPx(3), dpToPx(8), dpToPx(3));

        if ("PAID".equalsIgnoreCase(status) || "BYISHYUWE".equalsIgnoreCase(status) || status.contains("PAID") || status.contains("BYISHYUWE")) {
            tvSt.setText("✓ " + status);
            tvSt.setBackgroundResource(R.drawable.bg_badge_success);
            tvSt.setTextColor(ContextCompat.getColor(this, R.color.status_success));
        } else if ("DUE".equalsIgnoreCase(status) || status.contains("Due") || status.contains("Bigezweho")) {
            tvSt.setText("● " + status);
            tvSt.setBackgroundResource(R.drawable.bg_badge_pending);
            tvSt.setTextColor(ContextCompat.getColor(this, R.color.status_warning));
        } else if ("OVERDUE".equalsIgnoreCase(status)) {
            tvSt.setText("! " + status);
            tvSt.setBackgroundResource(R.drawable.bg_badge_rejected);
            tvSt.setTextColor(ContextCompat.getColor(this, R.color.status_error));
        } else {
            tvSt.setText(status);
            tvSt.setBackgroundResource(R.drawable.bg_badge_confirmed);
            tvSt.setTextColor(Color.parseColor("#546E7A"));
        }

        row.addView(tvNum);
        row.addView(tvDate);
        row.addView(tvAmt);
        row.addView(tvSt);

        binding.layoutScheduleContainer.addView(row);

        View divider = new View(this);
        divider.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(1)));
        divider.setBackgroundColor(Color.parseColor("#EEEEEE"));
        binding.layoutScheduleContainer.addView(divider);
    }

    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density);
    }
}
