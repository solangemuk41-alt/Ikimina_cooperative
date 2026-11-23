package com.example.ikimina.ui.president;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.ikimina.R;
import com.example.ikimina.data.model.PendingApprovalItem;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.FragmentPresidentApprovalsBinding;
import com.example.ikimina.ui.adapter.PendingApprovalsAdapter;
import com.google.android.material.tabs.TabLayout;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

public class PresidentApprovalsFragment extends Fragment {

    private FragmentPresidentApprovalsBinding binding;
    private IkiminaRepository repository;
    private SecureSessionManager sessionManager;
    private PendingApprovalsAdapter approvalsAdapter;
    private final java.text.NumberFormat currencyFormat = java.text.NumberFormat.getNumberInstance(java.util.Locale.US);

    private final List<PendingApprovalItem> pendingApprovals = new ArrayList<>();
    private final List<PendingApprovalItem> rejectedApprovals = new ArrayList<>();
    private final List<PendingApprovalItem> approvedApprovals = new ArrayList<>();
    private final List<PendingApprovalItem> withdrawalApprovals = new ArrayList<>();
    private final List<PendingApprovalItem> loanApprovals = new ArrayList<>();
    private final List<PendingApprovalItem> allHistory = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPresidentApprovalsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = IkiminaRepository.getInstance(requireContext());
        sessionManager = SecureSessionManager.getInstance(requireContext());

        setupRecyclerView();
        setupTabs();

        binding.btnRefreshApprovals.setOnClickListener(v -> loadApprovals());

