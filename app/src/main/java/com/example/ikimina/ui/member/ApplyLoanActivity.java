package com.example.ikimina.ui.member;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.ikimina.R;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.ActivityApplyLoanBinding;
import com.example.ikimina.ui.common.BaseActivity;

import java.text.NumberFormat;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ApplyLoanActivity extends BaseActivity {

    private ActivityApplyLoanBinding binding;
    private IkiminaRepository repository;
    private SecureSessionManager sessionManager;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    private double confirmedSavings = 0.0;
    private double maxEligibleLoan = 0.0;
    private boolean canApplyLoan = true;
    private String restrictionReason = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityApplyLoanBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = IkiminaRepository.getInstance(this);
        sessionManager = SecureSessionManager.getInstance(this);

        binding.btnBack.setOnClickListener(v -> finish());

        loadMemberSavingsLimit();

        TextWatcher calculationWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                calculateLoanEstimate();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        };

        binding.etLoanPrincipal.addTextChangedListener(calculationWatcher);
        binding.etLoanTerm.addTextChangedListener(calculationWatcher);

        calculateLoanEstimate();

        binding.btnSubmitLoanApplication.setOnClickListener(v -> submitApplication());
    }

    private void loadMemberSavingsLimit() {
        long userId = sessionManager.getUserId();
        repository.loadMemberDashboard(userId, new IkiminaRepository.RepositoryCallback<com.google.gson.JsonObject>() {
            @Override
            public void onSuccess(com.google.gson.JsonObject data) {
                if (data != null) {
                    if (data.has("loan_eligibility") && !data.get("loan_eligibility").isJsonNull()) {
                        com.google.gson.JsonObject elig = data.getAsJsonObject("loan_eligibility");
                        canApplyLoan = elig.has("can_apply") && elig.get("can_apply").getAsBoolean();
                        restrictionReason = elig.has("restriction_reason") && !elig.get("restriction_reason").isJsonNull()
                                ? elig.get("restriction_reason").getAsString() : null;
                        if (elig.has("total_contribution") && !elig.get("total_contribution").isJsonNull()) {
                            confirmedSavings = elig.get("total_contribution").getAsDouble();
                        } else if (elig.has("confirmed_savings") && !elig.get("confirmed_savings").isJsonNull()) {
                            confirmedSavings = elig.get("confirmed_savings").getAsDouble();
                        }
                    } else if (data.has("savings") && !data.get("savings").isJsonNull()) {
                        com.google.gson.JsonObject sav = data.getAsJsonObject("savings");
                        double bal = sav.has("confirmed_balance") ? sav.get("confirmed_balance").getAsDouble() : 0.0;
                        confirmedSavings = bal;
                    }
                }
                updateSavingsUi();
            }

            @Override
            public void onError(String error) {
                com.example.ikimina.data.local.IkiminaDatabase.databaseWriteExecutor.execute(() -> {
                    try {
                        com.example.ikimina.data.local.entity.LocalSavings s = repository.getDatabase().financialDao().getSavingsByUserId(userId);
                        if (s != null) {
                            confirmedSavings = s.getConfirmedBalance();
                        }
                    } catch (Exception ignored) {}
                    updateSavingsUi();
                });
            }
        });
    }

    private void updateSavingsUi() {
        runOnUiThread(() -> {
            maxEligibleLoan = confirmedSavings; // Strict 100% of contribution limit
            binding.tvConfirmedSavingsLimit.setText(getString(R.string.lbl_confirmed_contribution_limit, currencyFormat.format(confirmedSavings)));

            if (!canApplyLoan) {
                binding.btnSubmitLoanApplication.setEnabled(false);
                binding.btnSubmitLoanApplication.setText(R.string.lbl_loan_app_unavailable);
                binding.tvStatutoryStatusBadge.setText(R.string.status_locked_badge);
                binding.tvStatutoryStatusBadge.setBackgroundResource(R.drawable.bg_badge_pending);
                binding.tvStatutoryStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.danger_red));
                binding.tvMaxEligibleLoan.setText(restrictionReason != null ? ("❌ " + restrictionReason) : getString(R.string.lbl_loan_app_not_allowed));
                binding.tvMaxEligibleLoan.setTextColor(ContextCompat.getColor(this, R.color.danger_red));
                binding.tilLoanPrincipal.setError(restrictionReason);
            } else if (confirmedSavings <= 0) {
                binding.btnSubmitLoanApplication.setEnabled(false);
                binding.btnSubmitLoanApplication.setText(R.string.lbl_submit_loan_application);
                binding.tvStatutoryStatusBadge.setText(R.string.status_no_contribution_badge);
                binding.tvStatutoryStatusBadge.setBackgroundResource(R.drawable.bg_badge_pending);
                binding.tvStatutoryStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.danger_red));
                binding.tvMaxEligibleLoan.setText(getString(R.string.lbl_max_statutory_loan_format, "0"));
                binding.tvMaxEligibleLoan.setTextColor(ContextCompat.getColor(this, R.color.primary_green));
                binding.tilLoanPrincipal.setError(getString(R.string.err_no_loan_without_contribution));
            } else {
                binding.btnSubmitLoanApplication.setEnabled(true);
                binding.btnSubmitLoanApplication.setText(R.string.lbl_submit_loan_application);
                binding.tvStatutoryStatusBadge.setText(R.string.rca_eligible_caps);
                binding.tvStatutoryStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
                binding.tvStatutoryStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.status_success));
                binding.tvMaxEligibleLoan.setText(getString(R.string.lbl_max_statutory_loan_format, currencyFormat.format(maxEligibleLoan)));
                binding.tvMaxEligibleLoan.setTextColor(ContextCompat.getColor(this, R.color.primary_green));
                binding.tilLoanPrincipal.setError(null);
            }
            calculateLoanEstimate();
        });
    }

    private void calculateLoanEstimate() {
        try {
            String pStr = binding.etLoanPrincipal.getText() != null ? binding.etLoanPrincipal.getText().toString().trim() : "";
            String tStr = binding.etLoanTerm.getText() != null ? binding.etLoanTerm.getText().toString().trim() : "";

            if (!TextUtils.isEmpty(pStr)) {
                try {
                    double p = Double.parseDouble(pStr);
                    if (confirmedSavings > 0 && p > confirmedSavings) {
                        binding.tilLoanPrincipal.setError(getString(R.string.err_exceeds_contribution_limit, currencyFormat.format(confirmedSavings)));
                    } else if (canApplyLoan && confirmedSavings > 0) {
                        binding.tilLoanPrincipal.setError(null);
                    }
                } catch (Exception ignored) {}
            } else if (canApplyLoan && confirmedSavings > 0) {
                binding.tilLoanPrincipal.setError(null);
            }

            if (!TextUtils.isEmpty(pStr) && !TextUtils.isEmpty(tStr)) {
                double principal = Double.parseDouble(pStr);
                int term = Integer.parseInt(tStr);
                if (term > 0 && principal > 0) {
                    double interestRate = 0.09;
                    double totalInterest = principal * interestRate * (term / 12.0);
                    double totalPayable = principal + totalInterest;
                    double monthly = totalPayable / term;

                    binding.tvEstimateInterest.setText(getString(R.string.lbl_total_interest_format, currencyFormat.format(Math.round(totalInterest))));
                    binding.tvEstimateMonthly.setText(getString(R.string.lbl_monthly_installment_format, currencyFormat.format(Math.round(monthly))));
                    return;
                }
            }
        } catch (Exception ignored) {}

        binding.tvEstimateInterest.setText(getString(R.string.lbl_total_interest_format, "0"));
        binding.tvEstimateMonthly.setText(getString(R.string.lbl_monthly_installment_format, "0"));
    }

    private void submitApplication() {
        if (!canApplyLoan) {
            String msg = !TextUtils.isEmpty(restrictionReason) ? restrictionReason : getString(R.string.err_loan_application_not_allowed);
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            return;
        }

        String pStr = binding.etLoanPrincipal.getText() != null ? binding.etLoanPrincipal.getText().toString().trim() : "";
        String tStr = binding.etLoanTerm.getText() != null ? binding.etLoanTerm.getText().toString().trim() : "";
        String purpose = binding.etLoanPurpose.getText() != null ? binding.etLoanPurpose.getText().toString().trim() : "";

        if (TextUtils.isEmpty(pStr)) {
            binding.tilLoanPrincipal.setError(getString(R.string.err_enter_principal));
            return;
        }

        if (TextUtils.isEmpty(tStr)) {
            binding.tilLoanTerm.setError(getString(R.string.err_enter_term));
            return;
        }

        if (TextUtils.isEmpty(purpose)) {
            binding.tilLoanPurpose.setError(getString(R.string.err_state_loan_purpose));
            return;
        }

        double principal;
        int term;
        try {
            principal = Double.parseDouble(pStr);
            term = Integer.parseInt(tStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, getString(R.string.err_invalid_number_inputs), Toast.LENGTH_SHORT).show();
            return;
        }

        if (confirmedSavings <= 0) {
            binding.tilLoanPrincipal.setError(getString(R.string.err_no_loan_permitted));
            Toast.makeText(this, getString(R.string.err_no_loan_without_contribution), Toast.LENGTH_LONG).show();
            return;
        }

        if (principal < 1000) {
            binding.tilLoanPrincipal.setError(getString(R.string.val_principal_min));
            return;
        }

        if (purpose.length() < 5) {
            binding.tilLoanPurpose.setError(getString(R.string.val_purpose_min));
            return;
        }

        if (principal > confirmedSavings) {
            binding.tilLoanPrincipal.setError(getString(R.string.err_exceeds_contribution_limit, currencyFormat.format(confirmedSavings)));
            Toast.makeText(this, getString(R.string.err_loan_exceeds_total_contribution, currencyFormat.format(confirmedSavings)), Toast.LENGTH_LONG).show();
            return;
        }

        if (term < 1 || term > 12) {
            binding.tilLoanTerm.setError(getString(R.string.err_term_range));
            return;
        }

        binding.tilLoanPrincipal.setError(null);
        binding.tilLoanTerm.setError(null);
        binding.tilLoanPurpose.setError(null);

        long userId = sessionManager.getUserId();
        long coopId = sessionManager.getCooperativeId() != null ? sessionManager.getCooperativeId() : 1L;

        double interestRate = 0.09;
        double totalInterest = principal * interestRate * (term / 12.0);
        double totalPayable = principal + totalInterest;
        double monthly = totalPayable / term;

        String breakdownPrompt = "• " + getString(R.string.title_cooperative) + ": " + sessionManager.getCooperativeName() + "\n"
                + "• " + getString(R.string.lbl_member_no_prefix, sessionManager.getMemberNumber()) + " (" + sessionManager.getUserName() + ")\n"
                + "• " + getString(R.string.hint_requested_principal_amount_rwf) + ": " + currencyFormat.format(principal) + " RWF\n"
                + "• " + getString(R.string.hint_repayment_period_months_1) + ": " + term + " Months\n"
                + "• " + getString(R.string.lbl_total_interest_format, currencyFormat.format(Math.round(totalInterest))) + " (9% p.a.)\n"
                + "• " + getString(R.string.lbl_monthly_installment_format, currencyFormat.format(Math.round(monthly))) + "\n"
                + "• Total Repayable: " + currencyFormat.format(Math.round(totalPayable)) + " RWF\n"
                + "• " + getString(R.string.hint_loan_purpose) + ": " + purpose + "\n\n"
                + getString(R.string.lbl_loan_statutory_notice);

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle(R.string.title_confirm_loan_app)
                .setIcon(R.drawable.ic_security_check)
                .setMessage(breakdownPrompt)
                .setPositiveButton(R.string.btn_confirm_and_submit, (dialog, which) -> {
                    executeLoanSubmission(userId, coopId, principal, term, purpose);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void executeLoanSubmission(long userId, long coopId, double principal, int term, String purpose) {
        binding.btnSubmitLoanApplication.setEnabled(false);
        binding.pbLoading.setVisibility(View.VISIBLE);

        Map<String, Object> body = new HashMap<>();
        body.put("user_id", userId);
        body.put("cooperative_id", coopId);
        body.put("member_name", sessionManager.getUserName());
        body.put("member_number", sessionManager.getMemberNumber());
        body.put("principal_amount", principal);
        body.put("term_months", term);
        body.put("purpose", purpose);

        repository.submitLoanApplication(body, new IkiminaRepository.RepositoryCallback<String>() {
            @Override
            public void onSuccess(String message) {
                runOnUiThread(() -> {
                    binding.btnSubmitLoanApplication.setEnabled(true);
                    binding.pbLoading.setVisibility(View.GONE);
                    Toast.makeText(ApplyLoanActivity.this, R.string.msg_loan_application_submitted, Toast.LENGTH_LONG).show();
                    setResult(RESULT_OK);
                    finish();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.btnSubmitLoanApplication.setEnabled(true);
                    binding.pbLoading.setVisibility(View.GONE);
                    Toast.makeText(ApplyLoanActivity.this, getString(R.string.err_generic) + ": " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }
}
