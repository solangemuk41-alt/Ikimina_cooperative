package com.example.ikimina.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "sync_conflicts")
public class SyncConflict {

    @PrimaryKey(autoGenerate = true)
    private long id;

    private String conflictReference;
    private String entityType; // CONTRIBUTION, LOAN, WITHDRAWAL, PROFILE
    private long recordId;
    private String localPayloadJson;
    private String serverPayloadJson;
    private long conflictTimestamp;
    private String resolutionStatus; // PENDING, RESOLVED_SERVER, RESOLVED_LOCAL
    private String resolutionNotes;

    public SyncConflict() {
    }

    public SyncConflict(long id, String conflictReference, String entityType, long recordId,
                        String localPayloadJson, String serverPayloadJson, long conflictTimestamp,
                        String resolutionStatus, String resolutionNotes) {
        this.id = id;
        this.conflictReference = conflictReference;
        this.entityType = entityType;
        this.recordId = recordId;
        this.localPayloadJson = localPayloadJson;
        this.serverPayloadJson = serverPayloadJson;
        this.conflictTimestamp = conflictTimestamp;
        this.resolutionStatus = resolutionStatus;
        this.resolutionNotes = resolutionNotes;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getConflictReference() { return conflictReference; }
    public void setConflictReference(String conflictReference) { this.conflictReference = conflictReference; }

    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }

    public long getRecordId() { return recordId; }
    public void setRecordId(long recordId) { this.recordId = recordId; }

    public String getLocalPayloadJson() { return localPayloadJson; }
    public void setLocalPayloadJson(String localPayloadJson) { this.localPayloadJson = localPayloadJson; }

    public String getServerPayloadJson() { return serverPayloadJson; }
    public void setServerPayloadJson(String serverPayloadJson) { this.serverPayloadJson = serverPayloadJson; }

    public long getConflictTimestamp() { return conflictTimestamp; }
    public void setConflictTimestamp(long conflictTimestamp) { this.conflictTimestamp = conflictTimestamp; }

    public String getResolutionStatus() { return resolutionStatus; }
    public void setResolutionStatus(String resolutionStatus) { this.resolutionStatus = resolutionStatus; }

    public String getResolutionNotes() { return resolutionNotes; }
    public void setResolutionNotes(String resolutionNotes) { this.resolutionNotes = resolutionNotes; }
}
