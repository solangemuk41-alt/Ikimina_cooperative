package com.example.ikimina.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "local_penalties")
public class LocalPenalty {
    @PrimaryKey
    private long id;
    private long cooperativeId;
    private long userId;
    private long periodId;
    private String periodName;
    private double amount;
    private String reason;
    private String status;
    private String paidAt;
    private String createdAt;

    public LocalPenalty(long id, long cooperativeId, long userId, long periodId,
                        String periodName, double amount, String reason, String status,
                        String paidAt, String createdAt) {
        this.id = id;
        this.cooperativeId = cooperativeId;
        this.userId = userId;
        this.periodId = periodId;
        this.periodName = periodName;
        this.amount = amount;
        this.reason = reason;
        this.status = status;
        this.paidAt = paidAt;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getCooperativeId() { return cooperativeId; }
    public void setCooperativeId(long cooperativeId) { this.cooperativeId = cooperativeId; }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }

    public long getPeriodId() { return periodId; }
    public void setPeriodId(long periodId) { this.periodId = periodId; }

    public String getPeriodName() { return periodName; }
    public void setPeriodName(String periodName) { this.periodName = periodName; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getPaidAt() { return paidAt; }
    public void setPaidAt(String paidAt) { this.paidAt = paidAt; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
