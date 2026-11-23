package com.example.ikimina.data.model;

/**
 * Model representing a member's progressive status within a contribution period.
 * Tracks whether the member has contributed, shares & amount, payment date,
 * or whether they have missed with associated penalty/late request details.
 */
public class PeriodMemberProgressItem {

    private final long userId;
    private final String fullName;
    private final String memberNumber;
    private final String phone;
    private final String profilePhoto;
    private final boolean isContributed;
    private final int sharesCount;
    private final double amount;
    private final String paymentMethod;
    private final String paymentDate;
    private final boolean isLate;
    private final String penaltyStatus;
    private final double penaltyAmount;
    private final String lateRequestStatus;
    private final boolean isPending;
    private final long contributionId;
    private final String contributionReference;
    private final String penaltyReason;
    private final String penaltyPaymentReference;
    private final String penaltyPaidAt;

    public PeriodMemberProgressItem(long userId,
                                    String fullName,
                                    String memberNumber,
                                    String phone,
                                    String profilePhoto,
                                    boolean isContributed,
                                    int sharesCount,
                                    double amount,
                                    String paymentMethod,
                                    String paymentDate,
                                    boolean isLate,
                                    String penaltyStatus,
                                    double penaltyAmount,
                                    String lateRequestStatus) {
        this(userId, fullName, memberNumber, phone, profilePhoto, isContributed, sharesCount, amount,
                paymentMethod, paymentDate, isLate, penaltyStatus, penaltyAmount, lateRequestStatus, false, 0L, "", "", "", "");
    }

    public PeriodMemberProgressItem(long userId,
                                    String fullName,
                                    String memberNumber,
                                    String phone,
                                    String profilePhoto,
                                    boolean isContributed,
                                    int sharesCount,
                                    double amount,
                                    String paymentMethod,
                                    String paymentDate,
                                    boolean isLate,
                                    String penaltyStatus,
                                    double penaltyAmount,
                                    String lateRequestStatus,
                                    boolean isPending,
                                    long contributionId,
                                    String contributionReference) {
        this(userId, fullName, memberNumber, phone, profilePhoto, isContributed, sharesCount, amount,
                paymentMethod, paymentDate, isLate, penaltyStatus, penaltyAmount, lateRequestStatus, isPending, contributionId, contributionReference, "", "", "");
    }

    public PeriodMemberProgressItem(long userId,
                                    String fullName,
                                    String memberNumber,
                                    String phone,
                                    String profilePhoto,
                                    boolean isContributed,
                                    int sharesCount,
                                    double amount,
                                    String paymentMethod,
                                    String paymentDate,
                                    boolean isLate,
                                    String penaltyStatus,
                                    double penaltyAmount,
                                    String lateRequestStatus,
                                    boolean isPending,
                                    long contributionId,
                                    String contributionReference,
                                    String penaltyReason,
                                    String penaltyPaymentReference,
                                    String penaltyPaidAt) {
        this.userId = userId;
        this.fullName = fullName != null ? fullName.trim() : "Member";
        this.memberNumber = memberNumber != null ? memberNumber.trim() : "";
        this.phone = phone != null ? phone.trim() : "";
        this.profilePhoto = profilePhoto != null ? profilePhoto.trim() : null;
        this.isContributed = isContributed;
        this.sharesCount = sharesCount;
        this.amount = amount;
        this.paymentMethod = paymentMethod != null ? paymentMethod.trim() : "";
        this.paymentDate = paymentDate != null ? paymentDate.trim() : "";
        this.isLate = isLate;
        this.penaltyStatus = penaltyStatus != null ? penaltyStatus.trim() : "NONE";
        this.penaltyAmount = penaltyAmount;
        this.lateRequestStatus = lateRequestStatus != null ? lateRequestStatus.trim() : "NONE";
        this.isPending = isPending;
        this.contributionId = contributionId;
        this.contributionReference = contributionReference != null ? contributionReference.trim() : "";
        this.penaltyReason = penaltyReason != null ? penaltyReason.trim() : "";
        this.penaltyPaymentReference = penaltyPaymentReference != null ? penaltyPaymentReference.trim() : "";
        this.penaltyPaidAt = penaltyPaidAt != null ? penaltyPaidAt.trim() : "";
    }

    public long getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getMemberNumber() {
        return memberNumber;
    }

    public String getPhone() {
        return phone;
    }

    public String getProfilePhoto() {
        return profilePhoto;
    }

    public boolean isContributed() {
        return isContributed;
    }

    public int getSharesCount() {
        return sharesCount;
    }

    public double getAmount() {
        return amount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public String getPaymentDate() {
        return paymentDate;
    }

    public boolean isLate() {
        return isLate;
    }

    public String getPenaltyStatus() {
        return penaltyStatus;
    }

    public double getPenaltyAmount() {
        return penaltyAmount;
    }

    public String getLateRequestStatus() {
        return lateRequestStatus;
    }

    public boolean isPending() {
        return isPending;
    }

    public long getContributionId() {
        return contributionId;
    }

    public String getContributionReference() {
        return contributionReference;
    }

    public String getPenaltyReason() {
        return penaltyReason;
    }

    public String getPenaltyPaymentReference() {
        return penaltyPaymentReference;
    }

    public String getPenaltyPaidAt() {
        return penaltyPaidAt;
    }
}
