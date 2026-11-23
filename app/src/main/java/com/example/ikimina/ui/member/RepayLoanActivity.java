package com.example.ikimina.ui.member;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.example.ikimina.R;
import com.example.ikimina.data.local.IkiminaDatabase;
import com.example.ikimina.data.local.entity.LocalLoan;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.ActivityRepayLoanBinding;
import com.example.ikimina.ui.common.BaseActivity;
import com.example.ikimina.ui.common.DialogMomoPrompt;
import com.example.ikimina.ui.common.DialogPaymentWaitingVerification;
import com.example.ikimina.ui.common.DialogTransactionReceipt;
import com.example.ikimina.util.Constants;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.text.NumberFormat;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class RepayLoanActivity extends BaseActivity {

    private ActivityRepayLoanBinding binding;
    private IkiminaRepository repository;
    private SecureSessionManager sessionManager;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    private long loanId = 0L;
    private String loanReference = "";
    private double outstandingBalance = 0.0;
    private double monthlyInstallment = 0.0;
    private double principalAmount = 0.0;
    private double amountRepaid = 0.0;
    private DialogPaymentWaitingVerification waitingVerificationDialog = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRepayLoanBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = IkiminaRepository.getInstance(this);
        sessionManager = SecureSessionManager.getInstance(this);

        binding.btnBack.setOnClickListener(v -> finish());

        // Setup payment channels spinner
        String[] channels = new String[]{"MTN Mobile Money (*182#)", "Airtel Money (*500#)", "Bank of Kigali"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.item_spinner_selected, channels);
        adapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
        binding.spRepayPaymentMethod.setAdapter(adapter);

        // Read intent extras if passed from Dashboard or Loans fragment
        loanId = getIntent().getLongExtra("loan_id", 0L);
        loanReference = getIntent().getStringExtra("loan_reference");
        outstandingBalance = getIntent().getDoubleExtra("outstanding_balance", 0.0);
        monthlyInstallment = getIntent().getDoubleExtra("monthly_installment", 0.0);
        principalAmount = getIntent().getDoubleExtra("principal_amount", 0.0);
        amountRepaid = getIntent().getDoubleExtra("amount_repaid", 0.0);

        if (loanId > 0 && outstandingBalance > 0) {
            updateLoanUI();
        }

        // Quick amount buttons
        binding.btnQuickPayFull.setOnClickListener(v -> {
            if (outstandingBalance > 0) {
                binding.etRepaymentAmount.setText(String.format(Locale.US, "%.0f", outstandingBalance));
                binding.tilRepaymentAmount.setError(null);
            }
        });

        binding.btnQuickPayInstallment.setOnClickListener(v -> {
            if (outstandingBalance > 0) {
                double target = monthlyInstallment > 0 ? Math.min(monthlyInstallment, outstandingBalance) : outstandingBalance;
                binding.etRepaymentAmount.setText(String.format(Locale.US, "%.0f", target));
                binding.tilRepaymentAmount.setError(null);
            }
        });

        // Real-time text watcher to validate repayment against remaining balance
        binding.etRepaymentAmount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String str = s != null ? s.toString().trim() : "";
                if (!str.isEmpty() && outstandingBalance > 0) {
                    try {
                        double entered = Double.parseDouble(str);
                        if (entered > outstandingBalance) {
                            binding.tilRepaymentAmount.setError(getString(R.string.err_amount_exceeds_balance, currencyFormat.format(outstandingBalance)));
                        } else {
                            binding.tilRepaymentAmount.setError(null);
                        }
                    } catch (NumberFormatException ignored) {}
                } else {
                    binding.tilRepaymentAmount.setError(null);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.btnSubmitRepayment.setOnClickListener(v -> submitRepayment());
        binding.btnPayOfflineUssd.setOnClickListener(v -> triggerOfflineUssdPayment());

        // Always query latest real-time loan details from MySQL backend
        loadActiveLoanDetails();
    }

    private void loadActiveLoanDetails() {
        long userId = sessionManager.getUserId();
        if (userId <= 0) return;

        binding.pbLoading.setVisibility(View.VISIBLE);

        repository.loadMemberLoans(userId, new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    binding.pbLoading.setVisibility(View.GONE);

                    boolean foundActive = false;
                    if (data != null && data.has("active_loans") && data.get("active_loans").isJsonArray()) {
                        JsonArray arr = data.getAsJsonArray("active_loans");
                        for (JsonElement el : arr) {
                            JsonObject loan = el.getAsJsonObject();
                            String st = loan.has("status") ? loan.get("status").getAsString() : "";
                            double out = loan.has("outstanding_balance") ? loan.get("outstanding_balance").getAsDouble() : 0.0;

                            if (("ACTIVE".equalsIgnoreCase(st) || "APPROVED".equalsIgnoreCase(st) || "DISBURSED".equalsIgnoreCase(st)) && out > 0) {
                                loanId = loan.has("id") ? loan.get("id").getAsLong() : 1L;
                                loanReference = loan.has("loan_reference") ? loan.get("loan_reference").getAsString() : "LOAN-ACTIVE";
                                outstandingBalance = out;
                                monthlyInstallment = loan.has("monthly_installment") ? loan.get("monthly_installment").getAsDouble() : 0.0;
                                principalAmount = loan.has("principal_amount") ? loan.get("principal_amount").getAsDouble() : 0.0;
                                amountRepaid = loan.has("amount_repaid") ? loan.get("amount_repaid").getAsDouble() : 0.0;
                                foundActive = true;
                                break;
                            }
                        }
                    }

                    if (foundActive) {
                        updateLoanUI();
                    } else {
                        checkLocalDbForActiveLoan(userId);
                    }

                    if (data != null && data.has("pending_repayment") && !data.get("pending_repayment").isJsonNull()) {
                        JsonObject pend = data.getAsJsonObject("pending_repayment");
                        handleExistingPendingRepayment(pend);
                    }
                });
            }

            @Override
            public void onError(String error) {
                checkLocalDbForActiveLoan(userId);
            }
        });
    }

    private void checkLocalDbForActiveLoan(long userId) {
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            try {
                LocalLoan localL = repository.getDatabase().financialDao().getActiveLoanByUserId(userId);
                runOnUiThread(() -> {
                    binding.pbLoading.setVisibility(View.GONE);
                    if (localL != null && localL.getOutstandingBalance() > 0) {
                        loanId = localL.getId();
                        loanReference = localL.getLoanReference();
                        outstandingBalance = localL.getOutstandingBalance();
                        monthlyInstallment = localL.getMonthlyInstallment();
                        principalAmount = localL.getPrincipalAmount();
                        amountRepaid = localL.getAmountRepaid();
                        updateLoanUI();
                    } else if (loanId > 0 && outstandingBalance > 0) {
                        updateLoanUI();
                    } else {
                        showNoActiveLoanUI();
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    binding.pbLoading.setVisibility(View.GONE);
                    if (loanId > 0 && outstandingBalance > 0) {
                        updateLoanUI();
                    } else {
                        showNoActiveLoanUI();
                    }
                });
            }
        });
    }

    private void updateLoanUI() {
        binding.cardActiveLoanSummary.setVisibility(View.VISIBLE);
        binding.cardNoActiveLoan.setVisibility(View.GONE);
        binding.cardPaymentForm.setVisibility(View.VISIBLE);

        binding.tvActiveLoanTitle.setText(getString(R.string.lbl_active_loan_ref_format, loanReference != null ? loanReference : "ACTIVE"));
        binding.tvLoanOutstandingNotice.setText(getString(R.string.lbl_loan_balance_format, currencyFormat.format(outstandingBalance)));

        String meta = getString(R.string.lbl_loan_summary_meta_format, currencyFormat.format(principalAmount), currencyFormat.format(amountRepaid));
        binding.tvLoanScheduleInfo.setText(meta);

        // Pre-fill default repayment amount: monthly installment capped at outstanding balance
        double defaultAmount = monthlyInstallment > 0 ? Math.min(monthlyInstallment, outstandingBalance) : outstandingBalance;
        binding.etRepaymentAmount.setText(String.format(Locale.US, "%.0f", defaultAmount));
        binding.tilRepaymentAmount.setError(null);

        // Update button labels with amounts
        binding.btnQuickPayFull.setText(getString(R.string.lbl_pay_full_balance) + " (" + currencyFormat.format(outstandingBalance) + ")");
        if (monthlyInstallment > 0) {
            double instAmt = Math.min(monthlyInstallment, outstandingBalance);
            binding.btnQuickPayInstallment.setText(getString(R.string.lbl_pay_installment) + " (" + currencyFormat.format(instAmt) + ")");
            binding.btnQuickPayInstallment.setVisibility(View.VISIBLE);
        } else {
            binding.btnQuickPayInstallment.setVisibility(View.GONE);
        }

        binding.btnSubmitRepayment.setEnabled(true);
        binding.btnPayOfflineUssd.setEnabled(true);
    }

    private void handleExistingPendingRepayment(JsonObject pend) {
        if (pend == null) return;
        String ref = pend.has("repayment_reference") && !pend.get("repayment_reference").isJsonNull()
                ? pend.get("repayment_reference").getAsString()
                : (pend.has("transaction_reference") && !pend.get("transaction_reference").isJsonNull()
                ? pend.get("transaction_reference").getAsString() : "REP-PENDING");
        long rId = pend.has("id") && !pend.get("id").isJsonNull()
                ? pend.get("id").getAsLong() : (pend.has("repayment_id") && !pend.get("repayment_id").isJsonNull()
                ? pend.get("repayment_id").getAsLong() : 0L);
        double amt = pend.has("amount") && !pend.get("amount").isJsonNull()
                ? pend.get("amount").getAsDouble() : 0.0;
        String method = pend.has("payment_method") && !pend.get("payment_method").isJsonNull()
                ? pend.get("payment_method").getAsString() : "MTN Mobile Money";

        binding.btnSubmitRepayment.setEnabled(false);
        binding.btnPayOfflineUssd.setEnabled(false);
        binding.btnSubmitRepayment.setText("Kwishyura Kuri Gusuzumwa (" + currencyFormat.format(amt) + " RWF)");

        if (waitingVerificationDialog != null && waitingVerificationDialog.isShowing()) {
            return;
        }

        waitingVerificationDialog = new DialogPaymentWaitingVerification(
                RepayLoanActivity.this,
                ref,
                "LOAN_REPAYMENT",
                rId,
                amt,
                method,
                sessionManager.getCooperativeName(),
                sessionManager.getUserName(),
                sessionManager.getMemberNumber(),
                new DialogPaymentWaitingVerification.OnVerificationListener() {
                    @Override
                    public void onConfirmed() {
                        Toast.makeText(RepayLoanActivity.this, "Loan repayment confirmed successfully!", Toast.LENGTH_LONG).show();
                        setResult(RESULT_OK);
                        finish();
                    }

                    @Override
                    public void onRejected(String reason) {
                        Toast.makeText(RepayLoanActivity.this, "Loan repayment rejected: " + reason, Toast.LENGTH_LONG).show();
                        binding.btnSubmitRepayment.setEnabled(true);
                        binding.btnPayOfflineUssd.setEnabled(true);
                        binding.btnSubmitRepayment.setText(R.string.btn_confirm_and_submit);
                        loadActiveLoanDetails();
                    }

                    @Override
                    public void onDismissed() {
                        setResult(RESULT_OK);
                        finish();
                    }
                }
        );
        waitingVerificationDialog.show();
    }

    private void showNoActiveLoanUI() {
        binding.cardActiveLoanSummary.setVisibility(View.GONE);
        binding.cardNoActiveLoan.setVisibility(View.VISIBLE);
        binding.cardPaymentForm.setVisibility(View.GONE);

        binding.btnSubmitRepayment.setEnabled(false);
        binding.btnPayOfflineUssd.setEnabled(false);
    }

    private void triggerOfflineUssdPayment() {
        if (outstandingBalance <= 0) {
            Toast.makeText(this, R.string.lbl_no_active_loan_msg, Toast.LENGTH_SHORT).show();
            return;
        }

        String amountStr = binding.etRepaymentAmount.getText() != null ? binding.etRepaymentAmount.getText().toString().trim() : "";
        double amount = outstandingBalance;
        try {
            if (!amountStr.isEmpty()) amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException ignored) {}

        if (amount > outstandingBalance) {
            amount = outstandingBalance;
        }

        String channel = binding.spRepayPaymentMethod.getSelectedItem() != null ?
                binding.spRepayPaymentMethod.getSelectedItem().toString() : "MTN Mobile Money";

        boolean isAirtel = channel.toLowerCase().contains("airtel");
        String merchantCode = Constants.PAYMENT_CODE;
        String ussdCode = isAirtel ?
                Constants.USSD_AIRTEL_MERCHANT_PREFIX + merchantCode + "*" + String.format(Locale.US, "%.0f", amount) + "#" :
                Constants.USSD_MOMO_MERCHANT_PREFIX + merchantCode + "*" + String.format(Locale.US, "%.0f", amount) + "#";

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.btn_pay_via_ussd)
                .setIcon(R.drawable.ic_phone)
                .setMessage("• " + getString(R.string.lbl_payment_code) + ": " + Constants.PAYMENT_CODE + "\n"
                        + getString(R.string.ussd_dial_prompt, ussdCode) + "\n\n"
                        + "Iyi kode yo kwishyura inguzanyo igiye gufunguka muri porogaramu ya terefoni yawe. Kanda buto yo guhamagara (Call) maze ushyiremo PIN yawe ya MoMo kugira ngo wishyure.")
                .setPositiveButton("Fungura Muri Terefoni (Dial)", (dialog, which) -> {
                    try {
                        android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_DIAL);
                        intent.setData(android.net.Uri.parse("tel:" + android.net.Uri.encode(ussdCode)));
                        startActivity(intent);
                    } catch (Exception e) {
                        Toast.makeText(this, "Could not launch dialer: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void submitRepayment() {
        if (outstandingBalance <= 0 || loanId <= 0) {
            Toast.makeText(this, R.string.lbl_no_active_loan_msg, Toast.LENGTH_LONG).show();
            return;
        }

        String amountStr = binding.etRepaymentAmount.getText() != null ? binding.etRepaymentAmount.getText().toString().trim() : "";
        if (TextUtils.isEmpty(amountStr)) {
            binding.tilRepaymentAmount.setError(getString(R.string.err_invalid_amount));
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            binding.tilRepaymentAmount.setError(getString(R.string.err_invalid_amount));
            return;
        }

        if (amount <= 0) {
            binding.tilRepaymentAmount.setError(getString(R.string.err_invalid_amount));
            return;
        }

        if (amount > outstandingBalance) {
            binding.tilRepaymentAmount.setError(getString(R.string.err_amount_exceeds_balance, currencyFormat.format(outstandingBalance)));
            return;
        }

        binding.tilRepaymentAmount.setError(null);

        long userId = sessionManager.getUserId();
        long coopId = sessionManager.getCooperativeId() != null ? sessionManager.getCooperativeId() : 1L;
        String channel = binding.spRepayPaymentMethod.getSelectedItem() != null ? binding.spRepayPaymentMethod.getSelectedItem().toString() : "MTN Mobile Money";

        double remaining = Math.max(0.0, outstandingBalance - amount);
        String prompt = "• " + getString(R.string.title_cooperative) + ": " + sessionManager.getCooperativeName() + "\n"
                + "• " + getString(R.string.lbl_payment_code) + ": " + Constants.PAYMENT_CODE + "\n"
                + "• " + getString(R.string.lbl_member_no_prefix, sessionManager.getMemberNumber()) + " (" + sessionManager.getUserName() + ")\n"
                + "• " + getString(R.string.active_loan_title_ref_fmt, loanReference) + "\n"
                + "• " + getString(R.string.hint_repayment_amount_rwf) + ": " + currencyFormat.format(amount) + " RWF\n"
                + "• " + getString(R.string.lbl_remaining_debt_preview, currencyFormat.format(remaining)) + "\n"
                + "• " + getString(R.string.receipt_channel_label) + ": " + channel + "\n\n"
                + getString(R.string.lbl_payment_security_notice);

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle(R.string.title_confirm_loan_repayment)
                .setIcon(R.drawable.ic_security_check)
                .setMessage(prompt)
                .setPositiveButton(R.string.btn_confirm_and_submit, (dialog, which) -> {
                    executeRepaymentSubmission(userId, coopId, amount, channel);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void executeRepaymentSubmission(long userId, long coopId, double amount, String finalChannel) {
        binding.btnSubmitRepayment.setEnabled(false);
        binding.btnPayOfflineUssd.setEnabled(false);
        binding.pbLoading.setVisibility(View.VISIBLE);

        Map<String, Object> body = new HashMap<>();
        body.put("user_id", userId);
        body.put("cooperative_id", coopId);
        body.put("loan_id", loanId);
        body.put("member_name", sessionManager.getUserName());
        body.put("member_number", sessionManager.getMemberNumber());
        body.put("amount", amount);
        body.put("payment_method", finalChannel);

        repository.submitLoanRepaymentDetailed(body, new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    binding.btnSubmitRepayment.setEnabled(true);
                    binding.btnPayOfflineUssd.setEnabled(true);
                    binding.pbLoading.setVisibility(View.GONE);

                    String txnRef = data != null && data.has("transaction_reference") && !data.get("transaction_reference").isJsonNull() ?
                            data.get("transaction_reference").getAsString() : (data != null && data.has("repayment_reference") && !data.get("repayment_reference").isJsonNull() ? data.get("repayment_reference").getAsString() : ("REP-" + loanId + "-" + (System.currentTimeMillis() % 10000)));
                    Long repayId = data != null && data.has("repayment_id") && !data.get("repayment_id").isJsonNull() ?
                            data.get("repayment_id").getAsLong() : (data != null && data.has("id") && !data.get("id").isJsonNull() ? data.get("id").getAsLong() : null);

                    waitingVerificationDialog = new DialogPaymentWaitingVerification(
                            RepayLoanActivity.this,
                            txnRef,
                            "LOAN_REPAYMENT",
                            repayId,
                            amount,
                            finalChannel,
                            sessionManager.getCooperativeName(),
                            sessionManager.getUserName(),
                            sessionManager.getMemberNumber(),
                            new DialogPaymentWaitingVerification.OnVerificationListener() {
                                @Override
                                public void onConfirmed() {
                                    setResult(RESULT_OK);
                                    finish();
                                }

                                @Override
                                public void onRejected(String reason) {
                                    Toast.makeText(RepayLoanActivity.this, "Loan repayment rejected: " + reason, Toast.LENGTH_LONG).show();
                                }

                                @Override
                                public void onDismissed() {
                                    setResult(RESULT_OK);
                                    finish();
                                }
                            }
                    );
                    waitingVerificationDialog.show();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.btnSubmitRepayment.setEnabled(true);
                    binding.btnPayOfflineUssd.setEnabled(true);
                    binding.pbLoading.setVisibility(View.GONE);
                    Toast.makeText(RepayLoanActivity.this, "Error: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (waitingVerificationDialog != null) {
            waitingVerificationDialog.dismiss();
            waitingVerificationDialog = null;
        }
    }
}
