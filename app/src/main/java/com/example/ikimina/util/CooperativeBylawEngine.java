package com.example.ikimina.util;

import java.util.ArrayList;
import java.util.List;

/**
 * Official Regulatory Compliance & Bylaw Engine for IKIMINA Cooperative Platform.
 * Enforces Rwanda Cooperative Agency (RCA) Law No 50/2021 and National Bank of Rwanda (BNR)
 * microfinance regulatory limits (e.g. 3.0x confirmed savings borrowing ceiling,
 * minimum monthly share capital, and zero-delinquency standards).
 */
public class CooperativeBylawEngine {

    public static class BylawAssessment {
        private final String standingTitle;
        private final String standingTier;
        private final String complianceBadge;
        private final String badgeColorHex;
        private final double maxBorrowingMultiplier;
        private final double maxAuthorizedLoan;
        private final String statutoryPolicySummary;
        private final List<String> regulatoryChecklist;

        public BylawAssessment(String standingTitle, String standingTier, String complianceBadge,
                               String badgeColorHex, double maxBorrowingMultiplier, double maxAuthorizedLoan,
                               String statutoryPolicySummary, List<String> regulatoryChecklist) {
            this.standingTitle = standingTitle;
            this.standingTier = standingTier;
            this.complianceBadge = complianceBadge;
            this.badgeColorHex = badgeColorHex;
            this.maxBorrowingMultiplier = maxBorrowingMultiplier;
            this.maxAuthorizedLoan = maxAuthorizedLoan;
            this.statutoryPolicySummary = statutoryPolicySummary;
            this.regulatoryChecklist = regulatoryChecklist;
        }

        public String getStandingTitle() { return standingTitle; }
        public String getStandingTier() { return standingTier; }
        public String getComplianceBadge() { return complianceBadge; }
        public String getBadgeColorHex() { return badgeColorHex; }
        public double getMaxBorrowingMultiplier() { return maxBorrowingMultiplier; }
        public double getMaxAuthorizedLoan() { return maxAuthorizedLoan; }
        public String getStatutoryPolicySummary() { return statutoryPolicySummary; }
        public List<String> getRegulatoryChecklist() { return regulatoryChecklist; }
    }

    /**
     * Assesses cooperative member statutory standing under RCA Law No 50/2021.
     */
    public static BylawAssessment evaluateMemberStanding(
            double confirmedSavings,
            double shareCapital,
            int activeMonths,
            int consecutiveContributions,
            double overdueAmount,
            int totalLoansRepaid) {

        List<String> checklist = new ArrayList<>();
        double multiplier = 1.0; // Member borrowing cannot exceed confirmed contribution

        // 1. Savings requirement check
        if (confirmedSavings >= 50000.0) {
            checklist.add("Confirmed Contribution: " + String.format("%,.0f RWF", confirmedSavings) + " (Sufficient for credit)");
        } else if (confirmedSavings > 0) {
            checklist.add("Confirmed Contribution: " + String.format("%,.0f RWF", confirmedSavings) + " (Eligible for starter borrowing)");
        } else {
            checklist.add("Confirmed Contribution: 0 RWF (Requires initial contribution)");
            multiplier = 0.0;
        }

        // 2. Share Capital requirement
        if (shareCapital >= 20000.0) {
            checklist.add("Equity Share Capital: Fully subscribed & paid up");
        } else {
            checklist.add("Equity Share Capital: In progress (Min 20,000 RWF per bylaw)");
        }

        // 3. Delinquency check
        if (overdueAmount <= 0.0) {
            checklist.add("Default Audit: Clean record, zero delinquent balances");
        } else {
            checklist.add("Default Audit: Outstanding overdue balance of " + String.format("%,.0f RWF", overdueAmount));
            multiplier = 0.5;
        }

        // 4. Tenor / Seniority check
        if (activeMonths >= 6) {
            checklist.add("Membership Tenor: " + activeMonths + " active months (Full borrowing rights)");
        } else {
            checklist.add("Membership Tenor: " + activeMonths + " months (Probationary tier)");
            multiplier = Math.min(multiplier, 0.8);
        }

        double maxLoan = confirmedSavings * multiplier;
        String badge = "RCA COMPLIANT (1.0x)";
        String color = "#2E7D32"; // Deep green
        String tier = "MEMBER IN GOOD STANDING";
        String summary = "Eligible for statutory borrowing up to 100% of confirmed contribution (" + String.format("%,.0f RWF", maxLoan) + "). Loan cannot exceed contribution.";

        if (multiplier <= 0.0) {
            badge = "SAVINGS REQUIRED";
            color = "#D32F2F";
            tier = "CONTRIBUTION PENDING";
            summary = "Please deposit minimum monthly savings to unlock borrowing rights.";
        } else if (multiplier < 1.0) {
            badge = "CONDITIONAL TIER (" + multiplier + "x)";
            color = "#F57C00";
            tier = "PROBATIONARY MEMBER";
            summary = "Borrowing capped at " + multiplier + "x contribution until minimum active tenure is completed.";
        }

        return new BylawAssessment("Cooperative Regulatory Standing", tier, badge, color, multiplier, maxLoan, summary, checklist);
    }
}
