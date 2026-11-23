package com.example.ikimina.ui.member;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.ikimina.R;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.FragmentMemberLoansBinding;
import com.google.android.material.tabs.TabLayout;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.text.NumberFormat;
import java.util.Locale;

public class MemberLoansFragment extends Fragment {

    private FragmentMemberLoansBinding binding;
    private IkiminaRepository repository;
    private SecureSessionManager sessionManager;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    private long currentActiveLoanId = 0L;
    private String currentActiveLoanRef = null;
    private double currentActiveOutstanding = 0.0;
    private double currentActiveMonthly = 0.0;
    private double currentActivePrincipal = 0.0;
    private double currentActiveRepaid = 0.0;
    private int currentActiveTerm = 6;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentMemberLoansBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = IkiminaRepository.getInstance(requireContext());
        sessionManager = SecureSessionManager.getInstance(requireContext());

        binding.btnApplyLoanHeader.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), ApplyLoanActivity.class);
            startActivity(intent);
        });

        binding.btnRepayNow.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), RepayLoanActivity.class);
            if (currentActiveLoanId > 0 && currentActiveOutstanding > 0) {
                intent.putExtra("loan_id", currentActiveLoanId);
                intent.putExtra("loan_reference", currentActiveLoanRef);
                intent.putExtra("outstanding_balance", currentActiveOutstanding);
                intent.putExtra("monthly_installment", currentActiveMonthly);
                intent.putExtra("principal_amount", currentActivePrincipal);
                intent.putExtra("amount_repaid", currentActiveRepaid);
            }
            startActivity(intent);
        });

        binding.tabLayoutLoans.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                int pos = tab.getPosition();
                binding.layoutActiveLoansContent.setVisibility(pos == 0 ? View.VISIBLE : View.GONE);
                binding.layoutApplicationsContent.setVisibility(pos == 1 ? View.VISIBLE : View.GONE);
                binding.layoutCompletedLoansContent.setVisibility(pos == 2 ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });

        binding.swipeRefreshMemberLoans.setOnRefreshListener(() -> {
            loadLoans();
            Toast.makeText(requireContext(), "Refreshing loans...", Toast.LENGTH_SHORT).show();
        });

        loadLoans();
    }

    public void loadLoans() {
        long userId = sessionManager.getUserId();
        if (userId <= 0) return;

        binding.pbLoansLoading.setVisibility(View.VISIBLE);

        repository.loadMemberLoans(userId, new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.pbLoansLoading.setVisibility(View.GONE);

                    if (data.has("summary")) {
                        JsonObject sum = data.getAsJsonObject("summary");
                        double borrowed = sum.has("total_borrowed") ? sum.get("total_borrowed").getAsDouble() : 0.0;
                        double outBal = sum.has("total_outstanding") ? sum.get("total_outstanding").getAsDouble() : 0.0;
                        double repaid = sum.has("total_repaid") ? sum.get("total_repaid").getAsDouble() : 0.0;
                        int activeCount = sum.has("active_loans_count") ? sum.get("active_loans_count").getAsInt() : 0;

                        binding.tvTotalBorrowed.setText(currencyFormat.format(borrowed) + " RWF");
                        binding.tvOutstandingBalance.setText(currencyFormat.format(outBal) + " RWF");
                        binding.tvTotalRepaid.setText(currencyFormat.format(repaid) + " RWF");
                        binding.tvActiveLoansCount.setText(activeCount + " Active");
                    }

                    boolean hasActiveLoan = false;
                    if (data.has("active_loans") && data.get("active_loans").isJsonArray()) {
                        JsonArray arr = data.getAsJsonArray("active_loans");
                        if (arr.size() > 0) {
                            JsonObject loan = arr.get(0).getAsJsonObject();
                            currentActiveLoanId = loan.has("id") ? loan.get("id").getAsLong() : 1L;
                            String ref = loan.has("loan_reference") ? loan.get("loan_reference").getAsString() : "LOAN-2024-001";
                            currentActiveLoanRef = ref;
                            double out = loan.has("outstanding_balance") ? loan.get("outstanding_balance").getAsDouble() : 0.0;
                            currentActiveOutstanding = out;
                            double principal = loan.has("principal_amount") ? loan.get("principal_amount").getAsDouble() : 0.0;
                            currentActivePrincipal = principal;
                            double monthly = loan.has("monthly_installment") ? loan.get("monthly_installment").getAsDouble() : 0.0;
                            currentActiveMonthly = monthly;
                            currentActiveRepaid = loan.has("amount_repaid") ? loan.get("amount_repaid").getAsDouble() : 0.0;
                            int term = loan.has("term_months") ? loan.get("term_months").getAsInt() : 6;
                            currentActiveTerm = term > 0 ? term : 6;
                            String status = loan.has("status") ? loan.get("status").getAsString() : "ACTIVE";

                            boolean isSettled = (out <= 0.0)
                                    || "COMPLETED".equalsIgnoreCase(status)
                                    || "PAID".equalsIgnoreCase(status)
                                    || "CLOSED".equalsIgnoreCase(status)
                                    || "REPAID".equalsIgnoreCase(status)
                                    || (principal > 0 && currentActiveRepaid >= (principal + (principal * 0.09 * (term / 12.0)) - 1.0));

                            binding.tvLoanRef.setText(ref);

                            if (isSettled) {
                                binding.tvLoanStatus.setText(getString(R.string.lbl_loan_settled_badge));
                                binding.tvLoanStatus.setBackgroundResource(R.drawable.bg_badge_success);
                                binding.tvLoanStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_success));
                                binding.tvLoanCardBalance.setText("0 RWF");
                                binding.tvLoanCardBalance.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_success));
                                binding.tvLoanCardDetails.setText("Original: " + currencyFormat.format(principal) + " RWF • Term: " + term + " Months @ 9%\n"
                                        + getString(R.string.lbl_loan_settled_no_pending));
                                binding.btnRepayNow.setVisibility(View.GONE);

                                // Card Schedule Preview: clearly shows payment is done, no pending, no upcoming!
                                binding.cardSchedulePreview.setVisibility(View.VISIBLE);
                                binding.tvSchedulePreviewTitle.setText(R.string.lbl_loan_settled_title);
                                binding.tvSchedulePreviewTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_success));
                                binding.tvSchedulePreviewContent.setText(getString(R.string.lbl_loan_settled_no_pending)
                                        + "\n• " + getString(R.string.lbl_loan_all_installments_paid, term));
                                binding.tvSchedulePreviewContent.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_success));
                            } else {
                                binding.tvLoanStatus.setText(status);
                                binding.tvLoanStatus.setBackgroundResource(R.drawable.bg_badge_pending);
                                binding.tvLoanStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_warning));
                                binding.tvLoanCardBalance.setText(currencyFormat.format(out) + " RWF");
                                binding.tvLoanCardBalance.setTextColor(ContextCompat.getColor(requireContext(), R.color.main_text_charcoal));
                                binding.tvLoanCardDetails.setText("Original: " + currencyFormat.format(principal) + " RWF • Term: " + term + " Months @ 9% Interest\nMonthly Installment: " + currencyFormat.format(monthly) + " RWF • Status: " + status);
                                binding.btnRepayNow.setVisibility(View.VISIBLE);

                                // Real dynamic schedule preview
                                binding.cardSchedulePreview.setVisibility(View.VISIBLE);
                                binding.tvSchedulePreviewTitle.setText(R.string.loans_schedule_title);
                                binding.tvSchedulePreviewTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.main_text_charcoal));
                                double monthlyAmt = monthly > 0 ? monthly : ((principal * 1.09) / (term > 0 ? term : 6));
                                int paidCount = (int) Math.floor(currentActiveRepaid / (monthlyAmt > 0 ? monthlyAmt : 1));
                                paidCount = Math.min(paidCount, term);
                                StringBuilder sb = new StringBuilder();
                                for (int m = 1; m <= term; m++) {
                                    if (m > 1) sb.append("\n");
                                    if (m <= paidCount) {
                                        sb.append("• ").append(getString(R.string.lbl_installment_settled_format, m))
                                                .append(": ").append(currencyFormat.format(monthlyAmt)).append(" RWF — ")
                                                .append(getString(R.string.lbl_installment_paid_status)).append(" ✓");
                                    } else if (m == paidCount + 1) {
                                        sb.append("• ").append(getString(R.string.lbl_installment_due_format, m))
                                                .append(": ").append(currencyFormat.format(monthlyAmt)).append(" RWF — ")
                                                .append(getString(R.string.status_active));
                                    } else {
                                        sb.append("• ").append(getString(R.string.lbl_installment_upcoming_format, m))
                                                .append(": ").append(currencyFormat.format(monthlyAmt)).append(" RWF");
                                    }
                                }
                                binding.tvSchedulePreviewContent.setText(sb.toString());
                                binding.tvSchedulePreviewContent.setTextColor(ContextCompat.getColor(requireContext(), R.color.secondary_text_gray));
                            }

                            binding.cardActiveLoanItem.setVisibility(View.VISIBLE);
                            hasActiveLoan = true;

                            final boolean finalIsSettled = isSettled;
                            View.OnClickListener openDetail = v -> {
                                Intent intent = new Intent(requireContext(), com.example.ikimina.ui.common.LoanDetailActivity.class);
                                intent.putExtra("loan_id", currentActiveLoanId);
                                intent.putExtra("loan_reference", ref);
                                intent.putExtra("borrower_name", sessionManager.getUserName());
                                intent.putExtra("principal", principal);
                                intent.putExtra("outstanding", finalIsSettled ? 0.0 : out);
                                intent.putExtra("status", finalIsSettled ? "COMPLETED" : status);
                                intent.putExtra("purpose", "Cooperative Loan");
                                intent.putExtra("term_months", term);
                                intent.putExtra("monthly_installment", monthly);
                                intent.putExtra("amount_repaid", currentActiveRepaid);
                                startActivity(intent);
                            };
                            binding.cardActiveLoanItem.setOnClickListener(openDetail);
                            binding.btnViewRepaymentSchedule.setOnClickListener(openDetail);
                            binding.cardSchedulePreview.setOnClickListener(openDetail);
                        } else {
                            binding.cardActiveLoanItem.setVisibility(View.GONE);
                        }
                    }

                    if (!hasActiveLoan) {
                        binding.cardActiveLoanItem.setVisibility(View.GONE);
                        if (data.has("completed_loans") && data.getAsJsonArray("completed_loans").size() > 0) {
                            binding.cardSchedulePreview.setVisibility(View.VISIBLE);
                            binding.tvSchedulePreviewTitle.setText(R.string.lbl_loan_settled_title);
                            binding.tvSchedulePreviewTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_success));
                            binding.tvSchedulePreviewContent.setText(R.string.lbl_no_active_loan_all_settled);
                            binding.tvSchedulePreviewContent.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_success));
                            binding.cardSchedulePreview.setOnClickListener(v -> {
                                if (binding.tabLayoutLoans.getTabCount() > 2) {
                                    TabLayout.Tab tab = binding.tabLayoutLoans.getTabAt(2);
                                    if (tab != null) tab.select();
                                }
                            });
                        } else {
                            binding.cardSchedulePreview.setVisibility(View.GONE);
                        }
                    }

                    if (data.has("applications") && data.get("applications").isJsonArray()) {
                        populateApplications(data.getAsJsonArray("applications"));
                    }

                    if (data.has("completed_loans") && data.get("completed_loans").isJsonArray()) {
                        populateCompletedLoans(data.getAsJsonArray("completed_loans"));
                    }

                    binding.swipeRefreshMemberLoans.setRefreshing(false);
                });
            }

            @Override
            public void onError(String error) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.pbLoansLoading.setVisibility(View.GONE);
                    binding.swipeRefreshMemberLoans.setRefreshing(false);
                    Toast.makeText(requireContext(), "Error: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadLoans();
    }
    private void populateApplications(JsonArray apps) {
        if (!isAdded() || binding == null) return;
        binding.layoutApplicationsContent.removeAllViews();
        if (apps == null || apps.size() == 0) {
            android.widget.TextView empty = new android.widget.TextView(requireContext());
            empty.setText("No loan applications on record.");
            empty.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), com.example.ikimina.R.color.secondary_text_gray));
            empty.setPadding(0, 48, 0, 48);
            empty.setGravity(android.view.Gravity.CENTER);
            binding.layoutApplicationsContent.addView(empty);
            return;
        }

        for (int i = 0; i < apps.size(); i++) {
            JsonObject app = apps.get(i).getAsJsonObject();
            String ref = app.has("loan_reference") ? app.get("loan_reference").getAsString() : "LOAN-APP";
            double principal = app.has("principal_amount") ? app.get("principal_amount").getAsDouble() : 0.0;
            int term = app.has("term_months") ? app.get("term_months").getAsInt() : 6;
            String purpose = app.has("purpose") ? app.get("purpose").getAsString() : "Cooperative Loan";
            String status = app.has("status") ? app.get("status").getAsString() : "UNDER_REVIEW";
            String createdAt = app.has("created_at") ? app.get("created_at").getAsString() : "Recent";
            String comment = app.has("president_comment") && !app.get("president_comment").isJsonNull() ? app.get("president_comment").getAsString() : "";

            com.google.android.material.card.MaterialCardView card = new com.google.android.material.card.MaterialCardView(requireContext());
            card.setCardElevation(2f);
            card.setRadius(12f);
            card.setCardBackgroundColor(androidx.core.content.ContextCompat.getColor(requireContext(), com.example.ikimina.R.color.white_surface));
            card.setStrokeColor(androidx.core.content.ContextCompat.getColor(requireContext(), com.example.ikimina.R.color.divider_soft_gray));
            card.setStrokeWidth(1);

            android.widget.LinearLayout.LayoutParams cardParams = new android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cardParams.bottomMargin = 16;
            card.setLayoutParams(cardParams);

            android.widget.LinearLayout inner = new android.widget.LinearLayout(requireContext());
            inner.setOrientation(android.widget.LinearLayout.VERTICAL);
            inner.setPadding(28, 24, 28, 24);

            // Row 1: Ref & Status badge
            android.widget.RelativeLayout topRow = new android.widget.RelativeLayout(requireContext());

            android.widget.TextView tvRef = new android.widget.TextView(requireContext());
            tvRef.setText(ref);
            tvRef.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), com.example.ikimina.R.color.main_text_charcoal));
            tvRef.setTextSize(14f);
            tvRef.setTypeface(null, android.graphics.Typeface.BOLD);

            android.widget.TextView tvBadge = new android.widget.TextView(requireContext());
            tvBadge.setText(status);
            tvBadge.setTextSize(10f);
            tvBadge.setTypeface(null, android.graphics.Typeface.BOLD);
            tvBadge.setPadding(14, 6, 14, 6);

            android.widget.RelativeLayout.LayoutParams badgeParams = new android.widget.RelativeLayout.LayoutParams(
                    android.widget.RelativeLayout.LayoutParams.WRAP_CONTENT,
                    android.widget.RelativeLayout.LayoutParams.WRAP_CONTENT
            );
            badgeParams.addRule(android.widget.RelativeLayout.ALIGN_PARENT_END);
            tvBadge.setLayoutParams(badgeParams);

            if ("REJECTED".equalsIgnoreCase(status) || "DECLINED".equalsIgnoreCase(status)) {
                tvBadge.setBackgroundResource(com.example.ikimina.R.drawable.bg_badge_rejected);
                tvBadge.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), com.example.ikimina.R.color.status_error));
            } else if ("APPROVED".equalsIgnoreCase(status) || "ACTIVE".equalsIgnoreCase(status)) {
                tvBadge.setBackgroundResource(com.example.ikimina.R.drawable.bg_badge_success);
                tvBadge.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), com.example.ikimina.R.color.status_success));
            } else {
                tvBadge.setBackgroundResource(com.example.ikimina.R.drawable.bg_badge_pending);
                tvBadge.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), com.example.ikimina.R.color.status_warning));
            }

            topRow.addView(tvRef);
            topRow.addView(tvBadge);
            inner.addView(topRow);

            // Row 2: Amount & Purpose
            android.widget.TextView tvAmt = new android.widget.TextView(requireContext());
            tvAmt.setText(currencyFormat.format(principal) + " RWF • " + purpose);
            tvAmt.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), com.example.ikimina.R.color.main_dark_green));
            tvAmt.setTextSize(13f);
            tvAmt.setTypeface(null, android.graphics.Typeface.BOLD);
            tvAmt.setPadding(0, 10, 0, 4);
            inner.addView(tvAmt);

            // Row 3: Meta info
            android.widget.TextView tvMeta = new android.widget.TextView(requireContext());
            tvMeta.setText("Submitted: " + createdAt + " • Term: " + term + " Months @ 9%");
            tvMeta.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), com.example.ikimina.R.color.secondary_text_gray));
            tvMeta.setTextSize(11f);
            inner.addView(tvMeta);

            if (!comment.isEmpty()) {
                android.widget.TextView tvCom = new android.widget.TextView(requireContext());
                tvCom.setText("Decision Note: " + comment);
                tvCom.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), com.example.ikimina.R.color.main_text_charcoal));
                tvCom.setTextSize(11f);
                tvCom.setPadding(0, 6, 0, 0);
                inner.addView(tvCom);
            }

            card.addView(inner);
            binding.layoutApplicationsContent.addView(card);
        }
    }

    private void populateCompletedLoans(JsonArray completed) {
        if (!isAdded() || binding == null) return;
        binding.layoutCompletedLoansContent.removeAllViews();
        if (completed == null || completed.size() == 0) {
            android.widget.TextView empty = new android.widget.TextView(requireContext());
            empty.setText("No fully repaid loans found.");
            empty.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), com.example.ikimina.R.color.secondary_text_gray));
            empty.setPadding(0, 48, 0, 48);
            empty.setGravity(android.view.Gravity.CENTER);
            binding.layoutCompletedLoansContent.addView(empty);
            return;
        }

        for (int i = 0; i < completed.size(); i++) {
            JsonObject cl = completed.get(i).getAsJsonObject();
            String ref = cl.has("loan_reference") ? cl.get("loan_reference").getAsString() : "LOAN-DONE";
            double principal = cl.has("principal_amount") ? cl.get("principal_amount").getAsDouble() : 0.0;
            double repaid = cl.has("amount_repaid") ? cl.get("amount_repaid").getAsDouble() : 0.0;

            com.google.android.material.card.MaterialCardView card = new com.google.android.material.card.MaterialCardView(requireContext());
            card.setCardElevation(2f);
            card.setRadius(12f);
            card.setCardBackgroundColor(androidx.core.content.ContextCompat.getColor(requireContext(), com.example.ikimina.R.color.white_surface));
            card.setStrokeColor(androidx.core.content.ContextCompat.getColor(requireContext(), com.example.ikimina.R.color.divider_soft_gray));
            card.setStrokeWidth(1);

            android.widget.LinearLayout.LayoutParams cardParams = new android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cardParams.bottomMargin = 16;
            card.setLayoutParams(cardParams);

            android.widget.LinearLayout inner = new android.widget.LinearLayout(requireContext());
            inner.setOrientation(android.widget.LinearLayout.VERTICAL);
            inner.setPadding(28, 24, 28, 24);

            android.widget.TextView tvTitle = new android.widget.TextView(requireContext());
            tvTitle.setText(ref + " • " + getString(R.string.lbl_loan_settled_badge));
            tvTitle.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), com.example.ikimina.R.color.status_success));
            tvTitle.setTextSize(13f);
            tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
            inner.addView(tvTitle);

            android.widget.TextView tvDetails = new android.widget.TextView(requireContext());
            tvDetails.setText("Principal: " + currencyFormat.format(principal) + " RWF • Fully Repaid: " + currencyFormat.format(repaid) + " RWF\n"
                    + getString(R.string.lbl_loan_settled_no_pending));
            tvDetails.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), com.example.ikimina.R.color.main_text_charcoal));
            tvDetails.setTextSize(12f);
            tvDetails.setPadding(0, 6, 0, 0);
            inner.addView(tvDetails);

            final String completedRef = ref;
            final double completedPrincipal = principal;
            final double completedRepaid = repaid;
            card.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), com.example.ikimina.ui.common.LoanDetailActivity.class);
                intent.putExtra("loan_reference", completedRef);
                intent.putExtra("borrower_name", sessionManager.getUserName());
                intent.putExtra("principal", completedPrincipal);
                intent.putExtra("outstanding", 0.0);
                intent.putExtra("status", "COMPLETED");
                intent.putExtra("purpose", "Cooperative Loan (Fully Settled)");
                intent.putExtra("term_months", 6);
                intent.putExtra("amount_repaid", completedRepaid);
                startActivity(intent);
            });

            card.addView(inner);
            binding.layoutCompletedLoansContent.addView(card);
        }
    }

}