        binding.btnGoToPeriodProgress.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), PresidentContributionPeriodsActivity.class);
            startActivity(intent);
        });

        binding.swipeRefreshPresidentApprovals.setOnRefreshListener(this::loadApprovals);

        loadApprovals();
    }

    private void setupRecyclerView() {
        approvalsAdapter = new PendingApprovalsAdapter(requireContext(), new PendingApprovalsAdapter.OnApprovalActionListener() {
            @Override
            public void onApprove(PendingApprovalItem item) {
                confirmDirectApproval(item);
            }

            @Override
            public void onReject(PendingApprovalItem item) {
                confirmDirectRejection(item);
            }
        });

        binding.rvPresidentApprovalsList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvPresidentApprovalsList.setAdapter(approvalsAdapter);
    }

    private void confirmDirectApproval(PendingApprovalItem item) {
        if (item == null) return;
        String member = item.getMemberName() != null ? item.getMemberName() : "Member";
        String prompt = getString(R.string.confirm_approval_prompt, currencyFormat.format(item.getAmount()), member);

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.title_confirm_approval)
                .setIcon(R.drawable.ic_check_green)
                .setMessage(prompt)
                .setPositiveButton(R.string.action_approve, (dialog, which) -> executeDirectApproval(item))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void confirmDirectRejection(PendingApprovalItem item) {
        if (item == null) return;
        android.widget.EditText inputReason = new android.widget.EditText(requireContext());
        inputReason.setHint("Enter reason for rejection");

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.action_reject)
                .setIcon(R.drawable.ic_alert_triangle)
                .setMessage("Reject " + item.getType() + " of " + currencyFormat.format(item.getAmount()) + " RWF for " + item.getMemberName() + "?")
                .setView(inputReason)
                .setPositiveButton(R.string.btn_reject, (dialog, which) -> {
                    String r = inputReason.getText() != null ? inputReason.getText().toString().trim() : "";
                    if (r.isEmpty()) r = "Rejected by President";
                    executeDirectRejection(item, r);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void executeDirectApproval(PendingApprovalItem item) {
        binding.pbApprovalsLoading.setVisibility(View.VISIBLE);
        String comment = "Approved by President";

        IkiminaRepository.RepositoryCallback<String> callback = new IkiminaRepository.RepositoryCallback<String>() {
            @Override
            public void onSuccess(String message) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.pbApprovalsLoading.setVisibility(View.GONE);
                    Toast.makeText(requireContext(), message != null ? message : getString(R.string.msg_approval_success), Toast.LENGTH_SHORT).show();
                    loadApprovals();
                });
            }

            @Override
            public void onError(String error) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.pbApprovalsLoading.setVisibility(View.GONE);
                    Toast.makeText(requireContext(), "Error: " + error, Toast.LENGTH_LONG).show();
                });
            }
        };

        String type = item.getType();
        if (PendingApprovalItem.TYPE_LOAN.equalsIgnoreCase(type)) {
            repository.approveLoan(item.getId(), comment, callback);
        } else if (PendingApprovalItem.TYPE_CONTRIBUTION.equalsIgnoreCase(type)) {
            repository.approveContribution(item.getId(), comment, callback);
        } else if (PendingApprovalItem.TYPE_LOAN_REPAYMENT.equalsIgnoreCase(type)) {
            repository.approveLoanRepayment(item.getId(), comment, callback);
        } else {
            repository.approveWithdrawal(item.getId(), comment, callback);
        }
    }

    private void executeDirectRejection(PendingApprovalItem item, String reason) {
        binding.pbApprovalsLoading.setVisibility(View.VISIBLE);

        IkiminaRepository.RepositoryCallback<String> callback = new IkiminaRepository.RepositoryCallback<String>() {
            @Override
            public void onSuccess(String message) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.pbApprovalsLoading.setVisibility(View.GONE);
                    Toast.makeText(requireContext(), message != null ? message : getString(R.string.msg_rejection_success), Toast.LENGTH_SHORT).show();
                    loadApprovals();
                });
            }

            @Override
            public void onError(String error) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.pbApprovalsLoading.setVisibility(View.GONE);
                    Toast.makeText(requireContext(), "Error: " + error, Toast.LENGTH_LONG).show();
                });
            }
        };

        String type = item.getType();
        if (PendingApprovalItem.TYPE_LOAN.equalsIgnoreCase(type)) {
            repository.rejectLoan(item.getId(), reason, callback);
        } else if (PendingApprovalItem.TYPE_CONTRIBUTION.equalsIgnoreCase(type)) {
            repository.rejectContribution(item.getId(), reason, callback);
        } else if (PendingApprovalItem.TYPE_LOAN_REPAYMENT.equalsIgnoreCase(type)) {
            repository.rejectLoanRepayment(item.getId(), reason, callback);
        } else {
            repository.rejectWithdrawal(item.getId(), reason, callback);
        }
    }

    private void openReviewScreen(PendingApprovalItem item, boolean focusReject) {
        Intent intent = new Intent(requireContext(), PresidentReviewApprovalActivity.class);
        intent.putExtra("id", item.getId());
        intent.putExtra("type", item.getType());
        intent.putExtra("reference", item.getReference());
        intent.putExtra("amount", item.getAmount());
        intent.putExtra("member_name", item.getMemberName());
        intent.putExtra("member_number", item.getMemberNumber());
        intent.putExtra("reason", item.getReasonOrPurpose());
        intent.putExtra("savings_balance", item.getSavingsBalance());
        intent.putExtra("destination", "Mobile Money / Bank Account");
        intent.putExtra("focus_reject", focusReject);
        intent.putExtra("status", item.getStatus());
        intent.putExtra("decision_comment", item.getDecisionComment());
        startActivity(intent);
    }

    private void setupTabs() {
        binding.tabLayoutApprovals.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                displayTabItems(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void displayTabItems(int position) {
        List<PendingApprovalItem> currentList;
        String emptyTitle;
        String emptyMsg;

        switch (position) {
            case 1: // Rejected / Declined
                currentList = rejectedApprovals;
                emptyTitle = "No Rejected Requests";
                emptyMsg = "There are no declined or rejected requests on record.";
                break;
            case 2: // Approved
                currentList = approvedApprovals;
                emptyTitle = "No Approved Requests";
                emptyMsg = "No approved transactions found.";
                break;
            case 3: // Withdrawals
                currentList = withdrawalApprovals;
                emptyTitle = "No Withdrawal Requests";
                emptyMsg = "No withdrawal records found.";
                break;
            case 4: // Loans
                currentList = loanApprovals;
                emptyTitle = "No Loan Applications";
                emptyMsg = "No loan records found.";
                break;
            case 5: // All History
                currentList = allHistory;
                emptyTitle = "No Records Found";
                emptyMsg = "No financial requests found for this cooperative.";
                break;
            case 0: // Pending (Default)
            default:
                currentList = pendingApprovals;
                emptyTitle = getString(R.string.lbl_zero_pending_requests);
                emptyMsg = getString(R.string.lbl_all_cooperative_withdrawal_and);
                break;
        }

        approvalsAdapter.setItems(currentList);
        if (currentList.isEmpty()) {
            binding.layoutEmptyApprovals.setVisibility(View.VISIBLE);
            binding.tvEmptyTitle.setText(emptyTitle);
            binding.tvEmptyMessage.setText(emptyMsg);
        } else {
            binding.layoutEmptyApprovals.setVisibility(View.GONE);
        }
    }

    public void loadApprovals() {
        long coopId = sessionManager.getCooperativeId() != null ? sessionManager.getCooperativeId() : 1L;

        binding.pbApprovalsLoading.setVisibility(View.VISIBLE);

        repository.loadPresidentApprovals(coopId, new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.pbApprovalsLoading.setVisibility(View.GONE);
                    pendingApprovals.clear();
                    rejectedApprovals.clear();
                    approvedApprovals.clear();
                    withdrawalApprovals.clear();
                    loanApprovals.clear();
                    allHistory.clear();

                    // 1. Pending Withdrawals
                    if (data.has("pending_withdrawals") && data.get("pending_withdrawals").isJsonArray()) {
                        parseWithdrawals(data.getAsJsonArray("pending_withdrawals"), PendingApprovalItem.STATUS_PENDING);
                    } else if (data.has("withdrawals") && data.get("withdrawals").isJsonArray()) {
                        parseWithdrawals(data.getAsJsonArray("withdrawals"), PendingApprovalItem.STATUS_PENDING);
                    }

                    // 2. Declined / Rejected Withdrawals (Never Lost!)
                    if (data.has("declined_withdrawals") && data.get("declined_withdrawals").isJsonArray()) {
                        parseWithdrawals(data.getAsJsonArray("declined_withdrawals"), PendingApprovalItem.STATUS_REJECTED);
                    }

                    // 3. Approved Withdrawals
                    if (data.has("approved_withdrawals") && data.get("approved_withdrawals").isJsonArray()) {
                        parseWithdrawals(data.getAsJsonArray("approved_withdrawals"), PendingApprovalItem.STATUS_APPROVED);
                    }

                    // 4. Pending Loans
                    if (data.has("pending_loans") && data.get("pending_loans").isJsonArray()) {
                        parseLoans(data.getAsJsonArray("pending_loans"), PendingApprovalItem.STATUS_PENDING);
                    } else if (data.has("loans") && data.get("loans").isJsonArray()) {
                        parseLoans(data.getAsJsonArray("loans"), PendingApprovalItem.STATUS_PENDING);
                    }

                    // 5. Declined / Rejected Loans (Never Lost!)
                    if (data.has("declined_loans") && data.get("declined_loans").isJsonArray()) {
                        parseLoans(data.getAsJsonArray("declined_loans"), PendingApprovalItem.STATUS_REJECTED);
                    }

                    // 6. Approved Loans
                    if (data.has("approved_loans") && data.get("approved_loans").isJsonArray()) {
                        parseLoans(data.getAsJsonArray("approved_loans"), PendingApprovalItem.STATUS_APPROVED);
                    }

                    // 7. Loan Repayments (Loans and others available in approval center)
                    if (data.has("pending_repayments") && data.get("pending_repayments").isJsonArray()) {
                        parseRepayments(data.getAsJsonArray("pending_repayments"), PendingApprovalItem.STATUS_PENDING);
                    }
                    if (data.has("declined_repayments") && data.get("declined_repayments").isJsonArray()) {
                        parseRepayments(data.getAsJsonArray("declined_repayments"), PendingApprovalItem.STATUS_REJECTED);
                    }
                    if (data.has("approved_repayments") && data.get("approved_repayments").isJsonArray()) {
                        parseRepayments(data.getAsJsonArray("approved_repayments"), PendingApprovalItem.STATUS_APPROVED);
                    }

                    // 8. Pending Contributions (Managed specifically within Contribution Period Progress)
                    int pendingContribsCount = 0;
                    if (data.has("pending_contributions") && data.get("pending_contributions").isJsonArray()) {
                        pendingContribsCount = data.getAsJsonArray("pending_contributions").size();
                    }

                    if (pendingContribsCount > 0) {
                        binding.cardContributionProgressBanner.setVisibility(View.VISIBLE);
                        binding.tvContributionBannerTitle.setText(pendingContribsCount + " Pending Contribution" + (pendingContribsCount > 1 ? "s" : ""));
                        binding.tvContributionBannerSubtitle.setText("Awaiting your confirmation in Contribution Period Progress");
                    } else {
                        binding.cardContributionProgressBanner.setVisibility(View.GONE);
                    }

                    // Update bottom navigation badge with total waiting approvals
                    int totalWaiting = pendingApprovals.size() + pendingContribsCount;
                    if (getActivity() instanceof PresidentDashboardActivity) {
                        ((PresidentDashboardActivity) getActivity()).updateApprovalsBadge(totalWaiting);
                    }

                    // Update Tab Badges
                    updateTabBadge(0, getString(R.string.tab_pending), pendingApprovals.size());
                    updateTabBadge(1, getString(R.string.tab_rejected), rejectedApprovals.size());
                    updateTabBadge(2, getString(R.string.tab_approved), approvedApprovals.size());
                    updateTabBadge(3, getString(R.string.history_withdrawals), withdrawalApprovals.size());
                    updateTabBadge(4, getString(R.string.nav_loans), loanApprovals.size());
                    updateTabBadge(5, getString(R.string.tab_all_history), allHistory.size());

                    displayTabItems(binding.tabLayoutApprovals.getSelectedTabPosition());
                    binding.swipeRefreshPresidentApprovals.setRefreshing(false);
                });
            }

            @Override
            public void onError(String error) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.pbApprovalsLoading.setVisibility(View.GONE);
                    binding.swipeRefreshPresidentApprovals.setRefreshing(false);
                    Toast.makeText(requireContext(), "Error: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void updateTabBadge(int position, String title, int count) {
        TabLayout.Tab tab = binding.tabLayoutApprovals.getTabAt(position);
        if (tab != null) {
            tab.setText(title + " (" + count + ")");
        }
    }

    private void parseWithdrawals(JsonArray array, String defaultStatus) {
        for (JsonElement el : array) {
            JsonObject w = el.getAsJsonObject();
            String status = w.has("status") ? w.get("status").getAsString() : defaultStatus;
            String decisionComment = w.has("decision_comment") && !w.get("decision_comment").isJsonNull() ?
                    w.get("decision_comment").getAsString() : "";
            String decisionDate = w.has("decision_date") && !w.get("decision_date").isJsonNull() ?
                    w.get("decision_date").getAsString() : (w.has("created_at") ? w.get("created_at").getAsString() : "");

            PendingApprovalItem item = new PendingApprovalItem(
                    w.get("id").getAsLong(),
                    w.has("request_reference") ? w.get("request_reference").getAsString() : "WTH-" + w.get("id").getAsLong(),
                    PendingApprovalItem.TYPE_WITHDRAWAL,
                    w.has("member_name") ? w.get("member_name").getAsString() : "Member",
                    w.has("member_number") && !w.get("member_number").isJsonNull() ? w.get("member_number").getAsString() : "",
                    w.has("requested_amount") ? w.get("requested_amount").getAsDouble() : (w.has("amount") ? w.get("amount").getAsDouble() : 0.0),
                    w.has("reason") && !w.get("reason").isJsonNull() ? w.get("reason").getAsString() : "",
                    0,
                    w.has("confirmed_balance") ? w.get("confirmed_balance").getAsDouble() : 0.0,
                    w.has("is_emergency") && w.get("is_emergency").getAsBoolean(),
                    status,
                    decisionComment,
                    decisionDate
            );

            withdrawalApprovals.add(item);
            allHistory.add(item);

            if (item.isRejected()) {
                rejectedApprovals.add(item);
            } else if (item.isApproved()) {
                approvedApprovals.add(item);
            } else {
                pendingApprovals.add(item);
            }
        }
    }

    private void parseLoans(JsonArray array, String defaultStatus) {
        for (JsonElement el : array) {
            JsonObject l = el.getAsJsonObject();
            String status = l.has("status") ? l.get("status").getAsString() : defaultStatus;
            String decisionComment = l.has("president_comment") && !l.get("president_comment").isJsonNull() ?
                    l.get("president_comment").getAsString() : "";
            String decisionDate = l.has("decision_date") && !l.get("decision_date").isJsonNull() ?
                    l.get("decision_date").getAsString() : (l.has("created_at") ? l.get("created_at").getAsString() : "");

            PendingApprovalItem item = new PendingApprovalItem(
                    l.get("id").getAsLong(),
                    l.has("loan_reference") ? l.get("loan_reference").getAsString() : "LN-" + l.get("id").getAsLong(),
                    PendingApprovalItem.TYPE_LOAN,
                    l.has("member_name") ? l.get("member_name").getAsString() : "Member",
                    l.has("member_number") && !l.get("member_number").isJsonNull() ? l.get("member_number").getAsString() : "",
                    l.has("principal_amount") ? l.get("principal_amount").getAsDouble() : 0.0,
                    l.has("purpose") && !l.get("purpose").isJsonNull() ? l.get("purpose").getAsString() : "",
                    l.has("term_months") ? l.get("term_months").getAsInt() : 6,
                    l.has("confirmed_balance") ? l.get("confirmed_balance").getAsDouble() : 0.0,
                    false,
                    status,
                    decisionComment,
                    decisionDate
            );

            loanApprovals.add(item);
            allHistory.add(item);

            if (item.isRejected()) {
                rejectedApprovals.add(item);
            } else if (item.isApproved()) {
                approvedApprovals.add(item);
            } else {
                pendingApprovals.add(item);
            }
        }
    }

    private void parseContributions(JsonArray array, String defaultStatus) {
        for (JsonElement el : array) {
            JsonObject c = el.getAsJsonObject();
            String status = c.has("status") ? c.get("status").getAsString() : defaultStatus;
            String decisionComment = c.has("decision_comment") && !c.get("decision_comment").isJsonNull() ?
                    c.get("decision_comment").getAsString() : (c.has("notes") && !c.get("notes").isJsonNull() ? c.get("notes").getAsString() : "");
            String decisionDate = c.has("decision_date") && !c.get("decision_date").isJsonNull() ?
                    c.get("decision_date").getAsString() : (c.has("created_at") ? c.get("created_at").getAsString() : "");

            int shares = c.has("shares_count") ? c.get("shares_count").getAsInt() : 1;
            String periodName = c.has("period_name") && !c.get("period_name").isJsonNull() ? c.get("period_name").getAsString() : "Contribution Period";
            String reason = "Contribution: " + shares + " shares (" + periodName + ")";

            PendingApprovalItem item = new PendingApprovalItem(
                    c.get("id").getAsLong(),
                    c.has("contribution_reference") ? c.get("contribution_reference").getAsString() : "TXN-" + c.get("id").getAsLong(),
                    PendingApprovalItem.TYPE_CONTRIBUTION,
                    c.has("member_name") ? c.get("member_name").getAsString() : "Member",
                    c.has("member_number") && !c.get("member_number").isJsonNull() ? c.get("member_number").getAsString() : "",
                    c.has("amount") ? c.get("amount").getAsDouble() : 0.0,
                    reason,
                    0,
                    c.has("savings_balance") ? c.get("savings_balance").getAsDouble() : 0.0,
                    false,
                    status,
                    decisionComment,
                    decisionDate
            );

            allHistory.add(item);
            if (item.isRejected()) {
                rejectedApprovals.add(item);
            } else if (item.isApproved()) {
                approvedApprovals.add(item);
            } else {
                pendingApprovals.add(item);
            }
        }
    }

    private void parseRepayments(JsonArray array, String defaultStatus) {
        for (JsonElement el : array) {
            JsonObject r = el.getAsJsonObject();
            String status = r.has("status") ? r.get("status").getAsString() : defaultStatus;
            String decisionComment = r.has("decision_comment") && !r.get("decision_comment").isJsonNull() ?
                    r.get("decision_comment").getAsString() : (r.has("notes") && !r.get("notes").isJsonNull() ? r.get("notes").getAsString() : "");
            String decisionDate = r.has("decision_date") && !r.get("decision_date").isJsonNull() ?
                    r.get("decision_date").getAsString() : (r.has("created_at") ? r.get("created_at").getAsString() : "");

            String loanRef = r.has("loan_reference") && !r.get("loan_reference").isJsonNull() ? r.get("loan_reference").getAsString() : "LOAN";
            String reason = "Repayment installment for " + loanRef;

            PendingApprovalItem item = new PendingApprovalItem(
                    r.get("id").getAsLong(),
                    r.has("repayment_reference") ? r.get("repayment_reference").getAsString() : "REP-" + r.get("id").getAsLong(),
                    PendingApprovalItem.TYPE_LOAN_REPAYMENT,
                    r.has("member_name") ? r.get("member_name").getAsString() : "Member",
                    r.has("member_number") && !r.get("member_number").isJsonNull() ? r.get("member_number").getAsString() : "",
                    r.has("amount") ? r.get("amount").getAsDouble() : 0.0,
                    reason,
                    0,
                    r.has("savings_balance") ? r.get("savings_balance").getAsDouble() : 0.0,
                    false,
                    status,
                    decisionComment,
                    decisionDate
            );

            allHistory.add(item);
            if (item.isRejected()) {
                rejectedApprovals.add(item);
            } else if (item.isApproved()) {
                approvedApprovals.add(item);
            } else {
                pendingApprovals.add(item);
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        loadApprovals();
    }
}
