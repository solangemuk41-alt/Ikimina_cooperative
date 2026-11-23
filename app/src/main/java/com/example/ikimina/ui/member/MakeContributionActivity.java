package com.example.ikimina.ui.member;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import com.example.ikimina.R;
import com.example.ikimina.data.model.ApiResponse;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.ActivityMakeContributionBinding;
import com.example.ikimina.ui.common.BaseActivity;
import com.example.ikimina.ui.common.DialogPaymentWaitingVerification;
import com.example.ikimina.util.Constants;
import com.google.gson.JsonObject;

import java.util.HashMap;
import java.text.DecimalFormat;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MakeContributionActivity extends BaseActivity {

    private ActivityMakeContributionBinding binding;
    private IkiminaRepository repository;
    private SecureSessionManager sessionManager;

    private int currentShares = 1;
    private static final double SHARE_PRICE = 10000.0;
    private boolean isPeriodActive = false;
    private long activePeriodId = 0;
    private String activePeriodName = "";
    private CountDownTimer contributionCountdownTimer = null;
    private double unpaidPenaltyAmount = 0.0;
    private int unpaidPenaltyCount = 0;
    private final DecimalFormat currencyFormat = new DecimalFormat("#,##0");
    private DialogPaymentWaitingVerification waitingVerificationDialog = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMakeContributionBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = IkiminaRepository.getInstance(this);
        sessionManager = SecureSessionManager.getInstance(this);

        binding.btnBack.setOnClickListener(v -> finish());

        String[] channels = new String[]{"MTN Mobile Money (*182#)", "Airtel Money (*500#)", "Bank of Kigali (BK Quick)"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.item_spinner_selected, channels);
        adapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
        binding.spPaymentMethod.setAdapter(adapter);

        setupShareSelector();
        checkActiveContributionPeriod();

        binding.btnSubmitContribution.setOnClickListener(v -> submitContribution());
        binding.btnPayOfflineUssd.setOnClickListener(v -> triggerOfflineUssdPayment());

        if (sessionManager.getPhoneNumber() != null && !sessionManager.getPhoneNumber().isEmpty()) {
            binding.etPaymentPhone.setText(sessionManager.getPhoneNumber());
        }
    }

    private void setupShareSelector() {
        updateShareCalculations();

        binding.btnMinusShare.setOnClickListener(v -> {
            if (currentShares > 1) {
                currentShares--;
                updateShareCalculations();
            }
        });

        binding.btnPlusShare.setOnClickListener(v -> {
            if (currentShares < 100) {
                currentShares++;
                updateShareCalculations();
            }
        });

        binding.btnSharePreset1.setOnClickListener(v -> setShares(1));
        binding.btnSharePreset2.setOnClickListener(v -> setShares(2));
        binding.btnSharePreset3.setOnClickListener(v -> setShares(3));
        binding.btnSharePreset5.setOnClickListener(v -> setShares(5));
        binding.btnSharePreset10.setOnClickListener(v -> setShares(10));
    }

    private void setShares(int shares) {
        currentShares = shares;
        updateShareCalculations();
    }

    private void updatePenaltyAlertUI() {
        if (binding.cardPenaltyAlert != null) {
            if (unpaidPenaltyAmount > 0) {
                binding.cardPenaltyAlert.setVisibility(View.VISIBLE);
                binding.tvPenaltyAlertTitle.setText(getString(R.string.lbl_penalty_alert_title_fmt, currencyFormat.format(unpaidPenaltyAmount)));
                binding.tvPenaltyAlertSubtitle.setText(getString(R.string.lbl_penalty_alert_desc_fmt, unpaidPenaltyCount));
            } else {
                binding.cardPenaltyAlert.setVisibility(View.GONE);
            }
        }
    }

    private void updateShareCalculations() {
        binding.tvSharesCount.setText(String.valueOf(currentShares));
        double shareCost = currentShares * SHARE_PRICE;
        double totalDeposit = shareCost + unpaidPenaltyAmount;

        if (unpaidPenaltyAmount > 0) {
            String formula = String.format(Locale.US, "%d Umugabane (%,.0f RWF) + Ibihano (%,.0f RWF) = %,.0f RWF",
                    currentShares, shareCost, unpaidPenaltyAmount, totalDeposit);
            binding.tvCalculatedTotalFormula.setText(formula);
            binding.btnSubmitContribution.setText(getString(R.string.lbl_confirm_amp_deposit_momo) + " (" + currencyFormat.format(totalDeposit) + " RWF)");
        } else {
            String formula = String.format(Locale.US, "%d Umugabane × 10,000 = %,.0f RWF", currentShares, totalDeposit);
            binding.tvCalculatedTotalFormula.setText(formula);
            binding.btnSubmitContribution.setText(getString(R.string.lbl_confirm_amp_deposit_momo) + " (" + currencyFormat.format(totalDeposit) + " RWF)");
        }
        binding.etContributionAmount.setText(String.format(Locale.US, "%.0f", totalDeposit));
    }

    private void checkActiveContributionPeriod() {
        long coopId = sessionManager.getCooperativeId() != null ? sessionManager.getCooperativeId() : 1L;
        long userId = sessionManager.getUserId();

        repository.getApiService().getActiveContributionPeriod(coopId, userId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<JsonObject> apiResp = response.body();
                    JsonObject root = apiResp.getData();

                    Boolean hasActiveBool = apiResp.getHasActivePeriod();
                    boolean hasActive = (hasActiveBool != null && hasActiveBool) || (root != null && root.has("status") && "OPEN".equalsIgnoreCase(root.get("status").getAsString()));
                    isPeriodActive = hasActive;

                    if (hasActive && root != null) {
                        // Check if member already has an unapproved pending contribution
                        if (root.has("has_pending_contribution") && root.get("has_pending_contribution").getAsBoolean()) {
                            JsonObject pendObj = root.has("pending_contribution") && root.get("pending_contribution").isJsonObject()
                                    ? root.getAsJsonObject("pending_contribution") : null;
                            if (pendObj != null) {
                                handleExistingPendingContribution(pendObj);
                                return;
                            }
                        }

                        binding.cardActivePeriod.setVisibility(View.VISIBLE);
                        binding.cardPeriodClosed.setVisibility(View.GONE);

                        activePeriodId = root.has("id") ? root.get("id").getAsLong() : 1;
                        activePeriodName = root.has("name") ? root.get("name").getAsString() : "Standard Contribution Period";
                        String deadline = root.has("deadline_formatted") ? root.get("deadline_formatted").getAsString() : "Active Window";

                        if (root.has("unpaid_penalties_amount") && !root.get("unpaid_penalties_amount").isJsonNull()) {
                            unpaidPenaltyAmount = root.get("unpaid_penalties_amount").getAsDouble();
                            unpaidPenaltyCount = root.has("unpaid_penalties_count") ? root.get("unpaid_penalties_count").getAsInt() : 0;
                        } else {
                            unpaidPenaltyAmount = 0.0;
                            unpaidPenaltyCount = 0;
                        }
                        updatePenaltyAlertUI();
                        updateShareCalculations();

                        binding.tvPeriodName.setText(activePeriodName);
                        binding.tvPeriodDeadline.setText("Closing: " + deadline);
                        binding.btnSubmitContribution.setEnabled(true);
                        binding.btnSubmitContribution.setIcon(null);
                        binding.btnSubmitContribution.setText(R.string.lbl_confirm_amp_deposit_momo);

                        if (contributionCountdownTimer != null) {
                            contributionCountdownTimer.cancel();
                            contributionCountdownTimer = null;
                        }

                        if (root.has("seconds_remaining") && !root.get("seconds_remaining").isJsonNull()) {
                            long secRem = root.get("seconds_remaining").getAsLong();
                            if (secRem > 0) {
                                final String finalDl = deadline;
                                contributionCountdownTimer = new CountDownTimer(secRem * 1000L, 1000L) {
                                    @Override
                                    public void onTick(long millisUntilFinished) {
                                        long sec = millisUntilFinished / 1000L;
                                        long d = sec / 86400L;
                                        long h = (sec % 86400L) / 3600L;
                                        long m = (sec % 3600L) / 60L;
                                        long s = sec % 60L;
                                        String timerStr = String.format(java.util.Locale.US, "%02dd : %02dh : %02dm : %02ds", d, h, m, s);
                                        binding.tvPeriodDeadline.setText("Closing: " + finalDl + "\n⏱ " + timerStr);
                                    }

                                    @Override
                                    public void onFinish() {
                                        isPeriodActive = false;
                                        binding.cardActivePeriod.setVisibility(View.GONE);
                                        binding.cardPeriodClosed.setVisibility(View.VISIBLE);
                                        binding.btnSubmitContribution.setEnabled(false);
                                        binding.btnSubmitContribution.setIconResource(R.drawable.ic_lock);
                                        binding.btnSubmitContribution.setIconGravity(com.google.android.material.button.MaterialButton.ICON_GRAVITY_TEXT_START);
                                        binding.btnSubmitContribution.setText(R.string.btn_contribution_locked_submit);
                                        Toast.makeText(MakeContributionActivity.this, R.string.lbl_period_closed_auto_locked, Toast.LENGTH_LONG).show();
                                    }
                                }.start();
                            }
                        }
                    } else {
                        binding.cardActivePeriod.setVisibility(View.GONE);
                        binding.cardPeriodClosed.setVisibility(View.VISIBLE);
                        binding.btnSubmitContribution.setEnabled(false);
                        binding.btnSubmitContribution.setIconResource(R.drawable.ic_lock);
                        binding.btnSubmitContribution.setIconGravity(com.google.android.material.button.MaterialButton.ICON_GRAVITY_TEXT_START);
                        binding.btnSubmitContribution.setText(R.string.btn_contribution_locked_submit);
                    }
                } else {
                    // Fallback to active state if offline cached
                    binding.cardActivePeriod.setVisibility(View.VISIBLE);
                    binding.cardPeriodClosed.setVisibility(View.GONE);
                    isPeriodActive = true;
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                // Allow offline contribution queuing with local WorkManager sync
                binding.cardActivePeriod.setVisibility(View.VISIBLE);
                binding.cardPeriodClosed.setVisibility(View.GONE);
                isPeriodActive = true;
            }
        });
    }

    private void handleExistingPendingContribution(JsonObject pendObj) {
        String txnRef = pendObj.has("transaction_reference") && !pendObj.get("transaction_reference").isJsonNull()
                ? pendObj.get("transaction_reference").getAsString()
                : (pendObj.has("contribution_reference") && !pendObj.get("contribution_reference").isJsonNull() ? pendObj.get("contribution_reference").getAsString() : "TXN-PENDING");
        long contribId = pendObj.has("contribution_id") && !pendObj.get("contribution_id").isJsonNull()
                ? pendObj.get("contribution_id").getAsLong() : (pendObj.has("id") && !pendObj.get("id").isJsonNull() ? pendObj.get("id").getAsLong() : 0L);
        double pendingAmt = pendObj.has("amount") && !pendObj.get("amount").isJsonNull()
                ? pendObj.get("amount").getAsDouble() : 10000.0;
        String pendingMethod = pendObj.has("payment_method") && !pendObj.get("payment_method").isJsonNull()
                ? pendObj.get("payment_method").getAsString() : "MTN Mobile Money";

        binding.cardActivePeriod.setVisibility(View.VISIBLE);
        binding.cardPeriodClosed.setVisibility(View.GONE);
        binding.btnSubmitContribution.setEnabled(false);
        binding.btnSubmitContribution.setIconResource(R.drawable.ic_lock);
        binding.btnSubmitContribution.setIconGravity(com.google.android.material.button.MaterialButton.ICON_GRAVITY_TEXT_START);
        binding.btnSubmitContribution.setText("Umusanzu Uri Gusuzumwa (" + currencyFormat.format(pendingAmt) + " RWF)");

        Toast.makeText(this, getString(R.string.msg_pending_contribution_lockout, currencyFormat.format(pendingAmt)), Toast.LENGTH_LONG).show();

        // Bring back pending waiting verification screen
        if (waitingVerificationDialog != null && waitingVerificationDialog.isShowing()) {
            return;
        }

        waitingVerificationDialog = new DialogPaymentWaitingVerification(
                MakeContributionActivity.this,
                txnRef,
                "CONTRIBUTION",
                contribId,
                pendingAmt,
                pendingMethod,
                sessionManager.getCooperativeName(),
                sessionManager.getUserName(),
                sessionManager.getMemberNumber(),
                new DialogPaymentWaitingVerification.OnVerificationListener() {
                    @Override
                    public void onConfirmed() {
                        Toast.makeText(MakeContributionActivity.this, "Contribution confirmed successfully!", Toast.LENGTH_LONG).show();
                        setResult(RESULT_OK);
                        finish();
                    }

                    @Override
                    public void onRejected(String reason) {
                        Toast.makeText(MakeContributionActivity.this, "Contribution was rejected: " + reason, Toast.LENGTH_LONG).show();
                        checkActiveContributionPeriod();
                    }

                    @Override
                    public void onDismissed() {
                        // Keep submission locked while pending
                    }
                }
        );
        waitingVerificationDialog.show();
    }

    private void triggerOfflineUssdPayment() {
        double amount = (currentShares * SHARE_PRICE) + unpaidPenaltyAmount;
        String selectedChannel = binding.spPaymentMethod.getSelectedItem() != null ?
                binding.spPaymentMethod.getSelectedItem().toString() : "MTN Mobile Money";

        boolean isAirtel = selectedChannel.toLowerCase().contains("airtel");
        String merchantCode = Constants.PAYMENT_CODE;
        String ussdCode = isAirtel ?
                Constants.USSD_AIRTEL_MERCHANT_PREFIX + merchantCode + "*" + String.format(Locale.US, "%.0f", amount) + "#" :
                Constants.USSD_MOMO_MERCHANT_PREFIX + merchantCode + "*" + String.format(Locale.US, "%.0f", amount) + "#";

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle(R.string.btn_pay_via_ussd)
                .setIcon(R.drawable.ic_phone)
                .setMessage("• " + getString(R.string.lbl_payment_code) + ": " + Constants.PAYMENT_CODE + "\n"
                        + getString(R.string.ussd_dial_prompt, ussdCode) + "\n\n"
                        + "Iyi kode igiye gufunguka muri porogaramu ya terefoni yawe. Kanda buto yo guhamagara (Call) maze ushyiremo PIN yawe ya MoMo kugira ngo wishyure bitagusabye interineti.")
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

    private void submitContribution() {
        if (!isPeriodActive) {
            Toast.makeText(this, R.string.lbl_contribution_period_closed, Toast.LENGTH_LONG).show();
            return;
        }

        String phone = binding.etPaymentPhone.getText() != null ? binding.etPaymentPhone.getText().toString().trim() : "";
        if (TextUtils.isEmpty(phone) || !com.example.ikimina.util.RwandanValidationHelper.isValidRwandanPhone(phone)) {
            binding.tilPhone.setError(getString(R.string.val_phone_rwandan_invalid));
            binding.etPaymentPhone.requestFocus();
            return;
        }
        binding.tilPhone.setError(null);
        String cleanPhone = com.example.ikimina.util.RwandanValidationHelper.formatRwandanPhone(phone);

        double totalAmount = (currentShares * SHARE_PRICE) + unpaidPenaltyAmount;
        long userId = sessionManager.getUserId();
        long coopId = sessionManager.getCooperativeId() != null ? sessionManager.getCooperativeId() : 1L;
        String selectedChannel = binding.spPaymentMethod.getSelectedItem() != null ? binding.spPaymentMethod.getSelectedItem().toString() : "MTN Mobile Money";

        String breakdownPrompt = "• " + getString(R.string.title_cooperative) + ": " + sessionManager.getCooperativeName() + "\n"
                + "• " + getString(R.string.lbl_payment_code) + ": " + Constants.PAYMENT_CODE + "\n"
                + "• " + getString(R.string.lbl_member_no_prefix, sessionManager.getMemberNumber()) + " (" + sessionManager.getUserName() + ")\n"
                + "• " + getString(R.string.lbl_shares_count_penalty_format, currentShares, currencyFormat.format(currentShares * SHARE_PRICE), currencyFormat.format(unpaidPenaltyAmount)) + "\n"
                + "• " + getString(R.string.lbl_total_contribution_amount) + ": " + currencyFormat.format(totalAmount) + " RWF\n"
                + "• " + getString(R.string.lbl_phone_prefix, cleanPhone) + " (" + selectedChannel + ")\n\n"
                + getString(R.string.lbl_payment_security_notice);

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle(R.string.title_confirm_payment)
                .setIcon(R.drawable.ic_security_check)
                .setMessage(breakdownPrompt)
                .setPositiveButton(R.string.btn_confirm_and_submit, (dialog, which) -> {
                    executeContributionSubmission(userId, coopId, totalAmount, currentShares, selectedChannel);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void executeContributionSubmission(long userId, long coopId, double amount, int shares, String finalChannel) {
        binding.btnSubmitContribution.setEnabled(false);
        binding.pbLoading.setVisibility(View.VISIBLE);

        Map<String, Object> body = new HashMap<>();
        body.put("user_id", userId);
        body.put("cooperative_id", coopId);
        body.put("amount", amount);
        body.put("shares_count", shares);
        body.put("penalty_amount", unpaidPenaltyAmount);
        body.put("period_id", activePeriodId);
        body.put("payment_method", finalChannel);
        body.put("member_name", sessionManager.getUserName());
        body.put("member_number", sessionManager.getMemberNumber());
        body.put("description", "Contribution: " + shares + " shares for " + (activePeriodName.isEmpty() ? "Active Period" : activePeriodName));

        repository.submitContributionDetailed(body, new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    binding.btnSubmitContribution.setEnabled(true);
                    binding.pbLoading.setVisibility(View.GONE);

                    String txnRef = data != null && data.has("transaction_reference") && !data.get("transaction_reference").isJsonNull() ?
                            data.get("transaction_reference").getAsString() : (data != null && data.has("contribution_reference") && !data.get("contribution_reference").isJsonNull() ? data.get("contribution_reference").getAsString() : ("TXN-" + (System.currentTimeMillis() % 100000)));
                    Long contribId = data != null && data.has("contribution_id") && !data.get("contribution_id").isJsonNull() ?
                            data.get("contribution_id").getAsLong() : (data != null && data.has("id") && !data.get("id").isJsonNull() ? data.get("id").getAsLong() : null);

                    waitingVerificationDialog = new DialogPaymentWaitingVerification(
                            MakeContributionActivity.this,
                            txnRef,
                            "CONTRIBUTION",
                            contribId,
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
                                    Toast.makeText(MakeContributionActivity.this, "Contribution rejected: " + reason, Toast.LENGTH_LONG).show();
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
                    binding.btnSubmitContribution.setEnabled(true);
                    binding.pbLoading.setVisibility(View.GONE);
                    Toast.makeText(MakeContributionActivity.this, error != null ? error : "Contribution submission failed", Toast.LENGTH_LONG).show();
                    if (error != null && (error.contains("Ufite umusanzu") || error.toLowerCase(Locale.ROOT).contains("pending") || error.contains("utaremezwa"))) {
                        checkActiveContributionPeriod();
                    }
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
        if (contributionCountdownTimer != null) {
            contributionCountdownTimer.cancel();
            contributionCountdownTimer = null;
        }
    }
}
