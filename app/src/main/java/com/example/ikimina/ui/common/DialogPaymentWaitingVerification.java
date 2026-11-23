package com.example.ikimina.ui.common;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.example.ikimina.R;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.databinding.DialogPaymentWaitingVerificationBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.JsonObject;

import java.text.DecimalFormat;
import java.util.Locale;

/**
 * Real-Time Payment Verification Dialog.
 * Displays loading state until cooperative President confirms or rejects the payment in MySQL.
 * Upon President confirmation: transitions to verified success screen & allows receipt view.
 * Upon President rejection: transitions to unsuccessful screen displaying exact reason.
 */
public class DialogPaymentWaitingVerification {

    public interface OnVerificationListener {
        void onConfirmed();
        void onRejected(String reason);
        void onDismissed();
    }

    private final Context context;
    private final String transactionReference;
    private final String type;
    private final Long transactionId;
    private final double amount;
    private final String paymentChannel;
    private final String cooperativeName;
    private final String memberName;
    private final String memberNumber;
    private final OnVerificationListener listener;

    private AlertDialog alertDialog;
    private DialogPaymentWaitingVerificationBinding binding;
    private final Handler pollHandler = new Handler(Looper.getMainLooper());
    private Runnable pollRunnable;
    private boolean isPollingActive = false;
    private final DecimalFormat currencyFormat = new DecimalFormat("#,##0");

    public DialogPaymentWaitingVerification(
            @NonNull Context context,
            @NonNull String transactionReference,
            @NonNull String type,
            Long transactionId,
            double amount,
            String paymentChannel,
            String cooperativeName,
            String memberName,
            String memberNumber,
            OnVerificationListener listener
    ) {
        this.context = context;
        this.transactionReference = transactionReference;
        this.type = type;
        this.transactionId = transactionId;
        this.amount = amount;
        this.paymentChannel = paymentChannel != null ? paymentChannel : "MTN Mobile Money";
        this.cooperativeName = cooperativeName != null && !cooperativeName.isEmpty() ? cooperativeName : "IKIMINA Cooperative";
        this.memberName = memberName != null ? memberName : "Member";
        this.memberNumber = memberNumber != null ? memberNumber : "MEM-001";
        this.listener = listener;
    }

