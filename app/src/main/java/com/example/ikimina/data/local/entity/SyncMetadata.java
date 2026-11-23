package com.example.ikimina.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "sync_metadata")
public class SyncMetadata {

    @PrimaryKey
    private int id = 1;

    private long lastSyncTimestamp;
    private String serverVersion;
    private String syncStatus; // ONLINE, OFFLINE, SYNCING, FAILED
    private String lastSyncResult;
    private int pendingCount;

    public SyncMetadata() {
    }

    public SyncMetadata(int id, long lastSyncTimestamp, String serverVersion, String syncStatus, String lastSyncResult, int pendingCount) {
        this.id = id;
        this.lastSyncTimestamp = lastSyncTimestamp;
        this.serverVersion = serverVersion;
        this.syncStatus = syncStatus;
        this.lastSyncResult = lastSyncResult;
        this.pendingCount = pendingCount;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public long getLastSyncTimestamp() { return lastSyncTimestamp; }
    public void setLastSyncTimestamp(long lastSyncTimestamp) { this.lastSyncTimestamp = lastSyncTimestamp; }

    public String getServerVersion() { return serverVersion; }
    public void setServerVersion(String serverVersion) { this.serverVersion = serverVersion; }

    public String getSyncStatus() { return syncStatus; }
    public void setSyncStatus(String syncStatus) { this.syncStatus = syncStatus; }

    public String getLastSyncResult() { return lastSyncResult; }
    public void setLastSyncResult(String lastSyncResult) { this.lastSyncResult = lastSyncResult; }

    public int getPendingCount() { return pendingCount; }
    public void setPendingCount(int pendingCount) { this.pendingCount = pendingCount; }
}
