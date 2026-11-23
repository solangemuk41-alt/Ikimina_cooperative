package com.example.ikimina.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "local_savings")
public class LocalSavings {
    @PrimaryKey
    private long userId;
    private long cooperativeId;
    private double confirmedBalance;
    private double shareBalance;
    private int sharesCount;
    private String status;
    private long lastUpdated;

    public LocalSavings(long userId, long cooperativeId, double confirmedBalance,
                        double shareBalance, int sharesCount, String status, long lastUpdated) {
        this.userId = userId;
        this.cooperativeId = cooperativeId;
        this.confirmedBalance = confirmedBalance;
        this.shareBalance = shareBalance;
        this.sharesCount = sharesCount;
        this.status = status;
        this.lastUpdated = lastUpdated;
    }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }

    public long getCooperativeId() { return cooperativeId; }
    public void setCooperativeId(long cooperativeId) { this.cooperativeId = cooperativeId; }

    public double getConfirmedBalance() { return confirmedBalance; }
    public void setConfirmedBalance(double confirmedBalance) { this.confirmedBalance = confirmedBalance; }

    public double getShareBalance() { return shareBalance; }
    public void setShareBalance(double shareBalance) { this.shareBalance = shareBalance; }

    public int getSharesCount() { return sharesCount; }
    public void setSharesCount(int sharesCount) { this.sharesCount = sharesCount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public long getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(long lastUpdated) { this.lastUpdated = lastUpdated; }
}