    public void show() {
        if (context instanceof Activity && ((Activity) context).isFinishing()) {
            return;
        }

        binding = DialogPaymentWaitingVerificationBinding.inflate(LayoutInflater.from(context));

        // Populate initial UI
        binding.tvCoopNameHeader.setText(cooperativeName);
        binding.tvTxnRef.setText(transactionReference);
        if (binding.tvPaymentCode != null) {
            binding.tvPaymentCode.setText(com.example.ikimina.util.Constants.PAYMENT_CODE);
        }
        binding.tvTxnAmount.setText(currencyFormat.format(amount) + " RWF");
        binding.tvTxnChannel.setText(paymentChannel);

        String readableType = "CONTRIBUTION".equalsIgnoreCase(type) ?
                context.getString(R.string.lbl_savings_contribution_type) :
                context.getString(R.string.lbl_loan_repayment_type);
        binding.tvTxnType.setText(readableType);

        alertDialog = new MaterialAlertDialogBuilder(context)
                .setView(binding.getRoot())
                .setCancelable(false)
                .create();

        if (alertDialog.getWindow() != null) {
            alertDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        // Action Buttons Setup
        binding.btnWaitingDismiss.setOnClickListener(v -> {
            stopPolling();
            if (alertDialog != null && alertDialog.isShowing()) {
                alertDialog.dismiss();
            }
            Toast.makeText(context, context.getString(R.string.msg_payment_queued_background), Toast.LENGTH_SHORT).show();
            if (listener != null) listener.onDismissed();
        });

        binding.btnVerifiedDone.setOnClickListener(v -> {
            stopPolling();
            if (alertDialog != null && alertDialog.isShowing()) {
                alertDialog.dismiss();
            }
            if (listener != null) listener.onConfirmed();
        });

        binding.btnViewReceipt.setOnClickListener(v -> {
            new DialogTransactionReceipt(
                    context,
                    cooperativeName,
                    transactionReference,
                    readableType,
                    amount,
                    paymentChannel,
                    memberName,
                    memberNumber,
                    () -> {
                        if (alertDialog != null && alertDialog.isShowing()) {
                            alertDialog.dismiss();
                        }
                        if (listener != null) listener.onConfirmed();
                    }
            ).show();
        });

        binding.btnRejectedClose.setOnClickListener(v -> {
            stopPolling();
            if (alertDialog != null && alertDialog.isShowing()) {
                alertDialog.dismiss();
            }
            if (listener != null) {
                String reason = binding.tvRejectionReason.getText().toString();
                listener.onRejected(reason);
            }
        });

        alertDialog.show();

        // Start real-time polling
        startPolling();
    }

    private void startPolling() {
        isPollingActive = true;
        pollRunnable = new Runnable() {
            @Override
            public void run() {
                if (!isPollingActive || alertDialog == null || !alertDialog.isShowing()) {
                    return;
                }

                IkiminaRepository.getInstance(context).getTransactionStatus(
                        transactionReference,
                        type,
                        transactionId,
                        new IkiminaRepository.RepositoryCallback<JsonObject>() {
                            @Override
                            public void onSuccess(JsonObject data) {
                                if (data == null || !isPollingActive) return;

                                String status = data.has("status") && !data.get("status").isJsonNull() ?
                                        data.get("status").getAsString() : "PENDING";
                                String decisionComment = data.has("decision_comment") && !data.get("decision_comment").isJsonNull() ?
                                        data.get("decision_comment").getAsString() : "";

                                if ("CONFIRMED".equalsIgnoreCase(status) || "VERIFIED".equalsIgnoreCase(status)
                                        || "APPROVED".equalsIgnoreCase(status) || "COMPLETED".equalsIgnoreCase(status)
                                        || "SUCCESS".equalsIgnoreCase(status)) {
                                    handleConfirmedState();
                                } else if ("REJECTED".equalsIgnoreCase(status) || "FAILED".equalsIgnoreCase(status)
                                        || "DECLINED".equalsIgnoreCase(status)) {
                                    handleRejectedState(decisionComment);
                                } else {
                                    // Still pending, continue polling rapidly (every 1.5 seconds)
                                    if (isPollingActive) {
                                        pollHandler.postDelayed(pollRunnable, 1500);
                                    }
                                }
                            }

                            @Override
                            public void onError(String error) {
                                // Ignore transient connection error and continue polling
                                if (isPollingActive) {
                                    pollHandler.postDelayed(pollRunnable, 2000);
                                }
                            }
                        }
                );
            }
        };

        // First check after 500ms
        pollHandler.postDelayed(pollRunnable, 500);
    }

    private void handleConfirmedState() {
        stopPolling();
        if (binding == null) return;

        pollHandler.post(() -> {
            binding.layoutWaitingState.setVisibility(View.GONE);
            binding.layoutRejectedState.setVisibility(View.GONE);
            binding.layoutVerifiedState.setVisibility(View.VISIBLE);

            binding.tvStatusBadge.setText(context.getString(R.string.verified_badge));
            binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
            binding.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.status_success));

            binding.btnWaitingDismiss.setVisibility(View.GONE);
            binding.btnRejectedClose.setVisibility(View.GONE);
            binding.layoutVerifiedActions.setVisibility(View.VISIBLE);
        });
    }

    private void handleRejectedState(String reason) {
        stopPolling();
        if (binding == null) return;

        pollHandler.post(() -> {
            binding.layoutWaitingState.setVisibility(View.GONE);
            binding.layoutVerifiedState.setVisibility(View.GONE);
            binding.layoutRejectedState.setVisibility(View.VISIBLE);

            binding.tvStatusBadge.setText(context.getString(R.string.rejected_badge));
            binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_rejected);
            binding.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.status_error));

            String cleanReason = (reason != null && !reason.trim().isEmpty()) ?
                    reason.trim() : context.getString(R.string.msg_default_rejection_reason);
            binding.tvRejectionReason.setText(cleanReason);

            binding.btnWaitingDismiss.setVisibility(View.GONE);
            binding.layoutVerifiedActions.setVisibility(View.GONE);
            binding.btnRejectedClose.setVisibility(View.VISIBLE);
        });
    }

    public void stopPolling() {
        isPollingActive = false;
        if (pollRunnable != null) {
            pollHandler.removeCallbacks(pollRunnable);
        }
    }

    public boolean isShowing() {
        return alertDialog != null && alertDialog.isShowing();
    }

    public void dismiss() {
        stopPolling();
        if (alertDialog != null && alertDialog.isShowing()) {
            alertDialog.dismiss();
        }
    }
}
