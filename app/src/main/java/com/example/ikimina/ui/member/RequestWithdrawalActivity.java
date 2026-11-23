package com.example.ikimina.ui.member;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ikimina.R;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.ActivityRequestWithdrawalBinding;
import com.example.ikimina.ui.common.BaseActivity;

import java.util.HashMap;
import java.util.Map;

public class RequestWithdrawalActivity extends BaseActivity {

    private ActivityRequestWithdrawalBinding binding;
    private IkiminaRepository repository;
    private SecureSessionManager sessionManager;
    private final java.text.NumberFormat currencyFormat = java.text.NumberFormat.getNumberInstance(java.util.Locale.US);
    private double availableSavings = 250000.0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRequestWithdrawalBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = IkiminaRepository.getInstance(this);
        sessionManager = SecureSessionManager.getInstance(this);

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnSubmitWithdrawal.setOnClickListener(v -> submitWithdrawal());

        loadMemberSavingsBalance();
        checkYearEndWithdrawalPeriod();
    }

    private void checkYearEndWithdrawalPeriod() {
        long coopId = sessionManager.getCooperativeId() != null ? sessionManager.getCooperativeId() : 1L;
        repository.getApiService().getActiveWithdrawalPeriod(coopId).enqueue(new retrofit2.Callback<com.example.ikimina.data.model.ApiResponse<com.google.gson.JsonObject>>() {
            @Override
            public void onResponse(retrofit2.Call<com.example.ikimina.data.model.ApiResponse<com.google.gson.JsonObject>> call, retrofit2.Response<com.example.ikimina.data.model.ApiResponse<com.google.gson.JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    boolean hasActive = response.body().getData() != null && response.body().getData().has("status") && "OPEN".equalsIgnoreCase(response.body().getData().get("status").getAsString());
                    if (!hasActive) {
                        runOnUiThread(() -> {
                            binding.btnSubmitWithdrawal.setEnabled(false);
                            binding.btnSubmitWithdrawal.setIconResource(com.example.ikimina.R.drawable.ic_lock);
                            binding.btnSubmitWithdrawal.setIconGravity(com.google.android.material.button.MaterialButton.ICON_GRAVITY_TEXT_START);
                            binding.btnSubmitWithdrawal.setText(R.string.btn_withdrawal_locked_submit);
                            new com.google.android.material.dialog.MaterialAlertDialogBuilder(RequestWithdrawalActivity.this)
                                    .setTitle(R.string.title_year_end_withdrawal_rule)
                                    .setMessage(R.string.desc_year_end_withdrawal_rule)
                                    .setIcon(com.example.ikimina.R.drawable.ic_lock)
                                    .setPositiveButton(R.string.btn_i_understand, null)
                                    .show();
                        });
                    } else {
                        runOnUiThread(() -> {
                            binding.btnSubmitWithdrawal.setEnabled(true);
                            binding.btnSubmitWithdrawal.setIcon(null);
                            binding.btnSubmitWithdrawal.setText(R.string.lbl_submit_request);
                        });
                    }
                }
            }

            @Override
            public void onFailure(retrofit2.Call<com.example.ikimina.data.model.ApiResponse<com.google.gson.JsonObject>> call, Throwable t) {}
        });
    }

    private void loadMemberSavingsBalance() {
        long userId = sessionManager.getUserId();
        repository.loadMemberDashboard(userId, new IkiminaRepository.RepositoryCallback<com.google.gson.JsonObject>() {
            @Override
            public void onSuccess(com.google.gson.JsonObject data) {
                if (data != null && data.has("savings")) {
                    com.google.gson.JsonObject sav = data.getAsJsonObject("savings");
                    if (sav.has("confirmed_balance")) {
                        availableSavings = sav.get("confirmed_balance").getAsDouble();
                    }
                }
                runOnUiThread(() -> binding.tvAvailableSavingsBalance.setText(currencyFormat.format(availableSavings) + " RWF"));
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> binding.tvAvailableSavingsBalance.setText(currencyFormat.format(availableSavings) + " RWF"));
            }
        });
    }

    private void submitWithdrawal() {
        String amountStr = binding.etWithdrawalAmount.getText() != null ? binding.etWithdrawalAmount.getText().toString().trim() : "";
        String reason = binding.etWithdrawalReason.getText() != null ? binding.etWithdrawalReason.getText().toString().trim() : "";
        String destAccount = binding.etDestinationAccount.getText() != null ? binding.etDestinationAccount.getText().toString().trim() : "";

        if (TextUtils.isEmpty(amountStr)) {
            binding.tilWithdrawalAmount.setError(getString(R.string.err_enter_amount));
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            binding.tilWithdrawalAmount.setError(getString(R.string.err_invalid_number));
            return;
        }

        if (amount <= 0) {
            binding.tilWithdrawalAmount.setError(getString(R.string.err_amount_greater_zero));
            return;
        }

        if (amount > availableSavings && availableSavings > 0) {
            binding.tilWithdrawalAmount.setError(getString(R.string.err_exceeds_available_balance, currencyFormat.format(availableSavings)));
            Toast.makeText(this, getString(R.string.err_withdrawal_ceiling_exceeded, currencyFormat.format(availableSavings)), Toast.LENGTH_LONG).show();
            return;
        }

        if (TextUtils.isEmpty(reason)) {
            binding.tilWithdrawalReason.setError(getString(R.string.err_reason_is_required));
            return;
        }

        if (TextUtils.isEmpty(destAccount)) {
            binding.tilDestinationAccount.setError(getString(R.string.err_destination_account_required));
            return;
        }

        // Validate Rwandan Telco phone format if mobile money number provided
        if (destAccount.matches("^[0-9\\+\\s]+$")) {
            if (!com.example.ikimina.util.RwandanValidationHelper.isValidRwandanPhone(destAccount)) {
                binding.tilDestinationAccount.setError(getString(com.example.ikimina.R.string.validation_phone_error));
                return;
            }
        }

        // Professional security confirmation dialog
        String breakdownPrompt = "• " + getString(R.string.title_cooperative) + ": " + sessionManager.getCooperativeName() + "\n"
                + "• " + getString(R.string.lbl_member_no_prefix, sessionManager.getMemberNumber()) + " (" + sessionManager.getUserName() + ")\n"
                + "• " + getString(R.string.hint_amount_to_withdraw_rwf) + ": " + currencyFormat.format(amount) + " RWF\n"
                + "• " + getString(R.string.lbl_confirmed_member_savings_format, currencyFormat.format(availableSavings)) + "\n"
                + "• " + getString(R.string.hint_destination_momo_phone_250) + ": " + destAccount + "\n"
                + "• " + getString(R.string.lbl_reason_prefix, reason) + "\n\n"
                + getString(R.string.lbl_withdrawal_statutory_notice);

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle(R.string.title_confirm_withdrawal)
                .setIcon(R.drawable.ic_security_check)
                .setMessage(breakdownPrompt)
                .setPositiveButton(R.string.btn_confirm_and_submit, (dialog, which) -> {
                    executeWithdrawalSubmission(amount, reason, destAccount);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void executeWithdrawalSubmission(double amount, String reason, String destAccount) {
        long userId = sessionManager.getUserId();
        long coopId = sessionManager.getCooperativeId() != null ? sessionManager.getCooperativeId() : 1L;

        binding.btnSubmitWithdrawal.setEnabled(false);
        binding.pbLoading.setVisibility(View.VISIBLE);

        Map<String, Object> body = new HashMap<>();
        body.put("user_id", userId);
        body.put("cooperative_id", coopId);
        body.put("member_name", sessionManager.getUserName());
        body.put("member_number", sessionManager.getMemberNumber());
        body.put("amount", amount);
        body.put("reason", reason);
        body.put("is_emergency", binding.cbEmergency.isChecked() ? 1 : 0);
        body.put("destination_account", destAccount);

        repository.submitWithdrawal(body, new IkiminaRepository.RepositoryCallback<String>() {
            @Override
            public void onSuccess(String message) {
                runOnUiThread(() -> {
                    binding.btnSubmitWithdrawal.setEnabled(true);
                    binding.pbLoading.setVisibility(View.GONE);
                    Toast.makeText(RequestWithdrawalActivity.this, R.string.msg_withdrawal_submitted_review, Toast.LENGTH_LONG).show();
                    setResult(RESULT_OK);
                    finish();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.btnSubmitWithdrawal.setEnabled(true);
                    binding.pbLoading.setVisibility(View.GONE);
                    Toast.makeText(RequestWithdrawalActivity.this, getString(R.string.err_generic) + ": " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }
}
