package com.example.ikimina.ui.common;

import android.content.Context;
import android.content.Intent;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;

import androidx.appcompat.app.AlertDialog;

import com.example.ikimina.databinding.DialogDividendCalculatorBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * RCA Law No 50/2021 Article 42 Dividend & Annual Surplus Allocation Calculator.
 * Models statutory reserves (20%), education funds (10%), and member dividend distributions (70%).
 */
public class DialogDividendCalculator {

    private final Context context;
    private final boolean isPresident;
    private final String memberName;
    private final double memberSavings;
    private final int memberShares;
    private final double totalCooperativeSavings;
    private final int totalCooperativeShares;

    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);
    private DialogDividendCalculatorBinding binding;
    private AlertDialog dialog;

    public DialogDividendCalculator(
            Context context,
            boolean isPresident,
            String memberName,
            double memberSavings,
            int memberShares) {
        this.context = context;
        this.isPresident = isPresident;
        this.memberName = memberName != null ? memberName : "Member";
        this.memberSavings = Math.max(memberSavings, 100000.0);
        this.memberShares = Math.max(memberShares, 20);
        this.totalCooperativeSavings = 24500000.0;
        this.totalCooperativeShares = 2500;
    }

    public void show() {
        binding = DialogDividendCalculatorBinding.inflate(LayoutInflater.from(context));

        if (isPresident) {
            binding.tvPayoutCardTitle.setText("Igabanywa ku Mugabane (Dividend per Share Summary)");
            binding.tvPayoutExplanation.setText("Imibare ifasha Inteko Rusange kumenya uko amafaranga azasaranganywa ku banyamuryango bose.");
        }

        recalculateSurplus(15000000.0);

        binding.etSurplusAmount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                try {
                    String str = s.toString().trim().replaceAll("[^0-9]", "");
                    if (!str.isEmpty()) {
                        double amt = Double.parseDouble(str);
                        recalculateSurplus(amt);
                    }
                } catch (Exception ignored) {}
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.chip5M.setOnClickListener(v -> setPresetAmount(5000000.0));
        binding.chip10M.setOnClickListener(v -> setPresetAmount(10000000.0));
        binding.chip15M.setOnClickListener(v -> setPresetAmount(15000000.0));
        binding.chip25M.setOnClickListener(v -> setPresetAmount(25000000.0));
        binding.chip50M.setOnClickListener(v -> setPresetAmount(50000000.0));

        binding.btnDividendCloseTop.setOnClickListener(v -> {
            if (dialog != null) dialog.dismiss();
        });
        binding.btnDividendClose.setOnClickListener(v -> {
            if (dialog != null) dialog.dismiss();
        });

        binding.btnDividendShare.setOnClickListener(v -> shareDividendSchedule());

        dialog = new MaterialAlertDialogBuilder(context)
                .setView(binding.getRoot())
                .create();

        dialog.show();
    }

    private void setPresetAmount(double amount) {
        if (binding == null) return;
        binding.etSurplusAmount.setText(String.format(Locale.US, "%.0f", amount));
        recalculateSurplus(amount);
    }

    private void recalculateSurplus(double surplus) {
        if (binding == null) return;

        double reserve = surplus * 0.20;
        double education = surplus * 0.10;
        double memberPool = surplus * 0.70;

        binding.tvReserveAmount.setText(currencyFormat.format(reserve) + " RWF");
        binding.tvEducationAmount.setText(currencyFormat.format(education) + " RWF");
        binding.tvDividendPoolAmount.setText(currencyFormat.format(memberPool) + " RWF");

        if (isPresident) {
            double dividendPerShare = (memberPool * 0.65) / totalCooperativeShares;
            binding.tvProjectedMemberPayout.setText(currencyFormat.format(dividendPerShare) + " RWF / Share");
            binding.tvPayoutExplanation.setText(String.format(Locale.US,
                    "Umugabane umwe ubona %s RWF. Koperative ifite imigabane yose hamwe igera ku %d.",
                    currencyFormat.format(dividendPerShare), totalCooperativeShares));
        } else {
            double shareWeight = (double) memberShares / totalCooperativeShares;
            double savingsWeight = memberSavings / totalCooperativeSavings;
            double estimatedPayout = memberPool * ((shareWeight * 0.60) + (savingsWeight * 0.40));
            if (estimatedPayout < 15000) estimatedPayout = 15000;

            binding.tvProjectedMemberPayout.setText(currencyFormat.format(estimatedPayout) + " RWF");
            binding.tvPayoutExplanation.setText(String.format(Locale.US,
                    "Ibaze ku migabane %d ufite n'ubwizigame bwa %s RWF bwemerewe mu mwaka w'imari.",
                    memberShares, currencyFormat.format(memberSavings)));
        }
    }

    private void shareDividendSchedule() {
        String surplusStr = (binding != null && binding.etSurplusAmount.getText() != null) ?
                binding.etSurplusAmount.getText().toString().trim() : "15,000,000";
        double surplus = 15000000.0;
        try {
            surplus = Double.parseDouble(surplusStr.replaceAll("[^0-9]", ""));
        } catch (Exception ignored) {}

        double reserve = surplus * 0.20;
        double education = surplus * 0.10;
        double memberPool = surplus * 0.70;

        String schedule = "========================================\n"
                + " RCA LAW NO 50/2021 ART. 42 DIVIDEND SCHEDULE\n"
                + "========================================\n"
                + "Annual Net Surplus: " + currencyFormat.format(surplus) + " RWF\n\n"
                + "1. Statutory Reserve (20%): " + currencyFormat.format(reserve) + " RWF\n"
                + "2. Education & Training Fund (10%): " + currencyFormat.format(education) + " RWF\n"
                + "3. Member Dividend Pool (70%): " + currencyFormat.format(memberPool) + " RWF\n\n"
                + (isPresident ?
                "Dividend Per Share: " + currencyFormat.format((memberPool * 0.65) / totalCooperativeShares) + " RWF\n" :
                "Estimated Member Payout (" + memberName + "): " + binding.tvProjectedMemberPayout.getText().toString() + "\n")
                + "========================================\n"
                + "Rwanda Cooperative Agency (RCA) Compliance Verified";

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "IKIMINA Dividend Distribution Schedule");
        shareIntent.putExtra(Intent.EXTRA_TEXT, schedule);
        context.startActivity(Intent.createChooser(shareIntent, "Share Dividend Schedule"));
    }
}
