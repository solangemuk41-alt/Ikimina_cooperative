package com.example.ikimina.data.model;

public class PendingApprovalItem {
    public static final String TYPE_LOAN = "LOAN";
    public static final String TYPE_WITHDRAWAL = "WITHDRAWAL";
    public static final String TYPE_CONTRIBUTION = "CONTRIBUTION";
    public static final String TYPE_LOAN_REPAYMENT = "LOAN_REPAYMENT";

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_APPROVED = "APPROVED";
    public static final String STATUS_REJECTED = "REJECTED";

    private final long id;
    private final String reference;
    private final String type;
    private final String memberName;
    private final String memberNumber;
    private final double amount;
    private final String reasonOrPurpose;
    private final int termMonths;
    private final double savingsBalance;
    private final boolean isEmergency;
    private final String status;
    private final String decisionComment;
    private final String decisionDate;

    // Existing constructor (defaults to PENDING)
    public PendingApprovalItem(long id, String reference, String type, String memberName,
                               String memberNumber, double amount, String reasonOrPurpose,
                               int termMonths, double savingsBalance, boolean isEmergency) {
        this(id, reference, type, memberName, memberNumber, amount, reasonOrPurpose,
                termMonths, savingsBalance, isEmergency, STATUS_PENDING, "", "");
    }

    // Extended constructor with status and decision details
    public PendingApprovalItem(long id, String reference, String type, String memberName,
                               String memberNumber, double amount, String reasonOrPurpose,
                               int termMonths, double savingsBalance, boolean isEmergency,
                               String status, String decisionComment, String decisionDate) {
        this.id = id;
        this.reference = reference;
        this.type = type;
        this.memberName = memberName;
        this.memberNumber = memberNumber;
        this.amount = amount;
        this.reasonOrPurpose = reasonOrPurpose;
        this.termMonths = termMonths;
        this.savingsBalance = savingsBalance;
        this.isEmergency = isEmergency;
        this.status = status != null ? status : STATUS_PENDING;
        this.decisionComment = decisionComment != null ? decisionComment : "";
        this.decisionDate = decisionDate != null ? decisionDate : "";
    }

    public long getId() { return id; }
    public String getReference() { return reference; }
    public String getType() { return type; }
    public String getMemberName() { return memberName; }
    public String getMemberNumber() { return memberNumber; }
    public double getAmount() { return amount; }
    public String getReasonOrPurpose() { return reasonOrPurpose; }
    public int getTermMonths() { return termMonths; }
    public double getSavingsBalance() { return savingsBalance; }
    public boolean isEmergency() { return isEmergency; }
    public String getStatus() { return status; }
    public String getDecisionComment() { return decisionComment; }
    public String getDecisionDate() { return decisionDate; }

    public boolean isPending() {
        return STATUS_PENDING.equalsIgnoreCase(status) || "SUBMITTED".equalsIgnoreCase(status) || "UNDER_REVIEW".equalsIgnoreCase(status);
    }

    public boolean isRejected() {
        return STATUS_REJECTED.equalsIgnoreCase(status) || "DECLINED".equalsIgnoreCase(status) || "FAILED".equalsIgnoreCase(status);
    }

    public boolean isApproved() {
        return STATUS_APPROVED.equalsIgnoreCase(status) || "ACTIVE".equalsIgnoreCase(status) || "DISBURSED".equalsIgnoreCase(status) || "COMPLETED".equalsIgnoreCase(status);
    }
}
