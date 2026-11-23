package com.example.ikimina.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "pending_sync_queue")
public class LocalPendingSync {

    @PrimaryKey(autoGenerate = true)
    private long id;

    private String idempotencyKey;
    private long userId;
    private long cooperativeId;
    private long relatedRecordId;
    private String actionType;
    private String description;
    private String payloadJson;
    private String status; // "PENDING", "SYNCING", "SYNCED", "FAILED", "CONFLICT", "REQUIRES_REVIEW"
    private long timestamp;
    private long lastAttemptTimestamp;
    private int retryCount;
    private String errorDetails;

    public LocalPendingSync() {
    }

    public LocalPendingSync(long id, String idempotencyKey, long userId, long cooperativeId,
                            long relatedRecordId, String actionType, String description,
                            String payloadJson, String status, long timestamp,
                            long lastAttemptTimestamp, int retryCount, String errorDetails) {
        this.id = id;
        this.idempotencyKey = idempotencyKey;
        this.userId = userId;
        this.cooperativeId = cooperativeId;
        this.relatedRecordId = relatedRecordId;
        this.actionType = actionType;
        this.description = description;
        this.payloadJson = payloadJson;
        this.status = status;
        this.timestamp = timestamp;
        this.lastAttemptTimestamp = lastAttemptTimestamp;
        this.retryCount = retryCount;
        this.errorDetails = errorDetails;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }

    public long getCooperativeId() { return cooperativeId; }
    public void setCooperativeId(long cooperativeId) { this.cooperativeId = cooperativeId; }

    public long getRelatedRecordId() { return relatedRecordId; }
    public void setRelatedRecordId(long relatedRecordId) { this.relatedRecordId = relatedRecordId; }

    public String getActionType() { return actionType; }
    public void setActionType(String actionType) { this.actionType = actionType; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getPayloadJson() { return payloadJson; }
    public void setPayloadJson(String payloadJson) { this.payloadJson = payloadJson; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public long getLastAttemptTimestamp() { return lastAttemptTimestamp; }
    public void setLastAttemptTimestamp(long lastAttemptTimestamp) { this.lastAttemptTimestamp = lastAttemptTimestamp; }

    public int getRetryCount() { return retryCount; }
    public void setRetryCount(int retryCount) { this.retryCount = retryCount; }

    public String getErrorDetails() { return errorDetails; }
    public void setErrorDetails(String errorDetails) { this.errorDetails = errorDetails; }
}
