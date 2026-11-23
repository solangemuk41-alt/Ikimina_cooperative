package com.example.ikimina.util;

import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.example.ikimina.R;
import com.google.gson.JsonObject;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Universal Binder for Role-Scoped Financial Activity Graphical Charts.
 * Renders verified transaction volumes dynamically for Admin (Apex Platform)
 * and President (Scoped Cooperative).
 */
public class ActivitiesChartBinder {

    private static final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    public static void bind(View rootView, JsonObject chartData, String scopeLabel) {
        if (rootView == null || chartData == null) return;

        TextView tvScope = rootView.findViewById(R.id.tvChartScopeBadge);
        TextView tvContrib = rootView.findViewById(R.id.tvChartContributionsAmount);
        ProgressBar pbContrib = rootView.findViewById(R.id.pbChartContributions);
        TextView tvDisb = rootView.findViewById(R.id.tvChartDisbursementsAmount);
        ProgressBar pbDisb = rootView.findViewById(R.id.pbChartDisbursements);
        TextView tvRepay = rootView.findViewById(R.id.tvChartRepaymentsAmount);
        ProgressBar pbRepay = rootView.findViewById(R.id.pbChartRepayments);
        TextView tvWithd = rootView.findViewById(R.id.tvChartWithdrawalsAmount);
        ProgressBar pbWithd = rootView.findViewById(R.id.pbChartWithdrawals);
        TextView tvTotal = rootView.findViewById(R.id.tvChartTotalVolume);

        if (tvScope != null && scopeLabel != null) {
            tvScope.setText(scopeLabel);
        }

        JsonObject totals = chartData.has("totals") ? chartData.getAsJsonObject("totals") : chartData;
        double contrib = totals.has("total_contributions") ? totals.get("total_contributions").getAsDouble() : 0.0;
        double disb = totals.has("total_loans_disbursed") ? totals.get("total_loans_disbursed").getAsDouble() : 0.0;
        double repay = totals.has("total_repayments") ? totals.get("total_repayments").getAsDouble() : 0.0;
        double withd = totals.has("total_withdrawals") ? totals.get("total_withdrawals").getAsDouble() : 0.0;

        double max = Math.max(contrib, Math.max(disb, Math.max(repay, Math.max(withd, 1.0))));
        double grandTotal = contrib + disb + repay + withd;

        if (tvContrib != null) tvContrib.setText(currencyFormat.format(contrib) + " RWF");
        if (pbContrib != null) pbContrib.setProgress((int) ((contrib / max) * 100));

        if (tvDisb != null) tvDisb.setText(currencyFormat.format(disb) + " RWF");
        if (pbDisb != null) pbDisb.setProgress((int) ((disb / max) * 100));

        if (tvRepay != null) tvRepay.setText(currencyFormat.format(repay) + " RWF");
        if (pbRepay != null) pbRepay.setProgress((int) ((repay / max) * 100));

        if (tvWithd != null) tvWithd.setText(currencyFormat.format(withd) + " RWF");
        if (pbWithd != null) pbWithd.setProgress((int) ((withd / max) * 100));

        if (tvTotal != null) tvTotal.setText(currencyFormat.format(grandTotal) + " RWF");
    }
}
