package com.example.ikimina.ui.president;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ikimina.R;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.ActivityPresidentPoliciesBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.JsonObject;

import java.text.NumberFormat;
import java.util.Locale;

public class PresidentPoliciesActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivityPresidentPoliciesBinding binding;
    private IkiminaRepository repository;
    private SecureSessionManager sessionManager;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    private double distributablePoolAmount = 0.0;
    private int activeMembersCount = 0;
    private double equalSharePerMember = 0.0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPresidentPoliciesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = IkiminaRepository.getInstance(this);
        sessionManager = SecureSessionManager.getInstance(this);

        binding.btnBack.setOnClickListener(v -> finish());

        binding.btnDistributeEarnings.setOnClickListener(v -> confirmAndDistributeEarnings());

        loadPolicies();
        loadEarningsPool();
    }

    private void loadPolicies() {
        long coopId = sessionManager.getCooperativeId() != null ? sessionManager.getCooperativeId() : 1L;
        repository.loadPresidentPolicies(coopId, new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    if (data.has("savings_policy")) {
                        JsonObject sp = data.getAsJsonObject("savings_policy");
                        double minCont = sp.has("min_contribution") ? sp.get("min_contribution").getAsDouble() : 10000.0;
                        double share = sp.has("share_price") ? sp.get("share_price").getAsDouble() : 10000.0;
                        int lock = sp.has("lock_period_months") ? sp.get("lock_period_months").getAsInt() : 6;
                        binding.tvSavingsPolicy.setText("• Minimum Monthly Contribution: " + currencyFormat.format(minCont) + " RWF\n" +
                                "• Share Capital Price: " + currencyFormat.format(share) + " RWF per share\n" +
                                "• Mandatory Lock Period: " + lock + " Months before standard withdrawal\n" +
                                "• Emergency Capital Access: Certified medical or disaster events");
                    }

                    if (data.has("loan_policy")) {
                        JsonObject lp = data.getAsJsonObject("loan_policy");
                        double rate = lp.has("interest_rate") ? lp.get("interest_rate").getAsDouble() : 9.0;
                        double mult = lp.has("max_multiplier") ? lp.get("max_multiplier").getAsDouble() : 1.0;
                        double thresh = lp.has("approval_threshold") ? lp.get("approval_threshold").getAsDouble() : 500000.0;
                        int term = lp.has("max_term_months") ? lp.get("max_term_months").getAsInt() : 12;
                        String multDesc = (mult <= 1.0) ? "Up to 100% of confirmed contribution" : ("Up to " + mult + "x confirmed savings balance");
                        binding.tvLoanPolicy.setText("• Interest Rate: Fixed " + rate + "% per annum (Prorated monthly)\n" +
                                "• Borrowing Limit: " + multDesc + "\n" +
                                "• Maximum Repayment Term: " + term + " Months\n" +
                                "• Approval Threshold: " + currencyFormat.format(thresh) + " RWF (Requires Board Resolution)");
                    }
                });
            }

            @Override
            public void onError(String error) {}
        });
    }

    private void loadEarningsPool() {
        long coopId = sessionManager.getCooperativeId() != null ? sessionManager.getCooperativeId() : 1L;
        binding.tvEarningsPoolDetails.setText("Loading cooperative earnings pool details...");

        repository.loadCooperativeEarningsPool(coopId, new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    double loanInterest = data.has("interest_income_earned") ? data.get("interest_income_earned").getAsDouble() : 0.0;
                    double penalties = data.has("penalties_collected") ? data.get("penalties_collected").getAsDouble() : 0.0;
                    distributablePoolAmount = data.has("net_distributable_pool") ? data.get("net_distributable_pool").getAsDouble() : 0.0;
                    activeMembersCount = data.has("active_members_count") ? data.get("active_members_count").getAsInt() : 0;
                    equalSharePerMember = data.has("equal_share_per_member") ? data.get("equal_share_per_member").getAsDouble() : 0.0;

                    binding.tvDistributablePoolBadge.setText(currencyFormat.format(distributablePoolAmount) + " RWF");

                    String breakdown = getString(R.string.earnings_pool_breakdown_format,
                            currencyFormat.format(loanInterest),
                            currencyFormat.format(penalties),
                            currencyFormat.format(distributablePoolAmount),
                            activeMembersCount,
                            currencyFormat.format(equalSharePerMember));
                    binding.tvEarningsPoolDetails.setText(breakdown);

                    if (distributablePoolAmount > 0 && activeMembersCount > 0) {
                        binding.btnDistributeEarnings.setEnabled(true);
                        binding.btnDistributeEarnings.setText(getString(R.string.btn_distribute_earnings_format, currencyFormat.format(distributablePoolAmount)));
                    } else {
                        binding.btnDistributeEarnings.setEnabled(false);
                        binding.btnDistributeEarnings.setText(R.string.lbl_no_earnings_to_distribute);
                    }
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.tvEarningsPoolDetails.setText("Error loading earnings pool: " + error);
                    binding.btnDistributeEarnings.setEnabled(false);
                });
            }
        });
    }

    private void confirmAndDistributeEarnings() {
        if (distributablePoolAmount <= 0) {
            Toast.makeText(this, R.string.lbl_no_earnings_to_distribute, Toast.LENGTH_SHORT).show();
            return;
        }

        String prompt = getString(R.string.confirm_distribute_prompt,
                currencyFormat.format(distributablePoolAmount),
                activeMembersCount,
                currencyFormat.format(equalSharePerMember));

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.title_distribute_earnings_dialog)
                .setIcon(R.drawable.ic_savings)
                .setMessage(prompt)
                .setPositiveButton(R.string.btn_confirm_distribution, (dialog, which) -> executeDistribution())
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void executeDistribution() {
        long coopId = sessionManager.getCooperativeId() != null ? sessionManager.getCooperativeId() : 1L;
        long presId = sessionManager.getUserId();

        binding.btnDistributeEarnings.setEnabled(false);
        binding.pbDistributeLoading.setVisibility(View.VISIBLE);

        repository.distributeCooperativeEarnings(coopId, presId, "EQUAL", new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject response) {
                runOnUiThread(() -> {
                    binding.pbDistributeLoading.setVisibility(View.GONE);
                    binding.btnDistributeEarnings.setEnabled(true);

                    double distTotal = response.has("total_pool_distributed") ? response.get("total_pool_distributed").getAsDouble() : distributablePoolAmount;
                    int distMembers = response.has("members_count") ? response.get("members_count").getAsInt() : activeMembersCount;
                    double shareEach = response.has("equal_share_per_member") ? response.get("equal_share_per_member").getAsDouble() : equalSharePerMember;

                    new MaterialAlertDialogBuilder(PresidentPoliciesActivity.this)
                            .setTitle(R.string.distribution_success_title)
                            .setIcon(R.drawable.ic_check_green)
                            .setMessage(getString(R.string.distribution_success_desc,
                                    currencyFormat.format(distTotal),
                                    distMembers,
                                    currencyFormat.format(shareEach)))
                            .setPositiveButton(R.string.btn_ok, (d, w) -> loadEarningsPool())
                            .setCancelable(false)
                            .show();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.pbDistributeLoading.setVisibility(View.GONE);
                    binding.btnDistributeEarnings.setEnabled(true);
                    Toast.makeText(PresidentPoliciesActivity.this, "Distribution failed: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }
}
