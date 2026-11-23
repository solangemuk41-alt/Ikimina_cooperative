package com.example.ikimina.ui.common;

import android.app.Activity;
import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.example.ikimina.R;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.databinding.DialogLoanRepaymentBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.JsonObject;

import java.text.NumberFormat;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class DialogLoanRepayment {

    private final Context context;
    private final long userId;
    private final String memberName;
    private final String memberNumber;
    private final long loanId;
    private final String loanReference;
    private final double outstandingBalance;
    private final double monthlyInstallment;
    private final boolean isPresident;
    private final OnRepaymentCompleteListener listener;

    private AlertDialog dialog;
    private DialogLoanRepaymentBinding binding;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    public interface OnRepaymentCompleteListener {
        void onRepaymentSuccess(double amountPaid, double remainingBalance, String txnRef);
    }

    public DialogLoanRepayment(Context context,
                               long userId,
                               String memberName,
                               String memberNumber,
                               long loanId,
                               String loanReference,
                               double outstandingBalance,
                               double monthlyInstallment,
                               boolean isPresident,
                               OnRepaymentCompleteListener listener) {
        this.context = context;
        this.userId = userId;
        this.memberName = memberName;
        this.memberNumber = memberNumber;
        this.loanId = loanId;
        this.loanReference = loanReference;
        this.outstandingBalance = outstandingBalance;
        this.monthlyInstallment = monthlyInstallment;
        this.isPresident = isPresident;
        this.listener = listener;
    }

    public void show() {
        binding = DialogLoanRepaymentBinding.inflate(LayoutInflater.from(context));
        dialog = new MaterialAlertDialogBuilder(context)
                .setView(binding.getRoot())
                .setCancelable(true)
                .create();

        String refText = (loanReference != null && !loanReference.isEmpty())
                ? "Loan Ref: " + loanReference
                : "Loan Ref: LOAN-" + loanId;
        binding.tvRepaymentLoanRef.setText(refText + " • " + memberName);
        binding.tvRepaymentOutstanding.setText(currencyFormat.format(outstandingBalance) + " RWF");

        double defaultAmount = (monthlyInstallment > 0) ? Math.min(monthlyInstallment, outstandingBalance) : outstandingBalance;
        if (monthlyInstallment > 0) {
            binding.tvRepaymentSuggested.setText("Monthly installment: " + currencyFormat.format(monthlyInstallment) + " RWF");
            binding.tvRepaymentSuggested.setVisibility(View.VISIBLE);
        } else {
            binding.tvRepaymentSuggested.setVisibility(View.GONE);
        }

        binding.etRepayAmount.setText(String.format(Locale.US, "%.0f", defaultAmount));

        binding.btnQuickInstallment.setOnClickListener(v -> {
            double inst = (monthlyInstallment > 0) ? Math.min(monthlyInstallment, outstandingBalance) : outstandingBalance;
            binding.etRepayAmount.setText(String.format(Locale.US, "%.0f", inst));
            binding.tilRepayAmount.setError(null);
        });

        binding.btnQuickFullPay.setOnClickListener(v -> {
            binding.etRepayAmount.setText(String.format(Locale.US, "%.0f", outstandingBalance));
            binding.tilRepayAmount.setError(null);
        });

        binding.btnCancelRepayment.setOnClickListener(v -> dialog.dismiss());

        binding.btnConfirmRepayment.setOnClickListener(v -> executeRepayment());

        dialog.show();
    }

    private void executeRepayment() {
        String amountStr = binding.etRepayAmount.getText() != null ? binding.etRepayAmount.getText().toString().trim() : "";
        if (TextUtils.isEmpty(amountStr)) {
            binding.tilRepayAmount.setError(context.getString(R.string.err_invalid_amount));
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            binding.tilRepayAmount.setError(context.getString(R.string.err_invalid_amount));
            return;
        }

        if (amount <= 0) {
            binding.tilRepayAmount.setError(context.getString(R.string.err_invalid_amount));
            return;
        }

        if (amount > outstandingBalance) {
            binding.tilRepayAmount.setError(context.getString(R.string.err_amount_exceeds_balance, currencyFormat.format(outstandingBalance)));
            return;
        }

        binding.tilRepayAmount.setError(null);
        binding.btnConfirmRepayment.setEnabled(false);
        binding.btnCancelRepayment.setEnabled(false);

        Map<String, Object> body = new HashMap<>();
        body.put("user_id", userId);
        body.put("loan_id", loanId);
        body.put("amount", amount);
        body.put("member_name", memberName);
        body.put("member_number", memberNumber);
        body.put("payment_method", "MTN Mobile Money");
        if (isPresident) {
            body.put("submitted_by_president", true);
        }

        IkiminaRepository.getInstance(context).submitLoanRepaymentDetailed(body, new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                if (context instanceof Activity) {
                    ((Activity) context).runOnUiThread(() -> handleSuccess(data, amount));
                } else {
                    handleSuccess(data, amount);
                }
            }

            @Override
            public void onError(String error) {
                if (context instanceof Activity) {
                    ((Activity) context).runOnUiThread(() -> {
                        binding.btnConfirmRepayment.setEnabled(true);
                        binding.btnCancelRepayment.setEnabled(true);
                        Toast.makeText(context, "Repayment error: " + error, Toast.LENGTH_LONG).show();
                    });
                }
            }
        });
    }

    private void handleSuccess(JsonObject data, double amount) {
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
        }

        String txnRef = data != null && data.has("transaction_reference")
                ? data.get("transaction_reference").getAsString()
                : "TXN-REP-" + (System.currentTimeMillis() % 10000);
        double remBal = data != null && data.has("remaining_balance")
                ? data.get("remaining_balance").getAsDouble()
                : Math.max(0.0, outstandingBalance - amount);

        String successMsg = isPresident
                ? "Loan repayment of " + currencyFormat.format(amount) + " RWF recorded & confirmed for " + memberName + "!"
                : "Loan repayment of " + currencyFormat.format(amount) + " RWF submitted successfully!";
        Toast.makeText(context, successMsg, Toast.LENGTH_LONG).show();

        if (listener != null) {
            listener.onRepaymentSuccess(amount, remBal, txnRef);
        }
    }
}
