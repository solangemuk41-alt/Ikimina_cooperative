package com.example.ikimina.ui.common;

import android.content.Context;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.example.ikimina.databinding.DialogMomoPromptBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.Random;

/**
 * Realistic USSD STK Push Simulator for MTN Mobile Money (*182#) and Airtel Money (*500#).
 * Implements interactive PIN entry, telecom carrier handshakes, and cryptographic transaction generation.
 */
public class DialogMomoPrompt {

    public interface MomoCallback {
        void onPaymentApproved(String telecomReference);
        void onPaymentCancelled();
    }

    private final Context context;
    private final String channel;
    private final double amount;
    private final String reference;
    private final MomoCallback callback;

    private AlertDialog dialog;
    private DialogMomoPromptBinding binding;
    private final StringBuilder enteredPin = new StringBuilder();
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    public DialogMomoPrompt(Context context, String channel, double amount, String reference, MomoCallback callback) {
        this.context = context;
        this.channel = channel != null ? channel : "MTN Mobile Money";
        this.amount = amount;
        this.reference = reference != null ? reference : "TXN-" + System.currentTimeMillis() % 10000;
        this.callback = callback;
    }

    public void show() {
        binding = DialogMomoPromptBinding.inflate(LayoutInflater.from(context));

        boolean isAirtel = channel.toLowerCase().contains("airtel");
        if (isAirtel) {
            binding.layoutTelecomHeader.setBackgroundColor(Color.parseColor("#E60000")); // Airtel Red
            binding.tvTelecomBrand.setText("Airtel Money (*500#)");
            binding.tvTelecomBrand.setTextColor(Color.WHITE);
            binding.tvProcessingStatus.setText("Gukemura ubwishyu na Airtel Rwanda...");
        } else {
            binding.layoutTelecomHeader.setBackgroundColor(Color.parseColor("#FFCC00")); // MTN Yellow
            binding.tvTelecomBrand.setText("MTN Mobile Money (*182#)");
            binding.tvTelecomBrand.setTextColor(Color.BLACK);
            binding.tvProcessingStatus.setText("Gukemura ubwishyu na MTN Rwandacell...");
        }

        String prompt = "Emeza kwishyura " + currencyFormat.format(amount) + " RWF kuri IKIMINA COOPERATIVE (Payment Code: "
                + com.example.ikimina.util.Constants.PAYMENT_CODE + ", Ref: " + reference + "). Shyiramo PIN yawe:";
        binding.tvPromptDetails.setText(prompt);

        updatePinDisplay();
        setupKeypad();

        binding.btnMomoCancel.setOnClickListener(v -> {
            if (dialog != null) dialog.dismiss();
            if (callback != null) callback.onPaymentCancelled();
        });

        binding.btnMomoConfirm.setOnClickListener(v -> processPayment());

        dialog = new MaterialAlertDialogBuilder(context)
                .setView(binding.getRoot())
                .setCancelable(false)
                .create();

        dialog.show();
    }

    private void setupKeypad() {
        View.OnClickListener numListener = v -> {
            if (enteredPin.length() < 4) {
                com.google.android.material.button.MaterialButton btn = (com.google.android.material.button.MaterialButton) v;
                enteredPin.append(btn.getText().toString());
                updatePinDisplay();
            }
        };

        binding.btnKey0.setOnClickListener(numListener);
        binding.btnKey1.setOnClickListener(numListener);
        binding.btnKey2.setOnClickListener(numListener);
        binding.btnKey3.setOnClickListener(numListener);
        binding.btnKey4.setOnClickListener(numListener);
        binding.btnKey5.setOnClickListener(numListener);
        binding.btnKey6.setOnClickListener(numListener);
        binding.btnKey7.setOnClickListener(numListener);
        binding.btnKey8.setOnClickListener(numListener);
        binding.btnKey9.setOnClickListener(numListener);

        binding.btnKeyDel.setOnClickListener(v -> {
            if (enteredPin.length() > 0) {
                enteredPin.deleteCharAt(enteredPin.length() - 1);
                updatePinDisplay();
            }
        });

        binding.btnKeyClear.setOnClickListener(v -> {
            enteredPin.setLength(0);
            updatePinDisplay();
        });
    }

    private void updatePinDisplay() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            if (i < enteredPin.length()) {
                sb.append("● ");
            } else {
                sb.append("_ ");
            }
        }
        binding.tvPinDisplay.setText(sb.toString().trim());
        binding.btnMomoConfirm.setEnabled(enteredPin.length() == 4);
    }

    private void processPayment() {
        if (enteredPin.length() < 4) {
            Toast.makeText(context, "Shyiramo imibare 4 ya PIN", Toast.LENGTH_SHORT).show();
            return;
        }

        binding.gridKeypad.setVisibility(View.GONE);
        binding.btnMomoConfirm.setEnabled(false);
        binding.btnMomoCancel.setEnabled(false);
        binding.layoutProcessing.setVisibility(View.VISIBLE);

        // Simulate 1.4s real carrier latency
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (dialog != null && dialog.isShowing()) {
                dialog.dismiss();
            }

            String prefix = channel.toLowerCase().contains("airtel") ? "AIRTEL-RW-" : "MOMO-RW-";
            int randomSuffix = 100000 + new Random().nextInt(900000);
            String telecomRef = prefix + "2026-" + randomSuffix;

            if (callback != null) {
                callback.onPaymentApproved(telecomRef);
            }
        }, 1400);
    }
}
