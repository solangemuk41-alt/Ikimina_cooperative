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
import com.example.ikimina.databinding.FragmentPresidentDashboardBinding;
import com.example.ikimina.ui.adapter.PendingApprovalsAdapter;
import com.example.ikimina.ui.auth.LoginActivity;
import com.example.ikimina.util.ImageLoaderHelper;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PresidentDashboardFragment extends Fragment {

    private FragmentPresidentDashboardBinding binding;
    private IkiminaRepository repository;
    private SecureSessionManager sessionManager;
    private PendingApprovalsAdapter approvalsAdapter;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPresidentDashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = IkiminaRepository.getInstance(requireContext());
        sessionManager = SecureSessionManager.getInstance(requireContext());

        setupHeader();
        setupRecyclerView();
        setupActionListeners();

        loadDashboardData();
    }

    private void setupHeader() {
        String coopName = sessionManager.getCooperativeName() != null ? sessionManager.getCooperativeName() : "Abadahemuka Savings";
        String userName = sessionManager.getUserName() != null ? sessionManager.getUserName() : "President";

        binding.tvPresidentName.setText(userName);
        binding.tvPresidentCoop.setText(getString(R.string.president_coop_tag_format, coopName));

        if (binding.ivPresidentAvatar != null) {
            ImageLoaderHelper.loadImage(sessionManager.getProfilePhoto(), binding.ivPresidentAvatar, R.drawable.ic_member_avatar);
        }

        binding.btnPresidentLogout.setOnClickListener(v -> {
            sessionManager.clearSession();
            Intent intent = new Intent(requireContext(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            requireActivity().finishAffinity();
        });

        binding.ivNotificationBell.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), com.example.ikimina.ui.common.NotificationsActivity.class);
            startActivity(intent);
        });
        if (binding.flNotificationContainer != null) {
            binding.flNotificationContainer.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), com.example.ikimina.ui.common.NotificationsActivity.class);
                startActivity(intent);
            });
        }
    }

    private void setupRecyclerView() {
        approvalsAdapter = new PendingApprovalsAdapter(requireContext(), new PendingApprovalsAdapter.OnApprovalActionListener() {
            @Override
            public void onApprove(PendingApprovalItem item) {
                openReviewScreen(item, false);
            }

            @Override
            public void onReject(PendingApprovalItem item) {
                openReviewScreen(item, true);
            }
        });

        binding.rvPendingApprovals.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvPendingApprovals.setAdapter(approvalsAdapter);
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
        startActivity(intent);
    }

    private void setupActionListeners() {
        binding.btnRegisterMemberQuick.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), PresidentAddMemberActivity.class);
            startActivity(intent);
        });

        binding.btnContributionPeriodsQuick.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), PresidentContributionPeriodsActivity.class);
            startActivity(intent);
        });

        binding.btnPendingApprovalsQuick.setOnClickListener(v -> {
            if (getActivity() instanceof PresidentDashboardActivity) {
                ((PresidentDashboardActivity) getActivity()).navigateToTab(3); // 3 = Approvals
            }
        });

        binding.cardToolMembers.setOnClickListener(v -> {
            if (getActivity() instanceof PresidentDashboardActivity) {
                ((PresidentDashboardActivity) getActivity()).navigateToTab(1); // 1 = Members
            }
        });

        binding.cardToolPolicies.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), PresidentPoliciesActivity.class);
            startActivity(intent);
        });

        binding.cardLoanPortfolio.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), PresidentReportsActivity.class);
            startActivity(intent);
        });

        binding.cardRepaymentsMonth.setOnClickListener(v -> {
            if (getActivity() instanceof PresidentDashboardActivity) {
                ((PresidentDashboardActivity) getActivity()).navigateToTab(2); // 2 = Transactions
            }
        });

        binding.cardInterestPool.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), PresidentPoliciesActivity.class);
            startActivity(intent);
        });

        binding.btnManageInterestPool.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), PresidentPoliciesActivity.class);
            startActivity(intent);
        });

        binding.swipeRefreshPresident.setColorSchemeResources(R.color.primary_dark_green, R.color.primary_gold);
        binding.swipeRefreshPresident.setOnRefreshListener(() -> {
            loadDashboardData();
            Toast.makeText(requireContext(), "Refreshing cooperative treasury and portfolio...", Toast.LENGTH_SHORT).show();
        });
    }

    public void loadDashboardData() {
        if (binding != null && binding.ivPresidentAvatar != null && sessionManager != null) {
            ImageLoaderHelper.loadImage(sessionManager.getProfilePhoto(), binding.ivPresidentAvatar, R.drawable.ic_member_avatar);
        }
        long coopId = sessionManager.getCooperativeId() != null ? sessionManager.getCooperativeId() : 1L;

        repository.loadPresidentDashboard(coopId, new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.swipeRefreshPresident.setRefreshing(false);
                    JsonObject fs = data.has("financial_summary") ? data.getAsJsonObject("financial_summary") : data;
                    double reserves = fs.has("total_savings") ? fs.get("total_savings").getAsDouble() : (data.has("treasury_liquidity") ? data.get("treasury_liquidity").getAsDouble() : 0.0);
                    double loans = fs.has("active_loans_volume") ? fs.get("active_loans_volume").getAsDouble() : (data.has("active_loans_pool") ? data.get("active_loans_pool").getAsDouble() : 0.0);
                    double repayments = fs.has("repayments_mtd") ? fs.get("repayments_mtd").getAsDouble() : 0.0;

                    binding.tvCoopReserves.setText(currencyFormat.format(reserves) + " RWF");
                    binding.tvActiveLoansAmount.setText(currencyFormat.format(loans) + " RWF");
                    binding.tvRepaymentsAmount.setText(currencyFormat.format(repayments) + " RWF");

                    // Real-time Interest & Penalties Pool calculations
                    double poolTotal = 0.0;
                    double memberShare = 0.0;
                    double loanInterest = 0.0;
                    double penalties = 0.0;
                    int activeMembers = 1;

                    if (data.has("earnings_pool") && data.get("earnings_pool").isJsonObject()) {
                        JsonObject ep = data.getAsJsonObject("earnings_pool");
                        poolTotal = ep.has("total_pool") ? ep.get("total_pool").getAsDouble() : 0.0;
                        memberShare = ep.has("equal_share_per_member") ? ep.get("equal_share_per_member").getAsDouble() : 0.0;
                        loanInterest = ep.has("interest_earned") ? ep.get("interest_earned").getAsDouble() : 0.0;
                        penalties = ep.has("penalties_collected") ? ep.get("penalties_collected").getAsDouble() : 0.0;
                        activeMembers = ep.has("active_members_count") ? ep.get("active_members_count").getAsInt() : 1;
                    } else if (data.has("total_interest_pool")) {
                        poolTotal = data.get("total_interest_pool").getAsDouble();
                        memberShare = data.has("equal_share_per_member") ? data.get("equal_share_per_member").getAsDouble() : 0.0;
                        loanInterest = data.has("interest_earned") ? data.get("interest_earned").getAsDouble() : 0.0;
                        penalties = data.has("penalties_collected") ? data.get("penalties_collected").getAsDouble() : 0.0;
                        activeMembers = data.has("active_members") ? data.get("active_members").getAsInt() : 1;
                    }

                    binding.tvTotalInterestPool.setText(currencyFormat.format(poolTotal) + " RWF");
                    binding.tvMemberEqualShare.setText(getString(R.string.president_each_member_share_format, currencyFormat.format(memberShare)));

                    String breakdown = getString(R.string.president_interest_breakdown_format,
                            currencyFormat.format(loanInterest),
                            currencyFormat.format(penalties),
                            activeMembers);
                    binding.tvInterestPoolBreakdown.setText(breakdown);

                    updateNotificationBadge();

                    int pendingTotal = 0;
                    List<PendingApprovalItem> allPending = new ArrayList<>();

                    if (data.has("pending_withdrawals") && data.get("pending_withdrawals").isJsonArray()) {
                        JsonArray wths = data.getAsJsonArray("pending_withdrawals");
                        for (JsonElement el : wths) {
                            JsonObject w = el.getAsJsonObject();
                            allPending.add(new PendingApprovalItem(
                                    w.get("id").getAsLong(),
                                    w.has("request_reference") ? w.get("request_reference").getAsString() : "WTH-" + w.get("id").getAsLong(),
                                    PendingApprovalItem.TYPE_WITHDRAWAL,
                                    w.has("member_name") ? w.get("member_name").getAsString() : "Member",
                                    w.has("member_number") && !w.get("member_number").isJsonNull() ? w.get("member_number").getAsString() : "",
                                    w.has("requested_amount") ? w.get("requested_amount").getAsDouble() : 0.0,
                                    w.has("reason") ? w.get("reason").getAsString() : "",
                                    0,
                                    w.has("confirmed_balance") ? w.get("confirmed_balance").getAsDouble() : 0.0,
                                    w.has("is_emergency") && w.get("is_emergency").getAsBoolean()
                            ));
                        }
                        pendingTotal += wths.size();
                    }

                    if (data.has("pending_loans") && data.get("pending_loans").isJsonArray()) {
                        JsonArray loansArr = data.getAsJsonArray("pending_loans");
                        for (JsonElement el : loansArr) {
                            JsonObject l = el.getAsJsonObject();
                            allPending.add(new PendingApprovalItem(
                                    l.get("id").getAsLong(),
                                    l.has("loan_reference") ? l.get("loan_reference").getAsString() : "LN-" + l.get("id").getAsLong(),
                                    PendingApprovalItem.TYPE_LOAN,
                                    l.has("member_name") ? l.get("member_name").getAsString() : "Member",
                                    l.has("member_number") && !l.get("member_number").isJsonNull() ? l.get("member_number").getAsString() : "",
                                    l.has("principal_amount") ? l.get("principal_amount").getAsDouble() : 0.0,
                                    l.has("purpose") ? l.get("purpose").getAsString() : "",
                                    l.has("term_months") ? l.get("term_months").getAsInt() : 6,
                                    l.has("confirmed_balance") ? l.get("confirmed_balance").getAsDouble() : 0.0,
                                    false
                            ));
                        }
                        pendingTotal += loansArr.size();
                    }

                    if (data.has("pending_contributions") && data.get("pending_contributions").isJsonArray()) {
                        JsonArray contribsArr = data.getAsJsonArray("pending_contributions");
                        for (JsonElement el : contribsArr) {
                            JsonObject c = el.getAsJsonObject();
                            int shares = c.has("shares_count") ? c.get("shares_count").getAsInt() : 1;
                            allPending.add(new PendingApprovalItem(
                                    c.get("id").getAsLong(),
                                    c.has("contribution_reference") ? c.get("contribution_reference").getAsString() : "TXN-" + c.get("id").getAsLong(),
                                    PendingApprovalItem.TYPE_CONTRIBUTION,
                                    c.has("member_name") ? c.get("member_name").getAsString() : "Member",
                                    c.has("member_number") && !c.get("member_number").isJsonNull() ? c.get("member_number").getAsString() : "",
                                    c.has("amount") ? c.get("amount").getAsDouble() : 0.0,
                                    "Contribution of " + shares + " shares",
                                    0,
                                    c.has("savings_balance") ? c.get("savings_balance").getAsDouble() : 0.0,
                                    false
                            ));
                        }
                        pendingTotal += contribsArr.size();
                    }

                    if (data.has("pending_repayments") && data.get("pending_repayments").isJsonArray()) {
                        JsonArray repayArr = data.getAsJsonArray("pending_repayments");
                        for (JsonElement el : repayArr) {
                            JsonObject r = el.getAsJsonObject();
                            String loanRef = r.has("loan_reference") && !r.get("loan_reference").isJsonNull() ? r.get("loan_reference").getAsString() : "LOAN";
                            allPending.add(new PendingApprovalItem(
                                    r.get("id").getAsLong(),
                                    r.has("repayment_reference") ? r.get("repayment_reference").getAsString() : "REP-" + r.get("id").getAsLong(),
                                    PendingApprovalItem.TYPE_LOAN_REPAYMENT,
                                    r.has("member_name") ? r.get("member_name").getAsString() : "Member",
                                    r.has("member_number") && !r.get("member_number").isJsonNull() ? r.get("member_number").getAsString() : "",
                                    r.has("amount") ? r.get("amount").getAsDouble() : 0.0,
                                    "Repayment for " + loanRef,
                                    0,
                                    r.has("savings_balance") ? r.get("savings_balance").getAsDouble() : 0.0,
                                    false
                            ));
                        }
                        pendingTotal += repayArr.size();
                    }

                    binding.tvPendingCountBadge.setText(getString(R.string.president_pending_badge_format, pendingTotal));
                    binding.btnPendingApprovalsQuick.setText(getString(R.string.president_btn_approvals_count_format, pendingTotal));
                    if (getActivity() instanceof PresidentDashboardActivity) {
                        ((PresidentDashboardActivity) getActivity()).updateApprovalsBadge(pendingTotal);
                    }
                    approvalsAdapter.setItems(allPending);
                    binding.tvEmptyApprovals.setVisibility(allPending.isEmpty() ? View.VISIBLE : View.GONE);
                });
            }

            @Override
            public void onError(String error) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.swipeRefreshPresident.setRefreshing(false);
                    Toast.makeText(requireContext(), "Status: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void updateNotificationBadge() {
        long userId = sessionManager.getUserId() > 0 ? sessionManager.getUserId() : 1L;
        repository.loadMemberNotifications(userId, "ALL", new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    int unread = data != null && data.has("unread_count") ? data.get("unread_count").getAsInt() : 0;
                    if (binding.tvNotificationBadge != null) {
                        if (unread > 0) {
                            binding.tvNotificationBadge.setVisibility(View.VISIBLE);
                            binding.tvNotificationBadge.setText(unread > 9 ? "9+" : String.valueOf(unread));
                        } else {
                            binding.tvNotificationBadge.setVisibility(View.GONE);
                        }
                    }
                });
            }

            @Override
            public void onError(String error) {}
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null && binding.ivPresidentAvatar != null && sessionManager != null) {
            ImageLoaderHelper.loadImage(sessionManager.getProfilePhoto(), binding.ivPresidentAvatar, R.drawable.ic_member_avatar);
        }
        loadDashboardData();
    }
}
