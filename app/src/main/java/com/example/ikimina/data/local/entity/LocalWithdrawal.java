package com.example.ikimina.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "local_withdrawals")
public class LocalWithdrawal {

    @PrimaryKey
    private long id;
    private String requestReference;
    private long cooperativeId;
    private long userId;
    private String memberName;
    private String memberNumber;
    private double requestedAmount;
    private String reason;
    private String destinationAccount;
    private boolean isEmergency;
    private String status; // SUBMITTED, UNDER_REVIEW, APPROVED, REJECTED, COMPLETED
    private String decisionComment;
    private String createdAt;
    private long lastUpdated;

    public LocalWithdrawal(long id, String requestReference, long cooperativeId, long userId,
                           String memberName, String memberNumber, double requestedAmount,
                           String reason, String destinationAccount, boolean isEmergency,
                           String status, String decisionComment, String createdAt, long lastUpdated) {
        this.id = id;
        this.requestReference = requestReference;
        this.cooperativeId = cooperativeId;
        this.userId = userId;
        this.memberName = memberName;
        this.memberNumber = memberNumber;
        this.requestedAmount = requestedAmount;
        this.reason = reason;
        this.destinationAccount = destinationAccount;
        this.isEmergency = isEmergency;
        this.status = status;
        this.decisionComment = decisionComment;
        this.createdAt = createdAt;
        this.lastUpdated = lastUpdated;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getRequestReference() { return requestReference; }
    public void setRequestReference(String requestReference) { this.requestReference = requestReference; }

    public long getCooperativeId() { return cooperativeId; }
    public void setCooperativeId(long cooperativeId) { this.cooperativeId = cooperativeId; }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }

    public String getMemberName() { return memberName; }
    public void setMemberName(String memberName) { this.memberName = memberName; }

    public String getMemberNumber() { return memberNumber; }
    public void setMemberNumber(String memberNumber) { this.memberNumber = memberNumber; }

    public double getRequestedAmount() { return requestedAmount; }
    public void setRequestedAmount(double requestedAmount) { this.requestedAmount = requestedAmount; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getDestinationAccount() { return destinationAccount; }
    public void setDestinationAccount(String destinationAccount) { this.destinationAccount = destinationAccount; }

    public boolean isEmergency() { return isEmergency; }
    public void setEmergency(boolean emergency) { isEmergency = emergency; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getDecisionComment() { return decisionComment; }
    public void setDecisionComment(String decisionComment) { this.decisionComment = decisionComment; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public long getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(long lastUpdated) { this.lastUpdated = lastUpdated; }
}
